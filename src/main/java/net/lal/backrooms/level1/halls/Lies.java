package net.lal.backrooms.level1.halls;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Level1;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * When the Halls' distances lie, and to whom ({@link Drift} is how). Somebody walking is moved every few minutes, forward or back or across, and rarer as the hours
 * they've been here add up; but then now and then twice as far. Nothing tells them.
 */
public final class Lies {
    private Lies() {}

    /** How long somebody's been in the Halls in all, in ticks. Kept when they die. */
    public static final AttachmentType<Integer> HERE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "halls_time"), b -> b.initializer(() -> 0).persistent(Codec.INT).copyOnDeath());
    /** Between telling their game where they may be moved to and moving them, at least (ticks): it has to have those places drawn; and they're told again that often. After so long without, it starts again. */
    private static final int TOLD = 40, STALE = 140;

    private static final class Mind {
        long due = -1, told, again;
        java.util.List<int[]> to;
        Vec3 was = Vec3.ZERO;
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();
    /** Test hooks: how many of each there've been. */
    public static int moves, doubles;
    /** Test hook: when it isn't null, why each try came to nothing. */
    public static Map<String, Integer> why;
    private static void not(String s) { if (why != null) why.merge(s, 1, Integer::sum); }

    public static void init() {}
    public static void forget() { MINDS.clear(); }

    /** How long till the next, in ticks, for somebody who's been here so long. */
    public static long wait(HallsConfig c, int here, RandomSource r) {
        double often = Math.max(c.trickNever, 1 - .5 * here / (c.trickHalfHours * 72_000));
        return often <= 0 ? Long.MAX_VALUE / 4 : (long) ((c.trickLeast + r.nextDouble() * (c.trickMost - c.trickLeast)) * 1200 / often);
    }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (now % 10 != 3) return;
        HallsConfig c = HallsConfig.get();
        for (ServerPlayer p : L.players()) {
            if (Level1.inCorridors(p)) continue;
            int here = p.getAttachedOrCreate(HERE);
            p.setAttached(HERE, here + 10);
            if (!c.trick || p.isSpectator()) continue;
            Mind m = MINDS.computeIfAbsent(p.getUUID(), q -> new Mind());
            Vec3 at = p.position();
            double went = at.subtract(m.was).horizontalDistance();
            m.was = at;
            if (m.due < 0 || m.due - now > 40 * wait(c, here, RandomSource.create(1))) m.due = now + wait(c, here, L.getRandom());
            if (went < 1 || went > 12) { m.to = null; if (went < 1) m.due += 10; not("standing still"); continue; }                       // (only walking counts)
            if (now < m.due) { not("not yet"); continue; }
            if (!may(L, p)) { not("not here"); continue; }
            if (m.to != null && now - m.again > STALE) m.to = null;
            if (m.to == null) {
                int by = c.trickDouble > 0 && here > c.trickHalfHours * 72_000 && L.getRandom().nextInt(c.trickDouble) == 0 ? 2 : 1;
                m.to = new java.util.ArrayList<>();
                for (int[] w : Drift.WAYS) m.to.add(new int[]{w[0] * by, w[1] * by});
                java.util.Collections.shuffle(m.to, new java.util.Random(L.getRandom().nextLong()));
                m.told = now;
                m.again = 0;
            }
            if (now - m.again >= TOLD) { m.again = now; for (int[] d : m.to) if (lands(L, p, d)) ServerPlayNetworking.send(p, new Drift.Soon(d[0], 0, d[1])); }
            if (now - m.told < TOLD) { not("just told"); continue; }
            for (int[] d : m.to) if (!lands(L, p, d)) not("another sector, or nothing there"); else if (!Drift.shift(p, d[0], d[1])) not(Drift.why.replaceAll("-?[0-9]+", "#")); else {
                moves++;
                if (Math.abs(d[0]) > Drift.STEP_X || Math.abs(d[1]) > Drift.STEP_Z) doubles++;
                m.was = p.position();
                m.to = null;
                m.due = now + wait(c, here, L.getRandom());
                break;
            }
        }
    }

    /** Never riding, falling, or on a stair or a ramp. */
    private static boolean may(ServerLevel L, ServerPlayer p) {
        if (p.isPassenger() || p.isVehicle() || !p.onGround() || p.getAbilities().flying || p.containerMenu != p.inventoryMenu || Level1.blackout() || Bases.in(p) != null) return false;
        BlockPos at = p.blockPosition();
        if (Math.abs(p.getY() - Halls.floorY(Halls.floorOf(p.getY() + .5))) > .1) return false;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 0, 2))) { BlockState s = L.getBlockState(q); if (s.is(HallBlocks.STAIRS) || s.is(HallBlocks.RAMP) || s.is(HallBlocks.PUSH_DOOR)) return false; }
        return Level1.hall(L, at);
    }

    /** The same sector there, and the Halls too. */
    private static boolean lands(ServerLevel L, ServerPlayer p, int[] d) {
        BlockPos to = p.blockPosition().offset(d[0], 0, d[1]);
        return L.isLoaded(to) && Level1.hall(L, to) && Level1.sector(L, to.getX(), to.getZ()) == Level1.sector(L, p.getBlockX(), p.getBlockZ());
    }
}
