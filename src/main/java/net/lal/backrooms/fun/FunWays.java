package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Strata;
import net.lal.backrooms.fun.FunPits.Hole;
import net.lal.backrooms.fun.FunPits.Pit;
import net.lal.backrooms.level94.BallPitBlock;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.Offices;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.studio.StudioMaze;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The ways nobody tells you about. Into Level Fun: one of Motion's fun-house pits in eight has no floor; one of the poolrooms' slides in eighty ends in balls; one of Level 0's crawl holes in sixty, if nobody
 * has ever been through it, comes out here; so does the last flight of one office stairwell in 150, and a door in one of the Studio's dressing rooms in 150. You come out 150 to 300 blocks in, and nothing
 * says so. And what is at the bottom of a pit: another pit, or another level.
 */
public final class FunWays {
    private FunWays() {}

    /** One in so many; 0 never. */
    public static volatile int MOTION_IN = 8, CRAWL_IN = 60, SLIDE_IN = 80, STUDIO_IN = 150, OFFICE_IN = 150;
    /** Seconds you can go without air in the balls. */
    public static final int BREATH = 30;
    /** Where the deepest pits can let you out. Never one of the levels nobody talks about. */
    public static final List<String> OUT = List.of("level0", "parking_lot", "poolrooms", "motion", "fisher_mill", "dreamworld", "offices", "liminal_home");
    /** The ways out at the bottom of the deepest pits, one to each of {@link #OUT}; and the hidden ways in. */
    private static final Map<String, net.lal.backrooms.LevelLinks.Link> PITS = new HashMap<>(), INS = new HashMap<>();
    static {
        for (String l : OUT) PITS.put(l, net.lal.backrooms.LevelLinks.way("fun_pit_" + l, "level_fun", l, "The bottom of the deepest ball pits", "a few of them", false).hidden());
        INS.put("motion", net.lal.backrooms.LevelLinks.way("fun_motion", "motion", "level_fun", "The ball pit in the fun-house", "1 fun-house in 8", false).hidden());
        INS.put("slide", net.lal.backrooms.LevelLinks.way("fun_slide", "poolrooms", "level_fun", "The wrong slide", "1 slide in 80", false).hidden());
        INS.put("crawl", net.lal.backrooms.LevelLinks.way("fun_crawl", "level0", "level_fun", "An old crawl hole that goes somewhere else", "very rare", false).hidden());
        INS.put("stairs", net.lal.backrooms.LevelLinks.way("fun_stairs", "offices", "level_fun", "Stairs that go up too far", "very rare", false).hidden());
        INS.put("studio", net.lal.backrooms.LevelLinks.way("fun_backstage", "studio", "level_fun", "A painted door backstage", "very rare", false).hidden());
    }
    /** Test hook: the last way anybody took, and where to. */
    public static volatile String last = "";

    private static final Map<UUID, int[]> WAIT = new HashMap<>();
    private static final Map<UUID, Integer> AIR = new HashMap<>();

    static void clear() { WAIT.clear(); AIR.clear(); }

    /** How many ticks running somebody has been doing one thing. */
    private static int since(ServerPlayer p, int what, boolean now) {
        int[] w = WAIT.computeIfAbsent(p.getUUID(), k -> new int[8]);
        return w[what] = now ? w[what] + 1 : 0;
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive() || Ahead.waiting(p)) continue;
            ServerLevel L = (ServerLevel) p.level();
            if (Fun.in(L)) { pit(L, p); continue; }
            AIR.remove(p.getUUID());
            if (L.dimension() == Level94.KEY) motion(L, p);
            else if (L.dimension() == Poolrooms.KEY) slide(L, p);
            else if (Strata.isLevel0Dim(L)) { if (Offices.in(L, p.getY())) office(L, p); else if (p.tickCount % 40 == 9) studio(L, p); }
        }
    }

    // ------------------------------------------------------------------ in

    private static boolean one(int in, long seed, long... of) { return in > 0 && Math.floorMod(FunPlan.mix(seed, 0x1FA57L, FunPlan.mix(of)), in) == 0; }

    /** An area 150 to 300 blocks from an Entrance Room, for a place: the same one every time. */
    public static int[] area(long seed, long place) {
        long h = FunPlan.mix(seed, place, 0xA44);
        double a = Math.floorMod(h, 6283) / 1000., d = 150 + Math.floorMod(h >>> 14, 151);
        int ei = ((int) Math.floorMod(h >>> 24, 41L) - 20) * FunPlan.APART, ej = ((int) Math.floorMod(h >>> 34, 41L) - 20) * FunPlan.APART;
        return new int[]{ei + Math.floorDiv((int) (32 + Math.cos(a) * d), FunPlan.S), ej + Math.floorDiv((int) (32 + Math.sin(a) * d), FunPlan.S)};
    }

    /** Into a hall. */
    public static void in(ServerPlayer p, String how, long place) {
        ServerLevel F = Fun.level(p.level().getServer());
        if (F == null) return;
        int[] a = area(F.getSeed(), place);
        BlockPos to = FunExits.hall(FunPlan.of(F.getSeed(), a[0], a[1]), place);
        last = how;
        if (INS.containsKey(how)) net.lal.backrooms.LevelLinks.by(p, INS.get(how));
        Ahead.when(p, F, Ahead.Area.cell(a[0], a[1], FunPlan.S), () -> {
            Fun.ensureAt(F, to);
            p.fallDistance = 0;
            FunPlan q = FunPlan.of(F.getSeed(), a[0], a[1]);
            int na = Math.floorMod(to.getX(), FunPlan.S) / 4, nb = Math.floorMod(to.getZ(), FunPlan.S) / 4, f = 0;
            while (f < 3 && (q.open[na][nb] & 1 << f) == 0) f++;                                  // facing along the hall, not at a wall
            BackroomsDims.send(p, F, to.getX() + .5, to.getY(), to.getZ() + .5, Direction.getNearest(FunPlan.DX[f], 0, FunPlan.DZ[f], Direction.NORTH).toYRot());
        });
    }

    /** Up through the balls of some deep pit. */
    public static void inPit(ServerPlayer p, String how, long place) {
        ServerLevel F = Fun.level(p.level().getServer());
        if (F == null) return;
        int[] a = area(F.getSeed(), place);
        FunPlan from = FunPlan.of(F.getSeed(), a[0], a[1]);
        int[] o = FunPits.other(from, new Hole(Pit.DEEP, -9, -9, -9, -9, 10));
        if (o == null) { in(p, how, place); return; }
        last = how;
        if (INS.containsKey(how)) net.lal.backrooms.LevelLinks.by(p, INS.get(how));
        come(F, p, o);
    }

    private static void come(ServerLevel F, ServerPlayer p, int[] o) {
        Hole h = FunPits.holes(FunPlan.of(F.getSeed(), o[0], o[1])).get(o[2]);
        BlockPos to = new BlockPos(o[0] * FunPlan.S + (h.x0() + h.x1()) / 2, Fun.FLOOR - 4, o[1] * FunPlan.S + (h.z0() + h.z1()) / 2);
        Ahead.when(p, F, Ahead.Area.cell(o[0], o[1], FunPlan.S), () -> {
            Fun.ensureAt(F, to);
            p.fallDistance = 0;
            BackroomsDims.send(p, F, to.getX() + .5, to.getY(), to.getZ() + .5, p.getYRot());
            p.setDeltaMovement(0, .3, 0);
            if (p instanceof net.minecraft.server.level.ServerPlayer z) z.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(z.getId(), z.getDeltaMovement()));
        });
    }

    /** Stand still in the middle of the wrong pit for a couple of seconds. */
    private static void motion(ServerLevel L, ServerPlayer p) {
        BlockPos at = p.blockPosition();
        boolean in = L.getBlockState(at).getBlock() instanceof BallPitBlock;
        for (Direction d : Direction.Plane.HORIZONTAL) in &= L.getBlockState(at.relative(d)).getBlock() instanceof BallPitBlock;
        int n = since(p, 0, in && p.getDeltaMovement().horizontalDistanceSqr() < .002);
        if (n < 40) return;
        long place = FunPlan.mix(Math.floorDiv(at.getX(), 96), Math.floorDiv(at.getZ(), 96), at.getY());
        if (!one(MOTION_IN, L.getSeed(), 1, place)) return;
        since(p, 0, false);
        L.playSound(null, at, FunSounds.UNDER, SoundSource.BLOCKS, 1, 1);
        inPit(p, "motion", place);
    }

    private static void slide(ServerLevel L, ServerPlayer p) {
        BlockPos at = p.blockPosition();
        boolean on = L.getBlockState(at).is(PoolStyle.SLIDE) || L.getBlockState(at.below()).is(PoolStyle.SLIDE);
        int n = since(p, 1, on);
        if (n == 24) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "slide");
        if (n >= 24 && slid(L, p, at)) since(p, 1, false);
    }

    /** Whether this slide is one that ends in balls; if so you're on your way. */
    public static boolean slid(ServerLevel L, ServerPlayer p, BlockPos at) {
        long place = FunPlan.mix(Math.floorDiv(at.getX(), 32), Math.floorDiv(at.getZ(), 32));
        if (!one(SLIDE_IN, L.getSeed(), 2, place)) return false;
        inPit(p, "slide", place);
        return true;
    }

    /** One of Level 0's crawl holes, the first time anybody goes in. */
    public static boolean crawled(ServerLevel L, ServerPlayer p, BlockPos hole) {
        if (!Strata.isLevel0Dim(L) || !one(CRAWL_IN, L.getSeed(), 3, hole.asLong()) && net.lal.backrooms.Landmarks.get(L.getServer()).all("fun_hole").stream().noneMatch(a -> a.pos().equals(hole))) return false;
        L.playSound(null, hole, net.lal.backrooms.Snd.GRAVEL_STEP, SoundSource.PLAYERS, 1, .7f);
        in(p, "crawl", hole.asLong());
        return true;
    }

    /** The last flight up of the west stairwell. There are carpet squares on its landing. */
    private static void office(ServerLevel L, ServerPlayer p) {
        int top = Strata.OFFICE_COUNT - 2, S = OfficePlan.S;
        if (Offices.floorAt(p.getY()) != top) return;
        int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S);
        if (!one(OFFICE_IN, L.getSeed(), 4, i, j)) return;
        OfficePlan q = OfficePlan.inside(L.getSeed(), top, i, j);
        if (q.core == null) return;
        BlockPos o = new BlockPos(i * S + q.core[0] + 1, Offices.y(top), j * S + q.core[1] + 1);          // the stairwell's own corner
        if (p.tickCount % 20 == 3 && p.blockPosition().closerThan(o, 24)) for (int u = 0; u < 5; u++) for (int v = 0; v < 2; v++) {
            BlockPos c = o.offset(u, 4, v);
            if (L.getBlockState(c).isAir() && L.getBlockState(c.below()).isCollisionShapeFullBlock(L, c.below()))
                L.setBlock(c, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.values()[Math.floorMod(FunPlan.mix(L.getSeed(), u, v, i, j), 16)]).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        int u = p.getBlockX() - o.getX(), v = p.getBlockZ() - o.getZ();
        if (u >= 3 && u <= 4 && v >= 3 && v <= 5 && p.getY() - o.getY() > 5.2) in(p, "stairs", FunPlan.mix(i, j));
    }

    /** One dressing room in 150 has a door that isn't on any plan, and a balloon by it. */
    private static void studio(ServerLevel L, ServerPlayer p) {
        StudioRender.Room q = StudioRegions.room(L, p.blockPosition());
        if (q == null || q.s.kind != StudioMaze.Kind.GREEN) return;
        int S = StudioRender.S, ox = Math.floorDiv(p.getBlockX(), S) * S, oz = Math.floorDiv(p.getBlockZ(), S) * S;
        if (!one(STUDIO_IN, L.getSeed(), 5, ox + q.x0, oz + q.z0, p.getBlockY() >> 5)) return;
        ServerLevel F = Fun.level(L.getServer());
        String key = "studio:" + (ox + q.x0) + "|" + (oz + q.z0) + "|" + (p.getBlockY() >> 5);
        if (F == null || Fun.Data.get(F).hasKey(key)) return;
        Fun.Data.get(F).addKey(key);
        int y = p.getBlockY();
        while (L.getBlockState(new BlockPos(p.getBlockX(), y - 1, p.getBlockZ())).isAir()) y--;
        for (int x = -1; x <= q.w; x++) for (int z = -1; z <= q.d; z++) {
            boolean ew = x == -1 || x == q.w, ns = z == -1 || z == q.d;
            if (ew == ns) continue;
            Direction f = ew ? x == -1 ? Direction.EAST : Direction.WEST : z == -1 ? Direction.SOUTH : Direction.NORTH;
            BlockPos w = new BlockPos(ox + q.x0 + x, y, oz + q.z0 + z), in = w.relative(f), by = in.relative(f.getClockWise());
            boolean ok = L.getBlockState(by).isAir();
            for (int h = 0; h < 2 && ok; h++) ok = L.getBlockState(in.above(h)).isAir();
            for (int c = -1; c <= 1 && ok; c++) for (int h = 0; h < 3 && ok; h++) ok = L.getBlockState(w.relative(f.getClockWise(), c).above(h)).isCollisionShapeFullBlock(L, w);
            if (!ok) continue;
            backstage(L, w, f, by);
            return;
        }
    }

    static void backstage(ServerLevel L, BlockPos w, Direction f, BlockPos by) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockState d = FunBlocks.DOOR_BACKSTAGE.defaultBlockState().setValue(DoorBlock.FACING, f.getOpposite());
        L.setBlock(w, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), flags);
        L.setBlock(w.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), flags);
        L.setBlock(by, FunProps.state("balloon_red", f, 0), flags);
    }

    // ------------------------------------------------------------------ down

    private static void pit(ServerLevel L, ServerPlayer p) {
        boolean under = L.getBlockState(BlockPos.containing(p.getX(), p.getEyeY(), p.getZ())).is(FunBlocks.BALLS);
        if (!p.isCreative()) breath(p, under);
        if (p.getY() > Fun.FLOOR - 1) { since(p, 2, false); return; }
        RandomSource r = L.getRandom();
        if (under && r.nextInt(500) == 0) {                                                        // something goes by
            double a = r.nextDouble() * Math.PI * 2;
            p.push(Math.cos(a) * .35, .05, Math.sin(a) * .35);
            if (p instanceof net.minecraft.server.level.ServerPlayer z) z.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(z.getId(), z.getDeltaMovement()));
            L.playSound(null, p.blockPosition(), FunSounds.BALLS, SoundSource.HOSTILE, .9f, .6f);
        }
        FunPlan q = Fun.plan(L, p.blockPosition());
        Hole h = FunPits.at(q, Math.floorMod(p.getBlockX(), FunPlan.S), Math.floorMod(p.getBlockZ(), FunPlan.S));
        if (h == null || h.kind() == Pit.SHALLOW) return;
        if (since(p, 2, p.getY() < Fun.FLOOR - h.depth() + 1.6) < 14) return;
        since(p, 2, false);
        L.playSound(null, p.blockPosition(), FunSounds.UNDER, SoundSource.BLOCKS, 1, 1);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.REACHED_PLACE, p, "pit_bottom");
        if (h.out(q)) { out(p, OUT.get(FunPlan.dice(OUT.size(), q.seed, q.i, q.j, h.x0(), h.z0(), 0x0F))); return; }
        int[] o = FunPits.other(q, h);
        if (o == null) return;
        last = "pit";
        AIR.put(p.getUUID(), Math.max(AIR.getOrDefault(p.getUUID(), 0), 200));
        come(L, p, o);
    }

    private static void breath(ServerPlayer p, boolean under) {
        int most = BREATH * 20, a = AIR.getOrDefault(p.getUUID(), most);
        if (!under && a >= most) return;
        a = under ? a - 1 : Math.min(most, a + 8);
        if (a <= 0) { a = 0; if (p.tickCount % 20 == 0) p.hurtServer((ServerLevel) p.level(), p.damageSources().inWall(), 2); }
        AIR.put(p.getUUID(), a);
        p.setAirSupply(Math.round(a / (float) most * p.getMaxAirSupply()));
    }

    /** Out into another level, from the bottom of the deepest pit. */
    public static void out(ServerPlayer p, String level) {
        last = "out:" + level;
        net.lal.backrooms.LevelLinks.by(p, PITS.getOrDefault(level, PITS.get("level0")));
        p.fallDistance = 0;
        ServerLevel L0 = net.lal.backrooms.Level0Dimension.level(p.level().getServer());
        switch (level) {
            case "parking_lot" -> net.lal.backrooms.level1.Level1.enter(p);
            case "poolrooms" -> Poolrooms.enter(p);
            case "motion" -> Level94.enter(p);
            case "dreamworld" -> net.lal.backrooms.dreamworld.Dreamworld.enter(p);
            case "offices" -> Offices.enter(p, 0);
            case "liminal_home" -> net.lal.backrooms.home.HomeDoors.enter(p, 0, 0);
            case "fisher_mill" -> {
                var links = net.lal.backrooms.fisher_mill.FisherMillPortal.Links.get(p.level().getServer());
                if (links.count() == 0) { FunExits.out(p); return; }
                BlockPos in = links.inner(p.getRandom().nextInt(links.count())).east();
                BackroomsDims.send(p, net.lal.backrooms.fisher_mill.FisherMillPortal.millLevel(p.level().getServer()), in.getX() + .5, in.getY(), in.getZ() + .5, -90);
            }
            default -> FunExits.out(p);
        }
        p.removeAttached(FunDoors.CAME_FROM);
    }
}
