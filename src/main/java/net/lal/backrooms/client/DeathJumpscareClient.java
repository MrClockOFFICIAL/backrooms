package net.lal.backrooms.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaSounds;
import net.lal.backrooms.bacteria.BacteriaVariant;
import net.lal.backrooms.bacteria.client.BacteriaRenderState;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.level94.Level94Sounds;
import net.lal.backrooms.level94.client.AnimationRenderState;
import net.lal.backrooms.mill.BlobSounds;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.client.BlobRenderState;
import net.lal.backrooms.momo.client.MomoRenderState;
import net.lal.backrooms.momo.client.SlimeWalkerRenderState;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.lal.backrooms.scare.JumpscarePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * The death jumpscare. When one of the backrooms' creatures kills you, before the death screen
 * settles, the creature itself (its own 3D model, in the pose it attacks in: Momo's jaw wide, the
 * Bacteria reaching, an Animation mid-shriek) lunges up at you out of the dark from below, fills the
 * screen, and shakes there, screaming, for a second; then it cuts to black and the death screen
 * comes back up. It's drawn over everything, the death screen included.
 */
public final class DeathJumpscareClient {
    /** How long it lasts (ms): the lunge, the hold, the cut to black. */
    public static final long LUNGE = 260, HOLD = 1050, CUT = 420, TOTAL = LUNGE + HOLD + CUT;

    private static Entity subject;
    private static float faceY, height;
    private static long started = -1;
    private static int seed;
    /** Test hook: freeze the jumpscare at this many ms in (or -1 to let it run). */
    public static volatile long frozenAt = -1;

    private DeathJumpscareClient() {}

    public static boolean active() {
        return started >= 0 && (frozenAt >= 0 || System.currentTimeMillis() - started < TOTAL);
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(JumpscarePayload.TYPE, (payload, ctx) -> start(payload));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "death_jumpscare"),
                (g, delta) -> { if (Minecraft.getInstance().gui.screen() == null) draw(g); });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterExtract(screen).register((s, g, mx, my, d) -> draw(g)));
    }

    /** Starts it (from the server's message, or a test). */
    public static void start(JumpscarePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(p.entity()));
        Entity e = type.create(mc.level, EntitySpawnReason.LOAD);
        if (e == null) return;
        e.setId(-947_000);                                                     // never in the world, but renderers want an id
        if (e instanceof BacteriaEntity b) b.setVariant(BacteriaVariant.values()[Math.floorMod(p.variant(), BacteriaVariant.values().length)]);
        if (e instanceof AnimationEntity a) a.setVariant(p.variant());
        subject = e;
        height = e.getBbHeight();
        faceY = height * 0.72f;                                                // the middle of its head and shoulders
        if (e instanceof net.lal.backrooms.mill.SlimeBlobEntity) faceY = height * 0.55f;
        seed = mc.level.getRandom().nextInt();
        started = System.currentTimeMillis();
        // its own scream, loud and close, twice over (the second lower, so it tears)
        SoundEvent scream = scream(e, p.variant());
        mc.getSoundManager().play(SimpleSoundInstance.forUI(scream, 1.0f, 1.0f));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(scream, 0.72f, 0.9f));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.PLAYER_HURT, 0.6f, 0.8f));
    }

    private static SoundEvent scream(Entity e, int variant) {
        if (e instanceof BacteriaEntity) return BacteriaSounds.of(BacteriaVariant.values()[Math.floorMod(variant, BacteriaVariant.values().length)]).screech();
        if (e instanceof AnimationEntity) return Level94Sounds.ANIMATION_SHRIEK;
        if (e instanceof net.lal.backrooms.mill.SlimeWalkerEntity) return BlobSounds.WALKER_DEATH;
        if (e instanceof net.lal.backrooms.mill.SlimeBlobEntity) return BlobSounds.BURST;
        return MomoSounds.ATTACK_SCREAM;
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (!active() || subject == null) return;
        Minecraft mc = Minecraft.getInstance();
        long ms = frozenAt >= 0 ? frozenAt : System.currentTimeMillis() - started;
        int W = g.guiWidth(), H = g.guiHeight();
        g.fill(0, 0, W, H, 0xF02A0606);                                       // out of a blood-red dark, so even the darkest of them stands out
        if (ms > LUNGE + HOLD) {                                               // the cut to black
            int a = (int) (255 * Math.min(1, (ms - LUNGE - HOLD) / (double) (CUT * 0.3)));
            g.fill(0, 0, W, H, (Math.min(255, a) << 24));
            return;
        }
        // the lunge: from below and further off, up into your face; then it holds there, shaking, and keeps coming a little
        float lunge = ease(ms / (float) LUNGE);
        float hold = Math.max(0, (ms - LUNGE) / (float) HOLD);
        float face = Math.max(0.8f, height * 0.45f);                         // head and shoulders, in blocks: what fills the screen at the end
        float startScale = H * 0.5f / Math.max(1f, height), endScale = H * 0.95f / face;
        float scale = startScale + (endScale - startScale) * lunge;
        scale *= 1 + 0.12f * hold;
        float focus = height * 0.5f + (faceY - height * 0.5f) * lunge;       // from its middle to its face
        java.util.Random rnd = new java.util.Random(seed + ms / 33);
        float shake = (ms < LUNGE ? 3 : 9) * (1 - 0.4f * hold);
        int dx = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * W / 320f), dy = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * H / 180f);
        float rise = (1 - lunge) * H * 0.45f;                                  // it comes up from below
        EntityRenderState state = mc.getEntityRenderDispatcher().getRenderer(subject).createRenderState(subject, 1.0f);
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180;
            ls.yRot = 0;
            ls.xRot = 18;                                                      // looking down at you
            ls.ageInTicks = ms / 50f;
            ls.walkAnimationPos = ms / 50f * 0.8f;
            ls.walkAnimationSpeed = 1.0f;
            ls.lightCoords = 0xF000F0;
        }
        if (state instanceof MomoRenderState m) { m.momoState = MomoState.HUNTING; m.attack = 1; m.frozen = false; }
        if (state instanceof BacteriaRenderState b) { b.hunting = true; b.attack = 1; }
        if (state instanceof AnimationRenderState a) { a.chasing = true; a.frozen = false; }
        if (state instanceof SlimeWalkerRenderState w) w.attack = 1;
        if (state instanceof BlobRenderState bl) bl.grown = 1;
        Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(16 + (rnd.nextFloat() - 0.5f) * 4 * (1 - hold)));   // from below: it looms over you
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateZ((float) Math.toRadians((rnd.nextFloat() - 0.5f) * 5));
        Vector3f at = new Vector3f(0, focus, 0);
        g.entity(state, scale, at, rot, tilt, dx - W / 4, (int) (dy + rise) - H / 4, W + W / 4 + dx, (int) (H + H / 4 + dy + rise));
        // a red pulse at the edges, and grain
        int pulse = (int) (60 + 50 * Math.sin(ms / 40.0));
        g.fill(0, 0, W, H / 14, (pulse << 24) | 0x600000);
        g.fill(0, H - H / 14, W, H, (pulse << 24) | 0x600000);
        if ((ms / 33) % 3 == 0) g.fill(0, 0, W, H, 0x18FFFFFF);
    }
}
