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
import net.lal.backrooms.fisher_mill.BlobSounds;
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
    public static final long LUNGE = 240, HOLD = 1900, CUT = 420, TOTAL = LUNGE + HOLD + CUT;
    /** How often it lurches at you again while it holds. */
    public static final long LURCH = 360;

    private static Entity subject;
    private static float faceY, height;
    private static long started = -1;
    private static int seed, screamedAgain;
    private static SoundEvent lastScream;
    /** Test hook: freeze the jumpscare at this many ms in (or -1 to let it run). */
    public static volatile long frozenAt = -1;

    private DeathJumpscareClient() {}

    /** The Lifeform doesn't lunge and scream: it takes you (a grab, a lift, then black), which runs longer. */
    public static final long GRAB_TOTAL = 5200;

    private static boolean grab() {
        return subject instanceof net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
    }

    public static long total() {
        return grab() ? GRAB_TOTAL : TOTAL;
    }

    public static boolean active() {
        return started >= 0 && (frozenAt >= 0 || System.currentTimeMillis() - started < total());
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(JumpscarePayload.TYPE, (payload, ctx) -> start(payload));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "death_jumpscare"),
                g -> { if (Minecraft.getInstance().gui.screen() == null) draw(g); });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterExtract(screen).register((s, g) -> draw(g)));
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
        if (e instanceof net.lal.backrooms.collective.WallflowerEntity) e.setInvisible(false);   // a fresh one is a 'wall' until woken
        subject = e;
        height = e.getBbHeight();
        faceY = height * 0.72f;                                                // the middle of its head and shoulders
        if (e instanceof net.lal.backrooms.fisher_mill.SlimeBlobEntity) faceY = height * 0.55f;
        if (e instanceof net.lal.backrooms.momo.MomoEntity) faceY = height * 0.8f;
        if (e instanceof net.lal.backrooms.lattice.OosnaEntity) faceY = 2.55f;
        if (e instanceof net.lal.backrooms.lodger.LodgerEntity) faceY = 1.75f;
        if (e instanceof net.lal.backrooms.fisher_mill.SlimeWalkerEntity) { height = 4.0f; faceY = 3.35f; }   // drawn four blocks tall
        seed = mc.level.getRandom().nextInt();
        started = System.currentTimeMillis();
        // its own scream, loud and close, twice over (the second lower, so it tears)
        SoundEvent scream = scream(e, p.variant());
        lastScream = scream;
        screamedAgain = 0;
        if (e instanceof net.lal.backrooms.fisher_mill.SlimeWalkerEntity) {            // it takes you: one low, wet sound, not a scream
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(scream), 0.6f, 0.8f));
        } else {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(scream), 1.0f, 1.0f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(scream), 0.72f, 0.9f));
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.PLAYER_HURT), 0.6f, 0.8f));
    }

    private static SoundEvent scream(Entity e, int variant) {
        if (e instanceof BacteriaEntity) return BacteriaSounds.of(BacteriaVariant.values()[Math.floorMod(variant, BacteriaVariant.values().length)]).screech();
        if (e instanceof AnimationEntity) return Level94Sounds.ANIMATION_SHRIEK;
        if (e instanceof net.lal.backrooms.level1.SmilerEntity) return net.lal.backrooms.level1.Level1Sounds.SMILER_SCREAM;
        if (e instanceof net.lal.backrooms.lattice.OosnaEntity) return net.lal.backrooms.lattice.Oosna.NOTICE;
        if (e instanceof net.lal.backrooms.fisher_mill.SlimeWalkerEntity) return BlobSounds.WALKER_DEATH;
        if (e instanceof net.lal.backrooms.fisher_mill.SlimeBlobEntity) return BlobSounds.BURST;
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
        g.fill(0, 0, W, H, grab() ? 0xFF050303 : 0xFF200505);                  // opaque: the death screen must not show through
        if (grab()) {
            drawGrab(g, ms, W, H);
            return;
        }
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
        // the grab: it hits you as the lunge lands, then keeps lurching at you, harder each time
        long since = ms - LUNGE;
        long phase = since >= 0 ? since % LURCH : LURCH;
        float lurch = phase < 70 ? 1 - phase / 70f : 0;
        if (since >= 0 && since < 110) lurch = Math.max(lurch, 1.4f * (1 - since / 110f));
        scale *= 1 + 0.16f * lurch;
        if (frozenAt < 0 && since > 900 && screamedAgain == 0 && lastScream != null) {          // and screams again
            screamedAgain = 1;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(lastScream), 0.85f, 1.0f));
        }
        float focus = height * 0.5f + (faceY - height * 0.5f) * lunge;       // from its middle to its face
        java.util.Random rnd = new java.util.Random(seed + ms / 33);
        float shake = (ms < LUNGE ? 4 : 15) * (1 - 0.25f * hold) + 26 * lurch;
        int dx = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * W / 320f), dy = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * H / 180f);
        float rise = (1 - lunge) * H * 0.45f;                                  // it comes up from below
        EntityRenderState state = mc.getEntityRenderDispatcher().getRenderer(subject).createRenderState(subject, 1.0f);
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180;
            ls.yRot = 0;
            ls.xRot = 8;                                                      // looking down at you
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
        if (state instanceof net.lal.backrooms.level1.client.SmilerRenderState sm) sm.chasing = true;
        if (state instanceof net.lal.backrooms.lattice.client.OosnaRenderState os) { os.reach = 1; os.watching = true; os.gait = 0; }
        Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(8 + (rnd.nextFloat() - 0.5f) * 3 * (1 - hold)));   // from below: it looms over you
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateZ((float) Math.toRadians((rnd.nextFloat() - 0.5f) * 2.5f));
        Vector3f at = new Vector3f(0, focus, 0);
        g.entity(state, scale, at, rot, tilt, dx - W / 4, (int) (dy + rise) - H / 4, W + W / 4 + dx, (int) (H + H / 4 + dy + rise));
        if (subject instanceof net.lal.backrooms.lattice.OosnaEntity) {         // his tentacles wrap the screen first, then draw back to its edges
            float w = ms < 650 ? ease(ms / 420f) : 0.22f + 0.04f * (float) Math.sin(ms / 90.0);
            for (int k = 0; k < 7; k++) {
                int y0 = (int) (k * H / 7f + Math.sin(ms / 140.0 + k) * H * 0.02), th = (int) (H / 7f * (0.55f + 0.25f * (float) Math.sin(k * 2.1 + ms / 200.0)));
                boolean left = k % 2 == 0;
                int len = (int) (W * (0.45f + 0.55f * (k % 3) / 2f) * w * (ms < 650 ? 1.1f : 1f));
                int x0 = left ? 0 : W - len, x1 = left ? len : W;
                g.fill(x0, y0, x1, y0 + th, 0xFFB5AEA6);
                g.fill(x0, y0, x1, y0 + Math.max(2, th / 6), 0xFF7E7872);
                g.fill(x0, y0 + th - Math.max(2, th / 6), x1, y0 + th, 0xFF6A645F);
            }
        }
        // a red flash when it grabs and each time it lurches; a red pulse at the edges; grain
        if (lurch > 0.3f) g.fill(0, 0, W, H, ((int) (34 * Math.min(1, lurch)) << 24) | 0xC00000);
        int pulse = (int) (60 + 50 * Math.sin(ms / 40.0));
        g.fill(0, 0, W, H / 14, (pulse << 24) | 0x600000);
        g.fill(0, H - H / 14, W, H, (pulse << 24) | 0x600000);
        if ((ms / 33) % 3 == 0) g.fill(0, 0, W, H, 0x18FFFFFF);
    }

    /**
     * The Lifeform's: it comes in close (its head and chest filling the frame), shakes you, then you are lifted: it sinks away
     * below you and shrinks while the edges close in, until there is only black; and you are gone. (Drawn over the death screen.)
     */
    private static void drawGrab(GuiGraphicsExtractor g, long ms, int W, int H) {
        Minecraft mc = Minecraft.getInstance();
        float come = ease(ms / 450f);                                          // it reaches you
        float lift = ease((ms - 900) / 2400f);                                 // then you rise and it falls away
        float fade = Math.max(0, Math.min(1, (ms - 2400) / 2400f));            // and the dark closes
        float face = 1.6f;                                                     // blocks of it across the frame at the end of the reach
        float scale = (H * 0.5f / height) + (H * 0.95f / face - H * 0.5f / height) * come;
        scale *= 1 - 0.55f * lift;
        float focus = faceY + 1.4f * lift;                                           // the picture moves up the body: it drops out of frame below
        java.util.Random rnd = new java.util.Random(seed + ms / 33);
        float shake = (ms < 900 ? 12 : 7) * (1 - fade);
        int dx = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * W / 320f), dy = (int) ((rnd.nextFloat() - 0.5f) * 2 * shake * H / 180f);
        EntityRenderState state = mc.getEntityRenderDispatcher().getRenderer(subject).createRenderState(subject, 1.0f);
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180;
            ls.yRot = 0;
            ls.xRot = 4;
            ls.ageInTicks = ms / 50f;
            ls.walkAnimationPos = 0;
            ls.walkAnimationSpeed = 0;
            ls.lightCoords = 0x500050;
        }
        if (state instanceof SlimeWalkerRenderState w) w.attack = 1;
        Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(6 + 10 * lift));
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).mul(tilt).rotateZ((float) Math.toRadians((rnd.nextFloat() - 0.5f) * 2 + 7 * lift));
        g.entity(state, scale, new Vector3f(0, focus, 0), rot, tilt, dx - W / 4, dy - H / 4, W + W / 4 + dx, H + H / 4 + dy);
        // the dark closes in from the edges, then over everything; the lift is a slow breath out
        int edge = (int) (255 * Math.min(1, lift * 0.9f + fade * 0.4f));
        g.fill(0, 0, W, H / 5, (edge << 24));
        g.fill(0, H - H / 5, W, H, (edge << 24));
        g.fill(0, 0, W / 6, H, (edge << 24));
        g.fill(W - W / 6, 0, W, H, (edge << 24));
        g.fill(0, 0, W, H, ((int) (255 * Math.min(1, fade * fade * 1.15f))) << 24);
        if (ms < 300 && frozenAt < 0 && screamedAgain == 0) {                  // a single wet roar as it takes hold, then nothing
            screamedAgain = 1;
        }
    }
}
