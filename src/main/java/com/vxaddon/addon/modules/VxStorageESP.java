
package com.vxaddon.addon.modules;

import com.vxaddon.addon.VxAddon;

import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dir;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.*;

import java.util.HashSet;
import java.util.Set;

public class VxStorageESP extends Module {
    public enum RenderMode {
        Box,
        Shader
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgOpened = settings.createGroup("Opened Rendering");

    private final Setting<RenderMode> mode = sgGeneral.add(
        new EnumSetting.Builder<RenderMode>()
            .name("mode")
            .description("Chế độ render ESP")
            .defaultValue(RenderMode.Box)
            .build()
    );

    private final Setting<Boolean> tracers = sgGeneral.add(
        new BoolSetting.Builder()
            .name("tracers")
            .description("Vẽ đường tracer tới storage block")
            .defaultValue(false)
            .build()
    );

    public final Setting<ShapeMode> shapeMode = sgGeneral.add(
        new EnumSetting.Builder<ShapeMode>()
            .name("shape-mode")
            .description("Kiểu vẽ box ESP")
            .defaultValue(ShapeMode.Both)
            .build()
    );

    public final Setting<Integer> fillOpacity = sgGeneral.add(
        new IntSetting.Builder()
            .name("fill-opacity")
            .defaultValue(50)
            .min(0)
            .max(255)
            .sliderMax(255)
            .visible(() -> shapeMode.get() != ShapeMode.Lines)
            .build()
    );

    private final Setting<Double> fadeDistance = sgGeneral.add(
        new DoubleSetting.Builder()
            .name("fade-distance")
            .defaultValue(6.0)
            .min(0.0)
            .sliderMax(12.0)
            .build()
    );

    private final Setting<SettingColor> chest = sgGeneral.add(
        new ColorSetting.Builder()
            .name("chest")
            .description("Màu chest thường")
            .defaultValue(new SettingColor(255, 160, 0, 255))
            .build()
    );

    private final Setting<SettingColor> trappedChest = sgGeneral.add(
        new ColorSetting.Builder()
            .name("trapped-chest")
            .description("Màu trapped chest")
            .defaultValue(new SettingColor(255, 0, 0, 255))
            .build()
    );

    private final Setting<SettingColor> barrel = sgGeneral.add(
        new ColorSetting.Builder()
            .name("barrel")
            .description("Màu barrel")
            .defaultValue(new SettingColor(255, 160, 0, 255))
            .build()
    );

    private final Setting<SettingColor> shulker = sgGeneral.add(
        new ColorSetting.Builder()
            .name("shulker")
            .description("Màu shulker box")
            .defaultValue(new SettingColor(255, 160, 0, 255))
            .build()
    );

    private final Setting<SettingColor> enderChest = sgGeneral.add(
        new ColorSetting.Builder()
            .name("ender-chest")
            .description("Màu ender chest")
            .defaultValue(new SettingColor(120, 0, 255, 255))
            .build()
    );

    private final Setting<SettingColor> other = sgGeneral.add(
        new ColorSetting.Builder()
            .name("other")
            .description("Màu furnace, dispenser, dropper, hopper và các block khác")
            .defaultValue(new SettingColor(140, 140, 140, 255))
            .build()
    );

    private final Setting<Boolean> hideOpened = sgOpened.add(
        new BoolSetting.Builder()
            .name("hide-opened")
            .description("Ẩn container đã mở")
            .defaultValue(false)
            .build()
    );

    private final Setting<SettingColor> openedColor = sgOpened.add(
        new ColorSetting.Builder()
            .name("opened-color")
            .description("Màu riêng cho container đã mở")
            .defaultValue(new SettingColor(203, 90, 203, 0))
            .build()
    );

    private final Set<BlockPos> interactedBlocks = new HashSet<>();

    private final Color lineColor = new Color(0, 0, 0, 0);
    private final Color sideColor = new Color(0, 0, 0, 0);

    private boolean shouldRender;
    private int count;

    public VxStorageESP() {
        super(
            VxAddon.CATEGORY,
            "vx-storage-esp",
            "ESP cho chest, barrel, shulker, ender chest, furnace, hopper và storage block khác."
        );
    }

    @Override
    public void onDeactivate() {
        interactedBlocks.clear();
    }

    @Override
    public String getInfoString() {
        return Integer.toString(count);
    }

    private void resolveBlockEntityColor(BlockEntity blockEntity) {
        shouldRender = false;

        if (blockEntity instanceof TrappedChestBlockEntity) {
            lineColor.set(trappedChest.get());
        } else if (blockEntity instanceof ChestBlockEntity) {
            lineColor.set(chest.get());
        } else if (blockEntity instanceof BarrelBlockEntity) {
            lineColor.set(barrel.get());
        } else if (blockEntity instanceof ShulkerBoxBlockEntity) {
            lineColor.set(shulker.get());
        } else if (blockEntity instanceof EnderChestBlockEntity) {
            lineColor.set(enderChest.get());
        } else if (
            blockEntity instanceof FurnaceBlockEntity ||
            blockEntity instanceof DispenserBlockEntity ||
            blockEntity instanceof DropperBlockEntity ||
            blockEntity instanceof HopperBlockEntity ||
            blockEntity instanceof BrewingStandBlockEntity ||
            blockEntity instanceof BeaconBlockEntity
        ) {
            lineColor.set(other.get());
        } else {
            return;
        }

        shouldRender = true;

        if (shapeMode.get() == ShapeMode.Sides ||
            shapeMode.get() == ShapeMode.Both) {
            sideColor.set(lineColor);
            sideColor.a = fillOpacity.get();
        }
    }

    @EventHandler
    private void onBlockInteract(InteractBlockEvent event) {
        if (mc.level == null || mc.player == null) return;

        BlockPos pos = event.result.getBlockPos();
        BlockEntity blockEntity = mc.level.getBlockEntity(pos);

        if (blockEntity == null) return;

        interactedBlocks.add(pos.immutable());

        if (blockEntity instanceof ChestBlockEntity) {
            var state = blockEntity.getBlockState();

            if (!state.hasProperty(ChestBlock.TYPE) ||
                !state.hasProperty(ChestBlock.FACING)) {
                return;
            }

            var chestType = state.getValue(ChestBlock.TYPE);
            Direction facing = state.getValue(ChestBlock.FACING);

            if (chestType == net.minecraft.world.level.block.state.properties.ChestType.LEFT) {
                interactedBlocks.add(
                    pos.relative(facing.getClockWise()).immutable()
                );
            } else if (chestType == net.minecraft.world.level.block.state.properties.ChestType.RIGHT) {
                interactedBlocks.add(
                    pos.relative(facing.getCounterClockWise()).immutable()
                );
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        count = 0;

        for (BlockEntity blockEntity : Utils.blockEntities()) {
            BlockPos pos = blockEntity.getBlockPos();
            boolean opened = interactedBlocks.contains(pos);

            if (opened && hideOpened.get()) continue;

            resolveBlockEntityColor(blockEntity);
            if (!shouldRender) continue;

            if (opened && openedColor.get().a > 0) {
                lineColor.set(openedColor.get());
                sideColor.set(openedColor.get());
                sideColor.a = fillOpacity.get();
            }

            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5;

            double distanceSquared = PlayerUtils.squaredDistanceTo(x, y, z);
            double fade = fadeDistance.get() * fadeDistance.get();

            double alpha = distanceSquared <= fade
                ? distanceSquared / fade
                : 1.0;

            if (alpha < 0.075) continue;

            int oldLineAlpha = lineColor.a;
            int oldSideAlpha = sideColor.a;

            lineColor.a = (int) (lineColor.a * alpha);
            sideColor.a = (int) (sideColor.a * alpha);

            if (tracers.get()) {
                event.renderer.line(
                    RenderUtils.center.x,
                    RenderUtils.center.y,
                    RenderUtils.center.z,
                    x,
                    y,
                    z,
                    lineColor
                );
            }

            renderBox(event, blockEntity);

            lineColor.a = oldLineAlpha;
            sideColor.a = oldSideAlpha;

            count++;
        }
    }

    private void renderBox(Render3DEvent event, BlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();

        double x1 = pos.getX();
        double y1 = pos.getY();
        double z1 = pos.getZ();

        double x2 = x1 + 1.0;
        double y2 = pos.getY() + 1.0;
        double z2 = z1 + 1.0;

        byte direction = 0;

        if (blockEntity instanceof ChestBlockEntity) {
            var state = mc.level.getBlockState(pos);

            if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)) {
                Direction facing = state.getValue(ChestBlock.FACING);
                direction = Dir.get(facing);
            }
        }

        if (blockEntity instanceof ChestBlockEntity ||
            blockEntity instanceof EnderChestBlockEntity) {

            double offset = 0.0625;

            if (Dir.isNot(direction, (byte) 32)) x1 += offset;
            if (Dir.isNot(direction, (byte) 8)) z1 += offset;
            if (Dir.isNot(direction, (byte) 64)) x2 -= offset;

            y2 -= offset * 2.0;

            if (Dir.isNot(direction, (byte) 16)) z2 -= offset;
        }

        event.renderer.box(
            x1,
            pos.getY(),
            z1,
            x2,
            y2,
            z2,
            sideColor,
            lineColor,
            shapeMode.get(),
            direction
        );
    }
        }
                                                          
