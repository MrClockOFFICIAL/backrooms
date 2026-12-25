package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Who is in which of the Studio's rooms, and what they very rarely see there. The brief: two sightings, neither of which hurts, chases or explains itself. In a carpet room
 * somebody stands by the wall reading a sheet of paper, until you look away, come close or leave. In a room with a ring of speakers somebody in black goes slowly round on
 * hands and knees, until you look straight at them or step into the ring. And in a mirror wall there may be somebody behind you, who is not there when you turn round.
 */
public final class StudioVisitors {
    private StudioVisitors() {}

    /** When (by the clock on the wall) a player last saw the one with the paper. */
    public static final AttachmentType<Long> STILL_SEEN = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_still_seen"), b -> b.persistent(Codec.LONG).copyOnDeath());

    /** How near you can come, how far off they must be to begin with, and the ring of speakers you must not step into. */
    static final double NEAR = 6, BEGIN = 7.5, RING = 4.2;
    private static final float BUMP = -3;

    private static final class Visit {
        StudioRender.Room room;
        /** The room before, and when it was left: straight back in is not another visit. */
        StudioRender.Room last;
        long left = -10_000, came;
        /** Somebody is to be here, once there is a moment to appear in; or -1. */
        int due = -1;
        Sighting now;
        StudioNet.Here told;
        int tears;
        /** The panes of a mirror that show somebody, to this player only. */
        /** The Rigging they are up in, when they last left one, and whether somebody is to be under it. */
        StudioRender loft;
        long down = -10_000;
        boolean under;
        List<BlockPos> panes = List.of();
        Vec3 pane;
        long paneTill;
    }

    private static final class Sighting {
        StudioFigure who;
        StudioRender.Room room;
        Vec3 middle;
        boolean seen;
        int looked, away;
        long born;
        double turn;
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    /** Test hooks: make the next visit's figure sure (its kind), or the next look into a mirror; and how many there have been, how each went. */
    public static volatile int force = -1;
    public static volatile boolean forceMirror;
    public static volatile int stillShown, crouchingShown, mirrorShown, lookingShown;
    public static volatile String went = "", why = "";

    static void clear() {
        VISITS.clear();
        force = -1;
        forceMirror = false;
    }

    /** Test hook, and for the sound: the figure standing for a player, or null. */
    public static StudioFigure figure(ServerPlayer p) {
        Visit v = VISITS.get(p.getUUID());
        return v == null || v.now == null ? null : v.now.who;
    }

    static void tick(ServerLevel L) {
        VISITS.entrySet().removeIf(e -> {
            if (L.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer p && p.level() == L) return false;
            if (e.getValue().now != null) e.getValue().now.who.discard();
            return true;
        });
        for (ServerPlayer p : L.players()) {
            boolean here = Studio.in(L, p.getY()) && Math.abs(p.getX()) < 100_000;
            Visit v = VISITS.get(p.getUUID());
            if (!here && v == null) continue;
            if (v == null) VISITS.put(p.getUUID(), v = new Visit());
            if (p.tickCount % 5 == 0) where(L, p, v, here);
            if (!here) {
                VISITS.remove(p.getUUID());
                if (v.now != null) end(L, v, "left");
                continue;
            }
            if (v.now != null) keep(L, p, v);
            else if (v.due >= 0 && p.tickCount % 5 == 0) appear(L, p, v);
            else if (v.under && v.loft != null && p.tickCount % 5 == 0) lookUp(L, p, v);
            if (v.pane != null || p.tickCount % 20 == 0) mirror(L, p, v);
        }
    }

    // ------------------------------------------------------------------ where you are

    private static void where(ServerLevel L, ServerPlayer p, Visit v, boolean here) {
        BlockPos at = p.blockPosition();
        StudioRender.Room q = here ? StudioRegions.room(L, at) : null;
        if (q != v.room) {
            long now = L.getGameTime();
            boolean again = q != null && q == v.last && now - v.left < 1200;
            if (v.now != null) end(L, v, "left");
            v.due = -1;
            if (v.room != null) { v.last = v.room; v.left = now; }
            v.room = q;
            v.came = now;
            if (q != null && !again && !p.isSpectator()) enter(L, p, v, q);
        }
        StudioRender up = here && q == null ? loft(L, p) : null;
        if (up != null && v.loft != null && up.level == v.loft.level && up.maze.rx == v.loft.maze.rx && up.maze.rz == v.loft.maze.rz) v.loft = up;      // (the same one, worked out again)
        if (up != v.loft) {
            if (v.loft != null) { v.down = L.getGameTime(); if (v.now != null && v.now.who.kind() == StudioFigure.LOOKING) end(L, v, "left"); }
            v.loft = up;
            int n = StudioConfig.get().lookingUp;
            boolean told = force == StudioFigure.LOOKING;
            v.under = up != null && !p.isSpectator() && (told || L.getGameTime() - v.down > 1200 && n > 0 && p.getRandom().nextInt(n) == 0);
            if (v.under && told) force = -1;
        }
        int kind = StudioNet.NONE, flags = 0;
        if (q != null) {
            StudioRender R = StudioRegions.at(L, at);
            kind = q.s.kind.ordinal();
            if (!StudioLights.lit(L, R, q)) flags |= StudioNet.DARK;
            if (v.now != null && v.now.who.kind() == StudioFigure.CROUCHING) flags |= StudioNet.HUSH;
        } else if (here) {
            int i = Math.floorDiv(at.getX(), StudioBuilder.CELL), j = Math.floorDiv(at.getZ(), StudioBuilder.CELL);
            int level = StudioLevels.of(p.getY());
            if (up != null) kind = StudioNet.RIGGING;
            else if (Studio.Data.get(L).has(level, i, j) && !StudioRegions.old(L, at)) kind = StudioNet.HALL;
        }
        if (here && StudioLevels.of(p.getY()) == StudioLevels.BOTTOM) flags |= StudioNet.DEEP;
        StudioNet.Here h = new StudioNet.Here(kind, flags, v.tears);
        if (!h.equals(v.told)) {
            v.told = h;
            ServerPlayNetworking.send(p, h);
        }
    }

    /** The Rigging a player is up in, or null. */
    static StudioRender loft(ServerLevel L, ServerPlayer p) {
        int level = StudioLevels.of(p.getY());
        if (p.getY() < StudioLevels.floor(level) + StudioRender.LOFT_FLOOR || p.getY() > StudioLevels.floor(level) + StudioRender.LOFT) return null;
        if (!Studio.Data.get(L).has(level, Math.floorDiv(p.getBlockX(), StudioBuilder.CELL), Math.floorDiv(p.getBlockZ(), StudioBuilder.CELL))) return null;
        StudioRender R = StudioRegions.at(L, p.blockPosition());
        return R.rig != null && R.rig.in(Math.floorMod(p.getBlockX(), StudioRender.S), Math.floorMod(p.getBlockZ(), StudioRender.S)) ? R : null;
    }

    private static void enter(ServerLevel L, ServerPlayer p, Visit v, StudioRender.Room q) {
        Long last = p.getAttached(STILL_SEEN);
        boolean rested = last == null || System.currentTimeMillis() - last >= StudioConfig.get().stillFigureMinutes * 60_000L;
        v.due = force >= 0 && force == (q.s.kind == Kind.CARPET ? StudioFigure.STILL : q.s.kind == Kind.VHS ? StudioFigure.CROUCHING : -2) ? force : roll(q.s.kind, rested, p.getRandom());
        if (v.due == StudioFigure.CROUCHING && !L.getEntitiesOfClass(net.lal.backrooms.stilllife.StillLifeEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(24, 6, 24), e -> StudioRegions.room(L, e.blockPosition()) == q).isEmpty()) v.due = -1;      // somebody else is in here
        if (v.due >= 0) force = -1;
    }

    /** Who is to be in a room somebody has just come into: nearly always nobody (-1). */
    public static int roll(Kind k, boolean rested, RandomSource r) {
        StudioConfig c = StudioConfig.get();
        if (k == Kind.CARPET && c.stillFigure && rested && c.stillFigureOdds > 0 && r.nextInt(c.stillFigureOdds) == 0) return StudioFigure.STILL;
        if (k == Kind.VHS && c.vhsEffect && c.crouchingFigure && c.crouchingFigureOdds > 0 && r.nextInt(c.crouchingFigureOdds) == 0) return StudioFigure.CROUCHING;
        return -1;
    }

    // ------------------------------------------------------------------ somebody

    /** How squarely a player looks at a point: 1 straight at it. */
    private static double facing(ServerPlayer p, Vec3 at) {
        return at.subtract(p.getEyePosition()).normalize().dot(p.getLookAngle());
    }

    private static boolean clear(ServerLevel L, ServerPlayer p, Vec3 at) {
        return L.clip(new ClipContext(p.getEyePosition(), at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    /** They are never seen to appear: it waits for a moment when nobody in the room is looking that way. */
    private static void appear(ServerLevel L, ServerPlayer p, Visit v) {
        StudioRender R = StudioRegions.at(L, p.blockPosition());
        StudioRender.Room q = v.room;
        Vec3 at = null;
        float yaw = 0;
        Vec3 middle = Vec3.atBottomCenterOf(StudioRegions.world(R, new BlockPos(q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2)));
        if (v.due == StudioFigure.STILL) {
            List<int[]> spots = new ArrayList<>();
            for (Direction f : Direction.Plane.HORIZONTAL) {
                boolean alongX = f.getAxis() == Direction.Axis.Z;
                for (int k = 1; k < (alongX ? q.w : q.d) - 1; k++) {
                    int x = alongX ? q.x0 + k : f == Direction.EAST ? q.x0 : q.x0 + q.w - 1, z = alongX ? f == Direction.SOUTH ? q.z0 : q.z0 + q.d - 1 : q.z0 + k;
                    spots.add(new int[]{x, z, f.get2DDataValue()});
                }
            }
            Collections.shuffle(spots, new java.util.Random(p.getRandom().nextLong()));
            int[] no = new int[5];
            double best = 9;
            for (int[] c : spots) {
                Direction f = Direction.from2DDataValue(c[2]);
                BlockPos b = StudioRegions.world(R, new BlockPos(c[0], q.base + 1, c[1])), back = b.relative(f.getOpposite());
                if (!L.getBlockState(b).isAir() || !L.getBlockState(b.above()).isAir() || !L.getBlockState(b.below()).is(StudioBlocks.CARPET)) { no[0]++; continue; }
                if (!L.getBlockState(back).isSolidRender() || !L.getBlockState(back.above()).isSolidRender()) { no[1]++; continue; }
                Vec3 t = Vec3.atBottomCenterOf(b).subtract(f.getStepX() * 0.12, 0, f.getStepZ() * 0.12);
                if (t.distanceTo(p.position()) < BEGIN) { no[2]++; continue; }
                if (!unwatched(L, q, t.add(0, 1.2, 0), 0.45)) { no[3]++; continue; }
                if (!clear(L, p, t.add(0, 1.4, 0))) { no[4]++; continue; }
                Direction along = p.getRandom().nextBoolean() ? f.getClockWise() : f.getCounterClockWise();
                double head = Math.abs(p.position().subtract(t).normalize().dot(new Vec3(along.getStepX(), 0, along.getStepZ())));      // along the wall: 0 is quite side-on to whoever is looking
                if (head >= best) continue;
                best = head;
                at = t;
                yaw = along.toYRot();
                if (head < 0.4) break;
            }
            why = q.w + " x " + q.d + ", not clear " + no[0] + ", no wall " + no[1] + ", near " + no[2] + ", watched " + no[3] + ", hidden " + no[4];
        } else if (L.getGameTime() - v.came > 45 && p.position().distanceTo(middle) > RING + 1) {          // (only once the tape look is all there)
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            Vec3 t = middle.add(Math.cos(a) * 2.4, 0, Math.sin(a) * 2.4);
            if (unwatched(L, q, t.add(0, 0.5, 0), 0.72)) at = t;
        }
        if (at == null) return;
        StudioFigure e = StudioFigure.TYPE.create(L, EntitySpawnReason.EVENT);
        if (e == null) return;
        Sighting s = new Sighting();
        s.who = e;
        s.room = q;
        s.middle = middle;
        s.born = L.getGameTime();
        s.turn = Math.atan2(at.z - middle.z, at.x - middle.x);
        e.kind(v.due);
        e.kept = s.born;
        e.snapTo(at.x, at.y, at.z, yaw, 0);
        L.addFreshEntity(e);
        v.now = s;
        v.due = -1;
        if (e.kind() == StudioFigure.STILL) stillShown++; else crouchingShown++;
    }

    /** Somebody in a room below, black and thin, looking straight up at you. They are never seen to come. */
    private static void lookUp(ServerLevel L, ServerPlayer p, Visit v) {
        StudioRender R = v.loft;
        if (R.rig == null || R.rig.under.isEmpty()) return;
        int[] no = new int[4];
        for (int t = 0; t < 60; t++) {
            StudioRender.Room q = R.rig.under.get(p.getRandom().nextInt(R.rig.under.size()));
            BlockPos b = StudioRegions.world(R, new BlockPos(q.x0 + 1 + p.getRandom().nextInt(q.w - 2), q.base + 1, q.z0 + 1 + p.getRandom().nextInt(q.d - 2)));
            if (!L.getBlockState(b).isAir() || !L.getBlockState(b.above()).isAir() || !L.getBlockState(b.above(2)).isAir() || !L.getBlockState(b.below()).isSolidRender()) { no[0]++; continue; }
            Vec3 at = Vec3.atBottomCenterOf(b), head = at.add(0, 2, 0);
            if (head.distanceTo(p.getEyePosition()) > 40) { no[1]++; continue; }
            if (!unwatched(L, q, head, 0.62)) { no[2]++; continue; }
            if (!clear(L, p, head)) { no[3]++; continue; }
            StudioFigure e = StudioFigure.TYPE.create(L, EntitySpawnReason.EVENT);
            if (e == null) return;
            Sighting s = new Sighting();
            s.who = e;
            s.room = q;
            s.middle = at;
            s.born = L.getGameTime();
            e.kind(StudioFigure.LOOKING);
            e.kept = s.born;
            e.snapTo(at.x, at.y, at.z, 0, 0);
            stare(e, p);
            L.addFreshEntity(e);
            v.now = s;
            v.under = false;
            lookingShown++;
            return;
        }
        why = "no floor " + no[0] + ", far " + no[1] + ", watched " + no[2] + ", hidden " + no[3];
    }

    private static void stare(StudioFigure e, ServerPlayer p) {
        Vec3 d = p.getEyePosition().subtract(e.position().add(0, 2, 0));
        e.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        e.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    private static boolean unwatched(ServerLevel L, StudioRender.Room q, Vec3 at, double cone) {
        for (ServerPlayer o : L.players()) if (o.position().distanceTo(at) < 48 && facing(o, at) > cone && !o.isSpectator()) return false;
        return true;
    }

    private static void keep(ServerLevel L, ServerPlayer p, Visit v) {
        Sighting s = v.now;
        StudioFigure e = s.who;
        long age = L.getGameTime() - s.born;
        if (e.isRemoved()) { v.now = null; return; }
        e.kept = L.getGameTime();
        if (e.kind() == StudioFigure.LOOKING) {
            Vec3 t = e.position().add(0, 1.8, 0);
            for (ServerPlayer o : L.players()) if (o.position().distanceTo(e.position()) < NEAR && !o.isSpectator()) { end(L, v, "near"); return; }
            stare(e, p);
            if (facing(p, t) > 0.6 && clear(L, p, t)) {
                if (!s.seen) { s.seen = true; scare(p); }
                s.away = 0;
            } else if (s.seen && facing(p, t) < 0.4 && ++s.away >= 5) end(L, v, "looked away");
            else if (age > 2400) end(L, v, "never seen");
            return;
        }
        if (e.kind() == StudioFigure.STILL) {
            Vec3 t = e.position().add(0, 1.3, 0);
            for (ServerPlayer o : L.players()) if (o.position().distanceTo(e.position()) < NEAR && !o.isSpectator()) { end(L, v, "near"); return; }
            boolean see = facing(p, t) > 0.6 && clear(L, p, t);
            if (see) {
                if (!s.seen) {
                    s.seen = true;
                    p.setAttached(STILL_SEEN, System.currentTimeMillis());
                    scare(p);
                }
                s.away = 0;
            } else if (s.seen && facing(p, t) < 0.3 && ++s.away >= 5) end(L, v, "looked away");
            else if (age > 3600) end(L, v, "never seen");
            return;
        }
        // on hands and knees, a little and then a stop, round among the speakers
        double go = Math.max(0, Math.sin(age * 0.07)) * 0.03;
        s.turn += go / 2.4;
        Vec3 to = s.middle.add(Math.cos(s.turn) * 2.4, 0, Math.sin(s.turn) * 2.4);
        e.snapTo(to.x, to.y, to.z, (float) Math.toDegrees(s.turn), 0);
        Vec3 t = to.add(0, 0.5, 0);
        for (ServerPlayer o : L.players()) {
            if (o.isSpectator() || o.position().distanceTo(s.middle) > 40) continue;
            if (o.position().subtract(s.middle).horizontalDistance() < RING) { end(L, v, "into the ring"); return; }
        }
        boolean see = facing(p, t) > 0.6 && clear(L, p, t);
        if (see && !s.seen) { s.seen = true; scare(p); }
        if (see && facing(p, t) > 0.965) { if (++s.looked > 14) end(L, v, "looked at"); }
        else if (s.looked > 0 && age % 2 == 0) s.looked--;
        if (v.now != null && age > 2400) end(L, v, "in time");
    }

    private static void end(ServerLevel L, Visit v, String how) {
        Sighting s = v.now;
        v.now = null;
        went = how;
        StudioFigure e = s.who;
        BlockPos at = e.blockPosition();
        if (e.kind() == StudioFigure.CROUCHING) v.tears++;                                            // (the client is told with its next look round, within a quarter of a second)
        else if (e.kind() == StudioFigure.STILL && s.seen && L.getRandom().nextInt(2) == 0 && L.getBlockState(at).isAir() && L.getBlockState(at.below()).isSolidRender())
            L.setBlock(at, StudioProps.state("paper", Direction.from2DDataValue(L.getRandom().nextInt(4)), 0), 3);
        e.discard();
    }

    /** The picture tears, once, for somebody in a tape room. */
    public static void tear(ServerPlayer p) {
        Visit v = VISITS.get(p.getUUID());
        if (v != null) v.tears++;
    }

    private static void scare(ServerPlayer p) {
        if (!p.isCreative() && !p.isSpectator()) Sanity.add(p, BUMP);
    }

    // ------------------------------------------------------------------ behind you

    /** Only the one who looks is shown it: the panes are changed on their screen, never in the world. */
    private static void mirror(ServerLevel L, ServerPlayer p, Visit v) {
        if (v.pane != null) {
            if (facing(p, v.pane) > 0.55 && p.getEyePosition().distanceTo(v.pane) > 2.5 && L.getGameTime() < v.paneTill) return;
            for (BlockPos b : v.panes) p.connection.send(new ClientboundBlockUpdatePacket(L, b));
            v.panes = List.of();
            v.pane = null;
            return;
        }
        if (!forceMirror && (v.room == null || p.getRandom().nextDouble() >= StudioConfig.get().mirrorFigure)) return;
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = L.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(18)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        BlockState s = L.getBlockState(hit.getBlockPos());
        if (hit.getType() != HitResult.Type.BLOCK || !s.is(StudioProps.MIRROR) || hit.getLocation().distanceTo(eye) < 4) return;
        Direction f = s.getValue(StudioBlocks.Facing.FACING), right = f.getCounterClockWise();
        BlockPos first = hit.getBlockPos().above(s.getValue(StudioProps.Mirror.ROW));
        if (s.getValue(StudioProps.Mirror.SECOND)) first = first.relative(right.getOpposite());
        List<BlockPos> panes = new ArrayList<>();
        for (int half = 0; half < 2; half++) for (int y = 0; y < 4; y++) {
            BlockPos b = first.relative(right, half).below(y);
            if (!L.getBlockState(b).is(StudioProps.MIRROR)) return;
            panes.add(b);
        }
        forceMirror = false;
        for (BlockPos b : panes) p.connection.send(new ClientboundBlockUpdatePacket(b, L.getBlockState(b).setValue(StudioProps.Mirror.FIGURE, true)));
        v.panes = panes;
        v.pane = Vec3.atCenterOf(first.below()).add(right.getStepX() * 0.5, 0, right.getStepZ() * 0.5);
        v.paneTill = L.getGameTime() + 120;
        mirrorShown++;
        scare(p);
    }
}
