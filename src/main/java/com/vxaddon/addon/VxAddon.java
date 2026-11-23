package com.vxaddon.addon;

import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockEntityIterator;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.*;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VxAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("VX Addon");

    @Override
    public void onInitialize() {
        LOG.info("Initializing VX Addon...");

        Modules.get().add(new SusChunkFinder());
        Modules.get().add(new ChunkFinder());
        Modules.get().add(new AutoBuild());
        Modules.get().add(new AutoTotem());
        Modules.get().add(new AutoTrident());
        Modules.get().add(new MacroCrystal());
        Modules.get().add(new StorageEsp());
        Modules.get().add(new AutoTool());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.vxaddon.addon";
    }

    private static class SusChunkFinder extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<List<Block>> susBlocks = sgGeneral.add(new BlockListSetting.Builder()
            .name("sus-blocks")
            .description("Cac block dau hieu hoat dong cua nguoi choi.")
            .defaultValue(
                Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.SHULKER_BOX,
                Blocks.HOPPER, Blocks.FURNACE, Blocks.BLAST_FURNACE,
                Blocks.OBSIDIAN, Blocks.ENDER_CHEST, Blocks.BEE_NEST
            )
            .build()
        );

        private final Setting<Integer> threshold = sgGeneral.add(new IntSetting.Builder()
            .name("min-blocks")
            .defaultValue(3)
            .min(1)
            .sliderMax(15)
            .build()
        );

        private final Setting<Boolean> chatAlert = sgGeneral.add(new BoolSetting.Builder()
            .name("chat-alert")
            .defaultValue(true)
            .build()
        );

        private final Setting<SettingColor> color = sgGeneral.add(new ColorSetting.Builder()
            .name("color")
            .defaultValue(new SettingColor(255, 45, 85, 80))
            .build()
        );

        private final Set<ChunkPos> detectedChunks = Collections.synchronizedSet(new HashSet<>());

        public SusChunkFinder() {
            super(CATEGORY, "vx-sus-chunks", "Quet va danh dau cac chunk nghi van.");
        }

        @Override
        public void onActivate() {
            detectedChunks.clear();
        }

        @EventHandler
        private void onChunkData(ChunkDataEvent event) {
            WorldChunk chunk = event.chunk();
            ChunkPos cPos = chunk.getPos();
            int count = 0;

            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = chunk.getBottomY(); y < chunk.getTopY(); y++) {
                        pos.set(cPos.getStartX() + x, y, cPos.getStartZ() + z);
                        if (susBlocks.get().contains(chunk.getBlockState(pos).getBlock())) {
                            count++;
                            if (count >= threshold.get()) {
                                if (detectedChunks.add(cPos) && chatAlert.get()) {
                                    info("Phat hien Sus Chunk tai X: %d, Z: %d", cPos.getCenterX(), cPos.getCenterZ());
                                }
                                return;
                            }
                        }
                    }
                }
            }
        }

        @EventHandler
        private void onRender(Render3DEvent event) {
            if (mc.player == null) return;
            synchronized (detectedChunks) {
                for (ChunkPos cPos : detectedChunks) {
                    if (cPos.getCenterAtY(0).isWithinDistance(mc.player.getPos(), 300)) {
                        Box box = new Box(
                            cPos.getStartX(), mc.player.getY() - 2, cPos.getStartZ(),
                            cPos.getEndX() + 1, mc.player.getY() - 1.9, cPos.getEndZ() + 1
                        );
                        event.renderer.box(box, color.get(), color.get(), ShapeMode.Both, 0);
                    }
                }
            }
        }
    }

    private static class ChunkFinder extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Integer> renderY = sgGeneral.add(new IntSetting.Builder()
            .name("render-y")
            .defaultValue(0)
            .min(-64)
            .max(320)
            .build()
        );

        private final Setting<SettingColor> sideColor = sgGeneral.add(new ColorSetting.Builder()
            .name("side-color")
            .defaultValue(new SettingColor(0, 210, 255, 45))
            .build()
        );

        private final Setting<SettingColor> lineColor = sgGeneral.add(new ColorSetting.Builder()
            .name("line-color")
            .defaultValue(new SettingColor(0, 210, 255, 200))
            .build()
        );

        private final Set<ChunkPos> updatedChunks = Collections.synchronizedSet(new HashSet<>());

        public ChunkFinder() {
            super(CATEGORY, "vx-chunk-finder", "Danh dau chunk nhan goi tin cap nhat block.");
        }

        @Override
        public void onActivate() {
            updatedChunks.clear();
        }

        @EventHandler
        private void onPacketReceive(PacketEvent.Receive event) {
            if (mc.world == null) return;
            if (event.packet instanceof BlockUpdateS2CPacket packet) {
                updatedChunks.add(new ChunkPos(packet.getPos()));
            } else if (event.packet instanceof ChunkDeltaUpdateS2CPacket packet) {
                packet.visitUpdates((pos, state) -> updatedChunks.add(new ChunkPos(pos)));
            }
        }

        @EventHandler
        private void onRender(Render3DEvent event) {
            if (mc.player == null) return;
            double y = renderY.get();
            synchronized (updatedChunks) {
                for (ChunkPos cPos : updatedChunks) {
                    if (cPos.getCenterAtY(0).isWithinDistance(mc.player.getPos(), 300)) {
                        Box box = new Box(
                            cPos.getStartX(), y, cPos.getStartZ(),
                            cPos.getEndX() + 1, y + 0.05, cPos.getEndZ() + 1
                        );
                        event.renderer.box(box, sideColor.get(), lineColor.get(), ShapeMode.Both, 0);
                    }
                }
            }
        }
    }

    private static class AutoBuild extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Block> block = sgGeneral.add(new BlockSetting.Builder()
            .name("block")
            .defaultValue(Blocks.OBSIDIAN)
            .build()
        );

        private final Setting<Boolean> doubleHeight = sgGeneral.add(new BoolSetting.Builder()
            .name("2-blocks-high")
            .defaultValue(false)
            .build()
        );

        private final Setting<Boolean> autoDisable = sgGeneral.add(new BoolSetting.Builder()
            .name("auto-disable")
            .defaultValue(true)
            .build()
        );

        public AutoBuild() {
            super(CATEGORY, "vx-auto-build", "Tu dong xay khung bao ve xung quanh.");
        }

        @EventHandler
        private void onTick(TickEvent.Pre event) {
            if (mc.player == null || mc.world == null) return;

            FindItemResult item = InvUtils.findInHotbar(block.get().asItem());
            if (!item.found()) {
                error("Thieu block trong hotbar!");
                toggle();
                return;
            }

            BlockPos center = mc.player.getBlockPos();
            BlockPos[] baseOffsets = { center.north(), center.south(), center.east(), center.west() };

            boolean placed = false;
            for (BlockPos pos : baseOffsets) {
                if (mc.world.getBlockState(pos).isReplaceable()) {
                    BlockUtils.place(pos, item, true, 50, true);
                    placed = true;
                }
                if (doubleHeight.get() && mc.world.getBlockState(pos.up()).isReplaceable()) {
                    BlockUtils.place(pos.up(), item, true, 50, true);
                    placed = true;
                }
            }

            if (!placed && autoDisable.get()) toggle();
        }
    }

    private static class AutoTotem extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Boolean> packetInstant = sgGeneral.add(new BoolSetting.Builder()
            .name("packet-instant")
            .defaultValue(true)
            .build()
        );

        private boolean forceSwap = false;

        public AutoTotem() {
            super(CATEGORY, "vx-auto-totem", "Tu dong trang bi Totem vao tay phu.");
        }

        @EventHandler
        private void onPacketReceive(PacketEvent.Receive event) {
            if (!packetInstant.get() || mc.player == null || mc.world == null) return;
            if (event.packet instanceof EntityStatusS2CPacket packet && packet.getStatus() == 35 && packet.getEntity(mc.world) == mc.player) {
                forceSwap = true;
                equipTotem();
            }
        }

        @EventHandler
        private void onTick(TickEvent.Pre event) {
            if (mc.player == null) return;
            if (mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING || forceSwap) {
                equipTotem();
                forceSwap = false;
            }
        }

        private void equipTotem() {
            if (mc.player == null || mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;
            FindItemResult totem = InvUtils.find(Items.TOTEM_OF_UNDYING);
            if (totem.found()) {
                InvUtils.move().from(totem.slot()).toOffhand();
            }
        }
    }

    private static class AutoTrident extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Integer> chargeTicks = sgGeneral.add(new IntSetting.Builder()
            .name("charge-ticks")
            .defaultValue(14)
            .min(10)
            .max(25)
            .build()
        );

        public AutoTrident() {
            super(CATEGORY, "vx-auto-trident", "Tu dong nap luc va phong Dinh Ba.");
        }

        @Override
        public void onDeactivate() {
            mc.options.useKey.setPressed(false);
        }

        @EventHandler
        private void onTick(TickEvent.Pre event) {
            if (mc.player == null || mc.interactionManager == null) return;

            if (mc.player.getMainHandStack().getItem() != Items.TRIDENT) {
                mc.options.useKey.setPressed(false);
                return;
            }

            if (!mc.player.isUsingItem()) {
                mc.options.useKey.setPressed(true);
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            } else if (mc.player.getItemUseTime() >= chargeTicks.get()) {
                mc.options.useKey.setPressed(false);
                mc.interactionManager.stopUsingItem(mc.player);
            }
        }
    }

    private static class MacroCrystal extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
            .name("delay-ticks")
            .defaultValue(1)
            .min(0)
            .max(10)
            .build()
        );

        private int timer = 0;

        public MacroCrystal() {
            super(CATEGORY, "vx-macro-crystal", "Tu dong dat va pha End Crystal khi giu chuot phai.");
        }

        @EventHandler
        private void onTick(TickEvent.Pre event) {
            if (mc.player == null || mc.world == null || mc.interactionManager == null || !mc.options.useKey.isPressed()) return;
            if (timer > 0) {
                timer--;
                return;
            }

            if (mc.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof EndCrystalEntity crystal) {
                mc.interactionManager.attackEntity(mc.player, crystal);
                mc.player.swingHand(Hand.MAIN_HAND);
                timer = delay.get();
                return;
            }

            if (mc.crosshairTarget instanceof BlockHitResult blockHit) {
                Block block = mc.world.getBlockState(blockHit.getBlockPos()).getBlock();
                if (block == Blocks.OBSIDIAN || block == Blocks.BEDROCK) {
                    FindItemResult crystal = InvUtils.findInHotbar(Items.END_CRYSTAL);
                    if (crystal.found()) {
                        InvUtils.swap(crystal.slot(), false);
                        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, blockHit);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        timer = delay.get();
                    }
                }
            }
        }
    }

    private static class StorageEsp extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Boolean> chests = sgGeneral.add(new BoolSetting.Builder().name("chests").defaultValue(true).build());
        private final Setting<Boolean> shulkers = sgGeneral.add(new BoolSetting.Builder().name("shulkers").defaultValue(true).build());
        private final Setting<Boolean> others = sgGeneral.add(new BoolSetting.Builder().name("hoppers-barrels-echests").defaultValue(true).build());

        private final Setting<SettingColor> chestColor = sgGeneral.add(new ColorSetting.Builder().name("chest-color").defaultValue(new SettingColor(255, 175, 40, 220)).build());
        private final Setting<SettingColor> shulkerColor = sgGeneral.add(new ColorSetting.Builder().name("shulker-color").defaultValue(new SettingColor(215, 65, 255, 220)).build());

        public StorageEsp() {
            super(CATEGORY, "vx-storage-esp", "Hien thi khung 3D cho cac khoi luu tru.");
        }

        @EventHandler
        private void onRender(Render3DEvent event) {
            if (mc.world == null) return;
            for (BlockEntity be : BlockEntityIterator.iterable()) {
                SettingColor c = null;
                if (chests.get() && (be instanceof ChestBlockEntity || be instanceof TrappedChestBlockEntity)) c = chestColor.get();
                else if (shulkers.get() && be instanceof ShulkerBoxBlockEntity) c = shulkerColor.get();
                else if (others.get() && (be instanceof HopperBlockEntity || be instanceof BarrelBlockEntity || be instanceof EnderChestBlockEntity)) c = chestColor.get();

                if (c == null) continue;
                BlockPos pos = be.getPos();
                Box box = new Box(pos.getX() + 0.06, pos.getY(), pos.getZ() + 0.06, pos.getX() + 0.94, pos.getY() + 0.88, pos.getZ() + 0.94);
                event.renderer.box(box, new SettingColor(c.r, c.g, c.b, 45), c, ShapeMode.Both, 0);
            }
        }
    }

    private static class AutoTool extends Module {
        private final SettingGroup sgGeneral = settings.getDefaultGroup();

        private final Setting<Integer> minDurability = sgGeneral.add(new IntSetting.Builder()
            .name("min-durability")
            .defaultValue(10)
            .min(0)
            .max(100)
            .build()
        );

        private final Setting<Boolean> switchBack = sgGeneral.add(new BoolSetting.Builder()
            .name("switch-back")
            .defaultValue(true)
            .build()
        );

        private int prevSlot = -1;

        public AutoTool() {
            super(CATEGORY, "vx-auto-tool", "Tu chon cong cu toi uu va bao ve do ben.");
        }

        @Override
        public void onDeactivate() {
            restore();
        }

        @EventHandler
        private void onTick(TickEvent.Pre event) {
            if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

            boolean mining = mc.options.attackKey.isPressed()
                && mc.crosshairTarget != null
                && mc.crosshairTarget.getType() == HitResult.Type.BLOCK;

            if (!mining) {
                restore();
                return;
            }

            BlockState state = mc.world.getBlockState(((BlockHitResult) mc.crosshairTarget).getBlockPos());
            if (state.isAir()) return;

            int bestSlot = -1;
            float bestSpeed = 1.0f;

            for (int i = 0; i < 9; i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isEmpty() || (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= minDurability.get())) continue;

                float speed = stack.getMiningSpeedMultiplier(state);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = i;
                }
            }

            if (bestSlot != -1 && bestSlot != mc.player.getInventory().selectedSlot) {
                if (prevSlot == -1) prevSlot = mc.player.getInventory().selectedSlot;
                InvUtils.swap(bestSlot, false);
            }
        }

        private void restore() {
            if (switchBack.get() && prevSlot != -1 && mc.player != null) {
                InvUtils.swap(prevSlot, false);
            }
            prevSlot = -1;
        }
    }
  }
      
