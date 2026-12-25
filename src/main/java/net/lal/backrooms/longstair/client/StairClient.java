package net.lal.backrooms.longstair.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.longstair.Climate;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Mist;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.StairSounds;
import net.lal.backrooms.longstair.StairNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The staircase on your own screen: the number of the step you're standing on, and the white (or the dark) all round. */
public final class StairClient {
    private StairClient() {}

    private static StairNet.Where where;
    private static Num on;
    private static float shown;
    /** How bright the void is, eased: 1 at the Starting Room and over, 0 at the bottom. */
    private static float light = 1;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StairNet.Where.TYPE, (w, c) -> { where = w; until = 0; });
        ClientPlayNetworking.registerGlobalReceiver(StairNet.Ride.TYPE, (w, c) -> ride(w));
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.longstair.StairBlocks.SHOWN, LiftRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(StairClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "step_number"), (g, d) -> draw(g));
    }

    /** The number of the step you're standing on, or null. */
    public static Num step() { return on; }

    public static StairNet.Where where() { return where; }

    // ------------------------------------------------------------------ in a lift

    private static StairNet.Ride ride;
    /** The light in the lift: how far out it is, and (once you've been moved) for how many more ticks it stays so. */
    private static float out;
    private static int still;

    private static void ride(StairNet.Ride r) {
        if (r.phase() == 3) { hide = 24; until = 600; return; }
        if (r.phase() == 4) { fall = 1; return; }
        if (r.phase() == 5) { if (fall > 0) { fall = 0; blind = 1; } return; }
        if (r.phase() == 0) { still = 14; ride = null; } else ride = r;
    }

    private static void lift(Minecraft mc) {
        boolean dark = ride != null && ride.phase() == 2;
        if (still > 0 && ride == null) {
            dark = true;
            if (--still == 0 && !StairView.ready(mc.levelRenderer, mc.player.blockPosition()) && patience++ < 200) still = 1;
            if (still == 0) patience = 0;
        }
        out = dark ? Math.min(1, out + .5f) : Math.max(0, out - .2f);
    }

    private static int patience;

    /** Test hook: how dark it is in the lift, 0 to 1. */
    public static float out() { return out; }

    /** What covers the whole view, under everything else on the screen. */
    public static void under(GuiGraphicsExtractor g) { glare(g); dark(g); }

    private static void dark(GuiGraphicsExtractor g) {
        if (out <= 0) return;
        float a = out;
        if (a < 1 && a > .3f && still == 0) a = (int) (a * 10) % 2 == 0 ? .85f : .25f;                    // (it catches, and catches again)
        g.fill(0, 0, g.guiWidth() * 4, g.guiHeight() * 4, Math.round(255 * a) << 24);
    }

    /** What the display over a lift's doors says: the step it's at, or, on the way, whatever is going by. */
    public static String display(net.minecraft.core.BlockPos at, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return "";
        if (ride != null && at.distToCenterSqr(mc.player.position()) < 25) {
            double t = Math.clamp((mc.level.getGameTime() + pt - ride.start()) / Math.max(1, ride.ticks()), 0, 1);
            t = t * t * (3 - 2 * t);
            var a = java.math.BigInteger.valueOf(ride.from().n());
            var d = java.math.BigInteger.valueOf(ride.to().n()).subtract(a);
            return new Num(0, a.add(new java.math.BigDecimal(d).multiply(java.math.BigDecimal.valueOf(t)).toBigInteger()).longValue()).text();
        }
        if (!LongStair.in(mc.level) || where == null) return "";
        if (at.getX() < LongStair.ROOM_END && Math.hypot(at.getX(), at.getZ()) > LongStair.WALL) return "0";
        return where.base().plus(LongStair.under(at.getY() - 2)).text();
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !LongStair.in(mc.level)) { StepNumber.clear(mc); on = null; shown = 0; where = null; light = 1; high = mist = stare = 0; blind = fall > 0 ? 1 : Math.max(0, blind - .01f); fall = 0; room = 1; hide = 0; ride = null; out = 0; still = 0; return; }
        lift(mc);
        Num now = null;
        if (behind() >= 0) { mist = stare = 0; hide = 0; }
        else if (where != null) {
            double x = p.getX() - where.x(), z = p.getZ() - where.z(), k = p.getY() * 2;
            if (p.onGround() && LongStair.onStairs(x, z) && Math.abs(k - Math.rint(k)) < .02) now = where.base().plus(Math.round(k));
            Num near = where.x() == 0 && Math.hypot(x, z) > 60 ? Num.ZERO : where.base().plus(LongStair.under(p.getY()));
            float want = near.side() >= 0 ? 1 : (float) Math.max(0, 1 - near.depth());
            if (near.lap() < 0) tear(mc, p);
            else light = Mth.approach(light, want, .02f);
            high = Mth.approach(high, near.side() > 0 ? (float) near.depth() : 0, .02f);
            boolean in = where.x() == 0 && p.getY() > -3 && p.getY() < LongStair.ROOM_H;
            room = Mth.approach(room, in ? 1 : 0, .04f);
            float m = in ? 0 : (float) Mist.at(near, mc.level.getGameTime());
            if (hide > 0 && until > 0) { m = 1; until--; }
            else if (hide > 0) { m = 1; if (--hide == 0 && !StairView.ready(mc.levelRenderer, p.blockPosition())) hide = 1; }
            mist = Mth.approach(mist, m, hide > 0 ? .05f : .012f);
            stare(mc, p, x, z);
            wisps(mc, p);
            air(mc, p, near, in);
            slide(mc, p);
            if (fall > 0) falling(mc, p);
        }
        if (now == null || out > 0) StepNumber.clear(mc);
        else StepNumber.show(mc, where.x(), where.z(), (int) Math.round(p.getY() * 2), now.real() ? now.text() : garbage(now, mc.level.getGameTime()), light);
        if (now != null) on = now;
        shown = Mth.approach(shown, now != null ? 1 : 0, .25f);
        if (shown == 0) on = null;
    }

    // ------------------------------------------------------------------ light and mist

    /** How far up you are (0 at the Starting Room, 1 at the top), how thick the mist is, and how much of the Starting Room's own haze there is; all eased. */
    private static float high, mist, room = 1;
    /** Ticks for which the mist is closed in, because you're being moved to another shaft. */
    private static int hide;
    /** ... and for how long at most it waits for that. */
    private static int until;
    /** How much of the glare there is in your eyes, and how blind it has left you. */
    private static float stare, blind;

    public static float mist() { return mist; }

    /** The step you're nearest to, or null if you're nowhere near the stairs. */
    static Num near() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (where == null || p == null) return null;
        double x = p.getX() - where.x(), z = p.getZ() - where.z();
        return where.x() == 0 && Math.hypot(x, z) > 60 ? Num.ZERO : where.base().plus(LongStair.under(p.getY()));
    }

    static boolean inRoom() { LocalPlayer p = Minecraft.getInstance().player; return where != null && where.x() == 0 && p.getY() > -3 && p.getY() < LongStair.ROOM_H; }

    static boolean riding() { return ride != null; }

    public static float blind() { return blind; }

    /** What the light that is everywhere is multiplied by. Down below the steps next to you can still just be made out. */
    public static float ambient() { int b = behind(); return b == net.lal.backrooms.longstair.Doors.CHAMBER ? .3f : b >= 0 ? 1 : on() ? (.13f + .87f * light) * (1 + .3f * high) : 1; }

    /** Which of the places behind the doors you're in, or -1. */
    private static int behind() { Minecraft mc = Minecraft.getInstance(); return mc.level == null || mc.player == null || !LongStair.in(mc.level) ? -1 : net.lal.backrooms.longstair.Doors.place(mc.player.getX(), mc.player.getZ()); }

    private static boolean on() { Minecraft mc = Minecraft.getInstance(); return mc.level != null && LongStair.in(mc.level) && where != null && behind() < 0; }

    /** High up, looking out past the steps at the white burns: it washes everything out, and if you go on looking you can't see at all for a while. */
    private static void stare(Minecraft mc, LocalPlayer p, double x, double z) {
        boolean at = false;
        if (high > .25f && ride == null && mist < .5f) {
            Vec3 eye = p.getEyePosition(), to = p.getViewVector(1);
            if (to.x * x + to.z * z > -.2 * Math.hypot(x, z)) at = mc.level.clip(new ClipContext(eye, eye.add(to.scale(56)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
        }
        float k = (high - .25f) / .75f;
        stare = Mth.clamp(at ? stare + .004f + .012f * k : stare - .02f, 0, 1);
        if (stare >= 1 && blind < .3f) blind = 1;
        else blind = Math.max(0, blind - (blind > .6f ? .006f : .01f));
        if (blind > .3f) stare = Math.min(stare, .6f);
    }

    private static void glare(GuiGraphicsExtractor g) {
        float a = Math.max(stare * stare * .7f * Math.min(1, high * 1.4f), Math.max(blind, Mth.clamp((fall - 20) / 70f, 0, 1)));
        if (a > .004f) g.fill(0, 0, g.guiWidth() * 4, g.guiHeight() * 4, Math.round(255 * Math.min(1, a)) << 24 | 0xFFFFFA);
    }

    /** Ticks since a long fall began to end, or 0. */
    private static int fall;
    /** What the air is like: how hot, for the bars. */
    private static double degrees = 15;

    /** The temperature to be shown with the other bars, or NaN anywhere else. */
    public static double degrees() { return on() ? degrees : Double.NaN; }

    /** Your own footsteps, a great many of them, all round. */
    private static void falling(Minecraft mc, LocalPlayer p) {
        fall++;
        var r = p.getRandom();
        for (int i = 0; i < 1 + fall / 40; i++) if (r.nextInt(3) == 0)
            mc.level.playLocalSound(p.getX() + r.nextGaussian() * 6, p.getY() + r.nextGaussian() * 6, p.getZ() + r.nextGaussian() * 6, StairSounds.STEP, SoundSource.AMBIENT, Math.min(1, fall / 60f), .85f + r.nextFloat() * .25f, false);
        if (fall % 40 == 20) mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), StairSounds.MANY, SoundSource.AMBIENT, Math.min(1, fall / 120f), 1, false);
    }

    private static long gustAt;
    private static double slideX, slideZ;

    /** On ice you keep going the way you were going, unless you crouch. */
    private static void slide(Minecraft mc, LocalPlayer p) {
        var d = p.getDeltaMovement();
        boolean on = p.onGround() && !p.isCrouching() && !p.getAbilities().flying && (mc.level.getBlockState(p.blockPosition()).is(net.lal.backrooms.longstair.RemainBlocks.ICE) || mc.level.getBlockState(net.minecraft.core.BlockPos.containing(p.getX(), p.getY() + .1, p.getZ())).is(net.lal.backrooms.longstair.RemainBlocks.ICE));
        if (!on) { slideX = d.x; slideZ = d.z; return; }
        slideX += (d.x - slideX) * .11; slideZ += (d.z - slideZ) * .11;
        p.setDeltaMovement(slideX, d.y, slideZ);
    }


    /** The weather you can see and hear: a gust coming (the mist streams past, and the sound rises), and snow in the cold. */
    private static void air(Minecraft mc, LocalPlayer p, Num near, boolean in) {
        long now = mc.level.getGameTime();
        degrees += (Climate.degrees(near, in, now) - degrees) * .1;
        if (in) return;
        var r = p.getRandom();
        int g = Climate.gust(near, now);
        double a = g < 0 ? 0 : Climate.way(near, now - g), v = g < 0 ? 0 : .15 + .75 * Math.min(1, g / (double) Climate.WARN);
        if (g >= 0) {
            for (int i = 0; i < 2 + g / 8; i++) mc.level.addParticle(ParticleTypes.CLOUD, p.getX() + r.nextGaussian() * 5 - Math.cos(a) * 5, p.getY() + 1 + r.nextGaussian() * 2.5, p.getZ() + r.nextGaussian() * 5 - Math.sin(a) * 5, Math.cos(a) * v, 0, Math.sin(a) * v);
            if (g <= 2 && now - gustAt > 100) { gustAt = now; mc.level.playLocalSound(p.getX() - Math.cos(a) * 3, p.getY() + 1, p.getZ() - Math.sin(a) * 3, StairSounds.GUST, SoundSource.WEATHER, 1, 1, false); }       // (the sound is as long as the warning and the push)
        }
        Climate.Weather w = Climate.weather(near);
        int snow = w == Climate.Weather.ICE ? 14 : degrees < -12 && near.side() > 0 ? 3 : 0;
        for (int i = 0; i < snow; i++) mc.level.addParticle(ParticleTypes.SNOWFLAKE, p.getX() + r.nextGaussian() * 8, p.getY() + 2 + r.nextGaussian() * 5, p.getZ() + r.nextGaussian() * 8, .06 + Math.cos(a) * v, -.05, .04 + Math.sin(a) * v);
    }

    /** Wisps drifting between the steps, more of them where it's thick. */
    private static void wisps(Minecraft mc, LocalPlayer p) {
        if (room > .5f || light < .15f || p.getRandom().nextFloat() > .1f + mist * .9f) return;
        var r = p.getRandom();
        mc.level.addParticle(ParticleTypes.WHITE_SMOKE, p.getX() + r.nextGaussian() * 7, p.getY() - 2 + r.nextGaussian() * 4, p.getZ() + r.nextGaussian() * 7, r.nextGaussian() * .01, .02, r.nextGaussian() * .01);
    }

    /** A number that has gone round past its end: the figures are there, but they won't hold still, and some of them aren't figures. */
    private static String garbage(Num n, long now) {
        StringBuilder s = new StringBuilder(n.text());
        var r = net.minecraft.util.RandomSource.create(n.n() * 31 + now / 7);
        for (int i = 0; i < 5; i++) s.setCharAt(r.nextInt(s.length()), "0123456789-,#?ÿ�".charAt(r.nextInt(16)));
        if (r.nextInt(4) == 0) s.insert(r.nextInt(s.length()), "-");
        return s.toString();
    }

    /** Past the end the void can't settle on what it is: black, white, black. Never quicker than twice a second. */
    private static float torn = 0;
    private static int hold;

    private static void tear(Minecraft mc, LocalPlayer p) {
        var r = p.getRandom();
        if (--hold <= 0) { hold = 12 + r.nextInt(50); torn = torn > .5f ? r.nextFloat() * .1f : .75f + r.nextFloat() * .25f; }
        light = torn;
        if (r.nextInt(50) != 0) return;
        double x = p.getX() + r.nextGaussian() * 8, y = p.getY() + r.nextGaussian() * 5, z = p.getZ() + r.nextGaussian() * 8;      // the same bit of a sound, over and over
        float pitch = .5f + r.nextFloat();
        for (int i = 0, n = 3 + r.nextInt(6); i < n; i++) mc.getSoundManager().playDelayed(new net.minecraft.client.resources.sounds.SimpleSoundInstance(StairSounds.TORN, SoundSource.AMBIENT, .6f, pitch, net.minecraft.util.RandomSource.create(5), x, y, z), i * 2);
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (on == null || shown < .05f) return;
        Minecraft mc = Minecraft.getInstance();
        String s = on.real() ? on.text() : garbage(on, mc.level.getGameTime());
        int a = Math.round(255 * shown);
        g.text(mc.font, s, (g.guiWidth() - mc.font.width(s)) / 2, g.guiHeight() - 72, a << 24 | 0xF2F2EC, true);
    }

    /** White all round, and darker the further down. The Starting Room has its own haze. */
    public static void fog(FogData d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !LongStair.in(mc.level)) return;
        int b = behind();
        if (b >= 0) {
            long t = mc.level.getGameTime();
            boolean wrong = b == net.lal.backrooms.longstair.Doors.GLITCH;
            float g = b == net.lal.backrooms.longstair.Doors.WHITE ? 1 : b == net.lal.backrooms.longstair.Doors.OWN ? .9f : wrong && t % 97 < 3 ? .5f : 0, to = wrong ? 60 : b == net.lal.backrooms.longstair.Doors.CHAMBER ? 40 : 46;
            d.color.set(wrong && t % 61 < 2 ? .5f : g, g, wrong && t % 61 < 2 ? .5f : g, d.color.w);
            d.environmentalStart = 0;
            d.renderDistanceStart = to * .4f;
            d.environmentalEnd = to;
            d.renderDistanceEnd = to;
            return;
        }
        float v = Mth.lerp(room, Mth.lerp(high, .93f, 1), .74f) * light;
        d.color.set(v, v, v * Mth.lerp(high, .985f, 1), d.color.w);
        float far = Mth.lerp(room, 104, 88) * (float) Math.pow(.13, 1 - light), end = far * (float) Math.pow(4.5 / far, mist);
        d.environmentalStart = 0;
        d.renderDistanceStart = end * .5f;
        d.environmentalEnd = end;
        d.renderDistanceEnd = end;
    }
}
