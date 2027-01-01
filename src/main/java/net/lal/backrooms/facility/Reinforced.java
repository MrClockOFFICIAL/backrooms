package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The reinforced blocks. Their looks, drops, recipes, names and tags come from tools/make_reinforced.py, which has the same list. With an iron pickaxe one
 * takes about as long as obsidian does with a diamond one; no explosion moves them, and no piston.
 */
public final class Reinforced {
    private Reinforced() {}

    /** Everything here, in the creative tab's order. */
    public static final List<Block> ALL = new ArrayList<>();
    private static final float HARD = 37.5f / (float) Math.clamp(ReinforcedConfig.get().miningSpeed, .01, 100), BLAST = 1200;

    private static BlockBehaviour.Properties tough(MapColor c, SoundType s) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(s).strength(HARD, BLAST).requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE);
    }

    private static Block reg(String name, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties p) {
        Block b = Facility.bare(name, make, p);
        Facility.item(name, q -> new BlockItem(b, q.useBlockDescriptionPrefix()));
        ALL.add(b);
        return b;
    }

    /** A block with its stairs, slab and wall. */
    private static Block set(String name, String root, MapColor c, SoundType s) {
        Block b = reg(name, Block::new, tough(c, s));
        reg(root + "_stairs", p -> new StairBlock(b.defaultBlockState(), p) {}, tough(c, s));
        reg(root + "_slab", SlabBlock::new, tough(c, s));
        reg(root + "_wall", WallBlock::new, tough(c, s).forceSolidOn());
        return b;
    }

    private static Block glass(String name, MapColor c, Function<BlockBehaviour.Properties, Block> make, boolean pane) {
        BlockBehaviour.Properties p = tough(c, DoorSounds.GLASS).noOcclusion().isRedstoneConductor((s, l, q) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q, e) -> false);
        Block b = reg(name, make, p);
        if (pane) reg(name + "_pane", q -> new IronBarsBlock(q) {}, tough(c, DoorSounds.GLASS).noOcclusion());
        return b;
    }

    // ---- glass
    public static final Block GLASS = glass("reinforced_glass", MapColor.NONE, Joined::new, true);
    public static final Block WIRED = glass("wired_glass", MapColor.NONE, Joined::new, true);
    public static final Block FROSTED = glass("frosted_reinforced_glass", MapColor.SNOW, Joined::new, true);
    public static final Block TINTED = glass("tinted_reinforced_glass", MapColor.COLOR_BLACK, Dark::new, true);
    public static final Block ARMOURED = glass("armoured_glass", MapColor.WARPED_STEM, Joined::new, true);
    public static final Block WINDOW = glass("observation_window", MapColor.METAL, Joined::new, false);

    // ---- masonry
    public static final Block BRICKS = set("reinforced_bricks", "reinforced_brick", MapColor.COLOR_RED, DoorSounds.STONE);
    public static final Block STONE_BRICKS = set("reinforced_stone_bricks", "reinforced_stone_brick", MapColor.STONE, DoorSounds.STONE);
    public static final Block DEEPSLATE_BRICKS = set("reinforced_deepslate_bricks", "reinforced_deepslate_brick", MapColor.DEEPSLATE, DoorSounds.STONE);
    public static final Block PLAIN_CINDER = reg("cinder_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(DoorSounds.STONE).strength(2, 6).requiresCorrectToolForDrops());
    public static final Block CINDER = set("reinforced_cinder_block", "reinforced_cinder_block", MapColor.STONE, DoorSounds.STONE);
    public static final List<Block> CONCRETE = new ArrayList<>(), POWDER = new ArrayList<>();
    static {
        for (DyeColor d : DyeColor.values()) CONCRETE.add(set(d.getName() + "_reinforced_concrete", d.getName() + "_reinforced_concrete", d.getMapColor(), DoorSounds.STONE));
        for (DyeColor d : DyeColor.values()) POWDER.add(reg(d.getName() + "_reinforced_concrete_powder", p -> new ConcretePowderBlock(CONCRETE.get(d.ordinal()), p), BlockBehaviour.Properties.of().mapColor(d.getMapColor()).sound(SoundType.SAND).strength(.6f)));
    }
    public static final Block EXPOSED = reg("exposed_rebar_concrete", Block::new, tough(MapColor.STONE, DoorSounds.STONE));

    // ---- metal
    public static final Block PLATE = metal("steel_plate"), RIVETED = metal("riveted_steel"), DIAMOND = metal("diamond_plate"), CAUTION = metal("caution_steel"), CAUTION_REVERSED = metal("caution_steel_reversed"),
            RUSTED_PLATE = metal("rusted_steel_plate"), RUSTED_RIVETED = metal("rusted_riveted_steel"), RUSTED_DIAMOND = metal("rusted_diamond_plate"), BULKHEAD = metal("steel_bulkhead");
    public static final Block SCRAP = set("scrap_alloy_block", "scrap_alloy", MapColor.METAL, DoorSounds.STEEL);
    public static final Block BEAM = reg("steel_beam", Beam::new, tough(MapColor.METAL, DoorSounds.STEEL).noOcclusion());
    public static final Block GRATING = reg("steel_grating", Grating::new, tough(MapColor.METAL, DoorSounds.GRATING).noOcclusion());
    public static final Block BARS = reg("reinforced_bars", p -> new IronBarsBlock(p) {}, tough(MapColor.METAL, DoorSounds.STEEL).noOcclusion());
    private static Block metal(String n) { return set(n, n, MapColor.METAL, DoorSounds.STEEL); }

    // ---- the simple door and hatch: by hand and by redstone. To creatures they're iron ones (they can't open them)
    private static final BlockSetType STEEL = new BlockSetType("backrooms_steel", false, false, false, BlockSetType.PressurePlateSensitivity.EVERYTHING, DoorSounds.STEEL, DoorSounds.ALL.get("hand_door_close"), DoorSounds.ALL.get("hand_door_open"),
            DoorSounds.ALL.get("hand_door_close"), DoorSounds.ALL.get("hand_door_open"), SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);
    public static final Block DOOR = reg("reinforced_door", Door::new, tough(MapColor.METAL, DoorSounds.STEEL).noOcclusion());
    public static final Block HATCH = reg("reinforced_trapdoor", Hatch::new, tough(MapColor.METAL, DoorSounds.STEEL).noOcclusion());

    // ---- and the rest
    public static final Block PLANKS = set("reinforced_planks", "reinforced_plank", MapColor.WOOD, SoundType.WOOD);
    public static final Block PADDED = reg("padded_wall", Block::new, soft()), PADDED_SLAB = reg("padded_wall_slab", SlabBlock::new, soft());
    public static final Block LEAD = reg("lead_lined_panel", Block::new, tough(MapColor.COLOR_GRAY, DoorSounds.STEEL));
    public static final Block SANDBAGS = reg("sandbags", Block::new, sand()), SANDBAG_SLAB = reg("sandbag_slab", SlabBlock::new, sand());
    private static BlockBehaviour.Properties soft() { return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(DoorSounds.SOFT).strength(1.5f, 6); }
    private static BlockBehaviour.Properties sand() { return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.SAND).strength(4, BLAST / 2); }

    static void init() {}

    /** Glass that runs on into more of the same: the frame's drawn only where it ends. */
    public static class Joined extends TransparentBlock {
        public Joined(Properties p) {
            super(p);
            BlockState s = defaultBlockState();
            for (BooleanProperty b : PipeBlock.PROPERTY_BY_DIRECTION.values()) s = s.setValue(b, false);
            registerDefaultState(s);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(b::add); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return joined(c.getLevel(), c.getClickedPos()); }

        public BlockState joined(BlockGetter l, BlockPos p) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.values()) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), l.getBlockState(p.relative(d)).is(this));
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState n, RandomSource r) { return s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), n.is(this)); }

        @Override
        protected boolean skipRendering(BlockState s, BlockState n, Direction d) { return n.is(this) || super.skipRendering(s, n, d); }
    }

    /** Lets no light through. */
    static final class Dark extends Joined {
        Dark(Properties p) { super(p); }
        @Override protected boolean propagatesSkylightDown(BlockState s) { return false; }
        @Override protected int getLightDampening(BlockState s) { return 15; }
    }

    static final class Beam extends RotatedPillarBlock {
        private static final VoxelShape X = Shapes.or(box(0, 1, 0, 16, 15, 3), box(0, 1, 13, 16, 15, 16), box(0, 6.5, 3, 16, 9.5, 13)), Y = Shapes.or(box(1, 0, 0, 15, 16, 3), box(1, 0, 13, 15, 16, 16), box(6.5, 0, 3, 9.5, 16, 13)),
                Z = Shapes.or(box(1, 0, 0, 15, 3, 16), box(1, 13, 0, 15, 16, 16), box(6.5, 3, 0, 9.5, 13, 16));
        Beam(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(AXIS)) { case X -> X; case Y -> Y; case Z -> Z; }; }
    }

    /** A floor of open mesh: at the bottom of its block or the top, as a slab is. */
    static final class Grating extends Block {
        static final BooleanProperty TOP = BooleanProperty.create("top");
        private static final VoxelShape LOW = box(0, 0, 0, 16, 2.1, 16), HIGH = box(0, 13.9, 0, 16, 16, 16);
        Grating(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(TOP, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TOP); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(TOP) ? HIGH : LOW; }
        @Override protected boolean propagatesSkylightDown(BlockState s) { return true; }
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getClickedFace();
            return defaultBlockState().setValue(TOP, f == Direction.DOWN || f != Direction.UP && c.getClickLocation().y - c.getClickedPos().getY() > .5);
        }
        @Override protected boolean skipRendering(BlockState s, BlockState n, Direction d) { return n.is(this) && d.getAxis().isHorizontal() && n.getValue(TOP) == s.getValue(TOP) || super.skipRendering(s, n, d); }
    }

    static final class Door extends DoorBlock {
        Door(Properties p) { super(STEEL, p); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            setOpen(by, l, s, p, !s.getValue(OPEN));
            return InteractionResult.SUCCESS;
        }
    }

    static final class Hatch extends TrapDoorBlock {
        Hatch(Properties p) { super(STEEL, p); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            BlockState n = s.cycle(OPEN);
            l.setBlock(p, n, 2);
            if (n.getValue(WATERLOGGED)) l.scheduleTick(p, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(l));
            playSound(by, l, p, n.getValue(OPEN));
            return InteractionResult.SUCCESS;
        }
    }
}
