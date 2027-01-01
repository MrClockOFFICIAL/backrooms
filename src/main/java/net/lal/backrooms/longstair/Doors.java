package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.math.Transformation;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.camp.CampGear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Doors that aren't doors. They stand on landings, and there is no way in the world to tell anybody what they are but by looking: nothing shows under them, the
 * frame breathes, the handle is warm. Stand about in front of one and it opens by itself and pulls you in, unless you fight it. Behind one is one of three
 * places, and in each a way back to the step you left.
 */
public final class Doors {
    private Doors() {}

    private static final String TAG = "backrooms_stair_door";
    /** Where what's behind them is: far past the shafts, a strip of the world for each kind of place. */
    public static final int X = 24_000_000, STRIP = 8192, Y = 64;
    public static final int GLITCH = 0, WHITE = 1, BLACK = 2, CHAMBER = 3, OWN = 4;
    /** Ticks in front of one before it opens, and how long it pulls before it has you; and how often you have to hit it, or duck, to get loose. */
    public static final int WAIT = 120, PULL = 60, STRUGGLE = 8;

    /** Somebody behind a door. */
    public static final class Visit {
        public final int kind;
        final Num back;
        public final BlockPos mid;
        final LongOpenHashSet put = new LongOpenHashSet();
        public BlockPos exit;
        /** The door that's come in after you, in the chamber. */
        public BlockPos after;
        int age;
        double walked;
        Vec3 last;
        final boolean chased;

        Visit(int kind, Num back, BlockPos mid, boolean chased) { this.kind = kind; this.back = back; this.mid = mid; this.chased = chased; }
    }

    private static final class Held { BlockPos door; int wait, pull, fought; boolean crouched; }

    private static final Map<UUID, Visit> IN = new HashMap<>();
    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static final Map<BlockPos, Display.BlockDisplay> FRAMES = new HashMap<>();
    private static Display.BlockDisplay making;
    /** Test hooks: how many have gone through, been taken, got loose, and come back; the next place, if it's to be a particular one. */
    public static int through, seized, loose, returned;
    public static int next = -1;

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Doors::tick);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, e) -> !(LongStair.in(l) && place(at.getX(), at.getZ()) == OWN) || p.isCreative());       // (it isn't really theirs)
        ServerEntityEvents.ENTITY_LOAD.register((e, L) -> { if (e instanceof Display.BlockDisplay && e.entityTags().contains(TAG) && e != making && !FRAMES.containsValue(e)) e.discard(); });
    }

    static void clear() { IN.clear(); HELD.clear(); FRAMES.clear(); }

    public static Visit visit(ServerPlayer p) { return IN.get(p.getUUID()); }

    /** Whether somebody is behind a door. */
    public static boolean beyond(ServerPlayer p) { return LongStair.in(p.level()) && place(p.getX(), p.getZ()) >= 0; }

    /** Which of the places a spot is in, or -1 if none. */
    public static int place(double x, double z) {
        if (x < X - 2048) return -1;
        int k = (int) Math.floor(z / STRIP);
        return k >= 0 && k <= OWN ? k : -1;
    }

    /** What the generator puts there: only the empty places' floor, which has no end. */
    static BlockState ground(int x, int y, int z) {
        if (y != Y - 1) return null;
        int k = place(x, z);
        return k == WHITE ? RemainBlocks.NOTHING_WHITE.defaultBlockState() : k == BLACK ? RemainBlocks.NOTHING_BLACK.defaultBlockState() : null;
    }

    // ------------------------------------------------------------------ in front of one

    /** Its two blocks, facing a way. */
    static BlockState[] pair(Direction facing, int look) {
        BlockState s = RemainBlocks.DOOR.defaultBlockState().setValue(StairBlocks.Turned.FACING, facing).setValue(RemainBlocks.Door.LOOK, look);
        return new BlockState[]{s, s.setValue(RemainBlocks.Door.HIGH, true)};
    }

    private static void open(ServerLevel L, BlockPos at, boolean open) {
        for (BlockPos p : new BlockPos[]{at, at.above()}) if (L.getBlockState(p).is(RemainBlocks.DOOR)) L.setBlock(p, L.getBlockState(p).setValue(RemainBlocks.Door.OPEN, open), Block.UPDATE_CLIENTS);
    }

    private static void creak(ServerLevel L, BlockPos at, float pitch) { L.playSound(null, at, StairSounds.DOOR_CREAK, SoundSource.BLOCKS, 1.2f, .8f + pitch * .25f); }

    static void used(ServerLevel L, ServerPlayer p, BlockPos at) {
        if (p.isSpectator() || Ahead.waiting(p)) return;
        Visit v = IN.get(p.getUUID());
        if (v != null && at.equals(v.exit)) { creak(L, at, .9f); if (v.kind == OWN) wake(p); else home(p); return; }
        if (v != null && !at.equals(v.after)) return;
        if (v == null && beyond(p)) return;
        creak(L, at, .6f);
        in(L, p, at);
    }

    static void hit(ServerPlayer p) { Held h = HELD.get(p.getUUID()); if (h != null && h.pull > 0) h.fought++; }

    /** Every tick, for whoever is near one: how long they've stood there, and what it does about it. */
    private static void front(ServerLevel L, ServerPlayer p, BlockPos door) {
        Held h = HELD.computeIfAbsent(p.getUUID(), k -> new Held());
        Vec3 m = Vec3.atBottomCenterOf(door);
        double d = p.position().distanceTo(m);
        if (!door.equals(h.door)) { h.door = door; h.wait = 0; h.pull = 0; }
        if (h.pull > 0) {
            if (d > 4.5) { let(L, h); return; }                                         // (somebody or something has got them away)
            if (p.isCrouching() != h.crouched) { h.crouched = p.isCrouching(); h.fought++; }
            if (h.fought >= STRUGGLE) {
                loose++;
                let(L, h);
                h.wait = -100;
                p.push(p.position().subtract(m).multiply(1, 0, 1).normalize().scale(.6).add(0, .15, 0));
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
                return;
            }
            p.setDeltaMovement(m.subtract(p.position()).multiply(1, 0, 1).scale(.12).add(0, p.getDeltaMovement().y, 0));
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
            if (--h.pull <= 0) { let(L, h); seized++; in(L, p, door); }
            return;
        }
        h.wait = d < 2.4 ? h.wait + 1 : Math.min(h.wait, 0);
        if (h.wait == WAIT / 2 || h.wait == WAIT - 20) L.playSound(null, door, h.wait == WAIT / 2 ? StairSounds.DOOR_BREATH : StairSounds.DOOR_LATCH, SoundSource.BLOCKS, .8f, 1);
        if (h.wait >= WAIT) seize(L, p, h);
    }

    private static void seize(ServerLevel L, ServerPlayer p, Held h) {
        h.pull = PULL;
        h.fought = 0;
        h.wait = 0;
        h.crouched = p.isCrouching();
        open(L, h.door, true);
        creak(L, h.door, .5f);
    }

    private static void let(ServerLevel L, Held h) { h.pull = 0; h.wait = 0; open(L, h.door, false); L.playSound(null, h.door, StairSounds.DOOR_SHUT, SoundSource.BLOCKS, 1.2f, 1); }

    /** The frame of each door near anybody, which breathes: very slightly in, and out. */
    private static void breathe(ServerLevel L, Set<BlockPos> near) {
        near.removeIf(p -> !L.getBlockState(p).is(RemainBlocks.DOOR));                  // (somebody may have gone through one this very tick)
        for (Iterator<Map.Entry<BlockPos, Display.BlockDisplay>> i = FRAMES.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (near.contains(e.getKey()) && !e.getValue().isRemoved() && L.getBlockState(e.getKey()).is(RemainBlocks.DOOR)) continue;
            e.getValue().discard();
            i.remove();
        }
        for (BlockPos p : near) if (!FRAMES.containsKey(p)) {
            making = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, L);
            making.setPos(p.getX(), p.getY(), p.getZ());
            making.addTag(TAG);
            making.setBlockState(RemainBlocks.DOOR_FRAME.defaultBlockState().setValue(StairBlocks.Turned.FACING, L.getBlockState(p).getValue(StairBlocks.Turned.FACING)));
            making.setTransformation(grown(1));
            FRAMES.put(p, making);
            L.addFreshEntity(making);
            making = null;
        }
        long t = L.getGameTime();
        if (t % 40 == 0) for (var d : FRAMES.values()) {
            d.setTransformationInterpolationDelay(0);
            d.setTransformationInterpolationDuration(38);
            d.setTransformation(grown(t % 80 == 0 ? 1.035f : 1));
        }
    }

    private static Transformation grown(float s) { return new Transformation(new Vector3f(.5f - .5f * s, .5f * s, .5f - .5f * s), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf()); }

    // ------------------------------------------------------------------ through it

    /** Through a door: it's gone, and you're behind it. */
    private static void in(ServerLevel L, ServerPlayer p, BlockPos door) {
        Visit was = IN.get(p.getUUID());
        Num back = was != null ? was.back : Columns.number(p);
        if (back == null) return;
        if (was == null) Deco.gone(L, door);
        RandomSource r = p.getRandom();
        int kind = next >= 0 ? next : was != null ? GLITCH : new int[]{GLITCH, GLITCH, WHITE, BLACK, CHAMBER, CHAMBER}[r.nextInt(6)];
        next = -1;
        enter(L, p, kind, back);
    }

    public static void enter(ServerLevel L, ServerPlayer p, int kind, Num back) {
        BlockPos mid = new BlockPos(X + p.getRandom().nextInt(4000) * 1024, Y, kind * STRIP + STRIP / 2);
        Visit v = new Visit(kind, back, mid, p.getRandom().nextInt(3) == 0);
        Columns.Data d = Columns.Data.get(L);
        d.behind.put(p.getUUID(), back);
        d.setDirty();
        Ahead.when(p, L, Ahead.Area.around(mid.getX(), mid.getZ(), 40), () -> {
            end(L, IN.put(p.getUUID(), v));
            HELD.remove(p.getUUID());
            build(L, v, p.getRandom());
            if (kind == OWN) OwnPlace.build(L, p, v, p.getRandom(), (q, s) -> put(L, v, q, s));
            BackroomsDims.send(p, L, mid.getX() + .5, Y, mid.getZ() + .5, kind == OWN ? -90 : p.getRandom().nextFloat() * 360);    // [links: stays in the level]
            v.last = Vec3.atBottomCenterOf(mid);
            L.playSound(null, mid, StairSounds.DOOR_SHUT, SoundSource.BLOCKS, 1.6f, .9f);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false));
            through++;
        });
    }

    /** Back on the step you left, or as near as makes no difference. */
    public static void home(ServerPlayer p) {
        ServerLevel L = LongStair.level(p.level().getServer());
        Columns.Data d = Columns.Data.get(L);
        Num n = d.behind.getOrDefault(p.getUUID(), Num.ZERO.plus(80));
        Columns.go(p, n, q -> { d.behind.remove(q.getUUID()); d.setDirty(); end(L, IN.remove(q.getUUID())); q.resetFallDistance(); returned++; });
    }

    /** Out of the place made from your own world: you're only in Level 0. */
    private static void wake(ServerPlayer p) {
        ServerLevel L = (ServerLevel) p.level();
        Columns.Data.get(L).behind.remove(p.getUUID());
        Columns.Data.get(L).setDirty();
        end(L, IN.remove(p.getUUID()));
        returned++;
        Perils.wake(p);
    }

    /** What had been put there is taken away. */
    private static void end(ServerLevel L, Visit v) {
        if (v == null) return;
        for (long l : v.put) { BlockPos p = BlockPos.of(l); if (L.isLoaded(p)) L.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); }
        v.put.clear();
    }

    private static void put(ServerLevel L, Visit v, BlockPos p, BlockState s) {
        L.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        v.put.add(p.asLong());
    }

    private static void door(ServerLevel L, Visit v, BlockPos p, Direction f, int look) { BlockState[] s = pair(f, look); put(L, v, p, s[0]); put(L, v, p.above(), s[1]); }

    // ------------------------------------------------------------------ the places

    /** Tiles of the glitched floor each way from the middle, and how wide one is. */
    private static final int TILES = 6, TILE = 3;

    private static void build(ServerLevel L, Visit v, RandomSource r) {
        if (v.kind == GLITCH) {
            double a = r.nextDouble() * Math.PI * 2;
            v.exit = v.mid.offset((int) Math.round(Math.cos(a) * 5) * TILE, 0, (int) Math.round(Math.sin(a) * 5) * TILE);
            for (int i = -TILES; i <= TILES; i++) for (int j = -TILES; j <= TILES; j++) tile(L, v, i, j, state(v, i, j, L.getGameTime()));
            for (int k = 0; k < 26; k++) {                                              // pieces of it hanging about overhead, and underneath
                BlockPos p = v.mid.offset(r.nextInt(45) - 22, (r.nextBoolean() ? 6 : -14) + r.nextInt(8), r.nextInt(45) - 22);
                BlockState s = RemainBlocks.WRONG.defaultBlockState().setValue(RemainBlocks.KIND, r.nextInt(4));
                for (int q = 0, n = 1 + r.nextInt(5); q < n; q++) put(L, v, p.relative(Direction.Axis.VALUES[k % 3], q), s);
            }
            door(L, v, v.exit, Direction.from2DDataValue(r.nextInt(4)), r.nextInt(4));
        }
        if (v.kind == CHAMBER) chamber(L, v, r);
    }

    /** What a tile of the glitched floor is at a time: -1 not there, 4 about to go, otherwise what it looks like. The one you come in on and the one with the door stay. */
    private static int state(Visit v, int i, int j, long time) {
        long h = new Num(0, i * 31L + j * 1009L + v.mid.getX()).hash(7, 9);
        int look = (int) Math.floorMod(h >> 9, 4);
        boolean stays = Math.abs(i) + Math.abs(j) <= 1 || v.exit.equals(v.mid.offset(i * TILE, 0, j * TILE)) || Math.floorMod(h, 5) == 0;
        if (stays) return look;
        if (Math.floorMod(h, 9) == 1) return -1;
        int t = (int) Math.floorMod(time + (h >> 20 & 127), 128);
        return t < 80 ? look : t < 98 ? 4 : -1;
    }

    private static void tile(ServerLevel L, Visit v, int i, int j, int is) {
        BlockState s = is < 0 ? Blocks.AIR.defaultBlockState() : RemainBlocks.WRONG.defaultBlockState().setValue(RemainBlocks.KIND, is);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) put(L, v, v.mid.offset(i * TILE + a, -1, j * TILE + b), s);
    }

    /** Half the chamber's length and width, and its height. */
    private static final int LONG = 6, WIDE = 4, TALL = 4;

    private static void chamber(ServerLevel L, Visit v, RandomSource r) {
        BlockPos m = v.mid;
        for (int x = -LONG - 1; x <= LONG + 1; x++) for (int z = -WIDE - 1; z <= WIDE + 1; z++) for (int y = -1; y <= TALL; y++) {
            boolean edge = Math.abs(x) > LONG || Math.abs(z) > WIDE;
            if (edge || y < 0 || y == TALL) put(L, v, m.offset(x, y, z), (y < 0 ? StairBlocks.FLOOR : y == TALL ? StairBlocks.CEILING : r.nextInt(3) == 0 ? StairBlocks.WALL_STAINED : StairBlocks.WALL).defaultBlockState());
        }
        BlockPos w = wallSpot(m, r);                                                    // the way back: a stretch of wall with a seam round it
        put(L, v, w, RemainBlocks.LOOSE.defaultBlockState());
        put(L, v, w.above(), RemainBlocks.LOOSE.defaultBlockState().setValue(RemainBlocks.Loose.HIGH, true));
        v.exit = w;
        for (int i = 0, n = 6 + r.nextInt(4); i < n; i++) {                             // sitting along the walls
            BlockPos s = wallSpot(m, r);
            Direction in = inward(m, s);
            BlockPos at = s.relative(in);
            if (at.distManhattan(m) > 2 && !s.equals(w) && L.getBlockState(at).isAir()) put(L, v, at, facing(RemainBlocks.BONES_SIT, in));
        }
        Block[] floor = {RemainBlocks.BONES_LIE, RemainBlocks.BONES_LIE, RemainBlocks.ASH, RemainBlocks.ASH, RemainBlocks.ASH, RemainBlocks.ASH, RemainBlocks.PACK, RemainBlocks.PACK, RemainBlocks.PACK, RemainBlocks.ROPE, RemainBlocks.GEAR, RemainBlocks.DRONE, CampGear.CAMP_LANTERN};
        for (Block b : floor) for (int t = 0; t < 20; t++) {
            BlockPos at = m.offset(r.nextInt(2 * LONG + 1) - LONG, 0, r.nextInt(2 * WIDE + 1) - WIDE);
            if (at.distManhattan(m) < 2 || !L.getBlockState(at).isAir()) continue;
            put(L, v, at, b == CampGear.CAMP_LANTERN ? b.defaultBlockState() : facing(b, Direction.from2DDataValue(r.nextInt(4))));
            break;
        }
    }

    static BlockState facing(Block b, Direction d) { return b.defaultBlockState().setValue(StairBlocks.Turned.FACING, d); }

    private static BlockPos wallSpot(BlockPos m, RandomSource r) {
        int side = r.nextInt(4), x = r.nextInt(2 * LONG - 1) - LONG + 1, z = r.nextInt(2 * WIDE - 1) - WIDE + 1;
        return switch (side) { case 0 -> m.offset(x, 0, -WIDE - 1); case 1 -> m.offset(x, 0, WIDE + 1); case 2 -> m.offset(-LONG - 1, 0, z); default -> m.offset(LONG + 1, 0, z); };
    }

    private static Direction inward(BlockPos m, BlockPos w) {
        int x = w.getX() - m.getX(), z = w.getZ() - m.getZ();
        return x < -LONG ? Direction.EAST : x > LONG ? Direction.WEST : z < 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Pushed the loose stretch of wall. */
    static void loose(ServerPlayer p) {
        Visit v = IN.get(p.getUUID());
        if (v == null || v.kind != CHAMBER || Ahead.waiting(p)) return;
        p.level().playSound(null, v.exit, StairSounds.GRIND, SoundSource.BLOCKS, 1.4f, 1.1f);
        home(p);
    }

    // ------------------------------------------------------------------ every tick

    private static void tick(MinecraftServer s) {
        ServerLevel L = LongStair.level(s);
        if (L == null) return;
        IN.entrySet().removeIf(e -> {
            ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
            if (p != null && beyond(p) && p.isAlive()) return false;
            if (p != null && Ahead.waiting(p)) return false;
            end(L, e.getValue());
            return true;
        });
        Set<BlockPos> near = new HashSet<>();
        Columns.Data d = Columns.Data.get(L);
        for (ServerPlayer p : new ArrayList<>(L.players())) {
            List<BlockPos> doors = new ArrayList<>();
            boolean free = p.isCreative() || p.isSpectator() || !p.isAlive() || Ahead.waiting(p);
            if (beyond(p)) {
                Visit v = IN.get(p.getUUID());
                if (v == null) { if (!Ahead.waiting(p)) { if (place(p.getX(), p.getZ()) == OWN) wake(p); else home(p); } continue; }            // (the game was closed meanwhile)
                inside(L, p, v, free);
                if (v.exit != null) near.add(v.exit);
                if (v.after != null) { near.add(v.after); doors.add(v.after); }
            } else {
                Columns.Column c = Columns.of(p);
                if (c != null && Columns.near(c, p)) c.deco.doors(L, p.getY(), doors);
                near.addAll(doors);
            }
            near.removeIf(q -> !L.isLoaded(q) || !L.getBlockState(q).is(RemainBlocks.DOOR));
            BlockPos at = null;
            if (!free) for (BlockPos q : doors) if (near.contains(q) && q.distToCenterSqr(p.position()) < 36) at = q;
            if (at != null) front(L, p, at);
            else HELD.remove(p.getUUID());
        }
        breathe(L, near);
    }

    private static void inside(ServerLevel L, ServerPlayer p, Visit v, boolean free) {
        v.age++;
        RandomSource r = p.getRandom();
        if (v.kind == GLITCH) {
            long t = L.getGameTime();
            for (int i = -TILES; i <= TILES; i++) for (int j = -TILES; j <= TILES; j++) { int now = state(v, i, j, t); if (now != state(v, i, j, t - 1)) tile(L, v, i, j, now); }
            if (!free && v.age > 60 && v.age % 60 == 0) p.hurtServer(L, L.damageSources().magic(), 1);
            if (v.age % 34 == 0) L.playSound(null, p.blockPosition(), StairSounds.TORN, SoundSource.AMBIENT, .8f, .6f + r.nextFloat() * .9f);
            if (p.getY() < Y - 20) {
                p.resetFallDistance();
                p.setDeltaMovement(Vec3.ZERO);
                p.teleportTo(v.mid.getX() + .5, Y, v.mid.getZ() + .5);    // [links: stays in the level]
                if (!free) p.hurtServer(L, L.damageSources().magic(), 4);
            }
        } else if (v.kind == CHAMBER) after(L, p, v, r);
        else if (v.kind == OWN) { if (p.getY() < Y - 24) { p.resetFallDistance(); p.setDeltaMovement(Vec3.ZERO); p.teleportTo(v.mid.getX() + .5, Y, v.mid.getZ() + .5); } }    // [links: stays in the level]
        else {
            // nothing, and more of it: once you've walked far enough there's a door ahead of you
            Vec3 by = p.position().subtract(v.last).multiply(1, 0, 1);
            if (v.age % 10 != 0) return;
            v.last = p.position();
            v.walked += Math.min(8, by.length());
            boolean lost = v.exit != null && v.exit.distToCenterSqr(p.position()) > 60 * 60;
            if (v.exit == null && v.walked < 70 + Math.floorMod(v.mid.getX() / 1024, 5) * 15 || v.exit != null && !lost || by.length() < .5) return;
            Vec3 to = p.position().add(by.normalize().scale(28)).add(r.nextInt(13) - 6, 0, r.nextInt(13) - 6);
            BlockPos at = BlockPos.containing(to.x, Y, to.z);
            if (!L.isLoaded(at)) return;
            if (v.exit != null) { end(L, v); }
            v.exit = at;
            door(L, v, at, Direction.getApproximateNearest(-by.x, 0, -by.z), r.nextInt(4));
        }
    }

    /** One time in three the door you came by comes in too. It never moves while you're looking at it. */
    private static void after(ServerLevel L, ServerPlayer p, Visit v, RandomSource r) {
        if (!v.chased || v.age < 500 || v.age % 50 != 0) return;
        if (v.after != null) {
            Vec3 to = Vec3.atCenterOf(v.after).subtract(p.getEyePosition());
            if (to.normalize().dot(p.getViewVector(1)) > .35 || HELD.get(p.getUUID()) instanceof Held h && h.pull > 0) return;
        }
        BlockPos best = null;
        double least = v.after == null ? 0 : v.after.distToCenterSqr(p.position());
        for (int i = 0; i < 40; i++) {
            BlockPos q = v.after == null ? v.mid.offset(r.nextInt(2 * LONG + 1) - LONG, 0, r.nextInt(2 * WIDE + 1) - WIDE) : v.after.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
            if (Math.abs(q.getX() - v.mid.getX()) > LONG || Math.abs(q.getZ() - v.mid.getZ()) > WIDE || !L.getBlockState(q).isAir() || !L.getBlockState(q.above()).isAir()) continue;
            double d = q.distToCenterSqr(p.position());
            if (d < 1.7 * 1.7 || v.after == null && Vec3.atCenterOf(q).subtract(p.getEyePosition()).normalize().dot(p.getViewVector(1)) > .2) continue;
            if (v.after == null ? d > least : d < least) { best = q; least = d; }
        }
        if (best == null) return;
        if (v.after != null) for (BlockPos q : new BlockPos[]{v.after, v.after.above()}) L.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        v.after = best;
        door(L, v, best, Direction.getApproximateNearest(p.getX() - best.getX() - .5, 0, p.getZ() - best.getZ() - .5), Math.floorMod(v.mid.getX() / 1024, 4));
        creak(L, best, .5f);
    }
}
