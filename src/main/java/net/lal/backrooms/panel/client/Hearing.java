package net.lal.backrooms.panel.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.client.FunDull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** The sound the panel is playing you: all round, or some way off in front of you, or that with a wall between (then everything you hear is dulled, while it lasts). */
public final class Hearing {
    private Hearing() {}

    /** How dull a wall makes it, 0 to 1. */
    private static final float WALL = .75f;
    private static SoundInstance now;
    public static String id = "";
    private static int t;

    static void init() {
        Link.on("sound", Hearing::play);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (now != null && ++t > 10 && !mc.getSoundManager().isActive(now)) stop(); });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> stop());
    }

    private static void play(CompoundTag d) {
        stop();
        Minecraft mc = Minecraft.getInstance();
        id = d.getStringOr("id", "");
        if (id.isEmpty() || mc.player == null) return;
        double far = d.getDoubleOr("far", 0);
        Vec3 at = mc.player.getEyePosition().add(mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(far));
        boolean wall = d.getBooleanOr("wall", false), round = far < .5;
        now = new SimpleSoundInstance(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id), SoundSource.MASTER, d.getFloatOr("volume", 1) * (wall ? .6f : 1), d.getFloatOr("pitch", 1), SoundInstance.createUnseededRandom(),
                false, 0, round ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR, round ? 0 : at.x, round ? 0 : at.y, round ? 0 : at.z, round);
        FunDull.asked = wall ? WALL : 0;
        t = 0;
        mc.getSoundManager().play(now);
    }

    static void stop() {
        if (now != null) Minecraft.getInstance().getSoundManager().stop(now);
        now = null;
        id = "";
        FunDull.asked = 0;
    }
}
