package net.lal.backrooms.momo.sound;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * {@code /momo debug sounds ...} (operators): plays her events, or a mood's whole palette, one after another to the
 * player, a little in front of them, so every take can be listened to in game. The sandbox cannot hear; this is how the
 * author does.
 */
public final class MomoSoundDebug {
    private record Job(UUID player, List<String> names, int gap, int next, long due, boolean announce) {}

    private static final List<Job> JOBS = new ArrayList<>();

    private MomoSoundDebug() {}

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(MomoSoundDebug::tick);
    }

    /** Plays {@code names} (short event names) with {@code gapTicks} between; returns how many will play. */
    public static int schedule(ServerPlayer p, List<String> names, int gapTicks) {
        List<String> ok = new ArrayList<>();
        for (String n : names) if (MomoSounds.get(n) != null) ok.add(n);
        JOBS.removeIf(j -> j.player.equals(p.getUUID()));
        if (!ok.isEmpty()) JOBS.add(new Job(p.getUUID(), ok, gapTicks, 0, p.level().getGameTime(), true));
        return ok.size();
    }

    /** What a mood's palette holds (its events by short name; the deceptive mood's mimicry lists every copy). */
    public static List<String> palette(net.lal.backrooms.momo.mind.Personality.Disposition d) {
        List<String> out = new ArrayList<>();
        var pal = MomoMoodSounds.PALETTES.get(d);
        if (pal == null) return out;
        for (var e : pal.entries()) {
            if (e.event().equals("*mimic*")) {
                for (String n : MomoSounds.names()) if (n.startsWith("mimic_")) out.add(n);
            } else out.add(e.event());
        }
        return out;
    }

    private static void tick(MinecraftServer server) {
        for (int i = JOBS.size() - 1; i >= 0; i--) {
            Job j = JOBS.get(i);
            ServerPlayer p = server.getPlayerList().getPlayer(j.player);
            if (p == null) {
                JOBS.remove(i);
                continue;
            }
            if (p.level().getGameTime() < j.due) continue;
            String name = j.names.get(j.next);
            SoundEvent e = MomoSounds.get(name);
            var at = p.getEyePosition().add(p.getLookAngle().scale(3));
            if (e != null) {
                p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(e), SoundSource.HOSTILE,
                        at.x, at.y, at.z, 1f, 1f, p.getRandom().nextLong()));
                p.sendSystemMessage(Component.literal("§7" + (j.next + 1) + "/" + j.names.size() + " §f" + name));
            }
            if (j.next + 1 >= j.names.size()) JOBS.remove(i);
            else JOBS.set(i, new Job(j.player, j.names, j.gap, j.next + 1, p.level().getGameTime() + j.gap, j.announce));
        }
    }

    public static void clear() {
        JOBS.clear();
    }
}
