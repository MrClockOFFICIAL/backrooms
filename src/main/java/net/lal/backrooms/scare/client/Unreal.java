package net.lal.backrooms.scare.client;

import java.util.List;
import java.util.UUID;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Strata;
import net.lal.backrooms.bacteria.BacteriaSounds;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.WallflowerSounds;
import net.lal.backrooms.fisher_mill.BlobSounds;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunSounds;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.Oosna;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Sounds;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Sounds;
import net.lal.backrooms.lodger.LodgerEntity;
import net.lal.backrooms.lodger.LodgerSounds;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.scare.JumpscarePayload;
import net.lal.backrooms.scare.ScareConfig;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillLifeSounds;
import net.lal.backrooms.stilllife.StillSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a failing mind sees, under {@link #THRESHOLD} sanity: something that isn't there. It's in the room like the real ones, but only you see it, nothing can touch it and it
 * touches nothing. Mostly a glimpse of someone at the edge of the picture; sometimes steps, and a breath, and if you turn round, a face; now and then the whole thing, the
 * same grab as a real one, and then the empty room. Never the whole thing twice running. Mostly Momo; sometimes what hunts on that level.
 */
public final class Unreal {
    public static final float THRESHOLD = 25;
    public enum Kind { GLIMPSE, BEHIND, TURN }

    /** Of ten, how many are Momo; of the ones that aren't the whole thing, how many are only a glimpse. */
    private static final float MOMO = .7f, GLIMPSES = 2 / 3f;
    /** The three steps, the breath after them, and how long you have to turn round (ms); and how long it's there if you do. */
    private static final int STEP = 430, BREATH = 3 * STEP + 250, TURNS = 1000, FACE = 130;

    /** Test hooks: none at all; the waits this many times shorter; how many there have been, and the last one. */
    public static volatile boolean paused;
    public static volatile int hurry = 1, shown;
    public static volatile Kind last;
    public static volatile String lastWho = "";

    private static int wait = -1, done;
    private static boolean turned;
    private static Kind now;
    private static Who who;
    private static Entity ghost;
    private static boolean seen, aside;
    private static long began, sawAt;
    private static int lasts;
    private static float breathYaw;

    private Unreal() {}

    /** One that can be seen where it isn't: its steps, and its breath. */
    private record Who(String type, int variant, SoundEvent step, SoundEvent breath) {}

    private static Who momo() { return new Who("momo", 0, MomoSounds.FOOTSTEP, MomoSounds.WHISPER); }

    /** What hunts on this level. Where nothing does, it's Momo. */
    private static List<Who> hunters(Level l, double y) {
        Who still = new Who("still_life", 0, StillLifeSounds.STEP, StillLifeSounds.CLOTHES), lodger = new Who("lodger", 0, LodgerSounds.SCRAPE, LodgerSounds.BREATH);
        if (l.dimension() == net.lal.backrooms.BackroomsDims.LEVEL0) return switch (Strata.of(l, y)) {
            case Strata.LEVEL0 -> List.of(new Who("bacteria", 0, BacteriaSounds.STEP, BacteriaSounds.AMBIENT), lodger);
            case Strata.STUDIO -> List.of(still);
            case Strata.OFFICES -> List.of(still, lodger);
            default -> List.of();
        };
        if (l.dimension() == net.lal.backrooms.BackroomsDims.FISHER_MILL) return List.of(new Who("slime_walker", 0, BlobSounds.WALKER_STEP, BlobSounds.WALKER_AMBIENT));
        if (l.dimension() == Level1.KEY || PipeDreams.in(l)) return List.of(new Who("smiler", 0, Level1Sounds.SMILER_CHATTER, Level1Sounds.SMILER_AMBIENT));
        if (l.dimension() == Level94.KEY) return List.of(new Who("animation", 0, Level94Sounds.ANIMATION_STEP, Level94Sounds.ANIMATION_GIGGLE));
        if (Fun.in(l)) return List.of(new Who("partygoer", PartygoerEntity.STALKER, FunSounds.G_STEP, FunSounds.G_BREATH), new Who("partygoer", PartygoerEntity.HUNTER, FunSounds.G_STEP, FunSounds.G_LAUGH));
        if (l.dimension() == Collective.KEY) return List.of(new Who("wallflower", 0, WallflowerSounds.STEP, WallflowerSounds.TELL));
        if (l.dimension() == Lattice.KEY) return List.of(new Who("oosna", 0, Oosna.BREATH, Oosna.BREATH));
        return List.of();
    }

    /** Ticks until the next one: shorter the lower your sanity is. */
    static int nextWait(float sanity, RandomSource r) {
        float f = Math.clamp(sanity / THRESHOLD, 0, 1);                         // 1 at the threshold, 0 when it's gone
        int lo = (int) Mth.lerp(f, 300, 600), hi = (int) Mth.lerp(f, 1200, 2400);
        return (lo + r.nextInt(hi - lo)) / Math.max(1, hurry);
    }

    /** Which kind the next one is. */
    public static Kind pick(RandomSource r, ScareConfig c, boolean justTurned) {
        if (c.lunges() && !justTurned && r.nextFloat() < c.fullLungeChance) return Kind.TURN;
        return r.nextFloat() < GLIMPSES ? Kind.GLIMPSE : Kind.BEHIND;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { now = null; ghost = null; wait = -1; return; }
        if (mc.isPaused()) return;
        if (now != null) go(mc.level, p);
        if (paused) { wait = -1; return; }
        ScareConfig c = ScareConfig.get();
        if (!c.unreal() || p.isCreative() || p.isSpectator() || !p.isAlive() || Sanity.get(p) >= THRESHOLD) {
            wait = -1;
            if (now != null) end();
            return;
        }
        if (Scares.active()) return;
        if (wait < 0) wait = nextWait(Sanity.get(p), p.getRandom());
        if (now == null && --wait <= 0) {
            show(pick(p.getRandom(), c, turned));
            wait = nextWait(Sanity.get(p), p.getRandom());
        }
    }

    /** One, now. Where there's no room for that kind, or something real is near, a lesser one. */
    public static void show(Kind kind) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        List<Who> own = hunters(mc.level, p.getY());
        RandomSource r = p.getRandom();
        show(kind, own.isEmpty() || r.nextFloat() < MOMO ? momo() : own.get(r.nextInt(own.size())));
    }

    /** Test hook: this one of the level's own ("" for Momo). */
    public static void show(Kind kind, String type) {
        Minecraft mc = Minecraft.getInstance();
        show(kind, hunters(mc.level, mc.player.getY()).stream().filter(w -> w.type.equals(type)).findFirst().orElse(momo()));
    }

    private static void show(Kind kind, Who w) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        end();
        who = w;
        RandomSource r = p.getRandom();
        boolean nobody = Home.in(mc.level);                                     // (there's never anyone in Liminal Home: only ever steps)
        if (kind == Kind.TURN && (nobody || !p.onGround() || p.isPassenger() || p.hurtTime > 0 || danger(mc.level, p))) kind = Kind.GLIMPSE;
        if (kind == Kind.TURN) {
            Vec3 at = p.position().add(Shot.way(p.getYRot() + 180 + r.nextInt(81) - 40).scale(3));
            kind = Scares.pretend(new JumpscarePayload(BackroomsMod.MOD_ID + ":" + w.type, w.variant, -1, new UUID(0, 0), at.x, at.y, at.z, look(w), r.nextInt(1 << 20))) ? kind : Kind.GLIMPSE;
        }
        if (kind == Kind.GLIMPSE && (nobody || !glimpse(mc.level, p, r))) kind = Kind.BEHIND;
        turned = kind == Kind.TURN;
        last = kind;
        lastWho = w.type;
        shown++;
        if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(net.lal.backrooms.scare.SawPayload.TYPE)) net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.lal.backrooms.scare.SawPayload());
        if (turned) return;
        now = kind;
        done = 0;
        seen = false;
        began = System.currentTimeMillis();
    }

    private static String look(Who w) { return w.type.equals("still_life") ? StillSkins.SHIP + "office_shirt_tie" : ""; }

    /** Anything real that could hurt you while you can't look round. */
    private static boolean danger(ClientLevel l, LocalPlayer p) {
        return !l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), e -> e.isAlive() && (e instanceof net.minecraft.world.entity.monster.Enemy || net.lal.backrooms.scare.DeathJumpscares.scares(e))).isEmpty();
    }

    /** Stands it as far off as can be, near the edge of what you see, on a floor and in plain sight. */
    private static boolean glimpse(ClientLevel l, LocalPlayer p, RandomSource r) {
        Entity e = make(l);
        if (e == null) return false;
        Vec3 best = null, eye = p.getEyePosition();
        double most = 0;
        for (int i = 0; i < 90; i++) {
            float off = r.nextInt(39), yaw = p.getYRot() + (r.nextBoolean() ? off : -off);
            double far = 6 + r.nextInt(19), good = Math.min(far, 18) + Math.min(off, 20) * .4;       // far off, and rather to one side; down a corridor, at the end of it
            if (good <= most || off < 14 && far < 11) continue;
            Vec3 at = eye.add(Shot.way(yaw).scale(far));
            BlockPos.MutableBlockPos q = BlockPos.containing(at.x, p.getY() + 1, at.z).mutable();
            if (!l.isLoaded(q)) continue;
            for (int down = 0; down < 4 && l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty(); down++) q.move(0, -1, 0);
            var under = l.getBlockState(q.below()).getCollisionShape(l, q.below());
            if (under.isEmpty()) continue;
            Vec3 feet = new Vec3(at.x, q.getY() - 1 + under.max(net.minecraft.core.Direction.Axis.Y), at.z);
            e.setPos(feet);
            if (!l.noCollision(e, e.getBoundingBox().deflate(.02)) || !l.getFluidState(q).isEmpty()) continue;
            if (!clear(l, p, eye, feet.add(0, e.getBbHeight() * .85, 0)) || !clear(l, p, eye, feet.add(0, .6, 0))) continue;
            best = feet;
            most = good;
            aside = off > 11;
        }
        if (best == null) return false;
        place(e, best, eye);
        ghost = e;
        lasts = aside ? 380 + r.nextInt(420) : 260 + r.nextInt(260);
        if (r.nextInt(3) == 0) sound(who.breath, best.add(0, 1.5, 0), .5f);       // no sound, or one breath
        return true;
    }

    private static boolean clear(ClientLevel l, LocalPlayer p, Vec3 a, Vec3 b) { return l.clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS; }

    private static Entity make(ClientLevel l) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, who.type)).create(l, EntitySpawnReason.LOAD);
        if (e == null) return null;
        e.setId(-949_000);
        e.setUUID(new UUID(0, 0));
        e.setInvisible(false);
        if (e instanceof PartygoerEntity g) g.be(who.variant, l.getRandom().nextInt(1000));
        if (e instanceof StillLifeEntity s) s.be(0, look(who), l.getRandom().nextInt(100_000));
        if (e instanceof LodgerEntity d) d.setState(LodgerEntity.FLOOR);
        return e;
    }

    private static void place(Entity e, Vec3 feet, Vec3 facing) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(facing.x - feet.x), facing.z - feet.z));
        e.setPos(feet);
        e.setYRot(yaw);
        if (e instanceof LivingEntity v) v.yBodyRot = v.yBodyRotO = v.yHeadRot = v.yHeadRotO = yaw;
        e.setOldPosAndRot();
    }

    private static void sound(SoundEvent s, Vec3 at, float volume) {
        Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, s, SoundSource.HOSTILE, volume * ScareConfig.get().loudest(), .95f, false);
    }

    /** Each tick of the one there is. */
    private static void go(ClientLevel l, LocalPlayer p) {
        long t = System.currentTimeMillis() - began;
        if (now == Kind.GLIMPSE) {
            // look right at it, and it isn't there
            Vec3 d = ghost.position().add(0, ghost.getBbHeight() * .8, 0).subtract(p.getEyePosition()).normalize();
            if (t > lasts || aside && t > 150 && p.getViewVector(1).dot(d) > Math.cos(Math.toRadians(8))) end();
            return;
        }
        while (done < 3 && t >= done * STEP) {                                  // steps, coming up behind you
            sound(who.step, p.position().add(Shot.way(p.getYRot() + 180).scale(3.4 - done)), .7f + .1f * done);
            done++;
        }
        if (done == 3 && t >= BREATH) {
            sound(who.breath, p.getEyePosition().add(Shot.way(p.getYRot() + 180).scale(.7)), .9f);
            breathYaw = p.getYRot();
            done = 4;
        }
        if (done == 4 && !seen && Math.abs(Mth.wrapDegrees(p.getYRot() - breathYaw)) > 100 && !Home.in(l)) {
            seen = true;
            sawAt = t;
            Entity e = make(l);
            Vec3 way = Shot.way(p.getYRot()), eye = p.getEyePosition();
            HitResult h = l.clip(new ClipContext(eye, eye.add(way.scale(1.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            double far = Math.min(1.05, h.getLocation().distanceTo(eye) - .15);
            if (e != null && far > .6) {
                place(e, eye.add(way.scale(far)).subtract(0, tall(e), 0), eye);
                ghost = e;
            }
        }
        if (seen ? t > sawAt + FACE : t > BREATH + TURNS) end();
    }

    /** How high its face is: that's what's in front of yours. */
    private static double tall(Entity e) { return switch (who.type) {
        case "momo" -> e.getBbHeight() * .82;
        case "slime_walker" -> 3.35;
        default -> e.getEyeHeight();
    }; }

    private static void end() {
        now = null;
        ghost = null;
    }

    public static boolean there() { return ghost != null; }
    /** Test hook: it has just breathed behind you, and you have a second. */
    public static boolean breathed() { return done == 4; }
    /** Test hook: where it is. */
    public static Vec3 at() { return ghost == null ? null : ghost.position(); }

    /** It, as it's drawn this frame. */
    static void ghosts(List<EntityRenderState> to) {
        if (ghost == null) return;
        EntityRenderState s = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(ghost, 1);
        s.isInvisible = false;
        s.nameTag = null;
        s.shadowPieces.clear();                                                 // (it hasn't one)
        if (s instanceof LivingEntityRenderState v) { v.walkAnimationSpeed = 0; v.hasRedOverlay = false; }
        to.add(s);
    }
}
