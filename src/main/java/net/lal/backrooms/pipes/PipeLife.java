package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Entities;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Who's in Pipe Dreams: Momo and the Smilers, and nobody else, ever. What she does here that she can't do elsewhere; and the crawl hole to the Fisher Mill. */
public final class PipeLife {
    private PipeLife() {}

    /** Test hooks. */
    public static volatile boolean noSmilers;
    public static int smilers, ahead, knocks, lampsOut, valvesTurned, steps;

    static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (now % 40 == 0 && !noSmilers) smilers(L);
        if (now % 10 == 0) for (MomoEntity m : new ArrayList<>(L.getEntities(MomoEntities.MOMO, e -> e.isAlive()))) momo(L, m, now);
        ANSWERS.removeIf(a -> {
            if (now < a.when) return false;
            if (a.pitch == 0) L.playSound(null, a.at.x, a.at.y, a.at.z, net.minecraft.world.level.block.SoundType.STONE.getStepSound(), SoundSource.PLAYERS, .3f, 1);
            else if (now - a.when < 100) L.playSound(null, a.at.x, a.at.y, a.at.z, PipeSounds.KNOCK, SoundSource.AMBIENT, 1.4f, a.pitch);
            return true;
        });
    }

    // ------------------------------------------------------------------ the Smilers

    /** Room for one, no light at all, and somewhere it could walk away from: in a tunnel, not in a room, a shaft or the water. */
    public static boolean spawnable(ServerLevel L, BlockPos at) {
        if (!Level1.spawnable(L, at)) return false;
        Maze.Plan p = Maze.at(L.getSeed(), at.getX(), at.getZ(), Maze.depthAt(at.getY()));
        int c = p.at(at.getX(), at.getZ());
        if (c == 0 || p.kindOf(c) == Maze.Kind.GARAGE || p.kindOf(c) == Maze.Kind.SQUEEZE) return false;          // (too low for it)
        return L.getFluidState(at).isEmpty() && L.getFluidState(at.below()).isEmpty();
    }

    private static void smilers(ServerLevel L) {
        RandomSource r = L.getRandom();
        PipeConfig c = PipeConfig.get();
        List<? extends SmilerEntity> all = L.getEntities(Level1Entities.SMILER, e -> e.isAlive());
        for (SmilerEntity s : all) if (L.getNearestPlayer(s, 80) == null) s.discard();
        if (all.size() >= Level1.MAX_SMILERS) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            if (r.nextDouble() >= (Dangers.out(L, p.blockPosition()) ? c.smilersInCut : c.smilers)) continue;
            if (L.getEntitiesOfClass(SmilerEntity.class, p.getBoundingBox().inflate(48, 8, 48)).size() >= Level1.MAX_SMILERS_NEAR) continue;
            int y = Maze.floorY(Maze.depthAt(p.getBlockY()));
            for (int t = 0; t < 24; t++) {
                double a = r.nextDouble() * Math.PI * 2, d = 14 + r.nextDouble() * 16;
                BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * d, y, p.getZ() + Math.sin(a) * d);
                if (!spawnable(L, at)) continue;
                SmilerEntity s = Level1Entities.SMILER.create(L, EntitySpawnReason.NATURAL);
                if (s == null) return;
                s.snapTo(at.getX() + .5, y, at.getZ() + .5, (float) (Math.toDegrees(Math.atan2(p.getZ() - at.getZ(), p.getX() - at.getX())) - 90), 0);
                L.addFreshEntity(s);
                smilers++;
                break;
            }
        }
    }

    // ------------------------------------------------------------------ Momo

    private static final Map<UUID, long[]> NEXT = new HashMap<>();                                             // when she may next: get ahead, knock, put something out
    private static final Map<UUID, Vec3> WAS = new HashMap<>();
    private static final Map<UUID, Integer> STEPS = new HashMap<>();                                          // how many half-seconds you have been walking (negative: had been, and have just stopped)

    private record Answer(Vec3 at, long when, float pitch) {}

    private static final List<Answer> ANSWERS = new ArrayList<>();

    static void clear() { NEXT.clear(); WAS.clear(); STEPS.clear(); ANSWERS.clear(); }

    private static void momo(ServerLevel L, MomoEntity m, long now) {
        ServerPlayer p = m.targetPlayer();
        if (p == null || p.level() != L) return;
        RandomSource r = L.getRandom();
        long[] next = NEXT.computeIfAbsent(m.getUUID(), k -> new long[]{now + 300 + r.nextInt(500), now + 160 + r.nextInt(500), now + 200 + r.nextInt(400)});
        Vec3 was = WAS.put(m.getUUID(), p.position());
        if (m.brainState() != MomoState.STALKING) return;                                                      // (standing far off she only stands, and a hunt is a hunt)
        if (was != null && STEPS.merge(m.getUUID(), p.position().distanceToSqr(was) > .6 ? 1 : 0, (a, b) -> b == 0 ? -a : Math.max(a, 0) + 1) < -4) {   // you walked for a while, and stopped: a few of your steps don't
            STEPS.put(m.getUUID(), 0);
            if (r.nextInt(3) == 0) {
                Vec3 back = p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
                for (int k = 0; k < 2 + r.nextInt(2); k++) ANSWERS.add(new Answer(back.add(p.position().subtract(back).scale(.12 * k)), now + 9 + 8L * k, 0));
                steps++;
            }
        }
        if (now >= next[0]) next[0] = now + (ahead(L, m, p, was) ? 900 + r.nextInt(900) : 60);
        if (now >= next[1]) { knock(L, m, p); next[1] = now + 500 + r.nextInt(1100); }
        if (now >= next[2]) next[2] = now + (behind(L, p) ? 300 + r.nextInt(700) : 60);
    }

    /** Through the loops: she's gone from behind you, and round a corner further on, the way you're walking. Only while nobody can see her go. */
    public static boolean ahead(ServerLevel L, MomoEntity m, ServerPlayer p, Vec3 was) {
        if (was == null || m.isInAnyonesView()) return false;
        Vec3 way = p.position().subtract(was).multiply(1, 0, 1);
        if (way.lengthSqr() < .6) return false;                                                               // (ten ticks: standing still, there's no ahead)
        way = way.normalize();
        Vec3 from = p.position().add(way.scale(24));
        for (int t = 0; t < 4; t++) {
            BlockPos at = LurkPointFinder.find(L, p, from, 0, 11, LurkPointFinder.Visibility.HIDDEN, null, L.getRandom());
            if (at == null || at.getY() != Maze.floorY(Maze.depthAt(p.getBlockY())) || inRoom(L, at)) continue;
            Vec3 v = Vec3.atBottomCenterOf(at);
            if (v.distanceTo(p.position()) < 14 || v.subtract(p.position()).normalize().dot(way) < .6 || PlayerObservation.couldSee(p, v.add(0, 1.35, 0), 64)) continue;
            m.relocate(v);
            ahead++;
            return true;
        }
        return false;
    }

    private static boolean inRoom(ServerLevel L, BlockPos at) { return Maze.at(L.getSeed(), at.getX(), at.getZ(), Maze.depthAt(at.getY())).at(at.getX(), at.getZ()) == 0; }

    /** A knock on a pipe where she is, and a while later the same knock from your other side. */
    public static void knock(ServerLevel L, MomoEntity m, ServerPlayer p) {
        Vec3 a = m.position().add(0, 1.4, 0), b = p.position().scale(2).subtract(a).add(0, 2.8, 0);
        float pitch = .9f + L.getRandom().nextFloat() * .2f;
        L.playSound(null, a.x, a.y, a.z, PipeSounds.KNOCK, SoundSource.AMBIENT, 1.4f, pitch);
        ANSWERS.add(new Answer(new Vec3(b.x, a.y, b.z), L.getGameTime() + 50 + L.getRandom().nextInt(50), pitch));
        knocks++;
    }

    /** Behind you, a lamp goes out, or a valve turns. Never where you could see it happen. */
    public static boolean behind(ServerLevel L, ServerPlayer p) {
        RandomSource r = L.getRandom();
        Maze.Plan plan = Maze.at(L.getSeed(), p.getBlockX(), p.getBlockZ(), Maze.depthAt(p.getBlockY()));
        Dangers.Things t = Dangers.things(plan);
        List<BlockPos> near = new ArrayList<>(r.nextInt(3) == 0 ? t.valves() : t.lamps());
        java.util.Collections.shuffle(near, new java.util.Random(r.nextLong()));
        for (BlockPos q : near) {
            Vec3 v = Vec3.atCenterOf(q);
            double d = v.distanceTo(p.position());
            if (d < 6 || d > 22 || !L.isLoaded(q) || PlayerObservation.viewDot(p, v) > 0) continue;
            BlockState s = L.getBlockState(q);
            if (s.is(PipeBlocks.VALVE)) { Fittings.turn(L, q); valvesTurned++; return true; }
            if (!Dangers.isLamp(s) || !s.getValue(PipeBlocks.LIT)) continue;
            Dangers.light(L, q, false, true);
            lampsOut++;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the way to the Fisher Mill

    /** Through the crawl hole at the end of the old pipes: out on the ground floor of a mill that's there already, or of a new one if there's none. It doesn't lead back. */
    public static boolean crawl(ServerLevel L, ServerPlayer p, BlockPos hole) {
        FisherMillPortal.Links links = FisherMillPortal.Links.get(L.getServer());
        int i = links.outer(PipeDreams.KEY, hole);
        if (i < 0 && links.count() > 0) i = Maze.dice(links.count(), L.getSeed(), hole.asLong(), 110);
        if (i < 0) {
            if (FisherMillPortal.build(L, hole, Direction.NORTH, L.getRandom()) == null) return false;
            i = links.outer(PipeDreams.KEY, hole);
        }
        ServerLevel to = FisherMillPortal.millLevel(L.getServer());
        if (i < 0 || to == null) return false;
        BlockPos at = links.inner(i).relative(Direction.EAST);
        net.lal.backrooms.LevelLinks.by(p, FisherMillPortal.PIPE_HOLE);
        FisherMillPortal.through(L, p, hole, to, at, Direction.EAST);
        return true;
    }

    /** What the crawl hole is called when nothing is said about it: it's the mill's own. */
    static BlockState hole(Direction f) { return BackroomsMod.FISHER_MILL_CRAWL_HOLE.defaultBlockState().setValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.FACING, f); }
}
