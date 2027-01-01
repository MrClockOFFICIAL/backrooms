package net.lal.backrooms.pools;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The blocks of the six floors [23 Dec]. The art is made by {@code tools/make_pools5.py}; none of it breaks in survival. */
public final class FloorBlocks {
    private FloorBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();
    /** What may drip in the poolrooms: nothing else does, whatever water is over it (see DripMixin). */
    public static final TagKey<Block> DRIPS = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pool_drips"));

    private static Block add(Block b) {
        ALL.add(b);
        return b;
    }

    private static final Map<Block, Block> STAIRS = new HashMap<>(), SLABS = new HashMap<>();

    private static Block cube(String name, MapColor c, net.minecraft.world.level.block.SoundType sound) {
        return add(register(name, Block::new, indestructible(c, sound)));
    }

    /** A material with stairs and a slab. */
    private static Block mat(String name, MapColor c) {
        Block m = cube(name, c, SoundType.STONE);
        STAIRS.put(m, add(register(name + "_stairs", p -> new BackroomsMod.IndestructibleStairBlock(m.defaultBlockState(), p), indestructible(c, SoundType.STONE))));
        SLABS.put(m, add(register(name + "_slab", SlabBlock::new, indestructible(c, SoundType.STONE))));
        return m;
    }

    /** The floors' own: rough plaster and blue mosaic (the Lower Pools), teal tile (the Undercroft), tile gone nearly black (the Deep). */
    public static final Block PLASTER = mat("pf_plaster", MapColor.SAND), MOSAIC = mat("pf_mosaic", MapColor.COLOR_CYAN), TEAL = mat("pf_teal", MapColor.COLOR_CYAN), DEEP = mat("pf_deep", MapColor.COLOR_BLACK);
    /** Those that come in arch pieces too. */
    public static final List<Block> ARCHED = List.of(PLASTER, TEAL, DEEP);
    public static final Block CARPET = cube("pf_carpet", MapColor.COLOR_RED, SoundType.WOOL), PARQUET = cube("pf_parquet", MapColor.WOOD, SoundType.WOOD),
            GYM = cube("pf_gym", MapColor.WOOD, SoundType.WOOD), GYM_LINE = cube("pf_gym_line", MapColor.WOOD, SoundType.WOOD), SAUNA = cube("pf_sauna", MapColor.WOOD, SoundType.WOOD),
            FIRST = cube("pf_first", MapColor.STONE, SoundType.STONE), FROST = cube("pf_frost", MapColor.ICE, SoundType.STONE),
            RED = cube("pf_red", MapColor.COLOR_RED, SoundType.STONE), YELLOW = cube("pf_yellow", MapColor.COLOR_YELLOW, SoundType.STONE), NAVY = cube("pf_navy", MapColor.COLOR_BLUE, SoundType.STONE),
            WHITE = cube("pf_white", MapColor.SNOW, SoundType.STONE), BLACK = cube("pf_black", MapColor.COLOR_BLACK, SoundType.STONE), ORANGE = cube("pf_orange", MapColor.COLOR_ORANGE, SoundType.STONE);
    /** Ceilings that light what is under them: a painted sky, and little lights like stars. */
    public static final Block SKY = add(register("pf_sky", Block::new, indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE).lightLevel(s -> 15).emissiveRendering(s -> true))),
            STARS = add(register("pf_stars", Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.STONE).lightLevel(s -> 3).emissiveRendering(s -> true)));

    /** Stairs or a slab of a material of ours or of the main palette. */
    public static Block stairs(Block m) {
        Block b = STAIRS.get(m);
        return b != null ? b : PoolStyle.stairs(m) != null ? PoolStyle.stairs(m) : PoolStyle.stairs(PoolStyle.TILE);
    }

    public static Block slab(Block m) {
        Block b = SLABS.get(m);
        return b != null ? b : PoolStyle.slab(m) != null ? PoolStyle.slab(m) : PoolStyle.slab(PoolStyle.TILE);
    }

    /**
     * Falling water that is not water: it looks and sounds like it, but it is a block that stays where it is put, so it can never flow, spread or drip. A column of it from a weir to
     * the pool under it; the churning foam on that pool; and the thin film where the water slides over the weir.
     */
    public static class Fall extends Block {
        public enum Part implements StringRepresentable {
            COLUMN, FOAM, FILM;

            @Override
            public String getSerializedName() {
                return name().toLowerCase(java.util.Locale.ROOT);
            }
        }

        public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
        private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 1, 16);

        public Fall(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, Part.COLUMN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(PART);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(PART) == Part.COLUMN ? Shapes.block() : FLAT;
        }

        @Override
        protected boolean skipRendering(BlockState s, BlockState o, Direction d) {
            return o.is(this) && s.getValue(PART) == Part.COLUMN && o.getValue(PART) == Part.COLUMN || super.skipRendering(s, o, d);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos p, RandomSource r) {
            boolean pool = !level.getFluidState(p.below()).isEmpty();
            if (s.getValue(PART) == Part.FILM || s.getValue(PART) == Part.COLUMN && !pool) {
                if (r.nextInt(6) == 0) level.addParticle(ParticleTypes.FALLING_WATER, p.getX() + r.nextDouble(), p.getY() + r.nextDouble(), p.getZ() + r.nextDouble(), 0, 0, 0);
                return;
            }
            for (int i = 0; i < 3; i++)
                level.addParticle(ParticleTypes.SPLASH, p.getX() + r.nextDouble(), p.getY() + 0.1, p.getZ() + r.nextDouble(), (r.nextDouble() - 0.5) * 0.3, 0.12, (r.nextDouble() - 0.5) * 0.3);
            if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.CLOUD, p.getX() + r.nextDouble(), p.getY() + 0.2, p.getZ() + r.nextDouble(), 0, 0.02, 0);
            if (s.getValue(PART) == Part.COLUMN && r.nextInt(12) == 0)
                level.playLocalSound(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.9f, 0.7f + r.nextFloat() * 0.3f, false);
        }
    }

    public static final Block FALL = add(register("pf_fall", Fall::new, indestructible(MapColor.WATER, SoundType.STONE).noOcclusion().noCollision()));

    public static BlockState fall(Fall.Part part) {
        return FALL.defaultBlockState().setValue(Fall.PART, part);
    }

    // ------------------------------------------------------------------------------------------------ the lift
    /** The marks that stand for the floors in the lifts, top to bottom: nobody ever gave them names. */
    public static final int MARKS = 8;

    /** A thin plate on a wall. */
    public static class Plate extends HorizontalDirectionalBlock {
        private final java.util.EnumMap<Direction, VoxelShape> shapes = new java.util.EnumMap<>(Direction.class);

        public Plate(BlockBehaviour.Properties p, double x, double y0, double y1, double thick) {
            super(p);
            shapes.put(Direction.NORTH, Block.box(x, y0, 16 - thick, 16 - x, y1, 16));
            shapes.put(Direction.SOUTH, Block.box(x, y0, 0, 16 - x, y1, thick));
            shapes.put(Direction.EAST, Block.box(0, y0, x, thick, y1, 16 - x));
            shapes.put(Direction.WEST, Block.box(16 - thick, y0, x, 16, y1, 16 - x));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite());
        }
    }

    /** What floor a lift is on, over its doors: a lit mark, or, where it has stuck, half of one and half of the next. */
    public static class LiftSign extends Plate {
        public static final IntegerProperty MARK = IntegerProperty.create("mark", 0, MARKS);

        public LiftSign(BlockBehaviour.Properties p) {
            super(p, 3, 4, 12, 1);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, MARK);
        }
    }

    /**
     * The buttons in the car: two columns of four, a mark on each. Press one the lift goes to and the doors shut, it hums, and you are there. The car is the same on every floor: what
     * moves is who is in it.
     */
    public static class LiftPanel extends Plate {
        public static final IntegerProperty TO = IntegerProperty.create("to", 0, MARKS);

        public LiftPanel(BlockBehaviour.Properties p) {
            super(p, 3, 0, 16, 1);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, TO);
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, net.minecraft.world.entity.player.Player p, net.minecraft.world.phys.BlockHitResult hit) {
            if (!(l instanceof ServerLevel L)) return net.minecraft.world.InteractionResult.SUCCESS;
            var h = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
            Direction f = s.getValue(FACING), right = f.getCounterClockWise();                    // (as you look at it)
            double side = right.getAxis() == Direction.Axis.X ? h.x : h.z;
            if (right.getAxisDirection() == Direction.AxisDirection.NEGATIVE) side = 1 - side;
            press(L, pos, s, Math.clamp((int) ((1 - h.y) * 4), 0, 3) * 2 + (side > 0.5 ? 1 : 0));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        /** Presses a button; whether the lift goes there. */
        public static boolean press(ServerLevel L, BlockPos pos, BlockState s, int mark) {
            if (s.getValue(TO) != 0) return false;
            Stack.Feature f = Poolrooms.isStack(L, PoolBuilder.cellOf(pos.getX()), PoolBuilder.cellOf(pos.getZ())) ? Poolrooms.stack(L).within(pos.getX(), pos.getY(), pos.getZ()) : null;
            boolean go = f != null && f.type == Ways.LIFT && f.on(mark) && mark != Floors.at(f.stack.count, pos.getY());
            L.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, go ? 1.2f : 0.7f);
            if (!go) return false;
            L.setBlock(pos, s.setValue(TO, mark + 1), Block.UPDATE_CLIENTS);
            doors(L, pos, s.getValue(FACING));
            Poolrooms.ensure(L, PoolBuilder.cellOf(pos.getX()), PoolBuilder.cellOf(pos.getZ()), Poolrooms.FLOOR + mark);
            L.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 0.5f);
            L.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0f, 0.5f);
            L.scheduleTick(pos, s.getBlock(), 30 + 20 * Math.abs(mark - Floors.at(f.stack.count, pos.getY())));
            return true;
        }

        private static void doors(ServerLevel L, BlockPos pos, Direction f) {
            for (int k = 2; k <= 3; k++) {
                BlockPos q = pos.relative(f, k).below();
                BlockState d = L.getBlockState(q);
                if (d.getBlock() instanceof net.minecraft.world.level.block.DoorBlock b) b.setOpen(null, L, d, q, false);
            }
        }

        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos pos, RandomSource r) {
            int to = s.getValue(TO) - 1;
            if (to < 0) return;
            L.setBlock(pos, s.setValue(TO, 0), Block.UPDATE_CLIENTS);
            Stack st = Poolrooms.stack(L);
            int dy = st.walk(to) - st.walk(Floors.at(st.count, pos.getY()));
            BlockPos mid = pos.relative(s.getValue(FACING));
            doors(L, pos.above(dy), s.getValue(FACING));
            for (net.minecraft.world.entity.Entity e : L.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(mid).inflate(1.0, 1.4, 1.0)))
                e.teleportTo(L, e.getX(), e.getY() + dy, e.getZ(), java.util.Set.of(), e.getYRot(), e.getXRot(), false);    // [links: stays in the level]
            L.playSound(null, pos.above(dy), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 0.8f);
        }
    }

    public static final Block LIFT_PANEL = add(register("pf_lift_panel", LiftPanel::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision().lightLevel(s -> 5))),
            LIFT_SIGN = add(register("pf_lift_sign", LiftSign::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision().lightLevel(s -> 6))),
            LIFT_BUTTON = add(register("pf_lift_button", p -> new Plate(p, 6, 4, 12, 1), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision().lightLevel(s -> 5))),
            STEEL = cube("pf_steel", MapColor.METAL, SoundType.METAL),
            LIFT_DOOR = add(register("pf_lift_door", p -> new net.minecraft.world.level.block.DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.COPPER, p) {}, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion()));

    // ------------------------------------------------------------------------------------------------ the atriums' own
    /** A diving board: its two halves. The tip gives under whoever stands on it, and throws them a little higher when they jump. */
    public static class Board extends HorizontalDirectionalBlock {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty TIP = net.minecraft.world.level.block.state.properties.BooleanProperty.create("tip"), BENT = net.minecraft.world.level.block.state.properties.BooleanProperty.create("bent");
        private static final VoxelShape FLAT = Block.box(0, 13, 0, 16, 16, 16), LOW = Block.box(0, 10, 0, 16, 13, 16);

        public Board(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIP, false).setValue(BENT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, TIP, BENT);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(BENT) && s.getValue(TIP) ? LOW : FLAT;
        }

        @Override
        public void stepOn(Level l, BlockPos p, BlockState s, net.minecraft.world.entity.Entity e) {
            if (l.isClientSide() || s.getValue(BENT) || !s.getValue(TIP)) return;
            l.setBlock(p, s.setValue(BENT, true), Block.UPDATE_CLIENTS);
            l.playSound(null, p, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7f, 0.6f);
            l.scheduleTick(p, this, 8);
        }

        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos p, RandomSource r) {
            if (!s.getValue(BENT)) return;
            if (!L.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(p).move(0, 0.7, 0)).isEmpty()) {
                L.scheduleTick(p, this, 8);
                return;
            }
            L.setBlock(p, s.setValue(BENT, false), Block.UPDATE_CLIENTS);
            L.playSound(null, p, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.9f, 0.5f);
        }
    }

    /** The water of the Spiral River: knee deep, no water at all, and it carries you along. */
    public static class River extends HorizontalDirectionalBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

        public River(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected boolean skipRendering(BlockState s, BlockState o, Direction d) {
            return o.is(this) && d.getAxis().isHorizontal() || super.skipRendering(s, o, d);
        }

        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, net.minecraft.world.entity.Entity e, net.minecraft.world.entity.InsideBlockEffectApplier a, boolean in) {
            Direction d = s.getValue(FACING);
            if (!(e instanceof net.minecraft.world.entity.player.Player q && q.getAbilities().flying)) e.push(d.getStepX() * 0.035, 0, d.getStepZ() * 0.035);
            e.resetFallDistance();
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (r.nextInt(5) == 0) l.addParticle(ParticleTypes.SPLASH, p.getX() + r.nextDouble(), p.getY() + 0.8, p.getZ() + r.nextDouble(), 0, 0.05, 0);
            if (r.nextInt(160) == 0) l.playLocalSound(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.4f, 1.1f, false);
        }
    }

    /** A sloped handrail over its balustrade, along the way it rises. */
    public static class Handrail extends HorizontalDirectionalBlock {
        private static final VoxelShape X = Block.box(0, 0, 5, 16, 16, 11), Z = Block.box(5, 0, 0, 11, 16, 16);

        public Handrail(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(FACING).getAxis() == Direction.Axis.X ? X : Z;
        }
    }

    /** A nozzle in the Splash Pad's floor: jets by turns, row after row, and then nothing for a while. None of it is water. */
    public static class Spout extends Block {
        public Spout(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            long t = l.getGameTime() / 30;
            int turn = (int) Math.floorMod(t, 16);
            boolean on = turn < 5 ? Math.floorMod(Math.floorDiv(p.getX(), 3), 5) == turn : turn < 10 ? Math.floorMod(Math.floorDiv(p.getZ(), 3), 5) == turn - 5 : turn < 12;
            if (!on || !l.getBlockState(p.above()).isAir()) return;
            for (int k = 0; k < 26; k++) l.addParticle(ParticleTypes.SPLASH, p.getX() + 0.4 + r.nextDouble() * 0.2, p.getY() + 1.05 + r.nextDouble() * 2.6, p.getZ() + 0.4 + r.nextDouble() * 0.2, 0, 0.2, 0);
            l.playLocalSound(p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.12f, 1.7f, false);
        }
    }

    public static final Block SPOUT = add(register("pf_spout", Spout::new, indestructible(MapColor.SNOW, SoundType.STONE)));
    public static final Block BOARD = add(register("pf_board", Board::new, indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion().jumpFactor(1.5f))),
            RIVER = add(register("pf_river", River::new, indestructible(MapColor.WATER, SoundType.STONE).noOcclusion().noCollision())),
            ESCALATOR = add(register("pf_escalator", p -> new BackroomsMod.IndestructibleStairBlock(STEEL.defaultBlockState(), p), indestructible(MapColor.METAL, SoundType.METAL))),
            HANDRAIL = add(register("pf_handrail", Handrail::new, indestructible(MapColor.COLOR_BLACK, SoundType.METAL).noOcclusion()));

    public static void init() {}
}
