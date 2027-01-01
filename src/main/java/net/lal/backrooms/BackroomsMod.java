package net.lal.backrooms;

import java.util.List;

import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.bacteria.BacteriaSounds;
import net.lal.backrooms.bacteria.BacteriaSpawner;
import net.lal.backrooms.momo.MomoCommands;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class BackroomsMod implements ModInitializer {
    public static final String MOD_ID = "backrooms";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Shared "indestructible" settings, the same way bedrock does it: a destroy time
     * of -1 means survival players can never mine it (creative players still can),
     * the huge explosion resistance stops TNT/creepers/crystals, pistons can't push
     * or pull it, it drops nothing, and mobs can't spawn on it. The blocks are also
     * tagged wither_immune / dragon_immune in data/minecraft/tags/block.
     */
    public static BlockBehaviour.Properties indestructible(MapColor color, net.minecraft.world.level.block.SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .sound(sound)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isValidSpawn((state, level, pos, type) -> false);
    }

    /** Backrooms Level 0 Wallpaper. */
    public static final Block LEVEL0_WALLPAPER = register("level0_wallpaper", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));

    /** More Level 0 papers; the generator mixes all six. */
    public static final Block WALLPAPER_DOTS = register("level0_wallpaper_dots", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_FLORAL = register("level0_wallpaper_floral", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_FLORAL_STRIPE = register("level0_wallpaper_floral_stripe", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_GRASSCLOTH = register("level0_wallpaper_grasscloth", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_DAMASK = register("level0_wallpaper_damask", Block::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    /** And four more (tools/make_wallpapers2.py): argyle, pinstripe, trellis, and water-stained. */
    public static final Block WALLPAPER_ARGYLE = register("level0_wallpaper_argyle", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_PINSTRIPE = register("level0_wallpaper_pinstripe", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_TRELLIS = register("level0_wallpaper_trellis", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_STAINED = register("level0_wallpaper_stained", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    // the Level 0 update finishes: Arcade (diamond), Pale halls (leaf), Manor (gilt), Waiting rooms (silver)
    public static final Block WALLPAPER_DIAMOND = register("level0_wallpaper_diamond", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_LEAF = register("level0_wallpaper_leaf", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_GILT = register("level0_wallpaper_gilt", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block WALLPAPER_SILVER = register("level0_wallpaper_silver", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));
    /** 20 Dec: a plain deep-green painted wall (the attic hall's columns). Last in WALLPAPERS so every old paper keeps its index. */
    public static final Block WALLPAPER_GREEN = register("level0_wallpaper_green", Block::new, indestructible(MapColor.COLOR_GREEN, SoundType.WOOL));
    /** 24 Dec: The Photo's cream paper with small grey leaves. Last in WALLPAPERS so every old paper keeps its index. */
    public static final Block WALLPAPER_CREAM = register("level0_wallpaper_cream", Block::new, indestructible(MapColor.SAND, SoundType.WOOL));

    /** Every wallpaper, the classic chevron first. */
    public static final List<Block> WALLPAPERS = List.of(LEVEL0_WALLPAPER, WALLPAPER_DOTS, WALLPAPER_FLORAL,
            WALLPAPER_FLORAL_STRIPE, WALLPAPER_GRASSCLOTH, WALLPAPER_DAMASK, WALLPAPER_ARGYLE, WALLPAPER_PINSTRIPE, WALLPAPER_TRELLIS, WALLPAPER_STAINED,
            WALLPAPER_DIAMOND, WALLPAPER_LEAF, WALLPAPER_GILT, WALLPAPER_SILVER, WALLPAPER_GREEN, WALLPAPER_CREAM);

    /**
     * The same papers with a white baseboard along the bottom; the generator uses them for
     * the lowest block of every wall that stands on the floor. Same order as WALLPAPERS.
     */
    public static final List<Block> BASEBOARDS = WALLPAPERS.stream()
            .map(w -> register(BuiltInRegistries.BLOCK.getKey(w).getPath() + "_baseboard", Block::new,
                    indestructible(MapColor.SAND, SoundType.WOOL)))
            .toList();

    /** The same papers with a white crown molding along the top, for the top block of every wall. */
    public static final List<Block> CROWNS = WALLPAPERS.stream()
            .map(w -> register(BuiltInRegistries.BLOCK.getKey(w).getPath() + "_crown", Block::new,
                    indestructible(MapColor.SAND, SoundType.WOOL)))
            .toList();

    /** Door frames in each paper: walls with white casing around a doorway. Same order as WALLPAPERS. */
    public static final List<Block> DOOR_FRAMES = java.util.stream.IntStream.range(0, WALLPAPERS.size())
            .mapToObj(i -> register(BuiltInRegistries.BLOCK.getKey(WALLPAPERS.get(i)).getPath() + "_door_frame",
                    p -> new DoorFrameBlock(p, i), indestructible(MapColor.SAND, SoundType.WOOL)))
            .toList();

    /** A taped-up cardboard box in Level 0's stockrooms: open it once for Almond Water and the like. */
    public static final Block SUPPLY_BOX = register("supply_box", SupplyBoxBlock::new,
            indestructible(MapColor.WOOD, SoundType.WOOL).noOcclusion());
    /** 28 Dec: and the other sizes it comes in, small to big. */
    public static final List<Block> SUPPLY_BOXES = java.util.Arrays.stream(SupplyBoxBlock.Size.values()).skip(1)
            .map(s -> register("supply_box_" + s.name().toLowerCase(java.util.Locale.ROOT), p -> s.wide * s.high > 1 ? new SupplyBoxBlock.Big(p, s) : new SupplyBoxBlock(p, s), indestructible(MapColor.WOOD, SoundType.WOOL).noOcclusion())).toList();
    /** Level 0's basement: stained concrete floor, painted block walls, bare concrete ceiling, puddles. */
    public static final Block BASEMENT_FLOOR = register("basement_floor", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block BASEMENT_WALL = register("basement_wall", Block::new, indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block BASEMENT_WALL_STAINED = register("basement_wall_stained", Block::new, indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block BASEMENT_CEILING = register("basement_ceiling", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block BASEMENT_PANELLING = register("basement_panelling", Block::new, indestructible(MapColor.WOOD, SoundType.STONE));
    public static final Block BASEMENT_PIER = register("basement_pier", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block BASEMENT_VAULT_BRICK = register("basement_vault_brick", Block::new, indestructible(MapColor.COLOR_BROWN, SoundType.STONE));
    /** A bare bulb on a cord in the Basement: pull the chain to light it. */
    public static final Block PULL_CHAIN_LAMP = register("pull_chain_lamp", PullChainBlock::new,
            indestructible(MapColor.COLOR_YELLOW, SoundType.GLASS).noOcclusion().lightLevel(s -> s.getValue(PullChainBlock.LIT) ? 13 : 0));
    /** The way up that closes behind you (one-way) [ANSWER 16 Dec]. */
    public static final Block BASEMENT_IRON_DOOR = register("basement_iron_door", OneWayDoorBlock::new,
            indestructible(MapColor.METAL, SoundType.STONE).noOcclusion());
    public static final Block BASEMENT_PUDDLE = register("basement_puddle", net.lal.backrooms.fisher_mill.DebrisBlock::new,
            indestructible(MapColor.WATER, SoundType.MUD).noOcclusion().noCollision());

    // ---- the Potholes: concrete and asphalt, pillars, obelisks, sodium lamps
    public static final Block POTHOLES_ASPHALT = stone("potholes_asphalt", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_ASPHALT_CRACKED = stone("potholes_asphalt_cracked", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_ASPHALT_GATOR = stone("potholes_asphalt_gator", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_ASPHALT_PATCHED = stone("potholes_asphalt_patched", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_ASPHALT_WORN = stone("potholes_asphalt_worn", MapColor.COLOR_GRAY);
    public static final Block POTHOLES_ASPHALT_LINE = stone("potholes_asphalt_line", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_CONCRETE = stone("potholes_concrete", MapColor.STONE);
    public static final Block POTHOLES_CONCRETE_CRACKED = stone("potholes_concrete_cracked", MapColor.STONE);
    public static final Block POTHOLES_CONCRETE_STAINED = stone("potholes_concrete_stained", MapColor.STONE);
    public static final Block POTHOLES_SUBBASE = stone("potholes_subbase", MapColor.STONE);
    public static final Block POTHOLES_GRAVEL = stone("potholes_gravel", MapColor.STONE);
    public static final Block POTHOLES_RUBBLE = stone("potholes_rubble", MapColor.COLOR_GRAY);
    public static final Block POTHOLES_PILLAR = stone("potholes_pillar", MapColor.STONE);
    public static final Block POTHOLES_ROOF = stone("potholes_roof", MapColor.COLOR_GRAY);
    public static final Block POTHOLES_OBELISK = stone("potholes_obelisk", MapColor.COLOR_BLACK);
    public static final Block POTHOLES_OBELISK_INNER = stone("potholes_obelisk_inner", MapColor.COLOR_GRAY);
    public static final Block POTHOLES_LAMP = register("potholes_lamp", Block::new,
            indestructible(MapColor.COLOR_ORANGE, SoundType.GLASS).lightLevel(s -> 15).emissiveRendering(s -> true));
    /** A manhole cover: in the Potholes, the way back out; where you used the generator, the way back in. */
    public static final Block POTHOLES_MANHOLE = register("potholes_manhole", net.lal.backrooms.potholes.ManholeBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** Potholes Generator: right-click it to break through into the Potholes (ultra rare: never made by the generators). */
    public static final Block POTHOLES_GENERATOR = register("potholes_generator", net.lal.backrooms.potholes.PotholesGeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE).strength(1.5F, 6.0F).lightLevel(s -> 6));
    /** A galvanised steel ladder, bolted off the wall on brackets: inside the hollow obelisks. */
    public static final Block POTHOLES_LADDER = register("potholes_ladder", net.minecraft.world.level.block.LadderBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** Inside the hollow obelisks: stone caskets of strange things, glowing glyphs on the walls, and embers that never go out. */
    public static final Block OBELISK_RELIQUARY = register("obelisk_reliquary", net.lal.backrooms.potholes.ReliquaryBlock::new,
            indestructible(MapColor.COLOR_BLACK, SoundType.STONE).noOcclusion().lightLevel(s -> s.getValue(net.lal.backrooms.potholes.ReliquaryBlock.OPEN) ? 0 : 4));
    public static final Block OBELISK_GLYPH = register("obelisk_glyph", net.lal.backrooms.potholes.GlyphBlock::new,
            indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE).noOcclusion().noCollision().lightLevel(s -> 6).emissiveRendering(s -> true));
    public static final Block OBELISK_EMBER = register("obelisk_ember", net.lal.backrooms.potholes.EmberBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.AMETHYST).strength(0.2f).noOcclusion().noCollision()
                    .lightLevel(s -> 13).emissiveRendering(s -> true));
    /** A rusted sewer grate in the floor of a mill's flooded basement: the way down to the Potholes. */
    public static final Block SEWER_GRATE = register("sewer_grate", net.lal.backrooms.potholes.SewerGrateBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final List<Block> POTHOLES_BLOCKS = List.of(POTHOLES_GENERATOR, POTHOLES_MANHOLE, POTHOLES_LADDER, POTHOLES_ASPHALT, POTHOLES_ASPHALT_CRACKED,
            POTHOLES_ASPHALT_GATOR, POTHOLES_ASPHALT_PATCHED, POTHOLES_ASPHALT_WORN, POTHOLES_ASPHALT_LINE, POTHOLES_CONCRETE,
            POTHOLES_CONCRETE_CRACKED, POTHOLES_CONCRETE_STAINED, POTHOLES_SUBBASE, POTHOLES_GRAVEL, POTHOLES_RUBBLE, POTHOLES_PILLAR,
            POTHOLES_ROOF, POTHOLES_OBELISK, POTHOLES_OBELISK_INNER, POTHOLES_LAMP);

    private static Block stone(String name, MapColor color) {
        return register(name, Block::new, indestructible(color, SoundType.STONE));
    }

    /** Damp, stained concrete lining the shafts of the pitfalls. */
    public static final Block PITFALL_WALL = register("pitfall_wall", Block::new,
            indestructible(MapColor.COLOR_GRAY, SoundType.STONE));

    /** A wall outlet, found now and then low on Level 0's walls. */
    public static final Block WALL_OUTLET = register("wall_outlet", OutletBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.STONE).noCollision().noOcclusion());

    /** Furniture left in Level 0 where it doesn't belong: standing, clipped into walls, sunk, knocked over. */
    public static final Block LEVEL0_CHAIR = prop("chair", 18), LEVEL0_OFFICE_CHAIR = prop("office_chair", 21), LEVEL0_FOLDING_TABLE = prop("folding_table", 12.5),
            LEVEL0_OFFICE_DESK = prop("office_desk", 12.5), LEVEL0_FILING_CABINET = prop("filing_cabinet", 16), LEVEL0_FLOOR_LAMP = prop("floor_lamp", 16);
    public static final List<Block> LEVEL0_PROPS = List.of(LEVEL0_CHAIR, LEVEL0_OFFICE_CHAIR, LEVEL0_FOLDING_TABLE, LEVEL0_OFFICE_DESK, LEVEL0_FILING_CABINET, LEVEL0_FLOOR_LAMP);

    private static Block prop(String name, double height) {
        return register("level0_" + name, p -> new PropBlock(p, height), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    }

    /** The Fisher Mill's forklifts: full size (2 x 3 blocks), dead and rusted where they were left. */
    public static final Block BIG_FORKLIFT = register("fisher_mill_big_forklift", net.lal.backrooms.level94.VehicleBlock.Forklift::new,
            indestructible(MapColor.COLOR_YELLOW, SoundType.METAL).noOcclusion());

    /** Where a loose outlet burst off the wall: a hole in the baseboard, in the wall's own paper. */
    public static final Block OUTLET_HOLE = register("outlet_hole", OutletHoleBlock::new, indestructible(MapColor.SAND, SoundType.WOOL));

    /** A light switch beside a doorway: turns the room's ceiling lights off and on. */
    public static final Block LIGHT_SWITCH = register("light_switch", LightSwitchBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.STONE).noCollision().noOcclusion());

    /** An old beige thermostat. It is always 72°F. */
    public static final Block THERMOSTAT = register("thermostat", ThermostatBlock::new,
            indestructible(MapColor.SAND, SoundType.STONE).noCollision().noOcclusion());

    /** Any wallpaper block, with or without a baseboard. */
    public static boolean isWallpaper(BlockState state) {
        return WALLPAPERS.contains(state.getBlock()) || BASEBOARDS.contains(state.getBlock()) || CROWNS.contains(state.getBlock())
                || state.getBlock() instanceof DoorFrameBlock;
    }

    /** Backrooms Level 0 Carpet, plus its stairs and slab. */
    public static final Block LEVEL0_CARPET = register("level0_carpet", Block::new,
            indestructible(MapColor.TERRACOTTA_YELLOW, LevelSounds.DAMP_CARPET));

    public static final Block LEVEL0_CARPET_STAIRS = register("level0_carpet_stairs",
            p -> new IndestructibleStairBlock(LEVEL0_CARPET.defaultBlockState(), p),
            indestructible(MapColor.TERRACOTTA_YELLOW, LevelSounds.DAMP_CARPET));

    public static final Block LEVEL0_CARPET_SLAB = register("level0_carpet_slab", SlabBlock::new,
            indestructible(MapColor.TERRACOTTA_YELLOW, LevelSounds.DAMP_CARPET));

    /** the Level 0 update floors (a block and a slab each): wood planks (Manor), mustard carpet (Waiting rooms), pale carpet (Pale halls). */
    public static final Block LEVEL0_FLOOR_WOOD = register("level0_floor_wood", Block::new, indestructible(MapColor.WOOD, SoundType.WOOD));
    public static final Block LEVEL0_FLOOR_WOOD_SLAB = register("level0_floor_wood_slab", SlabBlock::new, indestructible(MapColor.WOOD, SoundType.WOOD));
    public static final Block LEVEL0_CARPET_MUSTARD = register("level0_carpet_mustard", Block::new, indestructible(MapColor.GOLD, LevelSounds.DAMP_CARPET));
    public static final Block LEVEL0_CARPET_MUSTARD_SLAB = register("level0_carpet_mustard_slab", SlabBlock::new, indestructible(MapColor.GOLD, LevelSounds.DAMP_CARPET));
    public static final Block LEVEL0_CARPET_PALE = register("level0_carpet_pale", Block::new, indestructible(MapColor.TERRACOTTA_WHITE, LevelSounds.DAMP_CARPET));
    public static final Block LEVEL0_CARPET_PALE_SLAB = register("level0_carpet_pale_slab", SlabBlock::new, indestructible(MapColor.TERRACOTTA_WHITE, LevelSounds.DAMP_CARPET));
    /** 20 Dec: the abandoned store's purple-grey carpet, and its slab (the half steps). */
    public static final Block LEVEL0_CARPET_STORE = register("level0_carpet_store", Block::new, indestructible(MapColor.COLOR_PURPLE, SoundType.WOOL));
    public static final Block LEVEL0_CARPET_STORE_SLAB = register("level0_carpet_store_slab", SlabBlock::new, indestructible(MapColor.COLOR_PURPLE, SoundType.WOOL));
    /** 28 Dec: Level 0's own concrete floor (the stockrooms; it was the mill's), and its slab. */
    public static final Block LEVEL0_CONCRETE = register("level0_concrete", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block LEVEL0_CONCRETE_SLAB = register("level0_concrete_slab", SlabBlock::new, indestructible(MapColor.STONE, SoundType.STONE));
    /** 24 Dec: The Photo's tan carpet and its plain ceiling. */
    public static final Block LEVEL0_CARPET_TAN = register("level0_carpet_tan", Block::new, indestructible(MapColor.COLOR_BROWN, LevelSounds.DAMP_CARPET));
    public static final Block LEVEL0_CARPET_TAN_SLAB = register("level0_carpet_tan_slab", SlabBlock::new, indestructible(MapColor.COLOR_BROWN, LevelSounds.DAMP_CARPET));
    public static final Block LEVEL0_CEILING_PLAIN = register("level0_ceiling_plain", Block::new, indestructible(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    /** 28 Dec: the open space's stained tiles, and the crawl rooms' ceiling (a slab of the tile, half a block low). */
    /** What you see through a missing ceiling tile. */
    public static final Block LEVEL0_CEILING_DARK = register("level0_ceiling_dark", Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block LEVEL0_CEILING_STAINED = register("level0_ceiling_stained", Block::new, indestructible(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final Block LEVEL0_CEILING_SLAB = register("level0_ceiling_slab", SlabBlock::new, indestructible(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    /** 20 Dec: the attic hall's pressed-tin ceiling, and its skylights (a framed pane of pale daylight that glows). */
    public static final Block LEVEL0_CEILING_TIN = register("level0_ceiling_tin", Block::new, indestructible(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final Block LEVEL0_SKYLIGHT = register("level0_skylight", Block::new, indestructible(MapColor.SNOW, SoundType.GLASS)
            .lightLevel(state -> 13).emissiveRendering(s -> true));

    /** the Level 0 update: a bare tube hanging crooked on two chains in the top air cell under the ceiling. No collision; it gives light. */
    public static final Block LEVEL0_HANGING_TUBE = register("level0_hanging_tube", HangingTubeBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS).noCollision().lightLevel(state -> 14).emissiveRendering(state -> true));

    /** Backrooms Level 0 Ceiling Tile: a mineral-fibre drop-ceiling tile in its T-bar grid. */
    public static final Block LEVEL0_CEILING_TILE = register("level0_ceiling_tile", Block::new,
            indestructible(MapColor.TERRACOTTA_WHITE, SoundType.STONE));

    /** Backrooms Level 0 Light: a flush fluorescent troffer, always on at full brightness. */
    public static final Block LEVEL0_LIGHT = register("level0_light", LightPanelBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS)
                    .lightLevel(state -> state.getValue(LightPanelBlock.LIT) ? 15 : 0)
                    .emissiveRendering(state -> state.getValue(LightPanelBlock.LIT)));

    /** Backrooms Level 0 Flickering Light: the same panel with a failing ballast. */
    public static final Block LEVEL0_FLICKERING_LIGHT = register("level0_flickering_light", FlickeringLightBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS)
                    .lightLevel(state -> state.getValue(FlickeringLightBlock.LIT) ? 15 : state.getValue(LightPanelBlock.SWITCHED_OFF) ? 0 : 3)
                    .emissiveRendering(state -> state.getValue(FlickeringLightBlock.LIT)));

    // ---- the Poolrooms: white grid tile, its dark-blue variant, and their lights
    public static final Block POOL_TILE = register("pool_tile", Block::new,
            indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block POOL_TILE_STAIRS = register("pool_tile_stairs",
            p -> new IndestructibleStairBlock(POOL_TILE.defaultBlockState(), p), indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block POOL_TILE_SLAB = register("pool_tile_slab", SlabBlock::new,
            indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block DARK_POOL_TILE = register("dark_pool_tile", Block::new,
            indestructible(MapColor.COLOR_BLUE, SoundType.STONE));
    public static final Block DARK_POOL_TILE_STAIRS = register("dark_pool_tile_stairs",
            p -> new IndestructibleStairBlock(DARK_POOL_TILE.defaultBlockState(), p), indestructible(MapColor.COLOR_BLUE, SoundType.STONE));
    public static final Block DARK_POOL_TILE_SLAB = register("dark_pool_tile_slab", SlabBlock::new,
            indestructible(MapColor.COLOR_BLUE, SoundType.STONE));
    /** A frosted panel set flush into the tiled ceiling. */
    public static final Block POOL_LIGHT = register("pool_light", Block::new,
            indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(state -> 15).emissiveRendering(state -> true));
    /** A glowing globe hanging from the ceiling. */
    public static final Block POOL_LAMP = register("pool_lamp", PoolLampBlock::new,
            indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(state -> 15).emissiveRendering(state -> true)
                    .noOcclusion());
    /** The dark poolrooms' only light: a dim, cold blue globe. */
    public static final Block DARK_POOL_LAMP = register("dark_pool_lamp", PoolLampBlock::new,
            indestructible(MapColor.COLOR_BLUE, SoundType.GLASS).lightLevel(state -> 11).emissiveRendering(state -> true)
                    .noOcclusion());

    /** Poolrooms Generator: right-click on a backrooms floor to open a spiral stair down into new poolrooms. */
    public static final Block POOLROOMS_GENERATOR = register("poolrooms_generator", PoolroomsGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .sound(SoundType.STONE)
                    .strength(1.5F, 6.0F)
                    .lightLevel(state -> 7));

    /** Full Backrooms Generator: right-click to build a 200x200 section: 95% Level 0, 3% with the poolrooms below, 2% with the Fisher Mill. */
    public static final Block FULL_BACKROOMS_GENERATOR = register("full_backrooms_generator", FullGeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.METAL).strength(1.5f));
    /** Backrooms Generator: right-click to build (or extend) 201x201 sections of Level 0. Breakable. */
    public static final Block BACKROOMS_GENERATOR = register("backrooms_generator", GeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .sound(SoundType.METAL)
                    .strength(1.5F, 6.0F)
                    .lightLevel(state -> 7));

    /** The poolrooms' water thermostat. The water is always 82°F. */
    public static final Block POOL_THERMOSTAT = register("pool_thermostat", PoolThermostatBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.STONE).noCollision().noOcclusion());
    /** A stainless pool-jet button that does nothing. */
    public static final Block POOL_BUTTON = register("pool_button", PoolButtonBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noCollision().noOcclusion());
    /** A round drain grate at the bottom of a pool. */
    public static final Block POOL_DRAIN = register("pool_drain", Block::new,
            indestructible(MapColor.QUARTZ, SoundType.STONE));

    /** A long fluorescent strip under the poolrooms ceiling. */
    public static final Block POOL_STRIP_LIGHT = register("pool_strip_light", PoolStripLightBlock::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS).lightLevel(s -> 14).emissiveRendering(s -> true).noOcclusion().noCollision());
    /** Unseen light a few blocks above the poolrooms floor under each high ceiling light (see PoolGlowBlock). */
    public static final Block POOL_GLOW = register("pool_glow", PoolGlowBlock::new,
            BlockBehaviour.Properties.of().replaceable().noCollision().noLootTable().noOcclusion().lightLevel(s -> 15)
                    .isValidSpawn((state, level, pos, type) -> false));
    /** A glowing square lens set into the floor tiles. */
    public static final Block POOL_FLOOR_LIGHT = register("pool_floor_light", Block::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS).lightLevel(s -> 11));
    /** A round underwater light set into the side of a pool. */
    public static final Block POOL_WALL_LIGHT = register("pool_wall_light", Block::new,
            indestructible(MapColor.QUARTZ, SoundType.GLASS).lightLevel(s -> 13));

    // ---- the Fisher Mill
    public static final Block FISHER_MILL_GENERATOR = register("fisher_mill_generator", net.lal.backrooms.fisher_mill.FisherMillGeneratorBlock::new,
            indestructible(MapColor.COLOR_BROWN, SoundType.STONE));
    /** A low hole knocked through the bottom of a wall (wallpaper outside, brick inside the mill). */
    public static final Block CRAWL_HOLE = register("crawl_hole", net.lal.backrooms.fisher_mill.CrawlHoleBlock::new,
            indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block FISHER_MILL_CRAWL_HOLE = register("fisher_mill_crawl_hole", net.lal.backrooms.fisher_mill.CrawlHoleBlock::new,
            indestructible(MapColor.COLOR_RED, SoundType.STONE));
    public static final Block FISHER_MILL_BRICK = register("fisher_mill_brick", Block::new, indestructible(MapColor.COLOR_RED, SoundType.STONE));
    public static final Block FISHER_MILL_CONCRETE = register("fisher_mill_concrete", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block FISHER_MILL_PLANKS = register("fisher_mill_planks", Block::new, indestructible(MapColor.WOOD, SoundType.WOOD));
    public static final Block FISHER_MILL_STAIRS = register("fisher_mill_stairs",
            p -> new IndestructibleStairBlock(FISHER_MILL_PLANKS.defaultBlockState(), p), indestructible(MapColor.WOOD, SoundType.WOOD));
    /** Graffiti: tags and throw-ups sprayed on the brick and the concrete. */
    public static final List<Block> FISHER_MILL_GRAFFITI = java.util.stream.IntStream.range(0, 10)
            .mapToObj(i -> register("fisher_mill_graffiti_" + (i + 1), Block::new, indestructible(i < 4 ? MapColor.COLOR_RED : MapColor.STONE, SoundType.STONE)))
            .toList();
    /** Plywood nailed over a window: thinner than a slab; a little light leaks round its edges. */
    public static final Block PLYWOOD = register("plywood", net.lal.backrooms.fisher_mill.PlywoodBlock::new,
            indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion().lightLevel(s -> 3));
    public static final Block FISHER_MILL_BULB = register("fisher_mill_bulb", net.lal.backrooms.fisher_mill.HangingBulbBlock::new,
            indestructible(MapColor.METAL, SoundType.GLASS).noOcclusion().noCollision().lightLevel(s -> 8).emissiveRendering(s -> true));
    public static final Block FISHER_MILL_DEBRIS = register("fisher_mill_debris", net.lal.backrooms.fisher_mill.DebrisBlock::new,
            indestructible(MapColor.STONE, SoundType.GRAVEL).noOcclusion().noCollision());
    public static final Block RUSTED_PIPE = register("rusted_pipe", p -> new net.lal.backrooms.fisher_mill.JointedPipe(p, 2.5),
            indestructible(MapColor.COLOR_ORANGE, SoundType.METAL).noOcclusion());
    public static final Block FISHER_MILL_DUCT = register("fisher_mill_duct", p -> new net.lal.backrooms.fisher_mill.JointedPipe(p, 5),
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** The stairwell: worn concrete stairs, yellow pipe handrails up the flights, corrugated sheet-metal panels (some tagged). */
    public static final Block FISHER_MILL_CONCRETE_STAIRS = register("fisher_mill_concrete_stairs",
            p -> new IndestructibleStairBlock(FISHER_MILL_CONCRETE.defaultBlockState(), p), indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block STAIR_RAIL = register("fisher_mill_stair_rail", net.lal.backrooms.fisher_mill.StairRailBlock::new,
            indestructible(MapColor.COLOR_YELLOW, SoundType.METAL).noOcclusion().noCollision());
    /** Graffiti decals: a hundred pieces of all sizes, sprayed over whatever wall is behind. */
    public static final Block GRAFFITI_DECAL = register("graffiti_decal", net.lal.backrooms.fisher_mill.GraffitiDecalBlock::new,
            indestructible(MapColor.NONE, SoundType.STONE).noOcclusion().noCollision());
    /** A rusted steel chest with something useful inside; and the rare ward candle, which keeps Momo away. */
    public static final Block RUSTED_CHEST = register("fisher_mill_rusted_chest", net.lal.backrooms.fisher_mill.RustedChestBlock::new,
            indestructible(MapColor.COLOR_BROWN, SoundType.METAL).noOcclusion());
    public static final Block WARD_CANDLE = register("ward_candle", net.lal.backrooms.fisher_mill.WardCandleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.3f).sound(SoundType.CANDLE).noOcclusion().lightLevel(s -> 12));
    // ---- the Fisher Mill's basements, and Momo's den
    public static final Block FISHER_MILL_MUD = register("fisher_mill_mud", Block::new, indestructible(MapColor.DIRT, SoundType.MUD));
    public static final Block FISHER_MILL_MOSSY_CONCRETE = register("fisher_mill_mossy_concrete", Block::new, indestructible(MapColor.COLOR_GREEN, SoundType.STONE));
    public static final Block FISHER_MILL_MOSSY_BRICK = register("fisher_mill_mossy_brick", Block::new, indestructible(MapColor.COLOR_GREEN, SoundType.STONE));
    public static final Block MOSS_DRAPE = register("fisher_mill_moss_drape", net.lal.backrooms.fisher_mill.WallDecalBlock::new,
            indestructible(MapColor.COLOR_GREEN, SoundType.MOSS_CARPET).noOcclusion().noCollision());
    public static final Block HANGING_MOSS = register("fisher_mill_hanging_moss", p -> new net.lal.backrooms.fisher_mill.PileBlock(p, Block.box(2, 0, 2, 14, 16, 14)),
            indestructible(MapColor.COLOR_GREEN, SoundType.MOSS_CARPET).noOcclusion().noCollision());
    public static final Block MOSS_CARPET = register("fisher_mill_moss_carpet", net.lal.backrooms.fisher_mill.DebrisBlock::new,
            indestructible(MapColor.COLOR_GREEN, SoundType.MOSS_CARPET).noOcclusion().noCollision());
    /** A film of black mould where a Bacteria has been (tools/make_bacteria_mould.py); fades by itself. */
    public static final Block BLACK_MOULD = register("black_mould", net.lal.backrooms.bacteria.BlackMouldBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0f).sound(SoundType.MOSS_CARPET).noOcclusion().noCollision().randomTicks());
    public static final Block STEEL_SHELVING = register("fisher_mill_steel_shelving", net.lal.backrooms.fisher_mill.SteelShelvingBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block BLOOD_STAIN = register("fisher_mill_blood_stain", net.lal.backrooms.fisher_mill.BloodDecalBlock::new,
            indestructible(MapColor.COLOR_RED, SoundType.STONE).noOcclusion().noCollision());
    public static final Block MOMO_POSTER = register("fisher_mill_momo_poster", net.lal.backrooms.fisher_mill.WallDecalBlock::new,
            indestructible(MapColor.SNOW, SoundType.WOOL).noOcclusion().noCollision());
    public static final Block CHALK_MARK = register("chalk_mark", net.lal.backrooms.fisher_mill.WallDecalBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).instabreak().sound(SoundType.SAND).noOcclusion().noCollision());
    public static final Block MOMO_HOARD = register("momo_hoard", p -> new net.lal.backrooms.fisher_mill.PileBlock(p, Block.box(0, 0, 0, 16, 6, 16)),
            indestructible(MapColor.COLOR_BROWN, SoundType.WOOL).noOcclusion());
    public static final Block MOMO_NEST = register("momo_nest", p -> new net.lal.backrooms.fisher_mill.PileBlock(p, Block.box(0, 0, 0, 16, 5, 16)),
            indestructible(MapColor.COLOR_BROWN, SoundType.WOOL).noOcclusion());
    public static final Block DEN_CHEST = register("momo_den_chest", net.lal.backrooms.fisher_mill.MomoDenChestBlock::new,
            indestructible(MapColor.COLOR_BROWN, SoundType.METAL).noOcclusion());
    public static final Block GUARD_RAIL = register("fisher_mill_guard_rail", net.lal.backrooms.fisher_mill.GuardRailBlock::new,
            indestructible(MapColor.COLOR_YELLOW, SoundType.METAL).noOcclusion());
    public static final List<Block> FISHER_MILL_CORRUGATED = java.util.stream.IntStream.range(0, 3)
            .mapToObj(i -> register(i == 0 ? "fisher_mill_corrugated" : "fisher_mill_corrugated_tagged_" + i, Block::new, indestructible(MapColor.METAL, SoundType.METAL)))
            .toList();
    /** Steel pipe painted safety yellow: stair railings and supports. */
    public static final Block YELLOW_PIPE = register("fisher_mill_yellow_pipe", p -> new net.lal.backrooms.fisher_mill.PipeBlock(p, 1.5),
            indestructible(MapColor.COLOR_YELLOW, SoundType.METAL).noOcclusion());
    /** Wall blocks with a trim band: a dark kick plate along the bottom of the walls, a painted band along the top. */
    public static final Block FISHER_MILL_CONCRETE_BASE = register("fisher_mill_concrete_base", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block FISHER_MILL_CONCRETE_TOP = register("fisher_mill_concrete_top", Block::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block FISHER_MILL_BRICK_TOP = register("fisher_mill_brick_top", Block::new, indestructible(MapColor.COLOR_RED, SoundType.STONE));
    /** A big corrugated sliding door on a rail, and the rail. */
    public static final Block SLIDING_DOOR = register("fisher_mill_sliding_door", net.lal.backrooms.fisher_mill.SlidingDoorBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block DOOR_RAIL = register("fisher_mill_door_rail", net.lal.backrooms.fisher_mill.DoorRailBlock::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision());
    /** Torn caution tape lying on the floor by an asbestos area's door. */
    public static final Block FALLEN_TAPE = register("fisher_mill_fallen_tape", net.lal.backrooms.fisher_mill.DebrisBlock::new,
            indestructible(MapColor.COLOR_RED, SoundType.WOOL).noOcclusion().noCollision());
    /** The invisible, fibre-filled air of an asbestos area. */
    public static final Block ASBESTOS_AIR = register("asbestos_air", net.lal.backrooms.fisher_mill.AsbestosAirBlock::new,
            indestructible(MapColor.NONE, SoundType.WOOL).noOcclusion().noCollision());
    /** Steel trim in the doorways. */
    public static final Block DOOR_TRIM = register("fisher_mill_door_trim", net.lal.backrooms.fisher_mill.DoorTrimBlock::new,
            indestructible(MapColor.COLOR_YELLOW, SoundType.METAL).noOcclusion().noCollision());
    /** An abandoned industrial lamp: most dead, a few dimly lit. */
    public static final Block INDUSTRIAL_LAMP = register("fisher_mill_industrial_lamp", net.lal.backrooms.fisher_mill.IndustrialLampBlock::new,
            indestructible(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion().noCollision()
                    .lightLevel(s -> s.getValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT) ? 7 : 0)
                    .emissiveRendering(s -> s.getValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT)));
    /** Fisher Mill's Disease: caught in the asbestos areas, 1 HP every 10 seconds. */
    public static final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> FISHER_MILLS_DISEASE = Registry.registerForHolder(
            net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT, Identifier.fromNamespaceAndPath(MOD_ID, "fisher_mills_disease"),
            new net.lal.backrooms.fisher_mill.FisherMillsDisease());
    /** The mill's machinery, by kind (rusted, none of it works). */
    public static final java.util.Map<net.lal.backrooms.fisher_mill.MachineBlock.Kind, Block> MACHINES = new java.util.EnumMap<>(net.lal.backrooms.fisher_mill.MachineBlock.Kind.class);
    static {
        for (var k : net.lal.backrooms.fisher_mill.MachineBlock.Kind.values())
            MACHINES.put(k, register("fisher_mill_" + (k.name().equals("GENERATOR") ? "dead_generator" : k.name().toLowerCase(java.util.Locale.ROOT)), p -> new net.lal.backrooms.fisher_mill.MachineBlock(p, k),
                    indestructible(MapColor.COLOR_ORANGE, SoundType.METAL).noOcclusion()));
    }

    /** Every material that comes in round-arch pieces: the six papers, pool tile, dark pool tile. */
    public static final List<Block> ARCH_MATERIALS;
    /** material -> its arch pieces, indexed by ArchBlock.Shape ordinal */
    private static final java.util.Map<Block, Block[]> ARCHES = new java.util.LinkedHashMap<>();
    static {
        List<Block> mats = new java.util.ArrayList<>(WALLPAPERS);
        mats.add(POOL_TILE);
        mats.add(DARK_POOL_TILE);
        mats.add(net.lal.backrooms.pools.PoolStyle.TILE);
        mats.add(net.lal.backrooms.pools.PoolStyle.CREAM);
        mats.addAll(net.lal.backrooms.pools.FloorBlocks.ARCHED);
        ARCH_MATERIALS = List.copyOf(mats);
        for (Block m : ARCH_MATERIALS) {
            Block[] set = new Block[ArchBlock.Shape.values().length];
            boolean pool = m == POOL_TILE || m == DARK_POOL_TILE || m == net.lal.backrooms.pools.PoolStyle.TILE || m == net.lal.backrooms.pools.PoolStyle.CREAM || net.lal.backrooms.pools.FloorBlocks.ARCHED.contains(m);
            for (ArchBlock.Shape sh : ArchBlock.Shape.values())
                set[sh.ordinal()] = register(BuiltInRegistries.BLOCK.getKey(m).getPath() + "_" + sh.suffix(), p -> new ArchBlock(p, sh),
                        indestructible(pool ? MapColor.QUARTZ : MapColor.SAND, pool ? SoundType.STONE : SoundType.WOOL).noOcclusion());
            ARCHES.put(m, set);
        }
    }

    /** The arch piece of this shape in this material (null if the material has none). */
    public static Block arch(Block material, ArchBlock.Shape shape) {
        Block[] set = ARCHES.get(material);
        return set == null ? null : set[shape.ordinal()];
    }

    public static boolean isArch(BlockState state) {
        return state.getBlock() instanceof ArchBlock;
    }

    private static final Block[] CREATIVE_ORDER = {
            BIG_FORKLIFT, LEVEL0_CHAIR, LEVEL0_OFFICE_CHAIR, LEVEL0_FOLDING_TABLE, LEVEL0_OFFICE_DESK, LEVEL0_FILING_CABINET, LEVEL0_FLOOR_LAMP,
            LEVEL0_WALLPAPER, WALLPAPER_DOTS, WALLPAPER_FLORAL, WALLPAPER_FLORAL_STRIPE, WALLPAPER_GRASSCLOTH,
            WALLPAPER_DAMASK, WALLPAPER_ARGYLE, WALLPAPER_PINSTRIPE, WALLPAPER_TRELLIS, WALLPAPER_STAINED, LEVEL0_CARPET, LEVEL0_CARPET_STAIRS, LEVEL0_CARPET_SLAB,
            WALLPAPER_DIAMOND, WALLPAPER_LEAF, WALLPAPER_GILT, WALLPAPER_SILVER, WALLPAPER_GREEN,
            LEVEL0_HANGING_TUBE, LEVEL0_FLOOR_WOOD, LEVEL0_FLOOR_WOOD_SLAB, LEVEL0_CONCRETE, LEVEL0_CONCRETE_SLAB, LEVEL0_CARPET_MUSTARD, LEVEL0_CARPET_MUSTARD_SLAB, LEVEL0_CARPET_PALE, LEVEL0_CARPET_PALE_SLAB,
            LEVEL0_CARPET_STORE, LEVEL0_CARPET_STORE_SLAB, LEVEL0_CEILING_TIN, LEVEL0_SKYLIGHT, LEVEL0_CARPET_TAN, LEVEL0_CARPET_TAN_SLAB, LEVEL0_CEILING_STAINED, LEVEL0_CEILING_DARK, LEVEL0_CEILING_SLAB, LEVEL0_CEILING_PLAIN,
            BASEBOARDS.get(0), BASEBOARDS.get(1), BASEBOARDS.get(2), BASEBOARDS.get(3), BASEBOARDS.get(4), BASEBOARDS.get(5),
            BASEBOARDS.get(6), BASEBOARDS.get(7), BASEBOARDS.get(8), BASEBOARDS.get(9), BASEBOARDS.get(10), BASEBOARDS.get(11), BASEBOARDS.get(12), BASEBOARDS.get(13), BASEBOARDS.get(14), BASEBOARDS.get(15),
            CROWNS.get(0), CROWNS.get(1), CROWNS.get(2), CROWNS.get(3), CROWNS.get(4), CROWNS.get(5),
            CROWNS.get(6), CROWNS.get(7), CROWNS.get(8), CROWNS.get(9), CROWNS.get(10), CROWNS.get(11), CROWNS.get(12), CROWNS.get(13), CROWNS.get(14), CROWNS.get(15),
            DOOR_FRAMES.get(0), DOOR_FRAMES.get(1), DOOR_FRAMES.get(2), DOOR_FRAMES.get(3), DOOR_FRAMES.get(4), DOOR_FRAMES.get(5),
            DOOR_FRAMES.get(6), DOOR_FRAMES.get(7), DOOR_FRAMES.get(8), DOOR_FRAMES.get(9), DOOR_FRAMES.get(10), DOOR_FRAMES.get(11), DOOR_FRAMES.get(12), DOOR_FRAMES.get(13), DOOR_FRAMES.get(14), DOOR_FRAMES.get(15),
            SUPPLY_BOX, BASEMENT_FLOOR, BASEMENT_WALL, BASEMENT_WALL_STAINED, BASEMENT_CEILING, BASEMENT_PANELLING, BASEMENT_PIER, BASEMENT_VAULT_BRICK, PULL_CHAIN_LAMP, BASEMENT_IRON_DOOR, BASEMENT_PUDDLE,
            PITFALL_WALL, WALL_OUTLET, LIGHT_SWITCH, THERMOSTAT, LEVEL0_CEILING_TILE, LEVEL0_LIGHT, LEVEL0_FLICKERING_LIGHT, BACKROOMS_GENERATOR,
            POOL_TILE, POOL_TILE_STAIRS, POOL_TILE_SLAB, DARK_POOL_TILE, DARK_POOL_TILE_STAIRS, DARK_POOL_TILE_SLAB,
            POOL_LIGHT, POOL_LAMP, DARK_POOL_LAMP, POOL_STRIP_LIGHT, POOL_FLOOR_LIGHT, POOL_WALL_LIGHT,
            POOL_THERMOSTAT, POOL_BUTTON, POOL_DRAIN, POOLROOMS_GENERATOR};

    public static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
                                  BlockBehaviour.Properties props) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(props.setId(blockKey)));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item.Properties itemProps = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, itemProps));
        return block;
    }

    /** StairBlock's constructor is protected, so expose it through a subclass. */
    public static final class IndestructibleStairBlock extends StairBlock {
        public IndestructibleStairBlock(BlockState base, BlockBehaviour.Properties props) {
            super(base, props);
        }
    }

    @Override
    public void onInitialize() {
        // Momo: config first (her attributes come from it), then sounds, entities, spawner, commands
        net.lal.backrooms.cassette.Cassettes.init();
        TabLayout.init();
        net.lal.backrooms.fisher_mill.MillBlocks.init();
        net.lal.backrooms.fisher_mill.TearBlocks.init();
        net.lal.backrooms.fisher_mill.MillPower.init();
        DeathRespawn.init();
        LevelSounds.init();
        net.lal.backrooms.fisher_mill.MillSounds.init();
        net.lal.backrooms.lodger.LodgerSounds.init();
        net.lal.backrooms.stilllife.StillLifeSounds.init();
        net.lal.backrooms.level94.Level94Blocks.init();
        net.lal.backrooms.level94.MotionBlocks.init();
        net.lal.backrooms.level94.Level94Sounds.init();
        net.lal.backrooms.level94.Level94Items.init();
        net.lal.backrooms.level94.Level94Entities.init();
        net.lal.backrooms.level94.Level94.init();
        net.lal.backrooms.fisher_mill.FisherMillItems.init();
        MomoConfig.load();
        MomoSounds.init();
        net.lal.backrooms.momo.sound.MimicLog.init();
        net.lal.backrooms.momo.sound.MomoSoundDebug.init();
        MomoEntities.init();
        ServerTickEvents.END_LEVEL_TICK.register(MomoSpawner::tick);
        // The Bacteria
        BacteriaConfig.load();
        BacteriaSounds.init();
        BacteriaEntities.init();
        ServerTickEvents.END_LEVEL_TICK.register(BacteriaSpawner::tick);
        net.lal.backrooms.bacteria.BacteriaNoise.init();
        net.lal.backrooms.bacteria.BacteriaNests.init();
        ServerTickEvents.END_LEVEL_TICK.register(net.lal.backrooms.bacteria.BacteriaDebug::tick);
        // sanity, and what restores it
        net.lal.backrooms.sanity.Sanity.init();
        net.lal.backrooms.potholes.ObeliskItems.init();
        BackroomsDims.init();
        ServerTickEvents.END_SERVER_TICK.register(Ahead::tick);
        ServerTickEvents.END_SERVER_TICK.register(Level0Dimension::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(net.lal.backrooms.momo.phone.PhoneBridge::server);
        net.lal.backrooms.momo.phone.PhoneSupport.init();
        net.lal.backrooms.momo.gift.Gifts.init();
        net.lal.backrooms.momo.phone.PhoneOrdering.guardEntities();
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> { if (entity instanceof net.minecraft.server.level.ServerPlayer sp) net.lal.backrooms.momo.phone.PhoneTriggers.died(sp); });
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.momo.phone.PhoneSupport::tick);
        ServerTickEvents.END_SERVER_TICK.register(Locator::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.level94.Level94::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.layers.Layers::tick);
        net.lal.backrooms.Strata.init();
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.Strata::tick);
        AudioTest.init();
        net.lal.backrooms.potholes.DustStorm.init();
        net.lal.backrooms.potholes.Potholes.init();
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.potholes.DustStorm::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.potholes.ObeliskRooms::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.potholes.Collapses::tick);
        net.lal.backrooms.sanity.SanityItems.init();
        net.lal.backrooms.lights.Lights.init();
        net.lal.backrooms.scare.DeathJumpscares.init();
        net.lal.backrooms.level1.Level1.init();
        net.lal.backrooms.pools.Poolrooms.init();
        net.lal.backrooms.studio.Studio.init();
        net.lal.backrooms.home.Home.init();
        net.lal.backrooms.home.HomeDoors.init();
        net.lal.backrooms.fun.Fun.init();
        net.lal.backrooms.offices.Offices.init();
        net.lal.backrooms.shop.EndShops.init();
        net.lal.backrooms.longstair.LongStair.init();
        net.lal.backrooms.pipes.PipeDreams.init();
        net.lal.backrooms.fisher_mill.TornWay.init();
        net.lal.backrooms.camp.CampSounds.init();
        Rifts.init();
        Intercoms.init();
        net.lal.backrooms.level0.L0Blocks.init();
        net.lal.backrooms.level0.HomeBlocks.init();
        net.lal.backrooms.level0.SupplyShelfBlock.init();
        net.lal.backrooms.level0.WaterBlocks.init();
        net.lal.backrooms.level0.ExitBlocks.init();
        net.lal.backrooms.rdd.Rdd.init();
        net.lal.backrooms.gate.Gate.init();
        SkyCover.init();
        net.lal.backrooms.facility.Facility.init();
        net.lal.backrooms.rdd.Cameras.init();
        // Momo's mind: her config, what's sent to one player's eyes, and the director of what happens to them
        net.lal.backrooms.momo.mind.MindConfig.load();
        net.lal.backrooms.momo.mind.Perception.init();
        net.lal.backrooms.momo.mind.Director.init();
        net.lal.backrooms.momo.mind.BondEvents.init();
        net.lal.backrooms.momo.mind.MomoDebug.init();
        net.lal.backrooms.collective.Collective.init();
        net.lal.backrooms.collective.CollectiveEntities.init();
        net.lal.backrooms.lodger.LodgerEntities.init();
        net.lal.backrooms.stilllife.StillLives.init();
        net.lal.backrooms.baylin.BaylinEntities.init();
        net.lal.backrooms.nirvana.Nirvana.init();
        SpawnEggs.init();
        net.lal.backrooms.dreamworld.DreamBlocks.init();
        net.lal.backrooms.dreamworld.Dreamworld.init();
        net.lal.backrooms.lattice.LatticeBlocks.init();
        net.lal.backrooms.lattice.Lattice.init();
        net.lal.backrooms.lattice.Oosna.init();
        net.lal.backrooms.clock.ClockDimension.init();
        net.lal.backrooms.clock.TownLaw.init();
        net.lal.backrooms.achieve.Feats.init();
        net.lal.backrooms.rdd.Lore.init();
        ServerTickEvents.END_SERVER_TICK.register(Intercoms::tick);
        Noclip.init();
        ServerTickEvents.END_SERVER_TICK.register(BackroomsReset::tick);
        net.lal.backrooms.camp.CampBlocks.init();
        net.lal.backrooms.camp.CampGear.init();
        net.lal.backrooms.camp.CampItems.init();
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.camp.Camps::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.pools.Poolrooms::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.studio.Studio::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.offices.Offices::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.home.Home::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.fun.Fun::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.level1.Level1::tick);
        net.lal.backrooms.vitals.Vitals.init();
        LevelLinks.init();
        net.lal.backrooms.panel.Panel.init();
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.lights.Lights::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.collective.Collective::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.dreamworld.Dreamworld::tick);
        ServerTickEvents.END_SERVER_TICK.register(net.lal.backrooms.sanity.Sanity::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            MomoSoundDirector.clear();
            net.lal.backrooms.momo.sound.MimicLog.clear();
            net.lal.backrooms.momo.sound.MomoSoundDebug.clear();
            net.lal.backrooms.sanity.Sanity.clear();
            net.lal.backrooms.potholes.LotGen.forget();
            Ahead.clear();
            Level0Dimension.clear();
            Locator.clear();
            net.lal.backrooms.level94.Level94.clear();
            net.lal.backrooms.level1.Level1.clear();
            net.lal.backrooms.pools.Poolrooms.clear();
            net.lal.backrooms.studio.Studio.clear();
            net.lal.backrooms.layers.Layers.clear();
            net.lal.backrooms.stilllife.StillLifeDirector.clear();
            net.lal.backrooms.camp.Camps.clear();
            Rifts.clear();
            Intercoms.clear();
            net.lal.backrooms.rdd.Rdd.clear();
            net.lal.backrooms.collective.Collective.clear();
            net.lal.backrooms.dreamworld.Dreamworld.clear();
            net.lal.backrooms.lattice.Lattice.clear();
            Noclip.clear();
            BackroomsReset.clear();
            net.lal.backrooms.lights.Lights.clear();
            net.lal.backrooms.potholes.DustStorm.clear();
            BacteriaSpawner.clear();
            net.lal.backrooms.bacteria.BacteriaNoise.clear();
            net.lal.backrooms.bacteria.BacteriaVoice.clear();
            net.lal.backrooms.cassette.Broadcasts.clear();
            net.lal.backrooms.cassette.TapeNet.clear();
            net.lal.backrooms.momo.mind.Director.clear();
            net.lal.backrooms.momo.mind.Deception.clear();
            net.lal.backrooms.momo.mind.BondEvents.clear();
            net.lal.backrooms.momo.mind.MomoDebug.clear();
            net.lal.backrooms.rdd.Cameras.clear();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> {
            MomoCommands.register(dispatcher);
            net.lal.backrooms.bacteria.BacteriaCommands.register(dispatcher);
            BackroomsCommands.register(dispatcher);
        });
        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                Identifier.withDefaultNamespace("spawn_eggs"))).register(output -> {
            output.accept(MomoEntities.MOMO_SPAWN_EGG);
            output.accept(BacteriaEntities.BACTERIA_SPAWN_EGG);
            for (var egg : SpawnEggs.NEW.values()) output.accept(egg);
        });

        // the Backrooms tab: everything the mod adds, in order, then every other backrooms block not listed by hand
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(MOD_ID, "backrooms"),
                net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder()
                        .title(net.minecraft.network.chat.Component.translatable("itemGroup.backrooms"))
                        .icon(() -> new net.minecraft.world.item.ItemStack(WALLPAPERS.get(0)))
                        .displayItems((params, out) -> {
                            TabList output = new TabList();
                            fillTab(output);
                            for (Block b : BuiltInRegistries.BLOCK) {
                                Identifier id = BuiltInRegistries.BLOCK.getKey(b);
                                if (!id.getNamespace().equals(MOD_ID) || net.lal.backrooms.studio.StudioProps.hidden(b) || b == net.lal.backrooms.gate.GateBlocks.FAR || net.lal.backrooms.rdd.Rdd.retired(b)) continue;
                                output.group(TabLayout.byName(id.getPath()));
                                output.accept(b.asItem());
                            }
                            for (var st : TabLayout.arrange(output.stacks, output.groups)) out.accept(st);
                        }).build());
        aliasOldFisherMillIds();
    }

    /** Collects the Backrooms tab's stacks, each once, skipping blocks with no item. */
    public static final class TabList {
        public final java.util.List<net.minecraft.world.item.ItemStack> stacks = new java.util.ArrayList<>();
        public final java.util.List<TabLayout.Group> groups = new java.util.ArrayList<>();
        private TabLayout.Group current = TabLayout.Group.OTHER;

        /** The set the next things belong to (the first set to claim an item keeps it). */
        public void group(TabLayout.Group g) {
            current = g;
        }

        public void accept(net.minecraft.world.level.ItemLike item) {
            if (item.asItem() != net.minecraft.world.item.Items.AIR) accept(new net.minecraft.world.item.ItemStack(item));
        }

        public void accept(net.minecraft.world.item.ItemStack st) {
            if (st.isEmpty()) return;
            for (var o : stacks) if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(o, st)) return;
            stacks.add(st);
            groups.add(current);
        }
    }

    private static void fillTab(TabList output) {
        {
            output.group(TabLayout.Group.LEVEL0);
            for (Block b : CREATIVE_ORDER) output.accept(b.asItem());
            output.group(TabLayout.Group.FUN);
            for (var it : net.lal.backrooms.fun.FunItems.ALL) output.accept(it);
            output.group(TabLayout.Group.PIPES);
            for (Block b : net.lal.backrooms.pipes.PipeBlocks.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.MOTION);
            for (Block b : net.lal.backrooms.level94.Level94Blocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.level94.MotionBlocks.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.LEVEL0);
            for (Block b : net.lal.backrooms.level0.L0Blocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.level0.SupplyShelfBlock.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.shop.EndBlocks.ALL) if (b != net.lal.backrooms.shop.EndBlocks.LETTER) output.accept(b.asItem());
            for (String n : net.lal.backrooms.shop.EndProps.names()) if (!n.equals("camera_eye")) output.accept(net.lal.backrooms.shop.EndProps.get(n).asItem());
            for (int k = 0; k < net.lal.backrooms.shop.EndBlocks.Letter.GLYPHS.length(); k++) output.accept(net.lal.backrooms.shop.EndBlocks.Letter.item(k));
            for (Block b : net.lal.backrooms.longstair.StairBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.longstair.RemainBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.level0.HomeBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.level0.WaterBlocks.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.RDD);
            for (var st : net.lal.backrooms.rdd.Rdd.creativeItems()) output.accept(st);
            output.group(TabLayout.Group.COLLECTIVE);
            for (Block b : net.lal.backrooms.collective.CollectiveBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.collective.CollectiveThings.all()) output.accept(b.asItem());
            output.group(TabLayout.Group.DREAM);
            for (Block b : net.lal.backrooms.dreamworld.DreamBlocks.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.LATTICE);
            for (Block b : net.lal.backrooms.lattice.LatticeBlocks.ALL) output.accept(b.asItem());
            output.accept(net.lal.backrooms.clock.ClockBlocks.SHIELDED_ALLOY.asItem());
            for (Block b : net.lal.backrooms.clock.TownBlocks.ALL) if (b.asItem() != net.minecraft.world.item.Items.AIR) output.accept(b.asItem());
            for (Block b : List.of(net.lal.backrooms.clock.TownWorks.CRATE, net.lal.backrooms.clock.TownWorks.SPINDLE, net.lal.backrooms.clock.TownWorks.HAND, net.lal.backrooms.clock.TownGate.BREAKER, net.lal.backrooms.clock.TownGate.MAIN)) output.accept(b.asItem());
            for (Item i : List.of(net.lal.backrooms.clock.ClockRdd.PART, net.lal.backrooms.clock.TownTalk.SECOND_HAND, net.lal.backrooms.clock.TownTalk.LETTER, net.lal.backrooms.clock.TownTalk.DOOR_KEY, net.lal.backrooms.clock.TownTalk.FLOUR, net.lal.backrooms.clock.TownTalk.BOARDS, net.lal.backrooms.clock.TownLaw.KEY)) output.accept(i);
            output.group(TabLayout.Group.SURVIVAL);
            output.accept(net.lal.backrooms.sanity.SanityItems.ALMOND_MILK);
            output.accept(net.lal.backrooms.lights.Lights.FLASHLIGHT);
            output.accept(net.lal.backrooms.lights.Lights.BATTERY);
            output.accept(net.lal.backrooms.lights.Lights.LANTERN);
            output.group(TabLayout.Group.OTHER);
            for (var it : net.lal.backrooms.nirvana.NirvanaItems.ALL) output.accept(it);
            output.group(TabLayout.Group.SURVIVAL);
            output.group(TabLayout.Group.MOTION);
            output.accept(net.lal.backrooms.level94.Level94Entities.ANIMATION_SPAWN_EGG);
            for (var it : net.lal.backrooms.level94.Level94Items.ALL) output.accept(it);
            output.group(TabLayout.Group.PARKING);
            for (Block b : net.lal.backrooms.level1.Level1Blocks.ALL) output.accept(b.asItem());
            for (var it : net.lal.backrooms.level1.Level1Items.ALL) output.accept(it);
            for (var it : net.lal.backrooms.level1.halls.HallItems.ALL) output.accept(it);
            output.accept(net.lal.backrooms.level1.halls.Crates.CRATE); output.accept(net.lal.backrooms.level1.halls.Crates.RACK);
            for (Block b : net.lal.backrooms.level1.halls.HallBlocks.CAMP) output.accept(b);
            output.accept(net.lal.backrooms.level1.Level1Entities.WORKER_SPAWN_EGG);
            output.accept(net.lal.backrooms.level1.Level1Entities.SURVIVOR_SPAWN_EGG);
            output.accept(net.lal.backrooms.baylin.BaylinEntities.BAYLIN_SPAWN_EGG);
            for (var egg : SpawnEggs.NEW.values()) output.accept(egg);
            output.group(TabLayout.Group.LEVEL0);
            for (Block b : net.lal.backrooms.pools.PoolBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.pools.PoolStyle.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.pools.FloorBlocks.ALL) output.accept(b.asItem());
            for (Block m : net.lal.backrooms.pools.PoolStyle.MATERIALS.values()) for (ArchBlock.Shape sh : ArchBlock.Shape.values()) if (arch(m, sh) != null) output.accept(arch(m, sh).asItem());
            for (Block b : net.lal.backrooms.pools.PoolProps.CUBES) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.pools.PoolProps.all()) output.accept(b.asItem());
            for (var it : net.lal.backrooms.pools.PoolItems.ALL) output.accept(it);
            output.group(TabLayout.Group.PARKING);
            output.accept(net.lal.backrooms.level1.Level1Entities.SMILER_SPAWN_EGG);
            for (Block b : net.lal.backrooms.level1.Level1Decor.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.LEVEL0);
            for (Block[] set : ARCHES.values()) for (Block b : set) output.accept(b.asItem());
            output.group(TabLayout.Group.MILL);
            for (Block b : List.of(FISHER_MILL_GENERATOR, CRAWL_HOLE, FISHER_MILL_CRAWL_HOLE, FISHER_MILL_BRICK, FISHER_MILL_CONCRETE, FISHER_MILL_PLANKS, FISHER_MILL_STAIRS, PLYWOOD, FISHER_MILL_BULB,
                    FISHER_MILL_DEBRIS, RUSTED_PIPE, FISHER_MILL_DUCT, YELLOW_PIPE, FISHER_MILL_CONCRETE_BASE, FISHER_MILL_CONCRETE_TOP, FISHER_MILL_BRICK_TOP, SLIDING_DOOR, DOOR_RAIL,
                    FALLEN_TAPE, DOOR_TRIM, INDUSTRIAL_LAMP, FISHER_MILL_CONCRETE_STAIRS, STAIR_RAIL, GUARD_RAIL, GRAFFITI_DECAL, RUSTED_CHEST, WARD_CANDLE,
                    FISHER_MILL_MUD, FISHER_MILL_MOSSY_CONCRETE, FISHER_MILL_MOSSY_BRICK, MOSS_DRAPE, HANGING_MOSS, MOSS_CARPET, BLOOD_STAIN, STEEL_SHELVING, MOMO_POSTER,
                    MOMO_HOARD, MOMO_NEST, DEN_CHEST)) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.fisher_mill.TearBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.fisher_mill.MillBlocks.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.fisher_mill.MillAreas.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.fisher_mill.MillRooms.ALL) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.fisher_mill.MillYards.ALL) output.accept(b.asItem());
            for (Block b : List.of(net.lal.backrooms.fisher_mill.MillPlant.FIREBOX, net.lal.backrooms.fisher_mill.MillPlant.SWITCHBOARD, net.lal.backrooms.fisher_mill.MillPlant.HEAPS, net.lal.backrooms.fisher_mill.MillPlant.GRATING, net.lal.backrooms.fisher_mill.MillPlant.STEAM_JOINT)) output.accept(b.asItem());
            for (var item : List.of(net.lal.backrooms.fisher_mill.FisherMillItems.OLD_BREAD, net.lal.backrooms.fisher_mill.FisherMillItems.CANNED_PEACHES,
                    net.lal.backrooms.fisher_mill.FisherMillItems.OLD_MEDICINE, net.lal.backrooms.fisher_mill.FisherMillItems.RESPIRATOR,
                    net.lal.backrooms.fisher_mill.FisherMillItems.MOMOS_BELL, net.lal.backrooms.fisher_mill.FisherMillItems.WALL_CHALK,
                    net.lal.backrooms.fisher_mill.FisherMillItems.LOST_COMPASS, net.lal.backrooms.fisher_mill.FisherMillItems.MILL_WHISTLE)) output.accept(item);
            for (var item : net.lal.backrooms.fisher_mill.FisherMillItems.TAGS) output.accept(item);
            output.group(TabLayout.Group.SURVIVAL);
            output.accept(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER);
            output.accept(net.lal.backrooms.sanity.SanityItems.CRACKERS);
            for (var g : net.lal.backrooms.level0.Goods.values()) if (g.own) { output.accept(g.item(false)); output.accept(g.item(true)); }
            for (var item : List.of(net.lal.backrooms.momo.gift.GiftItems.PHOTO, net.lal.backrooms.momo.gift.GiftItems.TOOTH, net.lal.backrooms.momo.gift.GiftItems.HAIR)) output.accept(item);
            output.group(TabLayout.Group.POTHOLES);
            for (Block b : POTHOLES_BLOCKS) output.accept(b.asItem());
            for (Block b : net.lal.backrooms.potholes.LotBlocks.tab()) output.accept(b.asItem());
            for (Block b : SUPPLY_BOXES) output.accept(b.asItem());
            for (Block b : List.of(OBELISK_RELIQUARY, OBELISK_GLYPH, SEWER_GRATE)) output.accept(b.asItem());
            for (var item : net.lal.backrooms.potholes.ObeliskItems.ALL) output.accept(item);
            output.group(TabLayout.Group.MILL);
            for (Block b : FISHER_MILL_CORRUGATED) output.accept(b.asItem());
            for (Block b : FISHER_MILL_GRAFFITI) output.accept(b.asItem());
            output.group(TabLayout.Group.RDD);
            for (Block b : MACHINES.values()) output.accept(b.asItem());
            output.group(TabLayout.Group.CAMPS);
            for (Block b : net.lal.backrooms.camp.CampBlocks.ALL) output.accept(b.asItem());
            output.group(TabLayout.Group.RDD);
            output.accept(Rifts.SENSITIVE.asItem());
            output.group(TabLayout.Group.LEVEL0);
            output.accept(Noclip.FLICKER.asItem());
            output.accept(Intercoms.SPEAKER.asItem());
            output.group(TabLayout.Group.CAMPS);
            for (Block b : net.lal.backrooms.camp.CampGear.ALL) output.accept(b.asItem());
            for (var it : net.lal.backrooms.camp.CampItems.ALL) output.accept(it);
            output.group(TabLayout.Group.FACILITY);
            for (var it : net.lal.backrooms.facility.Facility.ITEMS) output.accept(it);
            for (var st : net.lal.backrooms.facility.Facility.signs()) output.accept(st);
            output.group(TabLayout.Group.CASSETTES);
            output.accept(net.lal.backrooms.cassette.Cassettes.BLANK);
            output.accept(net.lal.backrooms.cassette.Cassettes.WALKMAN);
            output.accept(net.lal.backrooms.cassette.Cassettes.BOOMBOX);
            output.accept(net.lal.backrooms.rdd.Cameras.RADIO);
            for (var st : net.lal.backrooms.cassette.Cassettes.recorded()) output.accept(st);
            for (var st : net.lal.backrooms.studio.StudioTapes.shelf()) output.accept(st);                    // the player's own music, on this computer only
            output.accept(net.lal.backrooms.cassette.IntercomInput.PANEL);
            output.accept(net.lal.backrooms.stilllife.StillLives.clothes(net.lal.backrooms.stilllife.StillSkins.SHIP + "office_shirt_tie"));
            output.group(TabLayout.Group.RDD);
            output.accept(net.lal.backrooms.rdd.RddInstall.MONITOR);
            output.accept(net.lal.backrooms.rdd.RddInstall.KEYBOARD);
        }
    }

    /** Before Beta 1.0 the Fisher Mill's blocks and items were mill_*: worlds saved with those ids load them under the new names. */
    private static void aliasOldFisherMillIds() {
        int n = 0;
        for (var reg : List.<net.minecraft.core.Registry<?>>of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM))
            for (Identifier id : List.copyOf(reg.keySet())) {
                String path = id.getPath();
                if (!id.getNamespace().equals(MOD_ID) || !path.startsWith("fisher_mill_") || path.equals("fisher_mill_generator")) continue;
                String old = path.equals("fisher_mill_dead_generator") ? "mill_generator" : "mill_" + path.substring("fisher_mill_".length());
                ((net.fabricmc.fabric.api.event.registry.FabricRegistry) reg).addAlias(Identifier.fromNamespaceAndPath(MOD_ID, old), id);
                n++;
            }
        LOGGER.info("Kept {} old mill_* ids working as fisher_mill_*", n);
    }
}
