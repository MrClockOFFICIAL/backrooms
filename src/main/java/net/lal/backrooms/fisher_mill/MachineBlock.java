package net.lal.backrooms.fisher_mill;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of the mill's abandoned machinery: roller mills, blowers, sifters, gearboxes,
 * tanks, hoppers, electrical panels, purifiers, motors and more, plus the racks, shelves,
 * crates and benches of the storage rooms. All rusted solid. Try to use one and it clunks and
 * does nothing. {@code FACING} is the way its front faces.
 */
public class MachineBlock extends HorizontalDirectionalBlock {
    public enum Kind {
        ROLLER_MILL(new double[][]{{1, 0, 1, 15, 14, 15}}),
        BLOWER(new double[][]{{1, 0, 2, 15, 13, 14}}),
        SIFTER(new double[][]{{0, 0, 1, 16, 16, 15}}),
        GEARBOX(new double[][]{{1, 0, 2, 16, 12, 14}}),
        TANK(new double[][]{{3, 0, 3, 13, 16, 13}}),
        HOPPER(new double[][]{{2, 5, 2, 14, 16, 14}, {6, 0, 6, 10, 5, 10}}),
        PANEL(new double[][]{{3, 2, 12, 13, 14, 16}}),
        PURIFIER(new double[][]{{0, 0, 2, 16, 12, 14}}),
        BAG_PACKER(new double[][]{{2, 0, 2, 14, 16, 14}}),
        MOTOR(new double[][]{{2, 0, 3, 16, 9, 13}}),
        ELEVATOR(new double[][]{{3, 0, 3.5, 13, 16, 12}}),
        DUST_COLLECTOR(new double[][]{{3, 0, 3, 13, 16, 13}}),
        SCALE(new double[][]{{1, 0, 1, 15, 2, 15}, {11, 2, 11, 15, 16, 15}}),
        BELT_WHEEL(new double[][]{{1, 0, 4, 15, 16, 12}}),
        // storage and tools
        PIPE_RACK(true, new double[][]{{0, 0, 2, 16, 16, 14}}),
        TOOL_RACK(true, new double[][]{{0, 1, 14, 16, 15, 16}}),
        WORKBENCH(true, new double[][]{{0, 0, 0, 16, 14, 16}}),
        SHELF(true, new double[][]{{0, 0, 2, 16, 16, 14}}),
        CRATE(true, new double[][]{{1, 0, 1, 15, 14, 15}}),
        DRUM(true, new double[][]{{2.5, 0, 2.5, 13.5, 15, 13.5}}),
        SACKS(true, new double[][]{{0, 0, 0, 16, 8, 16}}),
        PIPE_SHELF(true, new double[][]{{0, 0, 2, 16, 16, 14}}),
        // offices, control rooms, the utility rooms
        DESK(true, new double[][]{{0, 0, 1, 16, 12, 15}}),
        FILING_CABINET(true, new double[][]{{2, 0, 3, 14, 16, 14}}),
        CHAIR(true, new double[][]{{3, 0, 3, 13, 9, 13}, {3, 9, 11, 13, 16, 13}}),
        CONTROL_DESK(new double[][]{{0, 0, 2, 16, 14, 16}}),
        BOILER(new double[][]{{1, 0, 1, 15, 16, 15}}),
        VALVE(new double[][]{{6, 0, 6, 10, 10, 10}, {3, 9, 7, 13, 11, 9}}),
        FORKLIFT(new double[][]{{1, 0, 1, 15, 16, 15}}),
        GENERATOR(new double[][]{{0, 0, 1, 16, 12, 15}, {10, 12, 9, 12, 16, 11}}),
        FORKLIFT_MAST(new double[][]{{2, 0, 12, 14, 16, 16}, {3, 0, 0, 13, 2, 12}}),
        // things on the walls (mounted {@code wallY} blocks above the floor, back against the wall)
        OUTLET(1, new double[][]{{5, 3, 14, 11, 10, 16}, {7, 10, 15, 9, 16, 16}}),
        CLOCK(3, new double[][]{{3, 3, 15, 13, 13, 16}}),
        LEVER_BOX(2, new double[][]{{4, 2, 12, 12, 13, 16}}),
        BUTTON_STATION(2, new double[][]{{5, 3, 13, 11, 13, 16}}),
        WALL_SHELF(2, new double[][]{{0, 6, 9, 16, 12, 16}}),
        CALENDAR(2, new double[][]{{3, 1, 15.5, 13, 15, 16}});

        final double[][] boxes;     // facing north
        public final boolean storage;
        /** For things hung on a wall: how far up (blocks above the floor); 0 for things that stand on the floor. */
        public final int wallY;

        Kind(double[][] boxes) {
            this(false, 0, boxes);
        }

        Kind(boolean storage, double[][] boxes) {
            this(storage, 0, boxes);
        }

        Kind(int wallY, double[][] boxes) {
            this(false, wallY, boxes);
        }

        Kind(boolean storage, int wallY, double[][] boxes) {
            this.storage = storage;
            this.wallY = wallY;
            this.boxes = boxes;
        }
    }

    private static final String[] NOTHING = {"It's rusted solid. It doesn't work.", "Something inside it clunks. Nothing happens.",
            "The switch won't move.", "Flour dust sifts out of it. That's all.", "It hasn't run since 1949."};
    private static final String[] JUNK = {"Nothing in it but dust.", "Everything on it has rusted together.", "It won't budge.",
            "Old flour and mouse droppings.", "The tools are rusted to the hooks."};

    /** Whether it's going: only the milling machines ever do, once their floor's breaker is on. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty RUNNING = net.minecraft.world.level.block.state.properties.BooleanProperty.create("running");

    /** Whether this kind of machine starts when the power's on. */
    public boolean moves() {
        return kind == Kind.ROLLER_MILL || kind == Kind.BELT_WHEEL || kind == Kind.SIFTER || kind == Kind.PURIFIER || kind == Kind.MOTOR || kind == Kind.BAG_PACKER;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(RUNNING)) MillPower.rattle(level, pos, r, kind == Kind.MOTOR ? 1.25f : kind == Kind.ROLLER_MILL ? 0.8f : 1);
    }

    public final Kind kind;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public MachineBlock(BlockBehaviour.Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RUNNING, false));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape v = Shapes.empty();
            for (double[] b : kind.boxes) v = Shapes.or(v, rotated(b, d));
            shapes.put(d, v.optimize());
        }
    }

    /** A box given for a north-facing block, turned to face {@code d}. */
    static VoxelShape rotated(double[] b, Direction d) {
        double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        return switch (d) {
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RUNNING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (state.getValue(RUNNING)) {
                player.sendOverlayMessage(Component.literal("It's running. Keep your hands off it."));
                return InteractionResult.SUCCESS;
            }
            RandomSource r = server.getRandom();
            server.playSound(null, pos, kind.storage ? MillSounds.WOOD : MillSounds.IRON, SoundSource.BLOCKS, 0.8f, 0.9f + r.nextFloat() * 0.2f);
            String[] lines = switch (kind) {
                case CLOCK -> new String[]{"The clock stopped at 4:17. A long time ago.", "The hands don't move."};
                case CALENDAR -> new String[]{"MARCH 1949. Nobody turned the page.", "Someone circled the 18th."};
                case LEVER_BOX -> new String[]{"The lever is rusted in the OFF position.", "It won't move an inch."};
                case BUTTON_STATION -> new String[]{"You press START. Nothing.", "You press STOP. Nothing."};
                case OUTLET -> new String[]{"Dead. Nothing's been plugged in here in years."};
                case FORKLIFT, FORKLIFT_MAST -> new String[]{"The tyres are flat and the controls are rusted solid.", "No key. It's not going anywhere."};
                case DESK, FILING_CABINET -> new String[]{"The drawers are stuck. Old paper inside, too damp to read.", "Empty, apart from mouse droppings."};
                case CHAIR -> new String[]{"The seat's split. You don't want to sit on it."};
                case VALVE -> new String[]{"The wheel won't turn.", "It's seized shut."};
                case GENERATOR -> new String[]{"You yank the pull-cord. It coughs once, and dies.", "The fuel tank is dry. It smells of old diesel.",
                        "The switch says AUTO. Nothing happens."};
                default -> kind.storage ? JUNK : NOTHING;
            };
            player.sendOverlayMessage(Component.literal(lines[r.nextInt(lines.length)]));
        }
        return InteractionResult.SUCCESS;
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return MillBlocks.passable(s);
    }
}
