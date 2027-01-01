package net.lal.backrooms.achieve;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Strata;
import net.lal.backrooms.UpperFloors;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownWorks;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillAreas;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.level0.SupplyShelfBlock;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.MotionCastle;
import net.lal.backrooms.level94.MotionPlan;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.Perils;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pools.Floors;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.vitals.Vitals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Twice a second, for each player in the backrooms: how long they've been, how far they've walked, and where they are. Everything else is told to {@link Feats} by what does it. */
final class Rounds {
    private Rounds() {}

    static final int EVERY = 10;
    /** On foot, nobody goes further than this between two rounds: any more and they were carried or sent. */
    private static final double STRIDE = 6;
    static final int DAY = 24000, MINUTE = 1200;

    /** What's only for now, and never kept. */
    private static final class Now {
        ResourceKey<Level> dim;
        Vec3 at;
        String level;
        int homeFloor = Integer.MIN_VALUE, tower;
        Num step;
        BlockPos dark, landmark;
        long darkFor;
        double toLandmark;
        boolean pools;
    }
    private static final Map<UUID, Now> NOW = new HashMap<>();

    static void clear() { NOW.clear(); }
    static void gone(ServerPlayer p) { NOW.remove(p.getUUID()); }

    /** They've turned the lights off here. */
    static void dark(ServerPlayer p, BlockPos at) { Now n = NOW.computeIfAbsent(p.getUUID(), k -> new Now()); n.dark = at; n.darkFor = 0; }

    static void go(ServerPlayer p, int ticks) {
        ServerLevel L = p.level();
        if (!BackroomsDims.isBackrooms(L) || !p.isAlive() || !Feats.counts(p)) { NOW.remove(p.getUUID()); return; }
        Now n = NOW.computeIfAbsent(p.getUUID(), k -> new Now());
        Tally t = Tally.of(p);
        Vec3 at = p.position();
        double went = n.at == null || n.dim != L.dimension() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying() ? 0 : Math.hypot(at.x - n.at.x, at.z - n.at.z);
        boolean foot = n.at != null && n.dim == L.dimension() && !p.isPassenger() && !p.getAbilities().flying && at.distanceTo(n.at) <= STRIDE;
        if (!foot) went = 0;
        n.at = at;
        n.dim = L.dimension();

        String level = level(L, at.y);
        if (!level.equals("level0")) n.pools = false;
        else if (p.tickCount % 40 < EVERY) n.pools = Sanity.place(L, p) == Sanity.Place.POOLROOMS;
        if (n.pools) level = "poolrooms";                                                               // (the pools there are right under some of Level 0)
        if (!level.equals(n.level) && !level.equals("under")) {
            n.level = level;
            Feats.fire(Feats.ENTERED_LEVEL, p, level);
            Sets.found(p, "levels", level);
            if (BackroomsDims.SECRET.contains(level)) { Feats.fire(Feats.HAPPENED, p, "secret_level"); Sets.found(p, "secret_levels", level); }
        }
        if (!level.equals("level0")) t.clear("visit.level0_walked");
        if (ticks > 0) {
            Feats.fire(Feats.COUNTED, p, "visit_ticks", t.add("visit.ticks", ticks));
            Feats.fire(Feats.COUNTED, p, "ticks", t.add("ticks", ticks));
            if (t.has("trip.ticks")) t.add("trip.ticks", ticks);
        }
        body(p, t, ticks);
        if (p.tickCount % 40 < EVERY) for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            String tape = Cassettes.rare(p.getInventory().getItem(i));
            if (tape != null) { Feats.fire(Feats.FOUND_TAPE, p, tape); Sets.found(p, "tapes", tape); }
        }

        if (level.equals("level0")) level0(L, p, n, t, at, went, ticks);
        else if (L.dimension() == Level1.KEY) level1(L, p, n, t, went, ticks);
        else if (L.dimension() == Poolrooms.KEY) {
            if (Poolrooms.isStack(L, PoolBuilder.cellOf(p.getBlockX()), PoolBuilder.cellOf(p.getBlockZ()))) { int c = Poolrooms.stack(L).count; if (Floors.at(c, at.y) == Floors.stack(c).length - 1) place(p, "pools_deepest"); }
        } else if (L.dimension() == BackroomsDims.FISHER_MILL) mill(L, p, n, foot);
        else if (L.dimension() == Home.KEY) {
            int f = Home.floorAt(at.y);
            if (foot && f == n.homeFloor + 1) Feats.count(p, "flights", 1);
            n.homeFloor = f;
        } else if (L.dimension() == LongStair.KEY) stairs(p, n, t, foot);
        else if (L.dimension() == Level94.KEY) { if (at.y >= MotionCastle.TOP - 2 && Math.hypot(at.x - MotionPlan.CASTLE_X, at.z - MotionPlan.CASTLE_Z) < MotionPlan.CONE_TOP_R + 2) place(p, "castle"); }
        else if (L.dimension() == Dreamworld.KEY) { int a = DreamLayout.areaOf(at.x, at.z); if (a >= DreamLayout.FIRST) Sets.found(p, "dream_places", DreamLayout.IDS[a]); }
        else if (PipeDreams.in(L)) { if (Maze.depthAt(p.getBlockY()) == Maze.DEPTHS - 1) place(p, "pipes_deepest"); }
        else if (L.dimension() == ClockDimension.KEY && at.y < TownPlan.Y - 4) {
            BlockPos b = TownWorks.deep(TownPlan.of(L), 0), s = TownWorks.deep(TownPlan.of(L), 1);
            if (b != null && at.y < TownWorks.BUNKER + 6 && at.y >= TownWorks.BUNKER - 1 && Math.abs(at.x - b.getX()) < 15 && Math.abs(at.z - b.getZ()) < 14) place(p, "bunker");
            if (s != null && at.y < TownWorks.TUNNEL + 2 && at.y >= TownWorks.TUNNEL - 1 && Math.abs(at.x - s.getX()) < 5 && Math.abs(at.z - s.getZ()) < 5) place(p, "shed");
        }
        if (L.dimension() == BackroomsDims.LEVEL0) { int s = Strata.of(L, at.y); if (s == Strata.BASEMENT) place(p, "basement"); else if (s == Strata.WATER) place(p, "water_damage"); }
    }

    private static void place(ServerPlayer p, String where) { Feats.fire(Feats.REACHED_PLACE, p, where); }

    /** Which level they're in; the Office Floors and the Abandoned Studio count as their own, though they're in Level 0's. */
    static String level(ServerLevel L, double y) {
        if (L.dimension() != BackroomsDims.LEVEL0) return BackroomsDims.id(L.dimension());
        return switch (Strata.of(L, y)) { case Strata.STUDIO -> "studio"; case Strata.OFFICES -> "offices"; case Strata.LEVEL0 -> "level0"; default -> "under"; };
    }

    private static void body(ServerPlayer p, Tally t, int ticks) {
        float mind = Sanity.get(p), thirst = Thirst.get(p);
        boolean spent = Vitals.exhausted(p);
        if (mind < 25) Feats.fire(Feats.SANITY_CHANGED, p, "below_25");
        if (mind <= 10) t.set("life.low", 1);
        else if (mind >= 75 && t.has("life.low")) { t.clear("life.low"); Feats.fire(Feats.SANITY_CHANGED, p, "back_to_75"); }
        if (spent) Feats.fire(Feats.VITAL_CHANGED, p, "exhausted");
        if (thirst <= 0) t.add("life.dry", ticks);
        else if (thirst > 25 && t.has("life.dry")) { if (t.get("life.dry") >= MINUTE) Feats.fire(Feats.VITAL_CHANGED, p, "on_empty"); t.clear("life.dry"); }
        if (mind <= .5f && thirst <= .5f && spent) Feats.fire(Feats.VITAL_CHANGED, p, "all_gone");
    }

    private static void level0(ServerLevel L, ServerPlayer p, Now n, Tally t, Vec3 at, double went, int ticks) {
        Feats.fire(Feats.COUNTED, p, "level0_ticks", t.add("level0.ticks", ticks));
        if (went > 0) {                                                                                 // (kept in hundredths of a block)
            long h = Math.round(went * 100);
            Feats.fire(Feats.COUNTED, p, "level0_walked", t.add("level0.walked", h) / 100);
            Feats.fire(Feats.COUNTED, p, "level0_walked_visit", t.add("visit.level0_walked", h) / 100);
        }
        BackroomsTiles tiles = BackroomsTiles.get(L);
        int tx = Math.floorDiv(p.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getBlockZ(), BackroomsGenerator.TILE);
        Integer f = tiles.floorY(tx, tz);
        if (f != null) { int k = UpperFloors.indexAt(tiles, tx, tz, f, at.y); if (k >= 1) place(p, "upstairs"); if (k == UpperFloors.TOP) place(p, "upstairs_top"); }
        if (n.dark != null) {
            if (!n.dark.closerToCenterThan(at, 14)) n.dark = null;
            else if (net.lal.backrooms.lights.Lights.at(L, BlockPos.containing(p.getEyePosition())) <= 7) { if ((n.darkFor += ticks) >= MINUTE) { Feats.fire(Feats.HAPPENED, p, "lights_out"); n.dark = null; } }
        }
        if (p.tickCount % 40 < EVERY) {                                                                 // shelving three high: only the big ones have it
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                boolean tall = true;
                for (int dy = 0; dy < 3 && tall; dy++) tall = L.getBlockState(q.set(p.getBlockX() + dx, p.getBlockY() + dy, p.getBlockZ() + dz)).is(SupplyShelfBlock.SHELF);
                if (tall) { place(p, "stockroom"); return; }
            }
        }
    }

    private static void level1(ServerLevel L, ServerPlayer p, Now n, Tally t, double went, int ticks) {
        if (Level1.inCorridors(p)) {
            place(p, "corridors");
            Feats.fire(Feats.COUNTED, p, "corridor_ticks", t.add("visit.corridors", ticks));
            t.clear("visit.overtime");
            n.landmark = null;
            return;
        }
        t.clear("visit.corridors");
        int s = Level1.sector(L, p.getBlockX(), p.getBlockZ());
        if (s == 3) { place(p, "ouroboros"); Feats.fire(Feats.COUNTED, p, "overtime_ticks", t.add("visit.overtime", ticks)); } else t.clear("visit.overtime");
        if (s == 4) place(p, "fabled");
        if (Halls.floorOf(p.getY() + .5) == Halls.TOP) place(p, "floor_a");
        Bases.Base b = Bases.in(p);
        if (b != null) {
            Sets.found(p, "settlements", Bases.NAMES[b.group()]);
            if (t.all("cloths." + b.group()).size() >= 3) Feats.fire(Feats.HAPPENED, p, "followed_the_cloth");
        }
        for (String c : t.all("visit.crates_gone")) {                                                    // one they opened, and it isn't there any more
            BlockPos q = BlockPos.of(Long.parseLong(c));
            if (q.closerToCenterThan(p.position(), 7) && L.getBlockState(q).isAir()) { Feats.fire(Feats.HAPPENED, p, "crate_gone"); break; }
        }
        // a landmark kept in view
        if (n.landmark != null) n.toLandmark += went;
        if (p.tickCount % 100 >= EVERY) return;
        if (n.landmark != null && inView(L, p, n.landmark)) { Feats.fire(Feats.COUNTED, p, "landmark_blocks", (long) n.toLandmark); return; }
        n.landmark = null;
        n.toLandmark = 0;
        int ri = Math.floorDiv(p.getBlockX(), Halls.SIZE), rj = Math.floorDiv(p.getBlockZ(), Halls.SIZE), y = Halls.floorY(Halls.floorOf(p.getY() + .5));
        double least = 1e9;
        for (int i = ri - 1; i <= ri + 1; i++) for (int j = rj - 1; j <= rj + 1; j++) {
            var g = Level1.builder(L).halls.ready(i * 3, j * 3);
            if (g != null) for (String k : List.of("coloured", "table")) for (BlockPos q : g.marks.getOrDefault(k, List.of())) {
                double d = q.distSqr(p.blockPosition());
                if (q.getY() == y && d < least && inView(L, p, q)) { least = d; n.landmark = q; }
            }
        }
    }

    private static boolean inView(ServerLevel L, ServerPlayer p, BlockPos b) {
        Vec3 eye = p.getEyePosition(), to = Vec3.atCenterOf(b).add(0, 1, 0);
        double d = to.distanceTo(eye);
        if (d > 200 || to.subtract(eye).scale(1 / Math.max(.01, d)).dot(p.getViewVector(1)) < .5) return false;
        BlockHitResult h = L.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        return h.getType() == HitResult.Type.MISS || h.getLocation().distanceTo(to) < 2.5;
    }

    private static void mill(ServerLevel L, ServerPlayer p, Now n, boolean foot) {
        BlockPos o = FisherMills.get(L).origin(p.blockPosition());
        if (o == null) { n.tower = 0; return; }
        int x = p.getBlockX() - o.getX(), z = p.getBlockZ() - o.getZ(), f = Math.floorDiv(p.getBlockY() - o.getY(), MillLayout.FH) + 1;
        if (f < 1 && p.tickCount % 40 < EVERY && Sanity.place(L, p) == Sanity.Place.DEN) place(p, "den");
        if (f == MillLayout.FLOORS && FisherMills.get(L).inRoom(p.blockPosition())) place(p, "mill_top");
        boolean lift = L.getBlockState(p.blockPosition()).getBlock() instanceof MillAreas.Lift;
        if (!foot || lift || f < 1) n.tower = 0;
        else if (f == 1) n.tower = 1;
        else if (n.tower > 0 && f == n.tower + 1) { if (++n.tower == 10) Feats.fire(Feats.HAPPENED, p, "up_the_tower"); }
        if (f == 1 && p.pick(6, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) {
            BlockState s = L.getBlockState(h.getBlockPos());
            if (s.is(MillBlocks.SIGNS) && s.getValue(MillBlocks.SIGN) == MillBlocks.PLATE) Feats.fire(Feats.HAPPENED, p, "brass_plate");
        }
    }

    private static void stairs(ServerPlayer p, Now n, Tally t, boolean foot) {
        Num k = Columns.number(p);
        long d = k == null || n.step == null ? 0 : k.minus(n.step);
        n.step = k;
        if (d == 0 || !foot || Math.abs(d) > 14 || Perils.inLift(p)) return;
        if (d > 0) Feats.fire(Feats.STAIRCASE, p, "climbed", t.add("stairs.up", d));
        long now = t.add("visit.stairs", d), lo = Math.min(t.get("visit.stairs_lo"), now), hi = Math.max(t.get("visit.stairs_hi"), now);
        t.set("visit.stairs_lo", lo);
        t.set("visit.stairs_hi", hi);
        Feats.fire(Feats.STAIRCASE, p, "turns", (hi - lo) / LongStair.TURN);
    }
}
