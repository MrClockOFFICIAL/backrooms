package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What has happened in the clock town since it was made: who has died, been born or moved in, what they think of each player, and the town's own affairs. */
public class TownData extends SavedData {
    /** One bed's story: the {@code soul}-th to sleep there; {@code from} the day they're here from (empty until then); {@code born} the day of birth of a child of the town, or -1. */
    public static final class Bed { public int soul; public long from; public long born = -1; }
    public static final class Dead { public String name = ""; public int bed; public long day; public int household; }
    /** What one resident thinks of one player. */
    public static final class View { public int score, met; public long last = -1; public String nick = ""; public boolean hurt; }
    /** A favour being done: kind, for whom, and what it needs. */
    public static final class Favour { public String kind = ""; public int by = -1, to = -1, n; public long at, day; public String state = ""; public boolean done; }
    /** A home of your own: the building, the way to it, and the bed. */
    public static final class Let { public int lot = -1; public long bed; public long since; }
    public static final class Known {
        public int town;
        public Map<Integer, View> of = new HashMap<>();
        public Favour favour;
        public Let let;
        public List<Integer> keys = new ArrayList<>();
        public long nights, firstNight = -1, slept = -1;
        /** How much of the thirteenth hour the old one in the Low Town has told. */
        public int told;
        public long toldDay = -1;
    }
    public static final class State {
        public Map<Integer, Bed> beds = new HashMap<>();
        public List<Dead> dead = new ArrayList<>();
        public Map<String, Known> players = new HashMap<>();
        /** The last day the town's births and arrivals were settled for. */
        public long settled = -1;
        /** The thirteenth hour: the day it last began, the real tick it ends (0: not now), and until which day the mended tower keeps it away. */
        public long thirteenDay = -1, mended = -1;
        public int thirteenLeft;
        public boolean handOut;
        public int version;
        /** The soldiers' chest: whose things are in it. */
        public Map<String, Integer> notes = new HashMap<>();
    }

    private static final Gson GSON = new Gson();
    private static final Codec<TownData> CODEC = Codec.STRING.listOf().xmap(TownData::read, TownData::write);
    public static final SavedDataType<TownData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_town"), TownData::new, CODEC, null);

    public State s = new State();

    private static TownData read(List<String> l) {
        TownData d = new TownData();
        try {
            State s = GSON.fromJson(String.join("", l), State.class);
            if (s != null) d.s = s;
        } catch (RuntimeException e) {
            BackroomsMod.LOGGER.warn("The clock town's memory could not be read: {}", e.toString());
        }
        return d;
    }

    /** In pieces, for a string in a save is short. */
    private List<String> write() {
        String j = GSON.toJson(s);
        List<String> l = new ArrayList<>();
        for (int i = 0; i < j.length(); i += 15000) l.add(j.substring(i, Math.min(j.length(), i + 15000)));
        return l;
    }

    public static TownData get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

    public Known of(UUID p) { return s.players.computeIfAbsent(p.toString(), k -> new Known()); }

    public View view(UUID p, int id) { return of(p).of.computeIfAbsent(id, k -> new View()); }
}
