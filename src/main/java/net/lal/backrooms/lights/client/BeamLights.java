package net.lal.backrooms.lights.client;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.lights.LightsConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The light that carried things give, as you see it. Every frame each light near the camera is worked out afresh from where its
 * holder is and looks in that very frame, and handed to the world's shaders ({@link BeamShaders}), which light each pixel by it: no
 * block is changed, so there is nothing to catch up when you turn, and nothing to flicker.
 *
 * <p>Where the world is drawn by another mod (Sodium, Iris) those shaders aren't used, and unseen light blocks stand in, on this
 * computer only: a new one is always lit before the old one goes out.
 */
public final class BeamLights {
    private BeamLights() {}

    /** A light: where, how far it reaches, which way (half its width in radians; 0: all round), its colour times its strength, how far till something's in the way, and its block light. */
    private record Glow(Vec3 at, double reach, Vec3 aim, double width, float r, float g, float b, double clear, int level) {}

    private static final double FAR = 48;
    /** How wide the flashlight's beam is, and the headlamp's: half the angle, in radians. */
    private static final double FLASHLIGHT = Math.toRadians(32), HEADLAMP = Math.toRadians(36);
    private static final float[][] CHEM = {{.35f, 1, .35f}, {.35f, .55f, 1}, {1, .55f, .2f}, {1, .45f, .8f}, {1, .95f, .35f}};
    private static final boolean OTHERS_DRAW = List.of("sodium", "iris", "canvas", "vulkanmod").stream().anyMatch(FabricLoader.getInstance()::isModLoaded);

    private static int drawn;
    /** Lights in the last frame (tests). */
    public static int drawn() { return drawn; }

    /** Whether light is drawn as real beams (else as unseen blocks). */
    public static boolean beams() {
        String d = LightsConfig.get().draw;
        return BeamShaders.fits() && !d.equals("blocks") && (d.equals("beams") || !OTHERS_DRAW);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> blocks(mc));
    }

    // ------------------------------------------------------------------ what's shining

    /** How strong a battery's light is: 1, then down to a quarter over its last two minutes. */
    public static float charge(ItemStack s) {
        int fade = LightsConfig.get().fadeSeconds, left = s.getMaxDamage() - 1 - s.getDamageValue();
        return fade <= 0 || left >= fade ? 1 : .25f + .75f * Math.max(0, left) / fade;
    }

    private static boolean charged(ItemStack s) { return s.getDamageValue() < s.getMaxDamage() - 1; }

    private static ItemStack held(LivingEntity e, java.util.function.Predicate<ItemStack> is) {
        return is.test(e.getMainHandItem()) ? e.getMainHandItem() : is.test(e.getOffhandItem()) ? e.getOffhandItem() : null;
    }

    private static List<Glow> of(LivingEntity e, float partial, Camera eyes) {
        List<Glow> out = new ArrayList<>(2);
        if (e.isSpectator() || !e.isAlive()) return out;
        ItemStack torch = held(e, s -> s.is(Lights.FLASHLIGHT) && Lights.isOn(s) && charged(s));
        ItemStack lamp = e.getItemBySlot(EquipmentSlot.HEAD);
        if (!lamp.is(CampItems.HEADLAMP) || !charged(lamp)) lamp = null;
        boolean mine = eyes != null && e == eyes.entity() && !eyes.isDetached();
        Vec3 eye = mine ? eyes.position() : e.getEyePosition(partial);
        if (torch != null || lamp != null) {
            Vec3 look = mine ? new Vec3(eyes.forwardVector().x(), eyes.forwardVector().y(), eyes.forwardVector().z()) : e.getViewVector(partial);
            var hit = e.level().clip(new ClipContext(eye, eye.add(look.scale(Lights.BEAM)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e));
            double len = hit.getType() == HitResult.Type.MISS ? Lights.BEAM : hit.getLocation().distanceTo(eye);
            if (torch != null) {
                // from the hand that holds it, and aimed at what you're looking at (never through the wall you're up against)
                boolean right = (e.getMainArm() == HumanoidArm.RIGHT) == (torch == e.getMainHandItem());
                float yaw = (float) Math.toRadians(e.getViewYRot(partial));
                double out1 = Math.min(1, len / 2.5);
                Vec3 side = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)).scale((right ? .24 : -.24) * out1);
                Vec3 from = eye.add(side).add(0, -.2 * out1, 0).add(look.scale(mine ? 0 : .5 * out1));
                Vec3 aim = eye.add(look.scale(Math.max(6, len))).subtract(from).normalize();
                float k = charge(torch), warm = 1 - k;
                out.add(new Glow(from, Lights.BEAM + 4, aim, FLASHLIGHT, 1.25f * k, (1.17f - .28f * warm) * k, (.98f - .62f * warm) * k, mine ? 999 : len, 15));
            }
            if (lamp != null) {
                float k = .8f * charge(lamp), warm = 1 - charge(lamp);
                out.add(new Glow(eye.add(0, .15, 0), 17, look, HEADLAMP, k, (.97f - .25f * warm) * k, (.95f - .55f * warm) * k, mine ? 999 : Math.min(len, 16), 12));
            }
        }
        if (!(e instanceof Player)) return out;
        ItemStack s;
        Vec3 near = eye.add(0, -.35, 0);
        if (held(e, i -> i.is(Lights.LANTERN)) != null) out.add(new Glow(near, 14, Vec3.ZERO, 0, 1.15f, .84f, .5f, 0, 14));
        else if (held(e, i -> i.is(CampGear.CAMP_LANTERN.asItem())) != null) out.add(new Glow(near, 14, Vec3.ZERO, 0, 1.15f, .95f, .72f, 0, 14));
        else if (held(e, i -> i.is(CampGear.JAR_CANDLE.asItem())) != null) out.add(new Glow(near, 10, Vec3.ZERO, 0, .85f, .55f, .26f, 0, 11));
        else for (int i = 0; i < CampGear.CHEM_LIGHTS.size(); i++) {
            var c = CampGear.CHEM_LIGHTS.get(i).asItem();
            if (held(e, x -> x.is(c)) == null) continue;
            float[] col = CHEM[i % CHEM.length];
            out.add(new Glow(near, 9, Vec3.ZERO, 0, col[0] * .6f, col[1] * .6f, col[2] * .6f, 0, 9));
            break;
        }
        if (held(e, i -> i.is(Level1Items.GLOW_STICK_LIT)) != null) out.add(new Glow(near, 9, Vec3.ZERO, 0, .22f, .66f, .26f, 0, 10));
        return out;
    }

    private static List<Glow> all(Minecraft mc, float partial, Camera cam) {
        List<Glow> out = new ArrayList<>();
        Vec3 at = cam.position();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity l) || e.distanceToSqr(at) > FAR * FAR) continue;
            if (e instanceof SmilerEntity) out.add(new Glow(e.getPosition(partial).add(0, 1.6, 0), 6, Vec3.ZERO, 0, .2f, .24f, .28f, 0, 7));     // its grin: dim, and cold
            else out.addAll(of(l, partial, cam));
        }
        if (out.size() > BeamShaders.MAX) {
            out.sort(Comparator.comparingDouble(g -> g.at.distanceToSqr(at)));
            return out.subList(0, BeamShaders.MAX);
        }
        return out;
    }

    /** What light someone's own hands and body get from what they hold (0: none). Lit even where a beam only points away from them. */
    public static int onHolder(Entity e) {
        if (!(e instanceof LivingEntity l) || !beams()) return 0;
        int best = 0;
        for (Glow g : of(l, 1, null)) best = Math.max(best, g.width > 0 ? 7 : g.level - 2);
        return best;
    }

    /** The light carried things give at your own feet (for sounds that listen for the dark). */
    public static int near(Player p) {
        int best = 0;
        for (Glow g : of(p, 1, null)) best = Math.max(best, g.level - 2);
        return best;
    }

    // ------------------------------------------------------------------ to the shaders

    /** Writes the lights after the fog: nearest first, from the camera. The menus' fog gets none. */
    public static void write(ByteBuffer to, int o, boolean world) {
        for (int i = 0; i < BeamShaders.SIZE - BeamShaders.OFFSET; i += 4) to.putFloat(o + i, 0);
        if (!world) return;
        drawn = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !beams()) return;
        Camera cam = mc.gameRenderer.mainCamera();
        List<Glow> lights = all(mc, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), cam);
        float k = (float) LightsConfig.get().brightness;
        int n = 0;
        for (Glow g : lights) {
            Vec3 p = g.at.subtract(cam.position());
            int a = o + 16 + n * 16, b = a + BeamShaders.MAX * 16, c = b + BeamShaders.MAX * 16;
            put(to, a, p.x, p.y, p.z, g.reach);
            put(to, b, g.aim.x, g.aim.y, g.aim.z, g.width);
            put(to, c, g.r * k, g.g * k, g.b * k, g.clear);
            n++;
        }
        to.putFloat(o, n);
        drawn = n;
    }

    private static void put(ByteBuffer to, int o, double x, double y, double z, double w) {
        to.putFloat(o, (float) x).putFloat(o + 4, (float) y).putFloat(o + 8, (float) z).putFloat(o + 12, (float) w);
    }

    // ------------------------------------------------------------------ or as blocks

    /** Unseen lights put down on this computer, and the tick each was last wanted. */
    private static final Map<BlockPos, Long> DOWN = new HashMap<>();
    private static ClientLevel downIn;
    private static final int LINGER = 6;

    /** Unseen light blocks down on this computer (tests). */
    public static int blocksDown() { return DOWN.size(); }

    private static void blocks(Minecraft mc) {
        if (downIn != mc.level) { DOWN.clear(); downIn = mc.level; }
        if (mc.level == null || mc.player == null) return;
        if (beams() && DOWN.isEmpty()) return;
        long now = mc.level.getGameTime();
        if (!beams()) {
            Map<BlockPos, Integer> want = new HashMap<>();
            for (Glow g : all(mc, 1, mc.gameRenderer.mainCamera())) {
                if (g.width == 0) { want.merge(BlockPos.containing(g.at), g.level, Math::max); continue; }
                double len = mc.level.clip(new ClipContext(g.at, g.at.add(g.aim.scale(Lights.BEAM)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getLocation().distanceTo(g.at);
                double top = Math.min(1, g.r / .9);
                for (double[] st : Lights.STEPS) if (st[0] <= Math.min(len, g.reach)) want.merge(BlockPos.containing(g.at.add(g.aim.scale(st[0]))), Math.max(1, (int) Math.round(Math.min(st[1], g.level) * top)), Math::max);
                if (len < 3.5) want.merge(BlockPos.containing(g.at.add(g.aim.scale(Math.max(0, len - .6)))), Math.max(1, (int) Math.round(Math.min(14, g.level) * top)), Math::max);
            }
            for (var w : want.entrySet()) {
                BlockState here = mc.level.getBlockState(w.getKey());
                if (!here.isAir() && !here.is(Lights.HELD_LIGHT)) continue;
                BlockState lit = Lights.HELD_LIGHT.defaultBlockState().setValue(Lights.HeldLightBlock.LEVEL, w.getValue());
                if (here != lit) mc.level.setBlock(w.getKey(), lit, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                DOWN.put(w.getKey().immutable(), now);
            }
        }
        for (Iterator<Map.Entry<BlockPos, Long>> it = DOWN.entrySet().iterator(); it.hasNext(); ) {      // an old one goes only once the new ones have been drawn
            var d = it.next();
            if (now - d.getValue() >= 0 && now - d.getValue() < LINGER) continue;
            if (mc.level.getBlockState(d.getKey()).is(Lights.HELD_LIGHT)) mc.level.setBlock(d.getKey(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            it.remove();
        }
    }
}
