package net.lal.backrooms.longstair;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What the staircase and the Starting Room are made of (tools/make_stair64.py). */
public final class StairBlocks {
    private StairBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();
    public static final Block WALL = hard("wall"), WALL_STAINED = hard("wall_stained"), PILLAR = hard("pillar"), FLOOR = hard("floor"), CEILING = hard("ceiling"), PLASTER = hard("plaster");
    /** A block's worth of the floating steps: which block of a quarter turn it is, and which quarter. */
    public static final Block STEP = register("ls_step", Step::new, indestructible(MapColor.COLOR_LIGHT_GRAY, StairSounds.CONCRETE).noOcclusion().dynamicShape());

    /** The same with the white balustrade along its outside. */
    public static final Block RAILED = register("ls_step_railed", Railed::new, indestructible(MapColor.COLOR_LIGHT_GRAY, StairSounds.CONCRETE).noOcclusion().dynamicShape());
    public static final Block NEWEL = register("ls_newel", p -> new Block(p) {
        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return Shapes.box(-.1, 0, -.1, 1.1, 1.2, 1.1); }
    }, indestructible(MapColor.SNOW, StairSounds.CONCRETE).noOcclusion().dynamicShape());

    // the lifts (tools/make_stair64_lifts.py)
    public static final Block LIFT_WALL = listed("lift_wall", Turned::new, 0), TALLY = listed("tally", Turned::new, 0), LIFT_FLOOR = hard("lift_floor");
    public static final Block LIFT_LAMP = listed("lift_lamp", p -> new Block(p) {
        { registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, true)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.LIT); }
    }, 14);
    public static final Block LIFT_DOOR = register("ls_lift_door", LiftDoor::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block LIFT_CALL = listed("lift_call", p -> new Plate(p, 5, 4, 11, 10), 5), LIFT_PANEL = listed("lift_panel", p -> new Plate(p, 4, 1, 12, 13), 0), LIFT_DISPLAY = listed("lift_display", Display::new, 0);
    public static final BlockEntityType<Shown> SHOWN = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lift_display"),
            FabricBlockEntityTypeBuilder.create(Shown::new, LIFT_DISPLAY).build());

    public static void init() {}

    private static Block listed(String n, java.util.function.Function<BlockBehaviour.Properties, Block> f, int light) {
        BlockBehaviour.Properties p = indestructible(MapColor.METAL, SoundType.METAL);
        if (light > 0) p = p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? light : 0);
        Block b = register("ls_" + n, f, n.equals("lift_call") || n.equals("lift_panel") || n.equals("lift_display") ? p.noOcclusion().noCollision() : p);
        ALL.add(b);
        return b;
    }

    /** A block with a front. */
    public static class Turned extends Block {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

        public Turned(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    }

    /** One of the six blocks of a lift's doors: column 0 to 2 from the left as you stand outside facing them. */
    public static class LiftDoor extends Turned {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN, HIGH = BooleanProperty.create("high");
        public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2);

        public LiftDoor(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(HIGH, false).setValue(COL, 1)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(OPEN, HIGH, COL); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            boolean x = s.getValue(FACING).getAxis() == Direction.Axis.Z;
            if (!s.getValue(OPEN)) return x ? Block.box(0, 0, 6, 16, 16, 10) : Block.box(6, 0, 0, 10, 16, 16);
            int col = s.getValue(COL);
            if (col == 1) return Shapes.empty();
            boolean low = switch (s.getValue(FACING)) { case NORTH, EAST -> col == 2; default -> col == 0; };
            double a = low ? 0 : 14.5, b = low ? 1.5 : 16;
            return x ? Block.box(a, 0, 6, b, 16, 10) : Block.box(6, 0, a, 10, 16, b);
        }
    }

    /** Something thin on a wall that you press. */
    public static class Plate extends Turned {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        private final VoxelShape[] shape = new VoxelShape[4];

        public Plate(BlockBehaviour.Properties p, double x0, double y0, double x1, double y1) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(LIT, true));
            shape[Direction.NORTH.get2DDataValue()] = Block.box(x0, y0, 15, x1, y1, 16);
            shape[Direction.SOUTH.get2DDataValue()] = Block.box(16 - x1, y0, 0, 16 - x0, y1, 1);
            shape[Direction.EAST.get2DDataValue()] = Block.box(0, y0, x0, 1, y1, x1);
            shape[Direction.WEST.get2DDataValue()] = Block.box(15, y0, 16 - x1, 16, y1, 16 - x0);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(LIT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape[s.getValue(FACING).get2DDataValue()]; }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel L) StairLifts.pressed(L, sp, at, s);
            return InteractionResult.SUCCESS;
        }
    }

    /** The number over the doors, which the player's own game draws. */
    public static class Display extends Turned implements EntityBlock {
        public Display(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Shown(p, s); }
    }

    public static class Shown extends BlockEntity {
        public Shown(BlockPos p, BlockState s) { super(SHOWN, p, s); }
    }

    private static Block hard(String n) {
        Block b = register("ls_" + n, Block::new, indestructible(MapColor.COLOR_LIGHT_GRAY, StairSounds.CONCRETE));
        ALL.add(b);
        return b;
    }

    public static class Railed extends Block {
        public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, StepTable.RAILED_CELLS - 1);
        private static final VoxelShape[] SHAPES = new VoxelShape[9 * StepTable.RAILED_CELLS * 4];

        static {
            java.util.Arrays.fill(SHAPES, Shapes.empty());
            for (long[] r : StepTable.RAILED)
                for (int q = 0; q < 4; q++)
                    SHAPES[(int) (r[0] * StepTable.RAILED_CELLS + r[1]) * 4 + q] = Shapes.or(Step.slab(Step.turn(r[4], q), 1, 8), Step.slab(Step.turn(r[5], q), 9, 16), Step.slab(Step.turn(r[6], q), (int) r[7], (int) r[8])).optimize();
        }

        public Railed(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(Step.LAYER, 0).setValue(CELL, 0).setValue(Step.QUARTER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(Step.LAYER, CELL, Step.QUARTER); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[(s.getValue(Step.LAYER) * StepTable.RAILED_CELLS + s.getValue(CELL)) * 4 + s.getValue(Step.QUARTER)]; }

        @Override
        protected VoxelShape getOcclusionShape(BlockState s) { return Shapes.empty(); }
    }

    /** Two steps share each block of the stairs, one over the other: both there, or only one of them. */
    public enum Half implements net.minecraft.util.StringRepresentable {
        BOTH, LOW, HIGH;

        public Half other() { return this == LOW ? HIGH : LOW; }

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    /** Which piece of concrete a loose step is. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 2);
    /** One step by itself, for while it's off its place ({@link Restless}). */
    public static final Block TREAD = register("ls_tread", p -> new Block(p) {
        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND); }
    }, indestructible(MapColor.COLOR_LIGHT_GRAY, StairSounds.CONCRETE).noOcclusion());

    public static class Step extends Block {
        public static final EnumProperty<Half> PART = EnumProperty.create("part", Half.class);
        private static final boolean[][] HAS = new boolean[3][9 * StepTable.CELLS];
        public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, 8), CELL = IntegerProperty.create("cell", 0, StepTable.CELLS - 1), QUARTER = IntegerProperty.create("quarter", 0, 3);
        private static final VoxelShape[][] SHAPES = new VoxelShape[3][9 * StepTable.CELLS * 4];

        static {
            for (VoxelShape[] s : SHAPES) java.util.Arrays.fill(s, Shapes.empty());
            for (long[] r : StepTable.ROWS) {
                int i = (int) (r[0] * StepTable.CELLS + r[1]);
                HAS[0][i] = true; HAS[1][i] = r[4] != 0; HAS[2][i] = r[5] != 0;
                for (int q = 0; q < 4; q++) {
                    VoxelShape low = slab(turn(r[4], q), 1, 8), high = slab(turn(r[5], q), 9, 16);
                    SHAPES[0][i * 4 + q] = Shapes.or(low, high).optimize(); SHAPES[1][i * 4 + q] = low.optimize(); SHAPES[2][i * 4 + q] = high.optimize();
                }
            }
        }

        public Step(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LAYER, 0).setValue(CELL, 0).setValue(QUARTER, 0).setValue(PART, Half.BOTH));
        }

        /** Whether that block of the stairs has any of its lower, or upper, step in it. */
        static boolean has(BlockState s, Half h) { return HAS[h.ordinal()][s.getValue(LAYER) * StepTable.CELLS + s.getValue(CELL)]; }

        /** A block's 8 x 8 map turned by quarters, x towards z. */
        private static long turn(long m, int q) {
            for (; q > 0; q--) {
                long o = 0;
                for (int a = 0; a < 8; a++) for (int b = 0; b < 8; b++) if ((m >>> (a * 8 + b) & 1) != 0) o |= 1L << ((7 - b) * 8 + a);
                m = o;
            }
            return m;
        }

        private static VoxelShape slab(long m, int y0, int y1) {
            VoxelShape s = Shapes.empty();
            for (int a = 0; a < 8; a++) for (int b = 0; b < 8; b++) {
                if ((m >>> (a * 8 + b) & 1) == 0) continue;
                int e = b;
                while (e < 7 && (m >>> (a * 8 + e + 1) & 1) != 0) e++;
                s = Shapes.or(s, Block.box(a * 2, y0, b * 2, a * 2 + 2, y1, e * 2 + 2));
                b = e;
            }
            return s;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYER, CELL, QUARTER, PART); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES[s.getValue(PART).ordinal()][(s.getValue(LAYER) * StepTable.CELLS + s.getValue(CELL)) * 4 + s.getValue(QUARTER)];
        }

        @Override
        protected VoxelShape getOcclusionShape(BlockState s) { return Shapes.empty(); }
    }
}
