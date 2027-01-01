package net.lal.backrooms.level1;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Thirst: in Level 1 it is 100 when you arrive, and the heat takes it. About a point every 12 seconds in
 * the ordinary 27 degrees, twice as fast in the fog, three times in a heat spike (and both, in both).
 * Almond Water gives back 40, Almond Milk 30, a bottle of puddle water 25 (and Hydrolitis). At 0 you
 * slow down, then it starts to hurt: a point of damage every 5 seconds until you drink. Out of Level 1
 * it comes back by itself, slowly.
 */
public final class Thirst {
    public static final float MAX = 100, ALMOND_WATER = 40, ALMOND_MILK = 30, PUDDLE = 25;
    /** Lost per second in the ordinary heat. */
    public static final float BASE = 1 / 12f;
    public static final AttachmentType<Float> THIRST = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "thirst"), b -> b.persistent(Codec.FLOAT).initializer(() -> MAX)
                    .syncWith(net.minecraft.network.codec.ByteBufCodecs.FLOAT, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.targetOnly()));
    /** Test hook: thirst stands still. */
    public static volatile boolean paused;

    private Thirst() {}

    /** Loads the class (and so registers the attachment) at start-up, before anyone joins: it is synced to the player's client. */
    public static void init() {}

    public static float get(Player p) {
        Float v = p.getAttached(THIRST);
        return v == null ? MAX : v;
    }

    public static void set(Player p, float v) {
        p.setAttached(THIRST, Math.clamp(v, 0, MAX));
    }

    public static void add(Player p, float d) {
        set(p, get(p) + d);
    }

    /** Thirst lost per second here and now. */
    public static float rate(float temperature, float fog) {
        float r = BASE;
        if (temperature > 32) r *= 1 + 2 * Math.clamp((temperature - 32) / 14f, 0, 1);
        if (fog > 0.2f) r *= 2;
        return r;
    }

    /** Once a second, for each player. */
    static void second(ServerLevel L, ServerPlayer p, boolean inLevel1, float temperature, float fog) {
        if (inLevel1) Level1Items.fanSecond(L, p);
        if (paused || p.isCreative() || p.isSpectator() || !p.isAlive() || net.lal.backrooms.level1.halls.Garden.gone(p) >= net.lal.backrooms.level1.halls.Garden.SLOW) return;
        float before = get(p);
        float now;
        if (inLevel1) {
            now = Math.clamp(before - rate(temperature, fog) * (Level1Items.fanning(p) ? 0.5f : 1f), 0, MAX);
        } else {
            double sec = net.lal.backrooms.vitals.Vitals.secondsPerPoint(p.level().dimension());     // the other levels: a rate of their own
            if (sec <= 0) {
                if (before < MAX) set(p, before + 0.5f);
                return;
            }
            now = Math.clamp(before - (float) (1 / sec) * net.lal.backrooms.longstair.Perils.thirst(p) * net.lal.backrooms.pipes.Dangers.thirst(p), 0, MAX);
        }
        set(p, now);
        if (before >= 25 && now < 25) p.sendOverlayMessage(Component.literal("Your mouth's dry. You need something to drink."));
        if (before > 0 && now <= 0) p.sendOverlayMessage(Component.literal("Parched. Your head's pounding, your legs are heavy. Drink something."));
        if (now <= 0) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, false));
            if (L.getGameTime() % 100 < 20) p.hurtServer(L, L.damageSources().dryOut(), 1);
        } else if (now < 10) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, false, false));
    }
}
