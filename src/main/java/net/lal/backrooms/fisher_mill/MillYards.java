package net.lal.backrooms.fisher_mill;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.MachineBlock.Kind;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The mill's outsides, all of them indoors: the rail dock and the truck scale on floor 1; and under it the conveyor tunnel, and the store the flour came into. */
public final class MillYards {
    private MillYards() {}

    // ------------------------------------------------------------------ the rail dock

    /** From the ground floor's corner: where each car's lowest corner went, for the last mill built (tests). */
    public static final List<BlockPos> cars = new java.util.ArrayList<>();
    private static final int LONG = 10, WIDE = 4;

    /** A track down the store, grain cars standing on it end to end, a platform level with their floors, and the big doors at the end of the line, bricked up. */
    static void dock(FisherMillGenerator g, RandomSource r, MillLayout.Room m) {
        int f = 0, best = 0, bz = -1;
        List<Integer> at = List.of();
        for (int z = m.z0() + 3; z + WIDE <= m.z1() - 2; z++) {
            List<Integer> xs = new java.util.ArrayList<>();
            for (int x = m.x0() + 3; x + LONG <= m.x0() + 42 && xs.size() < 3; x++) if (clear(g, x, z)) { xs.add(x); x += LONG; }
            if (xs.size() > best) { best = xs.size(); bz = z; at = xs; }
        }
        cars.clear();
        if (best == 0) return;
        for (int z = bz - 1; z <= bz + WIDE; z++) for (int x = m.x0(); x <= at.getLast() + LONG + 3; x++) if (z == bz - 1 || z == bz + WIDE) g.res(f, x, z);
        for (int x : at) {
            MillPlant.place(g, CAR, new BlockPos(x, 1, bz));
            cars.add(new BlockPos(x, 1, bz));
            for (int i = 0; i < LONG; i++) for (int z = 0; z < WIDE; z++) g.res(f, x + i, bz + z);
            for (int i = 1; i < LONG - 1; i++) for (int z = 1; z <= 2; z++)                       // what was left in it
                if (r.nextInt(3) == 0 && g.get(x + i, 2, bz + z).isAir()) g.set(x + i, 2, bz + z, MillRooms.DRIFT.defaultBlockState().setValue(MillRooms.DEEP, 1 + r.nextInt(z == 1 ? 3 : 2)));
        }
        for (int x = m.x0(); x <= m.x0() + 46 && x <= m.x1(); x++) for (int k = 0; k < WIDE; k++)
            if (g.free(x, f, bz + k)) { if (k == 1 || k == 2) g.set(x, 1, bz + k, TRACK.defaultBlockState().setValue(MillBlocks.FACING, k == 1 ? Direction.NORTH : Direction.SOUTH)); g.res(f, x, bz + k); }
        BlockPos door = new BlockPos(m.x0(), 1, bz - 1);
        boolean room = true;
        for (int z = 0; z < 6; z++) for (int y = 0; y < 4; y++) room &= g.get(door.getX(), 1 + y, door.getZ() + z).canBeReplaced() || g.get(door.getX(), 1 + y, door.getZ() + z).is(TRACK);
        if (room) MillPlant.place(g, DOCK_DOOR, door);
        // the platform, a block high, along the cars' north side, with room to walk past it
        int px0 = at.getFirst() + 1, px1 = at.getLast() + LONG - 2;
        if (bz - 3 > m.z0() + 1) for (int x = px0; x <= px1; x++) for (int z = bz - 2; z < bz; z++)
            if (g.get(x, 1, z).isAir() && g.get(x, 2, z).isAir()) { g.set(x, 1, z, DOCK.defaultBlockState().setValue(MillRooms.HEAD, z == bz - 1)); g.res(f, x, z); }
        for (int k = 0; k < 5; k++) { int x = px0 + 2 + r.nextInt(Math.max(1, px1 - px0 - 3)); if (g.get(x, 1, bz - 2).is(DOCK) && g.get(x, 2, bz - 2).isAir()) g.set(x, 2, bz - 2, MillRooms.STACK.defaultBlockState()); }
        // sacks and crates waiting on the far side
        for (int t = 0, made = 0; t < 200 && made < 14; t++) {
            int x = px0 + r.nextInt(px1 - px0 + 1), z = bz + WIDE + 2 + r.nextInt(Math.max(1, m.z1() - bz - WIDE - 1));
            if (g.machine(r.nextBoolean() ? Kind.CRATE : r.nextBoolean() ? Kind.SACKS : Kind.DRUM, x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) made++;
        }
    }

    private static boolean clear(FisherMillGenerator g, int x, int z) {
        for (int i = 0; i < LONG; i++) for (int k = -1; k <= WIDE; k++) { if (!g.free(x + i, 0, z + k)) return false; for (int y = 3; y <= 4; y++) if (!g.get(x + i, y, z + k).isAir()) return false; }
        return true;
    }

    // ------------------------------------------------------------------ the truck scale

    /** The plate, from the ground floor's corner: x0, z0, x1, z1. The dial's in the office beside it. */
    static final int[] PLATE_AT = {5, 31, 10, 44};
    public static final BlockPos DIAL_AT = new BlockPos(16, 1, 36);
    /** Once a second, with nothing on the plate and somebody near: the chance that something steps onto it, and how long it stands there, in ticks. */
    public static float GHOST = 1 / 300f;
    public static int STANDS = 130;

    static void scale(FisherMillGenerator g, RandomSource r) {
        for (int x = PLATE_AT[0]; x <= PLATE_AT[2]; x++) for (int z = PLATE_AT[1]; z <= PLATE_AT[3]; z++) {
            boolean edge = x == PLATE_AT[0] || x == PLATE_AT[2] || z == PLATE_AT[1] || z == PLATE_AT[3];
            if (!g.isColumn(0, x, z)) g.set(x, 0, z, PLATE.defaultBlockState().setValue(MillRooms.HEAD, edge));
            g.res(0, x, z);
        }
        int x0 = 15, x1 = 21, z0 = 33, z1 = 40;
        BlockState sheet = MillBlocks.SHEET.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            g.res(0, x, z);
            if (g.isColumn(0, x, z)) continue;
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1, door = x == x0 && z == 38;
            for (int y = 1; y <= 4; y++) {
                if (!g.get(x, y, z).isAir()) continue;
                if (ex && ez || (ex || ez) && !door && (y == 1 || y == 4) || door && y == 4) g.set(x, y, z, sheet);
                else if ((ex || ez) && !door) g.set(x, y, z, MillAreas.PANE.defaultBlockState().setValue(MillBlocks.FACING, ex ? Direction.EAST : Direction.NORTH));
            }
        }
        for (int z = 37; z <= 39; z++) for (int x = 12; x < x0; x++) g.res(0, x, z);
        place(g, DIAL_AT, DIAL.defaultBlockState().setValue(MillBlocks.FACING, Direction.EAST));
        place(g, new BlockPos(16, 1, 35), BackroomsMod.MACHINES.get(Kind.WORKBENCH).defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        place(g, new BlockPos(16, 1, 34), BackroomsMod.MACHINES.get(Kind.WORKBENCH).defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        place(g, new BlockPos(18, 1, 35), BackroomsMod.MACHINES.get(Kind.CHAIR).defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        if (g.get(20, 1, 34).isAir()) g.set(20, 1, 34, BackroomsMod.RUSTED_CHEST.defaultBlockState().setValue(RustedChestBlock.FACING, Direction.WEST));
    }

    private static void place(FisherMillGenerator g, BlockPos p, BlockState s) { if (g.get(p.getX(), p.getY(), p.getZ()).isAir()) g.set(p.getX(), p.getY(), p.getZ(), s); }

    /** The scale's dial: the needle goes to the weight on the plate, a mark at a time. */
    public static class Dial extends Thing implements EntityBlock {
        public Dial(BlockBehaviour.Properties p) { super(p, Shapes.or(Block.box(2, 0, 4, 14, 14, 14), Block.box(0, 14, 5, 16, 32, 13)), MillBlocks.FACING, LOAD); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Weigh(p, s); }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide() ? null : (level, p, state, e) -> { if (e instanceof Weigh w) w.tick((ServerLevel) level, p, state); };
        }
    }

    public static class Weigh extends BlockEntity {
        private int want;
        private long till;
        /** Test hook: nobody's on it, and it's weighing something. */
        public boolean ghost;

        public Weigh(BlockPos p, BlockState s) { super(WEIGH, p, s); }

        void tick(ServerLevel l, BlockPos p, BlockState s) {
            long t = l.getGameTime();
            if (t % 10 == 0) {
                BlockPos mill = FisherMills.get(l).origin(p);
                double on = 0;
                if (mill != null) for (Entity e : l.getEntities((Entity) null, new AABB(PLATE_AT[0], 1, PLATE_AT[1], PLATE_AT[2] + 1, 4, PLATE_AT[3] + 1).move(mill), e -> !e.isSpectator() && e.onGround()))
                    on += e instanceof Player ? 2 : e instanceof LivingEntity ? Math.clamp(e.getBbWidth() * e.getBbWidth() * e.getBbHeight() * 2.4, .5, 14) : .25;
                if (on > 0) for (Player who : l.players()) if (new AABB(PLATE_AT[0], 1, PLATE_AT[1], PLATE_AT[2] + 1, 4, PLATE_AT[3] + 1).move(mill).intersects(who.getBoundingBox())) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "truck_scale");
                if (on > 0) ghost = false;
                else if (ghost && t > till) ghost = false;
                else if (!ghost && t % 20 == 0 && l.getRandom().nextFloat() < GHOST && l.hasNearbyAlivePlayer(p.getX(), p.getY(), p.getZ(), 20)) { ghost = true; till = t + STANDS; }
                want = ghost ? till - t > STANDS - 25 ? 1 : 3 : (int) Math.min(15, Math.ceil(on));      // (one foot, then the other)
            }
            int now = s.getValue(LOAD);
            if (t % 2 == 0 && now != want) {
                if (now == 0 || want == 0 && now == 1) MillSounds.at(l, p, MillSounds.SCALE, .8f);
                l.setBlock(p, s.setValue(LOAD, now + Integer.signum(want - now)), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ------------------------------------------------------------------ the conveyor tunnel

    /** Where you go down by the silos and where you come up near the den, from the ground floor's corner; and the tunnel's floor. */
    public static final BlockPos DOWN = new BlockPos(79, -6, 5), UP = new BlockPos(31, -6, 95);
    static final int LOW = -12;

    /** One belt and a crawl beside it, west under the silos and then south, too low for anything your size to stand in. */
    private static void tunnel(FisherMillGenerator g, RandomSource r) {
        Set<BlockPos> open = new HashSet<>();
        for (int x = UP.getX(); x <= DOWN.getX(); x++) open.add(new BlockPos(x, LOW + 1, DOWN.getZ()));
        for (int z = DOWN.getZ(); z <= UP.getZ(); z++) open.add(new BlockPos(UP.getX(), LOW + 1, z));
        Set<BlockPos> belt = new HashSet<>();
        for (int x = UP.getX() - 1; x < DOWN.getX() - 1; x++) belt.add(new BlockPos(x, LOW + 1, DOWN.getZ() - 1));
        for (int z = DOWN.getZ() - 1; z < UP.getZ(); z++) belt.add(new BlockPos(UP.getX() - 1, LOW + 1, z));
        Set<BlockPos> all = new HashSet<>(open);
        all.addAll(belt);
        for (BlockPos p : Set.copyOf(all)) all.add(p.above());
        for (BlockPos p : all) for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos q = p.offset(dx, dy, dz);
            if (!all.contains(q)) g.set(q.getX(), q.getY(), q.getZ(), dy < 0 && dx == 0 && dz == 0 && q.getY() == LOW ? MillBasement.floor(q.getX(), q.getZ(), false) : MillBasement.wall(q.getX(), 1 - MillLayout.BASEMENT, q.getZ()));
        }
        BlockState air = Blocks.AIR.defaultBlockState(), roof = ROOF.defaultBlockState();
        for (BlockPos p : open) {
            boolean drift = r.nextInt(5) == 0;
            g.set(p.getX(), p.getY(), p.getZ(), drift ? MillRooms.DRIFT.defaultBlockState().setValue(MillRooms.DEEP, 1 + r.nextInt(2)) : air);
            g.set(p.getX(), p.getY() + 1, p.getZ(), roof);
        }
        for (BlockPos p : belt) {
            boolean south = p.getX() == UP.getX() - 1;
            g.set(p.getX(), p.getY(), p.getZ(), BELT.defaultBlockState().setValue(MillBlocks.FACING, south ? Direction.SOUTH : Direction.WEST));
            g.set(p.getX(), p.getY() + 1, p.getZ(), roof);
        }
        for (BlockPos end : new BlockPos[]{DOWN, UP}) {                                          // a ladder down a hole in an alcove, so nobody falls in
            Direction face = end == DOWN ? Direction.SOUTH : Direction.WEST;
            for (int y = LOW + 1; y <= end.getY() + 2; y++) {
                g.set(end.getX(), y, end.getZ(), MillBlocks.LADDER.defaultBlockState().setValue(MillBlocks.FACING, face));
                if (y > LOW + 2 && y < end.getY() - 1) for (Direction d : Direction.Plane.HORIZONTAL) g.set(end.getX() + d.getStepX(), y, end.getZ() + d.getStepZ(), MillBasement.wall(end.getX() + d.getStepX(), 1 - MillLayout.BASEMENT, end.getZ() + d.getStepZ()));
            }
            BlockPos out = end == DOWN ? end.east() : end.west();
            for (int y = 0; y < 3; y++) g.set(out.getX(), out.getY() + y, out.getZ(), air);
            g.res(-1, out.getX(), out.getZ());
        }
    }

    // ------------------------------------------------------------------ the flour that came in

    static final int[] CAVE = {133, 145, 94, 107};
    public static final BlockPos BURIED = new BlockPos(139, -6, 107);

    /** A store with flour to its ceiling, a chest at the back of it, and whoever went in for it. */
    private static void cave(FisherMillGenerator g, RandomSource r) {
        BlockState flour = FLOUR.defaultBlockState();
        for (int x = CAVE[0]; x <= CAVE[1]; x++) for (int z = CAVE[2]; z <= CAVE[3]; z++) for (int y = -6; y <= -3; y++) g.set(x, y, z, flour);
        for (int x = 138; x <= 139; x++) for (int z = 88; z <= 93; z++) for (int y = -6; y <= -4; y++) {
            if (z <= 90 && g.get(x, y, z).is(BackroomsMod.RUSTED_CHEST)) continue;
            g.set(x, y, z, z == 93 && y < -4 ? flour : z == 92 && y == -6 ? MillRooms.DRIFT.defaultBlockState().setValue(MillRooms.DEEP, 4) : z >= 90 && y == -6 ? MillRooms.DRIFT.defaultBlockState().setValue(MillRooms.DEEP, z == 91 ? 3 : 1) : Blocks.AIR.defaultBlockState());
            g.res(-1, x, z);
        }
        g.set(BURIED.getX(), BURIED.getY(), BURIED.getZ(), BackroomsMod.RUSTED_CHEST.defaultBlockState().setValue(RustedChestBlock.FACING, Direction.NORTH).setValue(RustedChestBlock.RICH, true));
        g.set(BURIED.getX() + 2, BURIED.getY(), BURIED.getZ(), MillBones.of(r.nextInt(MillBones.SITTING), Direction.NORTH));
        g.set(BURIED.getX() + 2, BURIED.getY() + 1, BURIED.getZ(), Blocks.AIR.defaultBlockState());
    }

    /** Packed flour. A handful at a time, and it doesn't stay dug. */
    public static class Flour extends Block {
        public Flour(BlockBehaviour.Properties p) { super(p); }

        @Override
        public void destroy(LevelAccessor l, BlockPos p, BlockState s) {
            if (l instanceof ServerLevel level) { level.setBlock(p, HOLE.defaultBlockState(), Block.UPDATE_ALL); level.scheduleTick(p, HOLE, BACK + level.getRandom().nextInt(BACK)); }
        }
    }

    /** At least this long before it slides back in, and up to twice it, in ticks. */
    public static int BACK = 60;

    public static class Hole extends Block {
        public Hole(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (!l.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(1.1, 1, 1.1), e -> !e.isSpectator()).isEmpty()) { l.scheduleTick(p, this, 10 + r.nextInt(15)); return; }
            l.setBlock(p, FLOUR.defaultBlockState(), Block.UPDATE_ALL);
            MillSounds.at(l, p, MillSounds.FLOUR, .9f);
            l.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, FLOUR.defaultBlockState()), p.getX() + .5, p.getY() + .9, p.getZ() + .5, 8, .4, .1, .4, 0);
        }
    }

    // ------------------------------------------------------------------

    /** What's under the ground floor, once the basement's there. */
    static void cut(FisherMillGenerator g, RandomSource r) {
        tunnel(g, r);
        cave(g, r);
    }

    /** The tunnel's belt goes with the generator. */
    static void update(ServerLevel l, BlockPos mill, boolean on) {
        for (int x = UP.getX() - 1; x < DOWN.getX() - 1; x++) set(l, mill.offset(x, LOW + 1, DOWN.getZ() - 1), on);
        for (int z = DOWN.getZ() - 1; z < UP.getZ(); z++) set(l, mill.offset(UP.getX() - 1, LOW + 1, z), on);
    }

    private static void set(ServerLevel l, BlockPos p, boolean on) {
        BlockState s = l.getBlockState(p);
        if (s.is(BELT) && s.getValue(MillBlocks.ON) != on) l.setBlock(p, s.setValue(MillBlocks.ON, on), Block.UPDATE_CLIENTS);
    }

    public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, 15);

    private static BlockBehaviour.Properties metal() { return MillBlocks.thing(MapColor.METAL, SoundType.METAL); }

    public static final MillPlant.Giant CAR = MillPlant.giant("mill_giant_grain_car", "grain_car"), DOCK_DOOR = MillPlant.giant("mill_giant_dock_door", "dock_door");
    public static final Block TRACK = BackroomsMod.register("mill_track", p -> new Thing(p, Block.box(0, 0, 0, 16, 2, 16), MillBlocks.FACING), metal().noCollision()),
            DOCK = BackroomsMod.register("mill_dock", p -> new Thing(p, Shapes.block(), MillRooms.HEAD), MillBlocks.thing(MapColor.STONE, SoundType.STONE)),
            PLATE = BackroomsMod.register("mill_scale_plate", p -> new Thing(p, Shapes.block(), MillRooms.HEAD), metal()), DIAL = BackroomsMod.register("mill_weigh_dial", Dial::new, metal()),
            BELT = BackroomsMod.register("mill_tunnel_belt", p -> new Thing(p, Block.box(0, 0, 0, 16, 7, 16), MillBlocks.FACING, MillBlocks.ON), metal()),
            ROOF = BackroomsMod.register("mill_low_roof", p -> new Thing(p, Block.box(0, 8, 0, 16, 16, 16)), MillBlocks.thing(MapColor.STONE, SoundType.STONE)),
            FLOUR = BackroomsMod.register("mill_packed_flour", Flour::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).sound(SoundType.SAND).strength(.4f).noLootTable()),
            HOLE = BackroomsMod.register("mill_flour_hole", Hole::new, BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.SAND).noCollision().noOcclusion().noLootTable().replaceable());
    public static final List<Block> ALL = List.of(CAR, DOCK_DOOR, TRACK, DOCK, PLATE, DIAL, BELT, ROOF, FLOUR);
    public static final BlockEntityType<Weigh> WEIGH = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_weigh"), FabricBlockEntityTypeBuilder.create(Weigh::new, DIAL).build());
}
