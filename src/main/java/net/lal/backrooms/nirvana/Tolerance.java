package net.lal.backrooms.nirvana;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Tolerance to Peace: 0 to 1, saved and synced to the player. Each hit raises it, time lowers it, and the more you have the shorter the Peace
 * a hit gives (down to half at full tolerance). The TOLERANCE bar (client) shows only while weed is in the hotbar. All numbers [DEFAULT].
 */
public final class Tolerance {
    public static final AttachmentType<Float> TOLERANCE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tolerance"),
            b -> b.persistent(Codec.FLOAT).initializer(() -> 0f).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));
    /** Tolerance gained by a joint hit; a pipe is 1.5x, a bong 2.2x. */
    public static final float PER_HIT = 0.07f;
    /** Lost per second (5% a minute). */
    public static final float DECAY = 1f / 1200f;

    private Tolerance() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 20 != 0) return;
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                float t = get(p);
                if (t > 0) set(p, t - DECAY);
            }
        });
    }

    public static float get(Player p) {
        Float v = p.getAttached(TOLERANCE);
        return v == null ? 0 : v;
    }

    public static void set(Player p, float v) {
        p.setAttached(TOLERANCE, Math.clamp(v, 0, 1));
    }

    /** What one hit of this strength does: the share of its Peace you still get (1 down to 0.5), then tolerance rises. */
    public static float hit(Player p, float strength) {
        float t = get(p);
        set(p, t + PER_HIT * strength);
        return 1f - 0.5f * t;
    }
}
