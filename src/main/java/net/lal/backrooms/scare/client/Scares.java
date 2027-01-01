package net.lal.backrooms.scare.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.scare.JumpscarePayload;
import net.lal.backrooms.scare.KillSeenPayload;
import net.lal.backrooms.scare.ScareConfig;
import net.lal.backrooms.scare.ScareSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Plays the jumpscares, in the world and through your own eyes. You are already dead on the server; here the camera is taken from you, a copy of what killed you is
 * drawn in the room you died in (it's never in the world, on either side), and the death screen waits. Then a cut to black, all sound with it, and the death screen.
 */
public final class Scares {
    /** How long it stays black and silent before the death screen (ms). */
    public static final long SILENCE = 700;
    private static final Map<String, List<Scene>> SCENES = new HashMap<>();

    /** Test hooks: hold it at this moment (ms), or -1; and always this one of a creature's scenes, or -1. */
    public static volatile float frozenAt = -1;
    public static volatile int only = -1;

    /** One playing: yours, or another player's, which you see from outside. */
    static final class Play {
        Scene scene;
        final Shot shot = new Shot();
        ClientLevel level;
        long started;
        int killer = -1;
        /** Nobody died: it isn't there ({@link Unreal}). */
        boolean unreal;
    }

    private static Play mine;
    private static final Shot NONE = new Shot();
    private static final List<Play> others = new java.util.ArrayList<>();
    private static int heard;
    private static boolean muted, held, wantsRespawn, letGo;
    private static Screen waiting;

    private Scares() {}

    static {
        SCENES.put("momo", List.of(new MomoClamp(), new MomoCorner(), new MomoLoom()));
        SCENES.put("momoling", List.of(new Swarm()));
        SCENES.put("bacteria", List.of(new BacteriaDrop()));
        SCENES.put("animation", List.of(new AnimationSlide(), new AnimationFold(), new AnimationStop()));
        SCENES.put("animated_king", List.of(new KingLean()));
        SCENES.put("robo_man", List.of(new RoboManStep()));
        SCENES.put("deathmoth", List.of(new MothLamp()));
        SCENES.put("slime_walker", List.of(new LifeformLift()));
        SCENES.put("slime_blob", List.of(new BlobSurge()));
        SCENES.put("smiler", List.of(new SmilerDark()));
        SCENES.put("wallflower", List.of(new WallflowerPage()));
        SCENES.put("oosna", List.of(new OosnaWrap()));
        SCENES.put("clock_man", List.of(new HourlessFall()));
        SCENES.put("lodger", List.of(new LodgerTile()));
        SCENES.put("still_life", List.of(new StillLifeCut()));
        SCENES.put("partygoer." + net.lal.backrooms.fun.PartygoerEntity.STALKER, List.of(new StalkerTurns()));
        SCENES.put("partygoer." + net.lal.backrooms.fun.PartygoerEntity.HUNTER, List.of(new HunterLeap()));
        SCENES.put("partygoer." + net.lal.backrooms.fun.PartygoerEntity.BAKER, List.of(new BakerTable()));
        SCENES.put("dust_storm", List.of(new StormWall()));
    }

    public static Map<String, List<Scene>> all() { return Map.copyOf(SCENES); }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(JumpscarePayload.TYPE, (p, ctx) -> start(p));
        ClientPlayNetworking.registerGlobalReceiver(KillSeenPayload.TYPE, (p, ctx) -> watch(p.what(), p.eye(), p.yaw(), p.pitch(), p.tall()));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mine != null && (over() || mc.level != mine.level || mc.player == null || mc.player.isAlive() != mine.unreal || mine.unreal && mc.player.hurtTime > 0)) stop();
            others.removeIf(o -> o.level != mc.level || now(o) >= o.scene.length());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { mc.execute(() -> { stop(); others.clear(); }); });
    }

    public static boolean active() { return mine != null; }
    /** One that isn't real: you're alive, and it lets you go again. */
    public static boolean unreal() { return mine != null && mine.unreal; }
    public static Scene playing() { return mine == null ? null : mine.scene; }
    public static Shot shot() { return mine == null ? NONE : mine.shot; }
    /** Test hook: the ones you're watching happen to somebody else. */
    public static int watching() { return others.size(); }

    private static float now(Play p) { return frozenAt >= 0 ? frozenAt : (System.currentTimeMillis() - p.started) / ScareConfig.get().longer(); }
    private static boolean over() { return now(mine) >= mine.scene.length() + (mine.unreal ? 0 : SILENCE); }
    public static boolean black() { return mine != null && !mine.unreal && now(mine) >= mine.scene.length(); }

    /** Starts the scene for what killed you; false if it has none, or you don't want any. */
    public static boolean start(JumpscarePayload p) { return ScareConfig.get().enabled && begin(p, false); }

    /** The same, and nobody died: afterwards you're back in the room, and it's empty. */
    public static boolean pretend(JumpscarePayload p) { return begin(p, true); }

    private static boolean begin(JumpscarePayload p, boolean unreal) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return false;
        Play it = play(p, mc.level, mc.player, mc.player.getEyePosition(), mc.player.getYRot(), mc.player.getXRot());
        if (it == null) return false;
        stop();
        it.unreal = unreal;
        mine = it;
        heard = 0;
        muted = held = wantsRespawn = false;
        waiting = null;
        it.started = System.currentTimeMillis();
        if (mc.gui.screen() != null) mc.gui.setScreen(null);                    // (your inventory was open)
        return true;
    }

    /** Somebody else was killed near you: you see it do it, on the spot, and nothing else happens to you. */
    public static void watch(JumpscarePayload p, Vec3 eye, float yaw, float pitch, float tall) {
        Minecraft mc = Minecraft.getInstance();
        if (!ScareConfig.get().enabled || mc.level == null || mc.player == null || p.entity().equals(net.lal.backrooms.scare.DeathJumpscares.STORM)) return;
        Play it = play(p, mc.level, null, eye, yaw, pitch);
        if (it == null) return;
        it.shot.floor = eye.y - tall;
        it.started = System.currentTimeMillis();
        others.add(it);
        it.scene.cues().stream().filter(Scene.Cue::hit).findFirst().ifPresent(c -> mc.level.playLocalSound(eye.x, eye.y, eye.z, c.sound(), SoundSource.HOSTILE, c.volume(), c.pitch(), false));
    }

    private static Play play(JumpscarePayload p, ClientLevel in, LocalPlayer me, Vec3 eyes, float wasYaw, float wasPitch) {
        Play it = new Play();
        Shot shot = it.shot;
        double x = eyes.x, floor = me != null ? me.getY() : eyes.y - 1.62, z = eyes.z;
        Identifier type = Identifier.parse(p.entity());
        List<Scene> its = SCENES.getOrDefault(type.getPath() + "." + p.variant(), SCENES.get(type.getPath()));       // (a kind of its own, or the creature)
        if (its == null || !type.getNamespace().equals(BackroomsMod.MOD_ID)) return null;
        Entity e = BuiltInRegistries.ENTITY_TYPE.containsKey(type) ? BuiltInRegistries.ENTITY_TYPE.getValue(type).create(in, EntitySpawnReason.LOAD) : new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityTypes.MARKER, in);     // (a storm is nobody)
        if (e == null) return null;
        e.setId(-947_000);                                                     // never in the world, but renderers want a number
        e.setUUID(p.who());
        if (e instanceof AnimationEntity a) a.setVariant(p.variant());
        if (e instanceof net.lal.backrooms.clock.ClockManEntity c) { c.setLook(-1); c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1.24); }
        if (e instanceof net.lal.backrooms.fisher_mill.MomolingEntity m) m.setHeightBlocks(p.seed() > 0 ? p.seed() / 100.0 : .45);
        if (e instanceof net.lal.backrooms.fun.PartygoerEntity g) g.be(p.variant(), p.seed());
        if (e instanceof net.lal.backrooms.stilllife.StillLifeEntity l && !p.look().isEmpty()) l.be(0, p.look(), p.seed());
        shot.creature = e;
        shot.main = new Actor(e);
        shot.main.hidden = e instanceof net.minecraft.world.entity.Marker;
        shot.eye = eyes;
        shot.wasYaw = wasYaw;
        shot.wasPitch = wasPitch;
        shot.floor = floor;
        float to = Math.hypot(p.x() - x, p.z() - z) < .05 ? wasYaw : (float) Math.toDegrees(Math.atan2(-(p.x() - x), p.z() - z));
        shot.bearing = to;
        shot.rooms = yaw -> free(in, me, eyes, yaw);
        Vec3 top = eyes.add(0, 5, 0);
        shot.ceiling = in.clip(new ClipContext(eyes, top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who(me))).getLocation().y;
        shot.behind = Math.abs(Mth.wrapDegrees(to - shot.wasYaw)) > 100;
        shot.dist = (float) Math.hypot(p.x() - x, p.z() - z);
        shot.from = new Vec3(p.x(), p.y(), p.z());
        shot.stood = shot.dist > .05f && shot.dist < 5 && Math.abs(p.y() - floor) < 1.3 && free(in, me, shot.eye, to) > shot.dist ? new Vec3(p.x(), p.y(), p.z()) : null;
        // where there's room for it: its own side, or the nearest to that
        shot.room = -1;
        for (int turn : new int[]{0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150, 180}) {
            float free = free(in, me, shot.eye, to + turn);
            if (free > shot.room + .05f) { shot.room = free; shot.towards = to + turn; }
            if (free >= 2.2f || turn == 0 && shot.stood != null) break;
        }
        it.killer = p.id();
        it.level = in;
        List<Scene> can = its.stream().filter(s -> s.suits(shot)).toList();
        if (can.isEmpty()) can = its;
        it.scene = only >= 0 && can.contains(its.get(only % its.size())) ? its.get(only % its.size()) : can.get(in.getRandom().nextInt(can.size()));
        shot.cast = it.scene.cast(in, shot);
        shot.main.play = it;
        for (Actor a : shot.cast) a.play = it;
        return it;
    }

    private static net.minecraft.world.phys.shapes.CollisionContext who(LocalPlayer me) {
        return me == null ? net.minecraft.world.phys.shapes.CollisionContext.empty() : net.minecraft.world.phys.shapes.CollisionContext.of(me);
    }

    /** How far there is nothing solid that way, at your eyes and at your knees, up to 6 blocks. */
    private static float free(ClientLevel l, LocalPlayer me, Vec3 eye, float yaw) {
        float best = 6;
        for (double y : new double[]{0, -1.1}) {
            Vec3 a = eye.add(0, y, 0), b = a.add(Shot.way(yaw).scale(6));
            HitResult h = l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who(me)));
            if (h.getType() != HitResult.Type.MISS) best = Math.min(best, (float) h.getLocation().distanceTo(a));
        }
        return best;
    }

    /** Once for every frame, before anything of it is drawn. */
    public static void frame() {
        if (mine == null) return;
        Scene scene = mine.scene;
        Shot shot = mine.shot;
        ScareConfig c = ScareConfig.get();
        float ms = now(mine);
        Minecraft mc = Minecraft.getInstance();
        if (frozenAt < 0) while (heard < scene.cues().size() && scene.cues().get(heard).ms() <= ms && ms < scene.length()) {
            Scene.Cue q = scene.cues().get(heard++);
            mc.getSoundManager().play(new SimpleSoundInstance(q.sound().location(), SoundSource.HOSTILE, Math.min(q.volume(), 1) * c.loudest(), q.pitch(), RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
        if (ms >= scene.length() && !muted && !mine.unreal) {                   // black, and nothing to hear but your own ears
            muted = true;
            volume(0);
            if (frozenAt < 0) ring();
        }
        film(mine, ms);
        // never through a wall: back along the way it went
        if (mc.level != null && mc.player != null) {
            HitResult h = mc.level.clip(new ClipContext(shot.eye, shot.lens, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (h.getType() != HitResult.Type.MISS) shot.lens = h.getLocation().lerp(shot.eye, Math.min(1, .12 / Math.max(.12, h.getLocation().distanceTo(shot.eye))));
        }
    }

    /** The ears after a bang: in the dark there's nothing else, so it isn't one of the sounds that are cut off. */
    private static void ring() {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(ScareSounds.RINGING.location(), SoundSource.UI, .5f * ScareConfig.get().loudest(), 1, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** This moment of it, as the settings will have it. */
    private static void film(Play p, float ms) {
        ScareConfig c = ScareConfig.get();
        Shot shot = p.shot;
        float soft = 1 - c.strength(), lights = 1;
        Vec3 lens = Vec3.ZERO;
        float yaw = 0, pitch = 0, fov = 0;
        int n = 8;
        if (soft > 0) for (int i = 0; i < n; i++) {                              // gentler: the lens goes where it was, on average, over the last moment
            one(p, Math.max(0, ms - soft * 260 * i / n));
            lens = lens.add(shot.lens.scale(1.0 / n));
            yaw += Mth.wrapDegrees(shot.yaw - shot.wasYaw) / n;
            pitch += shot.pitch / n;
            fov += shot.fov / n;
        }
        if (c.reduceFlashes) for (int i = -4; i <= 4; i++) {                     // lights that blink stay down
            one(p, Mth.clamp(ms + i * 60, 0, p.scene.length()));
            lights = Math.min(lights, shot.lights);
        }
        one(p, ms);
        if (soft > 0) {
            shot.lens = lens;
            shot.yaw = shot.wasYaw + yaw;
            shot.pitch = pitch;
            shot.fov = fov;
            shot.roll *= 1 - soft;
            shot.rush *= 1 - soft;
            shot.whip *= 1 - soft;
        }
        if (c.reduceFlashes) {
            shot.lights = lights;
            shot.fringe = shot.burn = 0;
            int a = shot.shade >>> 24, r = shot.shade >> 16 & 255, g = shot.shade >> 8 & 255, b = shot.shade & 255;
            shot.shade = a << 24 | r / 5 << 16 | g / 5 << 8 | b / 5;             // (to dark, not to white)
        }
    }

    private static void one(Play p, float ms) {
        Shot shot = p.shot;
        shot.rush = shot.whip = shot.fringe = shot.close = shot.burn = shot.murk = shot.fog = shot.shut = 0;
        shot.lights = 1;
        shot.shade = 0;
        shot.ms = Math.min(ms, p.scene.length());
        shot.key = 0;
        shot.dim = 15;
        shot.main.turn.identity();
        shot.main.pivot = 0;
        shot.main.size = 1;
        shot.roll = 0;
        p.scene.shoot(shot, shot.ms);
    }

    private static void volume(float v) {
        for (SoundSource s : SoundSource.values()) if (s != SoundSource.MASTER && s != SoundSource.UI) Minecraft.getInstance().getSoundManager().updateCategoryVolume(s, v);
    }

    /** What's done to the picture this frame. */
    public static void looks(List<Identifier> to) {
        if (mine == null || black()) return;
        Shot shot = mine.shot;
        look(to, "rush", shot.rush);
        look(to, "whip", shot.whip);
        look(to, "fringe", shot.fringe);
        look(to, "murk", shot.murk);
        look(to, "close", shot.close);
        look(to, "burn", shot.burn);
    }

    private static void look(List<Identifier> to, String what, float k) {
        int n = Math.round(Mth.clamp(k, 0, 1) * (what.equals("close") || what.equals("burn") ? 12 : 5));
        if (n > 0) to.add(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "scare_" + what + "_" + n));
    }

    private static final Map<EntityRenderState, Actor> POSED = new java.util.IdentityHashMap<>();

    /** Everything in it, as it's drawn this frame; or in the ones round you; or what isn't there at all. */
    public static List<EntityRenderState> creatures() {
        POSED.clear();
        if (black()) return List.of();
        List<EntityRenderState> all = new java.util.ArrayList<>();
        if (mine != null) cast(mine, all);
        else {
            for (Play p : others) if (now(p) < p.scene.length()) {
                one(p, now(p));
                cast(p, all);
            }
            Unreal.ghosts(all);
        }
        return all;
    }

    private static void cast(Play p, List<EntityRenderState> to) {
        p.shot.sync();
        if (!p.shot.main.hidden) to.add(posed(p.shot.main));
        for (Actor a : p.shot.cast) if (!a.hidden) to.add(posed(a));
    }

    private static EntityRenderState posed(Actor a) {
        Entity e = a.entity;
        Shot shot = a.play.shot;
        Scene scene = a.play.scene;
        e.setPos(a.at);
        e.setOldPosAndRot();
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(e, 1);
        state.isInvisible = false;
        state.outlineColor = 0;
        state.nameTag = null;
        state.x = a.at.x;
        state.y = a.at.y;
        state.z = a.at.z;
        state.lightCoords = LightCoordsUtil.pack(Math.min(a.dim, Math.max(LightCoordsUtil.block(state.lightCoords), a.key)), Math.min(a.dim, LightCoordsUtil.sky(state.lightCoords)));
        if (!a.plain()) state.shadowPieces.clear();
        if (state instanceof LivingEntityRenderState ls) {
            ls.bodyRot = a.yaw;
            ls.yRot = ls.xRot = 0;
            ls.ageInTicks = shot.ms / 50;
            ls.walkAnimationPos = ls.walkAnimationSpeed = 0;
            ls.hasRedOverlay = false;
            ls.deathTime = 0;
        }
        if (a.block != null && state instanceof net.minecraft.client.renderer.entity.state.FallingBlockRenderState f) f.movingBlockRenderState.blockState = a.block;
        POSED.put(state, a);
        if (a == shot.main) scene.pose(state, shot, shot.ms);
        else scene.pose(state, a, shot, shot.ms);
        return state;
    }

    /** Our models ask this last of all, when they've posed themselves. */
    public static void bend(EntityRenderState state, net.minecraft.client.model.geom.ModelPart root) {
        if (POSED.isEmpty()) return;
        Actor a = POSED.get(state);
        if (a != null) a.play.scene.bend(state, new Scene.Bones(root), a, a.play.shot, a.play.shot.ms);
    }

    /** Turned as a whole. */
    public static void turn(EntityRenderState state, com.mojang.blaze3d.vertex.PoseStack pose) {
        Actor a = POSED.isEmpty() ? null : POSED.get(state);
        if (a != null && !a.plain()) turn(a, pose);
    }

    private static void turn(Actor a, com.mojang.blaze3d.vertex.PoseStack pose) {
        pose.translate(0, a.pivot, 0);
        pose.rotate(a.turn);
        pose.scale(a.size, a.size, a.size);
        pose.translate(0, -a.pivot, 0);
    }

    /** It, as it's posed at this moment (for a rig, which says itself where its bones are). */
    static EntityRenderState now(Actor a) {
        a.play.shot.sync();
        EntityRenderState s = posed(a);
        POSED.remove(s);
        return s;
    }

    /** Where a point of one of its parts is in the world: the same way round as the game draws it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static Vec3 point(Actor a, String part, float x, float y, float z) {
        EntityRenderState state = posed(a);
        POSED.keySet().removeIf(k -> k != state && POSED.get(k) == a);
        var renderer = (net.minecraft.client.renderer.entity.LivingEntityRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(a.entity);
        LivingEntityRenderState ls = (LivingEntityRenderState) state;
        var model = (net.minecraft.client.model.EntityModel) renderer.getModel();
        model.setupAnim(ls);
        var pose = new com.mojang.blaze3d.vertex.PoseStack();
        if (!a.plain()) turn(a, pose);
        pose.scale(ls.scale, ls.scale, ls.scale);
        pose.rotate(new org.joml.Quaternionf().rotationY((180 - ls.bodyRot) * Mth.DEG_TO_RAD));
        pose.scale(-1, -1, 1);
        ((net.lal.backrooms.mixin.ScaleInvoker) renderer).backrooms$scale(ls, pose);
        pose.translate(0, -1.501f, 0);
        net.minecraft.client.model.geom.ModelPart p = model.root();
        p.translateAndRotate(pose);
        if (!part.isEmpty()) for (String n : part.split("/")) { p = p.getChild(n); p.translateAndRotate(pose); }
        org.joml.Vector3f v = pose.last().pose().transformPosition(new org.joml.Vector3f(x / 16, y / 16, z / 16));
        return a.at.add(v.x, v.y, v.z);
    }

    /** All the light in the place, times this. */
    public static float lights() { return mine == null || black() ? 1 : mine.shot.lights; }

    public static void fog(net.minecraft.client.renderer.fog.FogData d) {
        if (mine == null || mine.shot.fog <= 0) return;
        Shot shot = mine.shot;
        d.color.set((shot.fogColor >> 16 & 255) / 255f, (shot.fogColor >> 8 & 255) / 255f, (shot.fogColor & 255) / 255f, 1);
        d.environmentalStart = d.renderDistanceStart = shot.fog * .1f;
        d.environmentalEnd = d.renderDistanceEnd = shot.fog;
        d.skyEnd = d.cloudEnd = shot.fog;
    }

    /** The one that really did it isn't drawn meanwhile; nor is anything you dropped that flies past the lens. */
    public static boolean hides(Entity e) {
        for (Play p : others) if (p.killer >= 0 && e.getId() == p.killer) return true;
        return mine != null && (mine.killer >= 0 && e.getId() == mine.killer || e instanceof net.minecraft.world.entity.item.ItemEntity && e.position().distanceToSqr(mine.shot.lens) < 9);
    }

    /** Everything that would open now waits, or doesn't. */
    public static boolean holds(Screen s) {
        if (mine == null || letGo) return false;
        if (mine.unreal) { if (s != null && !(s instanceof net.lal.backrooms.panel.client.ScareFilm)) stop(); return false; }               // (you're alive: whatever you open, that's the end of it)
        if (s instanceof DeathScreen) { waiting = s; held = true; return true; }
        if (s == null) { LocalPlayer p = Minecraft.getInstance().player; return p != null && p.isDeadOrDying(); }     // (the game would open the death screen)
        return s instanceof PauseScreen || !(s.getClass().getName().startsWith("net.minecraft.client.gui.screens.")) || s.isInGameUi();
    }

    /** With the death screen off, the game brings you back by itself: after this. */
    public static boolean holdsRespawn() {
        if (mine == null || mine.unreal || letGo) return false;
        wantsRespawn = true;
        return true;
    }

    /** Black, and nothing else on the screen: over everything there is while it plays. */
    public static boolean over(GuiGraphicsExtractor g) {
        if (mine == null) return false;
        Shot shot = mine.shot;
        if (!black() && shot.shade != 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), shot.shade);
        if (!black() && shot.shut > 0) {
            int w = Math.round(g.guiWidth() / 2f * shot.shut);
            g.fill(0, 0, w, g.guiHeight(), 0xFF000000);
            g.fill(g.guiWidth() - w, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
        }
        if (black()) g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
        return true;
    }

    /** Hands everything back. Also when it's broken off. */
    public static void stop() {
        if (mine == null) return;
        boolean unreal = mine.unreal, ended = unreal && over();
        mine = null;
        POSED.clear();
        if (muted) volume(1);
        muted = false;
        Minecraft mc = Minecraft.getInstance();
        Screen s = waiting;
        waiting = null;
        if (unreal) {
            for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) while (k.consumeClick()) {}     // (what you pressed meanwhile doesn't count)
            if (ended && frozenAt < 0) ring();
        }
        if (unreal || mc.player == null || mc.player.isAlive()) return;
        letGo = true;
        try {
            if (wantsRespawn) mc.player.respawn();
            else mc.gui.setScreen(held ? s : null);
        } finally { letGo = false; }
    }
}
