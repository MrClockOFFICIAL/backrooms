package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Equipment and materials for building a believable installation round a device (tools/make_rdd_lab.py): a platform for the ring to
 * stand on, control equipment with live screens and gauges, power and cooling plant, and the lab's own metal panels and glass.
 * Decorative: they don't change how a machine runs.
 */
public final class RddLab {
    private RddLab() {}

    public static final List<Block> ALL = new ArrayList<>();

    static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL).strength(3.5f, 6f).requiresCorrectToolForDrops();
    }

    static Block reg(String id, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties p) {
        Block b = Rdd.block(id, make, p, Rarity.COMMON);
        ALL.add(b);
        return b;
    }

    static Function<BlockBehaviour.Properties, Block> shaped(double x0, double y0, double z0, double x1, double y1, double z1) {
        return p -> new DecorBlock(p, x0, y0, z0, x1, y1, z1);
    }

    static Function<BlockBehaviour.Properties, Block> ghost(double x0, double y0, double z0, double x1, double y1, double z1) {
        return p -> new DecorBlock.Ghost(p, x0, y0, z0, x1, y1, z1);
    }

    // the platform
    public static final Block FOUNDATION = reg("lab_machine_foundation", Block::new, metal());
    public static final Block FOUNDATION_LIT = reg("lab_machine_foundation_lit", Block::new, metal().lightLevel(s -> 9));
    public static final Block GRATING = reg("lab_grating", shaped(0, 13, 0, 16, 16, 16), metal().noOcclusion());
    public static final Block GRATE_STEPS = reg("lab_grate_steps", p -> new BackroomsMod.IndestructibleStairBlock(FOUNDATION.defaultBlockState(), p), metal().noOcclusion());
    public static final Block GRATE_RAMP = reg("lab_grate_ramp", shaped(0, 0, 0, 16, 8, 16), metal().noOcclusion());
    public static final Block RAILING = reg("lab_safety_railing", shaped(0, 0, 14, 16, 16, 16), metal().noOcclusion());
    // control equipment
    public static final Block CRT = reg("lab_crt_monitor", shaped(1, 0, 2, 15, 13, 15), metal().noOcclusion().lightLevel(s -> 7));
    public static final Block GAUGES = reg("lab_gauge_panel", shaped(0, 0, 12, 16, 16, 16), metal().noOcclusion().lightLevel(s -> 3));
    public static final Block OSCILLOSCOPE = reg("lab_oscilloscope", shaped(2, 0, 3, 14, 9, 14), metal().noOcclusion().lightLevel(s -> 6));
    public static final Block SWITCHES = reg("lab_switch_panel", shaped(0, 0, 12, 16, 16, 16), metal().noOcclusion());
    public static final Block WARNING_LIGHT = reg("lab_warning_light", ghost(5, 0, 5, 11, 7, 11), metal().noOcclusion().lightLevel(s -> 10));
    public static final Block BEACON = reg("lab_rotating_beacon", ghost(4, 0, 4, 12, 9, 12), metal().noOcclusion().lightLevel(s -> 12));
    // power and cooling
    public static final Block PDU = reg("lab_power_distribution_unit", shaped(1, 0, 4, 15, 16, 16), metal().noOcclusion().lightLevel(s -> 2));
    public static final Block TRANSFORMER = reg("lab_transformer", shaped(1, 0, 1, 15, 15, 15), metal().noOcclusion());
    public static final Block CABLE_TRAY = reg("lab_cable_tray", shaped(0, 12, 0, 16, 16, 16), metal().noOcclusion());
    public static final Block COOLING_UNIT = reg("lab_cooling_unit", shaped(0, 0, 0, 16, 16, 16), metal());
    public static final Block COOLANT_PIPE = reg("lab_coolant_pipe", RotatedPillarBlock::new, metal().noOcclusion());
    // lab materials
    public static final Block PANEL = reg("lab_metal_panel", Block::new, metal());
    public static final Block PANEL_VENTED = reg("lab_metal_panel_vented", Block::new, metal());
    public static final Block PANEL_RIVETED = reg("lab_metal_panel_riveted", Block::new, metal());
    public static final Block GLASS = reg("lab_reinforced_glass", p -> new net.minecraft.world.level.block.TransparentBlock(p) {}, metal().noOcclusion().sound(BlockSoundSets.GLASS));
    public static final Block CONTAINMENT_HOUSING = reg("lab_containment_housing", Block::new, metal().lightLevel(s -> 4));
    public static final Block HAZARD_PLATING = reg("lab_hazard_plating", Block::new, metal());

    public static void init() {}
}
