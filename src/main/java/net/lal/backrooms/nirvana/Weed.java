package net.lal.backrooms.nirvana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.mind.Director;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

/**
 * What smoking does to the mind (Beta 1.2, 13 Dec). Every hit of a joint or the bong adds to a High and to your tolerance.
 *
 * <ul>
 * <li><b>Relief, then the cost.</b> For the first {@link #RELIEF} seconds after a hit your sanity creeps up a little (less the more tolerant
 *     you are); after that it wears down, slowly at first, faster the more tolerant you are.</li>
 * <li><b>Tolerance</b> goes up with every hit and only wears off slowly (about twenty minutes of play to clear completely), so smoking
 *     again and again makes everything stronger: less relief, more cost, more visions. It is what the High's amplifier (0 to 3) shows.</li>
 * <li><b>Visions.</b> Now and then something that isn't there: a sound too far off to name, a door that isn't open, a stretch of
 *     wall that isn't quite the pattern, a breath of silence, your own footstep a moment late. Most have nothing to do with Momo. About one
 *     in {@link #MOMO_ONE_IN} is a sound that could be hers; it is only a sound, it has a cooldown of {@link #MOMO_COOLDOWN_MIN} minutes, and nothing
 *     follows it: she is not summoned, her spawn rate and her mind are not touched.</li>
 * <li>The rest (the view swaying and the light, distant sounds going dull) is on the client: {@code WeedClient}.</li>
 * </ul>
 *
 * <p>All numbers are [DEFAULT]: nobody has played them.
 */
public final class Weed {
    /** Seconds after a hit in which sanity still creeps up. */
    public static final int RELIEF = 20;
    /** One vision in this many that happens is a sound that could be hers. */
    public static final int MOMO_ONE_IN = 70;
    public static final int MOMO_COOLDOWN_MIN = 25;

    public static final AttachmentType<Float> TOLERANCE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "weed_tolerance"), b -> b.persistent(Codec.FLOAT).initializer(() -> 0f)
                    .syncWith(net.minecraft.network.codec.ByteBufCodecs.FLOAT, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.targetOnly()));

    private static final class Session {
        long lastHit = Long.MIN_VALUE / 2, lastMomo = Long.MIN_VALUE / 2;
        int visions;
    }

    private record Echo(UUID who, long due, String sound, float vol) {}

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final List<Echo> ECHOES = new ArrayList<>();
    /** Test hooks. */
    public static volatile boolean quiet;
    public static volatile String lastVision = "";
    public static volatile int momoVisions;

    private Weed() {}

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Weed::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> clear());
    }

    public static void clear() {
        SESSIONS.clear();
        ECHOES.clear();
    }

    public static float tolerance(net.minecraft.world.entity.player.Player p) {
        Float v = p.getAttached(TOLERANCE);
        return v == null ? 0 : v;
    }

    public static void setTolerance(net.minecraft.world.entity.player.Player p, float v) {
        p.setAttached(TOLERANCE, Math.clamp(v, 0, 1));
    }

    /** How far gone this tolerance is: 0 to 3. */
    public static int tier(float tol) {
        return tol < 0.25f ? 0 : tol < 0.5f ? 1 : tol < 0.75f ? 2 : 3;
    }

    /** One hit. strength: 1 for a joint's, about 2.2 for a bong's. */
    public static void hit(ServerPlayer p, float strength) {
        Session s = SESSIONS.computeIfAbsent(p.getUUID(), k -> new Session());
        s.lastHit = p.level().getGameTime();
        float tol = tolerance(p);
        setTolerance(p, tol + 0.07f * strength);
        int dur = (int) (20 * (60 + 35 * strength));                       // a joint hit: a minute and a half; the bong: two and a half
        MobEffectInstance cur = p.getEffect(NirvanaEffects.HIGH);
        if (cur != null) dur = Math.min(20 * 60 * 6, dur + cur.getDuration() / 2);
        p.addEffect(new MobEffectInstance(NirvanaEffects.HIGH, dur, tier(tolerance(p)), false, true, true));
    }

    /** Sanity per second from the High, given seconds since the last hit and the tolerance (positive: relief). */
    public static float sanityRate(float secondsSince, float tol) {
        if (secondsSince < RELIEF) return 0.15f * (1 - tol);
        return -(0.04f + 0.16f * tol) * Math.min(1f, (secondsSince - RELIEF) / 40f);
    }

    /** Vision chance per second at this tolerance (only once the first rush has passed). */
    public static float visionChance(float tol) {
        return 0.010f + 0.035f * tol;
    }

    static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        for (int i = ECHOES.size() - 1; i >= 0; i--) {
            Echo e = ECHOES.get(i);
            if (e.due > now) continue;
            ECHOES.remove(i);
            ServerPlayer p = server.getPlayerList().getPlayer(e.who);
            if (p != null && p.isAlive()) Director.phantom(p, p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 180).scale(1.5)), e.sound, e.vol);
        }
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            float tol = tolerance(p);
            if (tol > 0 && !p.hasEffect(NirvanaEffects.HIGH)) setTolerance(p, tol - 1f / 1200f);      // wears off, slowly
            if (!p.hasEffect(NirvanaEffects.HIGH) || p.isSpectator() || !p.isAlive() || quiet) continue;
            Session s = SESSIONS.computeIfAbsent(p.getUUID(), k -> new Session());
            float since = (now - s.lastHit) / 20f;
            if (!p.isCreative()) Sanity.add(p, sanityRate(since, tol));
            if (since > 8 && p.getRandom().nextFloat() < visionChance(tol)) vision(p, p.getRandom(), s, now, tol);
        }
    }

    /** Something that is not there. Chosen at random every time, with no pattern to find. */
    static void vision(ServerPlayer p, RandomSource r, Session s, long now, float tol) {
        s.visions++;
        boolean momo = r.nextInt(MOMO_ONE_IN) == 0 && now - s.lastMomo > MOMO_COOLDOWN_MIN * 60L * 20L && MomoSpawner.inBackrooms((ServerLevel) p.level(), p);
        if (momo) {
            s.lastMomo = now;
            momoVisions++;
            lastVision = "momo";
            Director.weed(p, r, "momo");
            return;
        }
        int roll = r.nextInt(100);
        String kind = roll < 34 ? "sound" : roll < 46 ? "door" : roll < 64 ? "shift" : roll < 76 ? "silence" : "echo";
        lastVision = kind;
        if (kind.equals("echo")) {
            // your own step, a moment late (the time seems to slip)
            var step = p.level().getBlockState(p.blockPosition().below()).getSounds(p.level()).stepSound();
            Identifier id = step.flatMap(h -> h.unwrapKey()).map(k -> k.identifier()).orElse(null);
            if (id != null) ECHOES.add(new Echo(p.getUUID(), now + 30 + r.nextInt(60), id.toString(), 0.35f));
            return;
        }
        if (!Director.weed(p, r, kind)) Director.weed(p, r, "sound");              // (no door in range, no wallpaper: a sound instead)
    }
}
