package net.lal.backrooms.momo.phone;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * What Momo's phone side remembers, per world, in {@code backrooms_momo_phone.json} next to the world's other data: whether an RDD has ever opened here (it never
 * resets), and for each player whether she has texted them yet, the chat's id, and how far into it the player's own messages have been read. Pure Java: it never
 * touches the phone mod, so it is safe to use whether or not that is installed.
 */
public final class PhoneState {
    /** One player's side. */
    public static final class Player {
        public boolean revealed;
        public String chat = "";
        public int seen;
        public int sent;
        public int received;
        /** Lines already sent to this player (section|text), so she does not repeat herself. */
        /** How many times they lied to her about where they are, and how much their texts have drawn her lately (decays). */
        public int lies;
        public double pressure;
        public long pressureAt;
        /** When she first texted them (real time), and what she has already quoted from their chats; they can turn quoting off with /momo phone privacy. */
        public long revealedAt;
        public boolean privacy;
        /** The phone's silent setting, and since when. */
        public boolean silent;
        public long silentSince;
        /** Topics (or whole categories) they have brought up: until when (real time), and how many more of her messages may be about it. */
        public Map<String, long[]> open = new HashMap<>();
        /** What they have told her: answers to her questions, and what they said of a topic (1 likes it, -1 doesn't). */
        public Map<String, String> answers = new HashMap<>();
        public Map<String, Integer> stance = new HashMap<>();
        /** The question she is waiting on ("" for one whose answer she only takes in), and when she asked (real time; 0: none). */
        public String asked = "";
        public long askedAt;
        /** Whether she has called somebody a freak here herself, and how often they were kind with her close by or not. */
        public boolean saidFreak;
        public int kindNear, kindFar;
        /** World time of her last text and of theirs, and the unkind things in a row. */
        public long herLast, theirLast;
        public int cruelRun;
        /** Her long silences: until when (world time; 0: none), since when, what they wrote meanwhile and where they went, and when she last flooded them (real time). */
        public long quietUntil, quietFrom, floodedAt;
        public java.util.List<String> whileQuiet = new java.util.ArrayList<>();
        public Map<String, Integer> quietDid = new HashMap<>();
        public int busy;
        public java.util.Set<String> quoted = new java.util.HashSet<>();
        public java.util.Set<String> used = new java.util.HashSet<>();
    }

    public boolean rddOpened;
    public final Map<String, Player> players = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private transient Path file;
    private static PhoneState current;
    private static MinecraftServer owner;

    public static synchronized PhoneState get(MinecraftServer server) {
        if (current == null || owner != server) {
            owner = server;
            Path f = server.getWorldPath(LevelResource.ROOT).resolve("backrooms_momo_phone.json");
            PhoneState s = null;
            if (Files.exists(f)) try (Reader r = Files.newBufferedReader(f)) {
                s = GSON.fromJson(r, PhoneState.class);
            } catch (Exception e) {
                net.lal.backrooms.BackroomsMod.LOGGER.warn("Momo phone: could not read {}: {}", f, e.toString());
            }
            current = s != null ? s : new PhoneState();
            current.file = f;
        }
        return current;
    }

    public Player of(UUID id) {
        Player p = players.computeIfAbsent(id.toString(), k -> new Player());
        if (p.quoted == null) p.quoted = new java.util.HashSet<>();
        if (p.used == null) p.used = new java.util.HashSet<>();
        return p;
    }

    public synchronized void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file)) {
            GSON.toJson(this, w);
        } catch (IOException e) {
            net.lal.backrooms.BackroomsMod.LOGGER.warn("Momo phone: could not save {}: {}", file, e.toString());
        }
    }

    /** Test hook: forget the cached copy (a new world loads its own). */
    public static synchronized void forgetCached() {
        current = null;
        owner = null;
    }
}
