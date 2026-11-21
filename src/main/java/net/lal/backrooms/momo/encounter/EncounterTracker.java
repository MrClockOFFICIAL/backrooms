package net.lal.backrooms.momo.encounter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Per-player encounter history, saved with the world: how many real encounters they
 * have had (which sets the progression stage), when the last one and the last false
 * sighting were, how recent encounters ended, and where she recently appeared (so
 * she doesn't keep showing up in the same spot). Kept small: only the last few
 * outcomes and positions are stored.
 *
 * <p>"Comebacks" (she broke off a hunt and will resume it elsewhere) are deliberately
 * not saved; they only make sense within a play session.
 */
public class EncounterTracker extends SavedData {
    public record Record(int encounters, long lastEncounter, long lastApparition,
                         List<String> history, List<Long> recentSpawns) {
        static final Codec<Record> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("encounters").forGetter(Record::encounters),
                Codec.LONG.fieldOf("last_encounter").forGetter(Record::lastEncounter),
                Codec.LONG.fieldOf("last_apparition").forGetter(Record::lastApparition),
                Codec.STRING.listOf().fieldOf("history").forGetter(Record::history),
                Codec.LONG.listOf().fieldOf("recent_spawns").forGetter(Record::recentSpawns)
        ).apply(i, Record::new));

        public static Record empty() {
            return new Record(0, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, List.of(), List.of());
        }
    }

    /** A hunt that broke off and may resume from somewhere else. */
    public record Comeback(MomoState state, long due) {}

    private static final Codec<EncounterTracker> CODEC = Codec.unboundedMap(Codec.STRING, Record.CODEC)
            .xmap(EncounterTracker::new, t -> t.records);

    public static final SavedDataType<EncounterTracker> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_encounters"), EncounterTracker::new, CODEC, null);

    private final Map<String, Record> records;
    private final Map<UUID, Comeback> comebacks = new HashMap<>();

    public EncounterTracker() {
        this(new HashMap<>());
    }

    private EncounterTracker(Map<String, Record> records) {
        this.records = new HashMap<>(records);
    }

    public static EncounterTracker get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public Record get(UUID player) {
        return records.getOrDefault(player.toString(), Record.empty());
    }

    private void put(UUID player, Record r) {
        records.put(player.toString(), r);
        setDirty();
    }

    /** A real encounter starts: counts towards progression and starts the cooldown. */
    public void startEncounter(UUID player, BlockPos at, long now) {
        Record r = get(player);
        List<Long> spawns = new ArrayList<>(r.recentSpawns());
        spawns.add(at.asLong());
        while (spawns.size() > 4) spawns.removeFirst();
        put(player, new Record(r.encounters() + 1, now, r.lastApparition(), r.history(), spawns));
    }

    /** How the encounter ended, e.g. "watched", "approached", "hunt_broke_off". */
    public void finishEncounter(UUID player, String outcome, long now) {
        Record r = get(player);
        List<String> h = new ArrayList<>(r.history());
        h.add(outcome);
        while (h.size() > 8) h.removeFirst();
        put(player, new Record(r.encounters(), Math.max(r.lastEncounter(), now), r.lastApparition(), h, r.recentSpawns()));
    }

    public void noteApparition(UUID player, long now) {
        Record r = get(player);
        put(player, new Record(r.encounters(), r.lastEncounter(), now, r.history(), r.recentSpawns()));
    }

    /** True if she appeared within {@code within} blocks of this spot recently. */
    public boolean spawnedNear(UUID player, BlockPos pos, double within) {
        for (long l : get(player).recentSpawns())
            if (BlockPos.of(l).distSqr(pos) < within * within) return true;
        return false;
    }

    public void reset(UUID player) {
        records.remove(player.toString());
        comebacks.remove(player);
        setDirty();
    }

    public void setEncounters(UUID player, int n) {
        Record r = get(player);
        put(player, new Record(n, r.lastEncounter(), r.lastApparition(), r.history(), r.recentSpawns()));
    }

    /** Lets the next encounter happen immediately (commands/tests). */
    public void clearCooldowns(UUID player) {
        Record r = get(player);
        put(player, new Record(r.encounters(), Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, r.history(), r.recentSpawns()));
    }

    public void scheduleComeback(UUID player, MomoState state, long due) {
        comebacks.put(player, new Comeback(state, due));
    }

    /** A comeback that is due now, or null. It stays scheduled until {@link #clearComeback}. */
    public Comeback dueComeback(UUID player, long now) {
        Comeback c = comebacks.get(player);
        if (c == null || c.due() > now) return null;
        if (now - c.due() > 1200) {             // couldn't find a way back for a minute: give up
            comebacks.remove(player);
            return null;
        }
        return c;
    }

    public void clearComeback(UUID player) {
        comebacks.remove(player);
    }

    public boolean hasComeback(UUID player) {
        return comebacks.containsKey(player);
    }
}
