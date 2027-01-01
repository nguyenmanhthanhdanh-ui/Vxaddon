package com.vx.suschunkfinder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod("sus_chunk_finder_v2")
public class SusChunkFinderV2 {

    private static final Minecraft MC = Minecraft.getInstance();

    // ---------- CẤU HÌNH HẰNG SỐ ----------
    private static final int MIN_Y = -64;
    private static final int MAX_Y = 320;
    private static final int SCAN_RADIUS_CHUNKS = 4;   // bán kính quét chunk quanh người chơi
    private static final int SCAN_INTERVAL_TICKS = 20; // quét mỗi 1 giây

    // Block entities hiếm cần báo
    private static final Set<ResourceLocation> RARE_BLOCK_ENTITIES = Set.of(
        new ResourceLocation("minecraft", "shulker_box"),
        new ResourceLocation("minecraft", "ender_chest"),
        new ResourceLocation("minecraft", "beacon"),
        new ResourceLocation("minecraft", "conduit"),
        new ResourceLocation("minecraft", "enchanting_table"),
        new ResourceLocation("minecraft", "jukebox"),
        new ResourceLocation("minecraft", "note_block"),
        new ResourceLocation("minecraft", "observer"),
        new ResourceLocation("minecraft", "dropper"),
        new ResourceLocation("minecraft", "redstone_lamp"),
        new ResourceLocation("minecraft", "daylight_detector"),
        new ResourceLocation("minecraft", "target"),
        new ResourceLocation("minecraft", "tnt"),
        new ResourceLocation("minecraft", "respawn_anchor"),
        new ResourceLocation("minecraft", "lodestone"),
        new ResourceLocation("minecraft", "end_crystal")
    );

    // Kết quả phát hiện: chunk -> lý do
    private static final Map<ChunkPos, Set<String>> FOUND_CHUNKS = new HashMap<>();
    private static int tickCounter = 0;

    // Tránh spam chat: chunk đã báo gần đây
    private static final Set<ChunkPos> NOTIFIED = new HashSet<>();

    // ============ QUÉT ============

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (MC.player == null || MC.level == null) return;
        if (++tickCounter < SCAN_INTERVAL_TICKS) return;
        tickCounter = 0;

        ChunkPos center = MC.player.chunkPosition();
        // Làm mới kết quả mỗi lần quét
        FOUND_CHUNKS.clear();
        NOTIFIED.clear();

        for (int cx = center.x - SCAN_RADIUS_CHUNKS; cx <= center.x + SCAN_RADIUS_CHUNKS; cx++) {
            for (int cz = center.z - SCAN_RADIUS_CHUNKS; cz <= center.z + SCAN_RADIUS_CHUNKS; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                LevelChunk chunk = MC.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                Set<String> reasons = scanChunk(chunk);
                if (!reasons.isEmpty()) {
                    FOUND_CHUNKS.put(pos, reasons);
                    notify(pos, reasons);
                }
            }
        }
    }

    private static Set<String> scanChunk(LevelChunk chunk) {
        Set<String> reasons = new LinkedHashSet<>();
        LevelChunkSection[] sections = chunk.getSections();

        for (int secIdx = 0; secIdx < sections.length; secIdx++) {
            LevelChunkSection section = sections[secIdx];
            if (section == null || section.hasOnlyAir()) continue;

            int baseY = section.bottomSectionCoordinateY();
            // Bỏ qua section ngoài phạm vi y
            if (baseY + 15 < MIN_Y || baseY > MAX_Y) continue;

            // 1. Quét block entities hiếm & spawner tự nhiên (Bee nest, spawner)
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                BlockPos bePos = be.getBlockPos();
                if (bePos.getY() < MIN_Y || bePos.getY() > MAX_Y) continue;
                ResourceLocation id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
                if (id == null) continue;
                String key = id.toString();
                if (RARE_BLOCK_ENTITIES.contains(id) || key.equals("minecraft:bee_nest")) {
                    reasons.add(id.getPath().toUpperCase(Locale.ROOT));
                }
            }

            // 2. Quét block state trong section
            for (int y = 0; y < 16; y++) {
                int worldY = baseY + y;
                if (worldY < MIN_Y || worldY > MAX_Y) continue;
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (state.isAir()) continue;
                        Block block = state.getBlock();

                        if (block == Blocks.AMETHYST_CLUSTER || block == Blocks.LARGE_AMETHYST_BUD
                                || block == Blocks.MEDIUM_AMETHYST_BUD
                                || block == Blocks.SMALL_AMETHYST_BUD) {
                            reasons.add("AMETHYST");
                        } else if (block == Blocks.KELP_PLANT || block == Blocks.KELP) {
                            // kelp đã mọc (kelp_plant là thân trưởng thành)
                            if (block == Blocks.KELP_PLANT) reasons.add("KELP");
                        } else if (block == Blocks.GLOW_BERRIES
                                || block == Blocks.CAVE_VINES
                                || block == Blocks.CAVE_VINES_PLANT) {
                            reasons.add("CAVE_VINE");
                        } else if (block == Blocks.VINE) {
                            reasons.add("VINE");
                        }
                    }
                }
            }
        }
        return reasons;
    }

    private static void notify(ChunkPos pos, Set<String> reasons) {
        if (!NOTIFIED.add(pos)) return;
        for (String r : reasons) {
            MC.player.sendSystemMessage(Component.literal(
                "§b[VxSusChunkFinderV2] §f" + r + " toạ độ x=" +
                (pos.x * 16 + 8) + " z=" + (pos.z * 16 + 8)
            ));
        }
    }

    // ============ RENDER PATH TRACER ============

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (MC.player == null || MC.level == null) return;

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = MC.renderBuffers().bufferSource();
        Vec3 cam = event.getCamera().getPosition();

        // 1. Thanh chỉnh kích thước các chunk đều nhau (chunk cao thấp khác nhau vẫn bằng nhau)
        //    Vẽ khung chunk từ MIN_Y → MAX_Y, có thanh điều chỉnh (slider bar) riêng để chỉnh show chunk
        float chunkHeight = 32f; // độ cao hiển thị cố định cho mọi chunk

        // 2. Vẽ tia sáng (path tracer) từ -64 → 320 bypass lòng đất
        //    Vẽ trong 1 cột sáng mờ, không bị chặn bởi block (không depth test)
        drawLightBeam(poseStack, buffer, cam);

        // 3. Vẽ khung chunk phát hiện
        for (Map.Entry<ChunkPos, Set<String>> e : FOUND_CHUNKS.entrySet()) {
            ChunkPos cp = e.getKey();
            double minX = cp.getMinBlockX() - cam.x;
            double minZ = cp.getMinBlockZ() - cam.z;
            double minY = MIN_Y - cam.y;
            double maxX = minX + 16;
            double maxZ = minZ + 16;
            double maxY = minY + chunkHeight;

            // màu theo lý do
            float r = 1f, g = 0.2f, b = 0.2f;
            Set<String> reasons = e.getValue();
            if (reasons.contains("OBSERVER") || reasons.contains("DROPPER")) { r = 1f; g = 0.5f; b = 0f; }
            else if (reasons.contains("AMETHYST")) { r = 0.6f; g = 0.3f; b = 1f; }
            else if (reasons.contains("KELP") || reasons.contains("CAVE_VINE")) { r = 0.2f; g = 1f; b = 0.4f; }
            else if (reasons.contains("BEE_NEST")) { r = 1f; g = 0.9f; b = 0.2f; }

            drawBox(poseStack, buffer, new AABB(minX, minY, minZ, maxX, maxY, maxZ), r, g, b);
        }
    }

    private static void drawBox(PoseStack poseStack, MultiBufferSource.BufferSource buffer,
                                AABB box, float r, float g, float b) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(poseStack, vc, box, r, g, b, 1f);
        buffer.endBatch(RenderType.lines());
    }

    private static void drawLightBeam(PoseStack poseStack, MultiBufferSource.BufferSource buffer, Vec3 cam) {
        // Cột sáng từ -64 đến 320 tại vị trí người chơi (bypass lòng đất, không bị che)
        double x = MC.player.getX() - cam.x;
        double z = MC.player.getZ() - cam.z;
        double y0 = MIN_Y - cam.y;
        double y1 = MAX_Y - cam.y;

        VertexConsumer vc = buffer.getBuffer(RenderType.lines());
        // 4 cạnh của cột sáng
        LevelRenderer.renderLineBox(poseStack, vc,
            new AABB(x - 0.5, y0, z - 0.5, x + 0.5, y1, z + 0.5), 0.3f, 0.9f, 1f, 0.4f);
        buffer.endBatch(RenderType.lines());
    }
}