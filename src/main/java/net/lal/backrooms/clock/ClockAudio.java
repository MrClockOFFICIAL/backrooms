package net.lal.backrooms.clock;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The town's sounds: the hour chimed from the town hall, a murmur where residents gather, and far bells for the anomaly. Ticks come from the residents themselves. */
public final class ClockAudio {
    public static final SoundEvent CHIME = sound("entity.backrooms.town.chime"), BELL_FAR = sound("entity.backrooms.town.bell_far"), MURMUR = sound("entity.backrooms.town.murmur");
    private static int lastHour = -1;
    private record Ring(long at, BlockPos pos, SoundEvent s, float vol) {}
    private static final List<Ring> rings = new ArrayList<>();

    private ClockAudio() {}

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    /** Schedules a sound to play later at a position (used for strikes of the chime and for far bells). */
    public static void schedule(long at, BlockPos pos, SoundEvent s, float vol) {
        rings.add(new Ring(at, pos, s, vol));
    }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (!rings.isEmpty()) rings.removeIf(r -> { if (now < r.at) return false; L.playSound(null, r.pos, r.s, SoundSource.AMBIENT, r.vol, 1f); return true; });
        int hour = (int) Math.floor(ClockSchedule.hour(L));
        if (hour != lastHour) {
            boolean first = lastHour < 0;
            lastHour = hour;
            if (!first) for (ServerPlayer p : L.players()) chime(L, p, hour);
        }
        if (now % 80 == 33)
            for (ServerPlayer p : L.players()) {                                              // a murmur where two or more residents stand together
                if (p.isSpectator() || p.getY() < Suburb.GROUND) continue;
                var near = L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(20));
                if (near.size() < 3) continue;
                Vec3 c = Vec3.ZERO;
                for (ClockManEntity e : near) c = c.add(e.position());
                c = c.scale(1.0 / near.size());
                L.playSound(null, c.x, c.y, c.z, MURMUR, SoundSource.AMBIENT, 0.5f, 0.9f + L.getRandom().nextFloat() * 0.2f);
            }
    }

    /** The hour, struck from the town hall (or from far away, if there is none near). */
    private static void chime(ServerLevel L, ServerPlayer p, int hour) {
        int n = hour % 12 == 0 ? 12 : hour % 12;
        var halls = SuburbData.get(L).near("townhall", p.blockPosition(), 400);
        BlockPos at = halls.isEmpty() ? p.blockPosition().offset(60, 0, 0) : halls.get(0).pos().above(10);
        for (int k = 0; k < n; k++) schedule(L.getGameTime() + 20 + k * 50L, at, CHIME, 3f);
    }
}
