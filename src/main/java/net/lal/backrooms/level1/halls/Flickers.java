package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The small, frequent ones: a few tubes near you stutter, go out for some seconds, and stutter back. What lives in the dark has that long; and there may be a crate, after. */
public final class Flickers {
    private Flickers() {}

    /** A few lights going out together: each a block or a few, and when each is out for good (till {@code back}). */
    private static final class Patch {
        final UUID who;
        final List<List<BlockPos>> lamps;
        final int[] out, in;
        final long from, back;
        final BlockPos mid;
        boolean tried;

        Patch(UUID who, List<List<BlockPos>> lamps, BlockPos mid, long now, int dark, RandomSource r) {
            this.who = who; this.lamps = lamps; this.mid = mid; from = now; back = now + 40 + dark;
            out = new int[lamps.size()]; in = new int[lamps.size()];
            for (int i = 0; i < out.length; i++) { out[i] = 12 + r.nextInt(28); in[i] = r.nextInt(24); }
        }
    }

    private static final List<Patch> NOW = new ArrayList<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    /** Test hook: how many there've been, and how many brought a Smiler or a crate. */
    public static int count, smilers, crates;

    /** Whether any are out just now. */
    public static boolean any() { return !NOW.isEmpty(); }

    public static void tick(ServerLevel L, boolean events) {
        long now = L.getGameTime();
        RandomSource r = L.getRandom();
        HallsConfig cfg = HallsConfig.get();
        for (var it = NOW.iterator(); it.hasNext(); ) if (step(L, it.next(), now, r)) it.remove();
        if (!events || now % 20 != 9 || cfg.flickerMost <= 0 || net.lal.backrooms.panel.PanelConfig.steady()) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || Level1.inCorridors(p)) continue;
            int lo = cfg.flickerLeast * 20, span = Math.max(1, (cfg.flickerMost - cfg.flickerLeast) * 20);
            long next = NEXT.computeIfAbsent(p.getUUID(), q -> now + lo + r.nextInt(span));
            if (next - now > lo + span) NEXT.put(p.getUUID(), next = now + lo + r.nextInt(span));                  // (another world's clock)
            if (now < next || Level1.blackout()) continue;
            NEXT.put(p.getUUID(), now + lo + r.nextInt(span));
            start(L, p);
        }
    }

    /** Some of the lights near somebody, on their floor, begin to go. False: there are none lit. */
    public static boolean start(ServerLevel L, ServerPlayer p) {
        RandomSource r = L.getRandom();
        List<List<BlockPos>> all = lit(L, p.blockPosition(), 26);
        if (all.isEmpty()) return false;
        List<BlockPos> first = all.get(r.nextInt(all.size()));
        BlockPos mid = first.getFirst();
        all.sort(Comparator.comparingDouble(l -> l.getFirst().distSqr(mid)));
        List<List<BlockPos>> some = new ArrayList<>(all.subList(0, Math.min(all.size(), 3 + r.nextInt(6))));
        NOW.add(new Patch(p.getUUID(), some, mid, L.getGameTime(), 80 + r.nextInt(121), r));
        L.playSound(null, mid, net.lal.backrooms.level1.Level1Sounds.FLICKER, SoundSource.AMBIENT, .8f, .95f + r.nextFloat() * .1f);
        count++;
        return true;
    }

    /** The lit lights round a place on its floor, each with all its blocks (a tube's two or three high, a batten's two long). */
    private static List<List<BlockPos>> lit(ServerLevel L, BlockPos at, int reach) {
        int f = Halls.floorOf(at.getY() + .5), y = Halls.floorY(f);
        Set<BlockPos> left = new HashSet<>();
        for (BlockPos q : Level1.lamps(L, at, reach)) if (q.getY() >= y && q.getY() < y + Halls.STOREY && L.isLoaded(q)) {
            BlockState s = L.getBlockState(q);
            if (Level1.isLight(s) && s.getValue(Level1Blocks.Tube.LIT)) left.add(q.immutable());
        }
        List<List<BlockPos>> out = new ArrayList<>();
        while (!left.isEmpty()) {
            List<BlockPos> one = new ArrayList<>(List.of(left.iterator().next()));
            left.remove(one.getFirst());
            for (int i = 0; i < one.size(); i++) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (left.remove(one.get(i).relative(d))) one.add(one.get(i).relative(d));
            out.add(one);
        }
        out.sort(Comparator.comparingLong(l -> l.stream().mapToLong(BlockPos::asLong).min().getAsLong()));
        return out;
    }

    /** One tick of one. True: it's over. */
    private static boolean step(ServerLevel L, Patch a, long now, RandomSource r) {
        boolean over = now >= a.back + 24;
        for (int i = 0; i < a.out.length; i++) {
            long on = now - a.from, back = now - a.back;
            boolean lit = over || back >= a.in[i] || (back >= 0 || on < a.out[i]) && (r.nextInt(4) != 0 ? was(L, a, i) : r.nextBoolean());
            set(L, a.lamps.get(i), lit);
        }
        if (now == a.from + 60 && !a.tried) {
            a.tried = true;
            if (r.nextDouble() < HallsConfig.get().flickerSmiler) for (int t = 0; t < 40; t++) {
                BlockPos q = new BlockPos(a.mid.getX() + r.nextInt(17) - 8, Halls.floorY(Halls.floorOf(a.mid.getY() + .5)), a.mid.getZ() + r.nextInt(17) - 8);
                if (L.getNearestPlayer(q.getX() + .5, q.getY(), q.getZ() + .5, 8, false) != null || !Level1.smiler(L, q)) continue;
                smilers++;
                break;
            }
        }
        if (over && L.getServer().getPlayerList().getPlayer(a.who) instanceof ServerPlayer p && p.level() == L && !Level1.inCorridors(p) && !Crates.paused && r.nextDouble() < HallsConfig.get().crateAfterFlicker && Crates.come(L, p) != null) crates++;
        return over;
    }

    private static boolean was(ServerLevel L, Patch a, int i) {
        BlockPos q = a.lamps.get(i).getFirst();
        BlockState s = L.isLoaded(q) ? L.getBlockState(q) : null;
        return s != null && Level1.isLight(s) && s.getValue(Level1Blocks.Tube.LIT);
    }

    private static void set(ServerLevel L, List<BlockPos> l, boolean lit) {
        for (BlockPos q : l) {
            if (!L.isLoaded(q)) { if (lit) Level1.relightLater(q); continue; }
            BlockState s = L.getBlockState(q);
            if (Level1.isLight(s) && s.getValue(Level1Blocks.Tube.LIT) != lit) L.setBlock(q, s.setValue(Level1Blocks.Tube.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    /** Every light that's out is lit again now: before a blackout, or when the game's stopping. */
    public static void end(ServerLevel L) {
        for (Patch a : NOW) for (List<BlockPos> l : a.lamps) set(L, l, true);
        NOW.clear();
    }

    public static void forget() { NOW.clear(); NEXT.clear(); }
}
