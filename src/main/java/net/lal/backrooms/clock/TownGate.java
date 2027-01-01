package net.lal.backrooms.clock;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddBlocks;
import net.lal.backrooms.rdd.RddGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The machine the soldiers keep under the Base: the one way back to the overworld [ANSWERS 30 Dec: "there should be a portal you turn on that goes
 * back to the overworld"; "Fuel a generator, throw breakers in a few rooms, then pull the main lever. It's loud and the soldiers hear it"; and it
 * is the only one, the hidden bunker is gone]. It opens one way, for thirty seconds [ANSWER 29 Dec]; then the breakers trip, and it's all to do again.
 */
public final class TownGate {
    private TownGate() {}

    static final int OPEN = 600, WARM = 100, POWER = 200;
    /** From the foot of the Base's ladder: the ring's middle, on the floor of its hall; and the three breakers, with the way each faces. */
    private static final int RING_X = 46, RING_Y = -3;
    private static final int[][] BREAKERS = {{25, 1, -13}, {-19, 1, 13}, {-25, 1, -13}};
    private static final int[] LEVER = {40, -3, 5}, GENERATOR = {22, 0, 11};

    public static final BooleanProperty ON = BooleanProperty.create("on");
    private static BlockBehaviour.Properties steel() { return BlockBehaviour.Properties.of().sound(SoundType.NETHERITE_BLOCK).strength(6, 40).noLootTable().noOcclusion(); }
    public static final Block BREAKER = BackroomsMod.register("town_gate_breaker", p -> new Switch(p, false), steel());
    public static final Block MAIN = BackroomsMod.register("town_gate_lever", p -> new Switch(p, true), steel());

    /** What makes its power; nobody can break it, since there's no other way home. */
    public static final Block GEN = BackroomsMod.register("town_generator", TownGenerator::new, BlockBehaviour.Properties.of().sound(SoundType.NETHERITE_BLOCK).strength(-1, 3600000).noLootTable().noOcclusion()
            .lightLevel(s -> s.getValue(RddBlocks.Generator.LIT) ? 9 : 0));
    public static final net.minecraft.world.level.block.entity.BlockEntityType<TownGenerator.Power> POWERED = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "town_generator"), new net.minecraft.world.level.block.entity.BlockEntityType<>(TownGenerator.Power::new, java.util.Set.of(GEN)));

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((L, c, fresh) -> {
            if (fresh || L.dimension() != ClockDimension.KEY) return;
            for (var q : c.getSections()) if (q.maybeHas(TownGate::was)) { OLD.add(c.getPos()); return; }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> OLD.clear());
    }

    /** Ground from before the metal and brass ladders and the new generator [31 Dec]: they're put in where the town itself had the old ones, and nowhere else. */
    private static final java.util.ArrayDeque<net.minecraft.world.level.ChunkPos> OLD = new java.util.ArrayDeque<>();
    private static boolean was(BlockState s) { return s.is(net.minecraft.world.level.block.Blocks.LADDER) || s.is(Rdd.GENERATOR_BLOCK[0]); }

    /** Has a look at that chunk again (for tests; loading one does it). */
    public static void look(net.minecraft.world.level.ChunkPos c) { OLD.add(c); }

    static void renew(ServerLevel L) {
        var at = OLD.poll();
        if (at == null || !L.hasChunk(at.x(), at.z())) return;
        var c = L.getChunk(at.x(), at.z());
        for (int i = 0; i < c.getSections().length; i++) {
            var q = c.getSections()[i];
            if (!q.maybeHas(TownGate::was)) continue;
            for (int k = 0; k < 4096; k++) {
                if (!was(q.getBlockState(k & 15, k >> 8, k >> 4 & 15))) continue;
                BlockPos b = new BlockPos(at.getMinBlockX() + (k & 15), L.getMinY() + i * 16 + (k >> 8), at.getMinBlockZ() + (k >> 4 & 15));
                BlockState now = TownGen.at(L, b);
                int[] had = L.getBlockEntity(b) instanceof RddGenerator g ? g.store() : null;
                if (now.getBlock() instanceof net.minecraft.world.level.block.LadderBlock) L.setBlock(b, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                else if (now.is(GEN) && had != null && L.getBlockState(TownGenerator.other(now, b)).canBeReplaced()) {
                    L.setBlock(TownGenerator.other(now, b), now.setValue(TownGenerator.MAIN, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    L.setBlock(b, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    if (L.getBlockEntity(b) instanceof RddGenerator g) g.store(had);
                }
            }
        }
    }

    public static class Switch extends net.lal.backrooms.level94.DecorBlock {
        private final boolean main;

        Switch(Properties p, boolean main) {
            super(p, main ? 1 : 2, 0, main ? 1 : 8, main ? 15 : 14, 16, main ? 15 : 16);
            this.main = main;
            registerDefaultState(defaultBlockState().setValue(ON, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ON); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (!(l instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            if (main) { if (by instanceof ServerPlayer q) pull(L, p, q); return InteractionResult.SUCCESS; }
            L.setBlock(p, s.cycle(ON), 3);
            L.playSound(null, p, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.6f, .45f);
            if (!s.getValue(ON)) L.playSound(null, p, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, .7f, .5f);
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ where

    /** The foot of the Base's ladder, on the bunker's floor; null if there's no such place in this world. */
    static BlockPos base(TownPlan p) { BlockPos b = TownWorks.deep(p).base(); return b == null ? null : b.atY(TownWorks.BUNKER); }

    /** The middle of the ring's foot. */
    public static BlockPos ring(TownPlan p) { BlockPos b = base(p); return b == null ? null : b.offset(RING_X, RING_Y, 0); }
    public static BlockPos lever(TownPlan p) { return base(p).offset(LEVER[0], LEVER[1], LEVER[2]); }
    public static BlockPos generator(TownPlan p) { return base(p).offset(GENERATOR[0], GENERATOR[1], GENERATOR[2]); }
    public static BlockPos breaker(TownPlan p, int i) { return base(p).offset(BREAKERS[i][0], BREAKERS[i][1], BREAKERS[i][2]); }

    /** Whether that is down in the Base's own bunker. */
    static boolean inside(TownPlan p, BlockPos q) {
        BlockPos b = base(p);
        return b != null && q.getY() >= b.getY() - 4 && q.getY() < b.getY() + 6 && Math.abs(q.getZ() - b.getZ()) <= 14 && q.getX() >= b.getX() - 28 && q.getX() <= b.getX() + 53;
    }

    /** What is dug for it, besides what {@link TownWorks} digs under the Base: {@code x}, {@code z} the ladder. */
    static void dig(List<int[]> l, int x, int z) {
        int y = TownWorks.BUNKER;
        l.add(new int[]{x - 27, y, z - 1, x + 29, y + 3, z + 1});
        for (int s : new int[]{-1, 1}) for (int v : new int[]{3, -13}) {
            l.add(new int[]{x + s * 22 - 5, y, z + v, x + s * 22 + 5, y + 4, z + v + 10});
            l.add(new int[]{x + s * 22 - 1, y, z + (v > 0 ? 2 : -2), x + s * 22 + 1, y + 2, z + (v > 0 ? 2 : -2)});
        }
        l.add(new int[]{x + 30, y - 3, z - 11, x + 52, y + 5, z + 11});
    }

    // ------------------------------------------------------------------ building it

    private static BlockState B(String n) { return TownCanvas.B(n); }
    private static BlockState any(String n, Direction f) {
        BlockState s = TownBlocks.any(n).defaultBlockState();
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, f) : s;
    }

    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;

    static void draw(TownCanvas d, TownPlan p) {
        BlockPos b = base(p);
        if (b == null || !d.touches(b.getX() - 30, b.getZ() - 16, b.getX() + 56, b.getZ() + 16)) return;
        int x = b.getX(), y = b.getY(), z = b.getZ();
        BlockState steel = B("gate_steel"), coil = B("gate_coil"), tray = B("duct_pipes").setValue(ClockBlocks.PipeBlock.AXIS, Direction.Axis.X);
        // the corridor: a stripe to follow, a tray of cable that goes where the stripe goes
        for (int u = -27; u <= 29; u++) if (d.in(x + u, z + 1)) { if (d.get(x + u, y + 3, z + 1).isAir()) d.put(x + u, y + 3, z + 1, tray); }
        for (int u = 15; u <= 29; u++) if (d.in(x + u, z)) d.put(x + u, y - 1, z, B("road_line"));
        for (int u : new int[]{-24, -16, -8, 8, 16, 24}) lamp(d, x + u, y + 2, z - 1, S);
        // the frame of the great door, which stands open
        for (int v = -2; v <= 2; v++) for (int k = -1; k <= 4; k++) if ((Math.abs(v) == 2 || k == -1 || k == 4) && d.in(x + 29, z + v)) d.put(x + 29, y + k, z + v, k == -1 ? B("duct_grate") : steel);
        // down three into the hall
        for (int v = -1; v <= 1; v++) for (int k = 0; k < 3; k++) if (d.in(x + 30 + k, z + v)) {
            for (int h = y - 3; h < y - 1 - k; h++) d.put(x + 30 + k, h, z + v, steel);
            d.put(x + 30 + k, y - 1 - k, z + v, net.lal.backrooms.dreamworld.DreamCanvas.stairs(TownBlocks.get("iron_stairs"), W, false));
        }
        // its floor, its ribs, its lamps
        for (int u = 30; u <= 52; u++) for (int v = -11; v <= 11; v++) if (d.in(x + u, z + v)) {
            int far = Math.max(Math.abs(u - RING_X), Math.abs(v));
            if (far == 5 || u > 33 && u < 41 && v == 0) d.put(x + u, y - 4, z + v, B("road_line"));
            else if (far < 5) d.put(x + u, y - 4, z + v, B("duct_grate"));
        }
        for (int u = 30; u <= 52; u += 5) for (int s : new int[]{-1, 1}) for (int k = -3; k <= 5; k++) if (d.in(x + u, z + s * 11) && u != 40) d.put(x + u, y + k, z + s * 11, k == -3 || k == 5 ? B("army_concrete") : steel);
        for (int u : new int[]{33, 38, 43, 48}) for (int s : new int[]{-1, 1}) lamp(d, x + u, y + 1, z + s * 11, s > 0 ? N : S);
        for (int u = 30; u <= 52; u += 5) for (int v = -10; v <= 10; v++) if (d.in(x + u, z + v)) d.put(x + u, y + 5, z + v, steel);
        // the ring, on its feet, with its coils; and the cable down to it from the roof
        for (int v = -3; v <= 3; v++) for (int k = -4; k <= 2; k++) if (Math.abs(v) == 3 || k == -4 || k == 2) if (d.in(x + RING_X, z + v)) d.put(x + RING_X, y + k, z + v, (v + k & 1) == 0 && k > -4 ? coil : steel);
        for (int s : new int[]{-1, 1}) {
            for (int k = -3; k <= 0; k++) if (d.in(x + RING_X, z + s * 4)) d.put(x + RING_X, y + k, z + s * 4, k < -1 ? steel : TownCanvas.slab("iron", false));
            for (int u : new int[]{-1, 1}) if (d.in(x + RING_X + u, z + s * 4)) d.put(x + RING_X + u, y - 3, z + s * 4, net.lal.backrooms.dreamworld.DreamCanvas.stairs(TownBlocks.get("iron_stairs"), u > 0 ? W : E, false));
        }
        for (int k = 3; k <= 5; k++) for (int v : new int[]{-2, 0, 2}) if (d.in(x + RING_X, z + v)) d.put(x + RING_X, y + k, z + v, k == 5 ? steel : B("copper"));
        // the lever, and the desks that watch
        put(d, x + LEVER[0], y + LEVER[1], z + LEVER[2], MAIN.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, W));
        for (int v : new int[]{-7, -6, -4}) put(d, x + 38, y - 3, z + v, any("dream_desk", E));
        for (int v : new int[]{-7, -4}) put(d, x + 37, y - 3, z + v, any("dream_chair", E));
        for (int[] q : new int[][]{{51, 9}, {51, 8}, {50, 9}, {51, -9}, {50, -9}, {31, 9}}) for (int k = 0; k < 1 + (q[0] & 1); k++) put(d, x + q[0], y - 3 + k, z + q[1], ClockBlocks.tunnel("crate").defaultBlockState());
        put(d, x + 37, y - 3, z - 5, ClockBlocks.PAPER.defaultBlockState());
        // the four rooms on the way: the generator, the switches, the arms, the maps
        put(d, x + GENERATOR[0], y, z + GENERATOR[2], GEN.defaultBlockState().setValue(RddBlocks.Generator.FACING, N));
        put(d, x + GENERATOR[0] - 1, y, z + GENERATOR[2], GEN.defaultBlockState().setValue(RddBlocks.Generator.FACING, N).setValue(TownGenerator.MAIN, false));
        for (int u = 17; u <= 27; u++) if (u < 20 || u > 24) { put(d, x + u, y, z + 13, B("copper")); put(d, x + u, y + 1, z + 13, B(u % 2 == 0 ? "copper" : "iron")); }
        for (int k = 1; k <= 4; k++) put(d, x + 22, y + k, z + 13, coil);
        for (int[] q : new int[][]{{17, 4}, {17, 5}, {27, 4}}) put(d, x + q[0], y, z + q[1], ClockBlocks.tunnel("crate").defaultBlockState());
        for (int i = 0; i < 3; i++) put(d, x + BREAKERS[i][0], y + BREAKERS[i][1], z + BREAKERS[i][2], BREAKER.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, BREAKERS[i][2] > 0 ? N : S));
        for (int u = 18; u <= 23; u++) { put(d, x + u, y, z - 13, B("gate_steel")); put(d, x + u, y + 1, z - 13, u % 2 == 0 ? ClockBlocks.tunnel("wall_panel").defaultBlockState() : B("gate_steel")); put(d, x + u, y + 2, z - 13, B("gate_steel")); }
        put(d, x + 20, y, z - 11, any("dream_chair", N));
        for (int u = -27; u <= -21; u++) { put(d, x + u, y, z + 13, any("of_locker", N)); }
        for (int v = 5; v <= 11; v += 2) for (int k = 0; k < 2; k++) put(d, x - 27, y + k, z + v, ClockBlocks.tunnel("crate").defaultBlockState());
        for (int v = 6; v <= 10; v++) put(d, x - 21, y, z + v, any("fisher_mill_workbench", W));
        for (int u = -23; u <= -21; u++) for (int v = -9; v <= -7; v++) put(d, x + u, y, z + v, any("fisher_mill_workbench", N));
        put(d, x - 22, y + 1, z - 8, ClockBlocks.PAPER.defaultBlockState());
        for (int v = -12; v <= -4; v += 2) put(d, x - 27, y + 1, z + v, B("clock").setValue(BlockStateProperties.HORIZONTAL_FACING, E));
        for (int s : new int[]{-1, 1}) for (int v : new int[]{-8, 8}) lamp(d, x + s * 22 + s * 5, y + 3, z + v, s > 0 ? W : E);
    }

    private static void put(TownCanvas d, int x, int y, int z, BlockState s) { if (d.in(x, z) && d.get(x, y, z).isAir()) d.put(x, y, z, s); }
    private static void lamp(TownCanvas d, int x, int y, int z, Direction f) { put(d, x, y, z, TownBurrow.lamp(1, false, f)); }

    // ------------------------------------------------------------------ working it

    /** Whether that crack is this machine's. */
    static boolean owns(ServerLevel L, BlockPos crack) {
        BlockPos r = ring(TownPlan.of(L));
        return r != null && crack.getX() == r.getX() && Math.abs(crack.getZ() - r.getZ()) <= 2 && crack.getY() >= r.getY() && crack.getY() < r.getY() + 5;
    }

    private static void say(ServerPlayer p, String k) { p.sendOverlayMessage(Component.translatable("block.backrooms.town_gate_lever." + k)); }

    /** How long it stays open yet, in ticks; and until it opens, once the lever's down. */
    public static int left(ServerLevel L) { return TownData.get(L).s.notes.getOrDefault("portal", 0); }
    public static int warming(ServerLevel L) { return TownData.get(L).s.notes.getOrDefault("portal_warm", 0); }

    private static void set(ServerLevel L, String k, int n) {
        TownData d = TownData.get(L);
        if (n > 0) d.s.notes.put(k, n); else d.s.notes.remove(k);
        d.setDirty();
    }

    /** How many of the breakers are down. */
    public static int thrown(ServerLevel L, TownPlan p) {
        int n = 0;
        for (int i = 0; i < 3; i++) { BlockState s = L.getBlockState(breaker(p, i)); if (s.is(BREAKER) && s.getValue(ON)) n++; }
        return n;
    }

    static void pull(ServerLevel L, BlockPos at, ServerPlayer by) {
        TownPlan p = L.dimension() == ClockDimension.KEY ? TownPlan.of(L) : null;
        L.playSound(null, at, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.5f, .4f);
        if (p == null || base(p) == null || !at.equals(lever(p))) return;
        if (left(L) > 0 || warming(L) > 0) return;
        if (!(L.getBlockEntity(generator(p)) instanceof RddGenerator g) || g.buffer() < POWER) { say(by, "no_power"); return; }
        int n = thrown(L, p);
        if (n < 3) { say(by, n == 0 ? "breakers" : n == 1 ? "breakers_two" : "breakers_one"); return; }
        g.draw(POWER);
        L.setBlock(at, L.getBlockState(at).setValue(ON, true), 3);
        set(L, "portal_warm", WARM);
        L.playSound(null, ring(p).above(2), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 4, .5f);
        for (ClockManEntity c : TownLives.round(L, by, 160, c -> c.job() == Occupation.SOLDIER)) { c.life.up(); c.chasing = true; c.getNavigation().moveTo(by, 1.5); }
    }

    static void tick(ServerLevel L) {
        renew(L);
        TownPlan p = TownPlan.of(L);
        BlockPos b = base(p);
        if (b == null) return;
        long now = L.getGameTime();
        int warm = warming(L), n = left(L);
        boolean near = L.hasChunkAt(b) && L.getNearestPlayer(b.getX() + 20, b.getY(), b.getZ(), 70, e -> true) != null;
        if (now % 40 == 9 && near && L.hasChunkAt(generator(p))) L.getBlockEntity(generator(p));                    // written straight into the ground, it only wakes when asked for
        if (warm <= 0 && n <= 0) return;
        BlockPos r = ring(p), mid = r.above(2);
        L.getChunk(r);
        if (now % 20 == 0) {                                                                                 // it is heard all over the Base, and up on the street
            L.playSound(null, mid, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 5, .55f);
            L.playSound(null, mid, ClockBlocks.HUM, SoundSource.BLOCKS, 4, warm > 0 ? 1.2f - warm / (float) WARM * .7f : .8f);
        }
        if (warm > 0) {
            set(L, "portal_warm", warm - 1);
            if (now % 2 == 0) for (int i = 0; i < 3; i++) { double a = L.getRandom().nextDouble() * 6.28; L.sendParticles(ParticleTypes.ELECTRIC_SPARK, mid.getX() + .5, mid.getY() + .5 + Math.cos(a) * 2.6, mid.getZ() + .5 + Math.sin(a) * 2.6, 2, .1, .1, .1, .05); }
            if (warm == 40) down(L, p, b);
            if (warm > 1) return;
            for (int v = -2; v <= 2; v++) for (int k = 0; k < 5; k++)
                L.setBlock(r.offset(0, k, v), ClockBlocks.CLOCK_CRACK.defaultBlockState().setValue(ClockBlocks.CrackBlock.AXIS, Direction.Axis.Z).setValue(ClockBlocks.CrackBlock.TILE, v == 0 && k == 0 ? 0 : 1), 3);
            set(L, "portal", OPEN);
            L.playSound(null, mid, ClockBlocks.CRACK_OPEN, SoundSource.BLOCKS, 4, .6f);
            return;
        }
        set(L, "portal", n - 1);
        if (n == 240) down(L, p, b);
        if (n > 1) return;
        for (int v = -2; v <= 2; v++) for (int k = 0; k < 5; k++) if (L.getBlockState(r.offset(0, k, v)).is(ClockBlocks.CLOCK_CRACK)) L.setBlock(r.offset(0, k, v), Blocks.AIR.defaultBlockState(), 3);
        for (int i = 0; i < 3; i++) { BlockState s = L.getBlockState(breaker(p, i)); if (s.is(BREAKER)) L.setBlock(breaker(p, i), s.setValue(ON, false), 3); }
        BlockState s = L.getBlockState(lever(p));
        if (s.is(MAIN)) L.setBlock(lever(p), s.setValue(ON, false), 3);
        L.playSound(null, mid, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 4, .5f);
        L.playSound(null, mid, ClockBlocks.CRACK_OPEN, SoundSource.BLOCKS, 2, .4f);
    }

    /** Two soldiers come off the ladder and down the corridor after whoever it is. */
    private static void down(ServerLevel L, TownPlan p, BlockPos b) {
        if (!L.hasChunkAt(b)) return;
        ServerPlayer q = null;
        for (ServerPlayer o : L.players()) if (!o.isSpectator() && !o.isCreative() && o.blockPosition().closerThan(b, 75) && o.getY() < b.getY() + 6) q = o;
        if (q == null || TownLives.round(L, q, 60, c -> c.job() == Occupation.SOLDIER && c.getY() < b.getY() + 6).size() >= 4) return;
        for (int i = 0; i < 2; i++) {
            ClockManEntity m = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
            if (m == null) return;
            m.tunnel = true;
            m.setJob(Occupation.SOLDIER);
            m.setPos(Vec3.atBottomCenterOf(b.offset(1 + i, 0, 0)));
            m.chasing = true;
            L.addFreshEntity(m);
            m.getNavigation().moveTo(q, 1.4);
        }
        L.playSound(null, b, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.HOSTILE, 2, .6f);
    }
}
