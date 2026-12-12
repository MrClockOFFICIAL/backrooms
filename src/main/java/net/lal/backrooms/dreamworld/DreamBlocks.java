package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Dreamworld's blocks (tools/make_dreamworld.py): clean, bright materials. Whole blocks only; plants, doors, panes and water stay as they are. */
public final class DreamBlocks {
    private DreamBlocks() {}

    private static BlockBehaviour.Properties solid(MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s) {
        return indestructible(c, s);
    }

    public static final Block GRASS = register("dream_grass", Block::new, solid(MapColor.GRASS, BlockSoundSets.GRASS));
    public static final Block DIRT = register("dream_dirt", Block::new, solid(MapColor.DIRT, BlockSoundSets.GRAVEL));
    public static final Block STONE = register("dream_stone", Block::new, solid(MapColor.STONE, BlockSoundSets.STONE));
    public static final Block TURF_LIGHT = register("dream_turf_light", Block::new, solid(MapColor.GRASS, BlockSoundSets.GRASS));
    public static final Block TURF_DARK = register("dream_turf_dark", Block::new, solid(MapColor.GRASS, BlockSoundSets.GRASS));
    public static final Block CLIFF = register("dream_cliff", Block::new, solid(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block PLASTER = register("dream_plaster", Block::new, solid(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block PLASTER_GRAY = register("dream_plaster_gray", Block::new, solid(MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.STONE));
    public static final Block PLASTER_BLUE = register("dream_plaster_blue", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.STONE));
    public static final Block PLASTER_PINK = register("dream_plaster_pink", Block::new, solid(MapColor.COLOR_PINK, BlockSoundSets.STONE));
    public static final Block TOWER = register("dream_tower", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.STONE));
    public static final Block BEAM = register("dream_beam", Block::new, solid(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block ROOF_GRAY = register("dream_roof_gray", Block::new, solid(MapColor.COLOR_GRAY, BlockSoundSets.STONE));
    public static final Block ROOF_BLACK = register("dream_roof_black", Block::new, solid(MapColor.COLOR_BLACK, BlockSoundSets.STONE));
    public static final Block ROOF_WHITE = register("dream_roof_white", Block::new, solid(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block ROOF_STAIRS_GRAY = register("dream_roof_stairs_gray", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_GRAY.defaultBlockState(), p), solid(MapColor.COLOR_GRAY, BlockSoundSets.STONE));
    public static final Block ROOF_STAIRS_BLACK = register("dream_roof_stairs_black", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_BLACK.defaultBlockState(), p), solid(MapColor.COLOR_BLACK, BlockSoundSets.STONE));
    public static final Block ROOF_STAIRS_WHITE = register("dream_roof_stairs_white", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_WHITE.defaultBlockState(), p), solid(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block SEAT_STAIRS = register("dream_seat_stairs", p -> new BackroomsMod.IndestructibleStairBlock(PLASTER.defaultBlockState(), p), solid(MapColor.COLOR_RED, BlockSoundSets.WOOL));
    public static final Block WINDOW_BLACK = register("dream_window_black", Block::new, solid(MapColor.COLOR_BLACK, BlockSoundSets.GLASS));
    public static final Block ASPHALT = register("dream_asphalt", Block::new, solid(MapColor.COLOR_GRAY, BlockSoundSets.STONE));
    public static final Block STRIPE = register("dream_stripe", Block::new, solid(MapColor.COLOR_YELLOW, BlockSoundSets.STONE));
    public static final Block FLOOR_GRAY = register("dream_floor_gray", Block::new, solid(MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.STONE));
    public static final Block PATH_BLUE = register("dream_path_blue", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.STONE));
    public static final Block PATH_DIRT = register("dream_path_dirt", Block::new, solid(MapColor.DIRT, BlockSoundSets.GRAVEL));
    public static final Block OAK_PANEL = register("dream_oak_panel", Block::new, solid(MapColor.WOOD, BlockSoundSets.WOOD));
    public static final Block OAK_FLOOR = register("dream_oak_floor", Block::new, solid(MapColor.WOOD, BlockSoundSets.WOOD));
    public static final Block TRIM_BLUE = register("dream_trim_blue", Block::new, solid(MapColor.COLOR_BLUE, BlockSoundSets.WOOD));
    public static final Block CURTAIN = register("dream_curtain", Block::new, solid(MapColor.SNOW, BlockSoundSets.WOOL));
    public static final Block SOFA = register("dream_sofa", Block::new, solid(MapColor.COLOR_GREEN, BlockSoundSets.WOOL));
    public static final Block LAMP = register("dream_lamp", Block::new, solid(MapColor.SNOW, BlockSoundSets.GLASS).lightLevel(s -> 15));

    // plants: they break at once, and drop themselves
    private static BlockBehaviour.Properties plant(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(BlockSoundSets.GRASS).noCollision().instabreak().replaceable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED);
    }

    public static final Block SHORT_GRASS = register("dream_short_grass", DreamPlant::new, plant(MapColor.PLANT));
    public static final Block TALL_GRASS = register("dream_tall_grass", p -> new DreamPlant(p, 15), plant(MapColor.PLANT));
    public static final Block POPPY = register("dream_poppy", DreamPlant::new, plant(MapColor.COLOR_RED));
    public static final Block CORNFLOWER = register("dream_cornflower", DreamPlant::new, plant(MapColor.COLOR_BLUE));
    public static final Block WILDFLOWER = register("dream_wildflower", DreamPlant::new, plant(MapColor.COLOR_YELLOW));
    public static final Block DREAMBLOOM = register("dream_dreambloom", DreamPlant::new, plant(MapColor.COLOR_PINK));

    // dreamwood: an ordinary breakable wood
    private static BlockBehaviour.Properties wood(float strength) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).sound(BlockSoundSets.WOOD).strength(strength, 3.0F);
    }

    public static final Block LOG = register("dream_log", net.minecraft.world.level.block.RotatedPillarBlock::new, wood(2.0F));
    public static final Block STRIPPED_LOG = register("dream_stripped_log", net.minecraft.world.level.block.RotatedPillarBlock::new, wood(2.0F));
    public static final Block PLANKS = register("dream_planks", Block::new, wood(2.0F));
    public static final Block WOOD_STAIRS = register("dream_wood_stairs", p -> new BackroomsMod.IndestructibleStairBlock(PLANKS.defaultBlockState(), p), wood(2.0F));
    public static final Block WOOD_SLAB = register("dream_wood_slab", net.minecraft.world.level.block.SlabBlock::new, wood(2.0F));
    public static final Block WOOD_FENCE = register("dream_wood_fence", DreamFence::new, wood(2.0F));
    public static final Block LEAVES = register("dream_leaves", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(BlockSoundSets.GRASS)
            .strength(0.2F).noOcclusion());
    public static final Block SAPLING = register("dream_sapling", DreamSapling::new, plant(MapColor.PLANT));

    // railings and lights
    public static final Block RAILING = register("dream_railing", DreamRailing::new, solid(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block HANGING_LAMP = register("dream_hanging_lamp", p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, 4.5, 4.5, 4.5, 11.5, 16, 11.5),
            solid(MapColor.GOLD, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block POST_LAMP = register("dream_post_lamp", p -> new net.lal.backrooms.level94.DecorBlock(p, 4, 0, 4, 12, 14, 12),
            solid(MapColor.GOLD, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block STRIP_LIGHT = register("dream_strip_light", p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, 1, 13, 5, 15, 16, 11),
            solid(MapColor.METAL, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block GLOW_GREEN = register("dream_glow_green", Block::new, solid(MapColor.COLOR_LIGHT_GREEN, BlockSoundSets.GLASS).lightLevel(s -> 13));

    /** A paper lying on the ground: take it to read it (one of the Dreamworld's fifteen). */
    public static final Block PAPER = register("dream_paper", DreamPaper::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).sound(BlockSoundSets.WOOL)
            .noCollision().instabreak().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    public static final List<Block> ALL = List.of(GRASS, DIRT, STONE, TURF_LIGHT, TURF_DARK, CLIFF, PLASTER, PLASTER_GRAY, PLASTER_BLUE, PLASTER_PINK, TOWER, BEAM,
            ROOF_GRAY, ROOF_BLACK, ROOF_WHITE, ROOF_STAIRS_GRAY, ROOF_STAIRS_BLACK, ROOF_STAIRS_WHITE, SEAT_STAIRS, WINDOW_BLACK, ASPHALT, STRIPE, FLOOR_GRAY, PATH_BLUE,
            PATH_DIRT, OAK_PANEL, OAK_FLOOR, TRIM_BLUE, CURTAIN, SOFA, LAMP,
            SHORT_GRASS, TALL_GRASS, POPPY, CORNFLOWER, WILDFLOWER, DREAMBLOOM, LOG, STRIPPED_LOG, PLANKS, WOOD_STAIRS, WOOD_SLAB, WOOD_FENCE, LEAVES, SAPLING,
            RAILING, HANGING_LAMP, POST_LAMP, STRIP_LIGHT, GLOW_GREEN, PAPER);

    public static void init() {}
}
