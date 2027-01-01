package net.lal.backrooms.momo.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * Momo's settings, read from {@code config/backrooms-momo.json} at startup. The file is
 * written with defaults on first run; missing fields fall back to the defaults, so
 * older files keep working. Times are in ticks (20 per second).
 */
public final class MomoConfig {
    // ---- spawning
    /** Ticks between spawn rolls for each player inside the backrooms. */
    /**
     * Which version of the defaults this file was written with. A file from an older
     * version is replaced with the current defaults on load (old files lack the field
     * and read as 0).
     */
    public int configVersion = 0;
    public static final int CURRENT_VERSION = 6;

    /** Her look: "random" (95 in 100 are the real one, the rest one of the older two), "real" (after the sculpture, Beta 1.3), "new" (the bird-human hybrid of Beta 1.0.01) or "classic" (Alpha and Beta 1.0). */
    public String look = "random";

    /**
     * Her sounds: "match" (the default: a classic-look Momo uses the old sounds, any other the new voice),
     * "new" (always the new set) or "classic" (always the old set: drone, reversed vanish, stinger sweep).
     */
    public String sounds = "match";

    /** Her phone (Mobile Networks): texts, only used when that mod is installed. Old files without this section get these defaults and are rewritten with it. */
    public Phone phone = new Phone();

    public static final class Phone {
        /** The master switch for everything phone-related. */
        public boolean enabled = true;
        /** The chance, per check (about once a minute in the backrooms), that she texts first with nothing having just happened; very low on purpose. */
        public double firstTextChanceBackrooms = 0.0002;
        /** The same in the overworld once an RDD has opened in the world (and she has texted that player before). */
        public double firstTextChanceOverworld = 0.00002;
        /** How her texts are written: short / odd / sharp weights (the brief's about 40 / 35 / 25). */
        public int mixShort = 40, mixOdd = 35, mixSharp = 25;
        /** Content switches (all on by default, per the brief). She only swears after the player swears at her. */
        /** Multiplier on every reply delay (0 makes her answer at once). */
        public double replyDelayScale = 1.0;
        /** In the overworld she answers this share of texts (slower and sparser than in the backrooms). */
        public double overworldReplyChance = 0.6, overworldDelayFactor = 3.0;
        /** How much each text draws her (ticks of her pace brought nearer; several in a short time add up), and how many lies until she stops believing. */
        public int textCostTicks = 600;
        /** How many lies until she stops believing you. */
        public int liesUntilDisbelief = 2;
        /** She brings up the player's own chats with friends (read_chats), about this share of her messages, from the last read_chats_days days. */
        public boolean readChats = true;
        /** The share of her messages that bring up your own chats (0 to 1). */
        public double readChatsChance = 1.0 / 30;
        /** How many days back she reads. */
        public int readChatsDays = 3;
        /** Special messages. */
        public boolean lateNight = true, friendImpersonation = true;
        /** Nothing can be ordered in the backrooms (Manny, trapeatzbeatz, DoorDash, shops). */
        public boolean blockOrdering = true;
        /** The chance, per message, that she writes as a friend of yours (0 to 1). */
        public double friendImpersonationChance = 0.0003;
        /** Whether she swears. */
        public boolean swearing = true;
        /** Whether her messages may be gory. */
        public boolean gore = true;
        /** What she may know about the world outside the game. */
        @com.google.gson.annotations.SerializedName("fourth_wall") public FourthWall fourthWall = new FourthWall();
        /** Whether the lines meant for certain players by name are used. */
        public boolean namedPlayers = true;

        // ---- calls and voicemail
        /** Whether she calls. */
        public boolean calls = true;
        /** Of the messages she starts on her own, this share is a call instead; of those, this share leaves a voicemail transcript. */
        @com.google.gson.annotations.SerializedName("call_chance") public double callChance = 1.0 / 12;
        /** Of her calls, the share that leaves a voicemail you can read (0 to 1). */
        @com.google.gson.annotations.SerializedName("voicemail_chance") public double voicemailChance = 0.5;
        // ---- long silences, and the flood that ends one
        /** Whether she sometimes goes silent for days and then writes a great deal at once. */
        public boolean floods = true;
        /** The chance, each day, that a silence begins (0 to 1). */
        @com.google.gson.annotations.SerializedName("silence_chance") public double silenceChance = 0.08;
        /** Days a silence lasts at least. */
        @com.google.gson.annotations.SerializedName("silence_days_min") public double silenceDaysMin = 2;
        /** Days a silence lasts at most. */
        @com.google.gson.annotations.SerializedName("silence_days_max") public double silenceDaysMax = 5;
        /** Messages in the flood after it, at least. */
        @com.google.gson.annotations.SerializedName("flood_min") public int floodMin = 10;
        /** Messages in the flood after it, at most. */
        @com.google.gson.annotations.SerializedName("flood_max") public int floodMax = 25;
        /** The most floods in an hour. */
        @com.google.gson.annotations.SerializedName("flood_max_per_hour") public int floodMaxPerHour = 1;
        // ---- her messages make a noise
        /** Whether a message from her makes your phone buzz out loud. */
        public boolean buzz = true;
        /** How loud the buzz is. */
        @com.google.gson.annotations.SerializedName("buzz_volume") public double buzzVolume = 1.2;
        /** How far away the buzz can be heard by things that listen, in blocks. */
        @com.google.gson.annotations.SerializedName("buzz_hearing") public double buzzHearing = 24;
        /** How often she writes on purpose, to hear where you are (0 to 1). */
        @com.google.gson.annotations.SerializedName("buzz_tactic_chance") public double buzzTacticChance = 0.2;
        // ---- typing, and nothing sent
        /** Whether she is sometimes seen typing and sends nothing. */
        @com.google.gson.annotations.SerializedName("typing_tease") public boolean typingTease = true;
        /** How often that is (0 to 1). */
        @com.google.gson.annotations.SerializedName("typing_tease_chance") public double typingTeaseChance = 1.0 / 6;
        /** Seconds she types, at least. */
        @com.google.gson.annotations.SerializedName("typing_min_seconds") public int typingMinSeconds = 30;
        /** Seconds she types, at most. */
        @com.google.gson.annotations.SerializedName("typing_max_seconds") public int typingMaxSeconds = 240;
        /** How often she sends something after all (0 to 1). */
        @com.google.gson.annotations.SerializedName("typing_then_send_chance") public double typingThenSendChance = 0.25;
        // ---- messages that come through broken: sanity below these, or her nearer than these (blocks), for mild / medium / heavy
        /** Whether messages come through broken when your sanity is low or she is near. */
        public boolean corruption = true;
        /** Whether her name breaks up too. */
        @com.google.gson.annotations.SerializedName("corruption_name") public boolean corruptionName = true;
        /** Sanity (0 to 100) below which they are a little, more and badly broken. */
        @com.google.gson.annotations.SerializedName("corruption_sanity") public double[] corruptionSanity = {60, 40, 20};
        /** Sanity (0 to 100) below which her name breaks up. */
        @com.google.gson.annotations.SerializedName("corruption_name_sanity") public double corruptionNameSanity = 12;
        /** How near she has to be for them to be more, and badly, broken, in blocks. */
        @com.google.gson.annotations.SerializedName("corruption_near") public double[] corruptionNear = {16, 5};
        /** How often she writes about something that has just happened (within her usual cooldowns). */
        @com.google.gson.annotations.SerializedName("event_text_chance") public double eventTextChance = 0.12;
        /** Single subjects that can be turned off. */
        public Topics topics = new Topics();
        public static final class Topics {
            /** Whether she talks about him. */
            @com.google.gson.annotations.SerializedName("pooh_shiesty") public boolean poohShiesty = true;
        }
        public static final class FourthWall {
            /** Whether she may use your name, the real time and date, and that this is a game. */
            public boolean username = true, realtime = true, game = true;
        }
    }

    /** How she sees each player (see Bonds): works with or without the phone mod. Every number is a default to tune. */
    public Relationship relationship = new Relationship();

    public static final class Relationship {
        /** Whether she keeps score of what each player does, and changes with it. */
        public boolean enabled = true;
        /** Multiplies every change below. */
        public double changeScale = 1;
        /** The scores halve toward 0 in this many Minecraft days (0: they never drift). */
        public double driftHalfLifeDays = 20;
        /** How long (ticks) the scores must fit a new type before it takes: no single text or deed flips her. */
        public int typeHoldTicks = 6000;
        /** The type thresholds. */
        public double friendAffection = 35, fearHigh = 30, preyAffection = 20, rivalRespect = 35, enemyAffection = 45, enemyRespect = 30, obsessionInterest = 65, obsessionAffection = 55;
        /** While a grudge stands affection can't rise above this; a grudge fades by this much a Minecraft day, and by this much for an apology. */
        public double grudgeAffectionCap = 10, grudgeFadePerDay = 1, grudgeApology = 8;
        /** Whether she gets jealous. */
        public boolean jealousy = true;
        /** Her opinions about things players mention: on or off, how often she reacts, and how long a subject stays open once they have brought it up. */
        public boolean mentions = true;
        /** How often she reacts to something you mention (0 to 1). */
        @com.google.gson.annotations.SerializedName("mention_reaction_chance") public double mentionReactionChance = 0.7;
        /** Minutes a subject stays open once you have brought it up. */
        @com.google.gson.annotations.SerializedName("topic_open_minutes") public double topicOpenMinutes = 10;
        /** Messages a subject stays open for. */
        @com.google.gson.annotations.SerializedName("topic_open_messages") public int topicOpenMessages = 6;
        /** What she leaves in the world for players: on or off, how far apart (minutes of play), and how often a gift is a real one, for each type. */
        public boolean gifts = true;
        /** Minutes of play between two gifts, at least. */
        @com.google.gson.annotations.SerializedName("gift_minutes_min") public double giftMinutesMin = 30;
        /** Minutes of play between two gifts, at most. */
        @com.google.gson.annotations.SerializedName("gift_minutes_max") public double giftMinutesMax = 60;
        /** How often a gift is a real one, for each type of relationship (0 to 1). */
        @com.google.gson.annotations.SerializedName("gift_real") public java.util.Map<String, Double> giftReal = defaultGiftReal();
        /** Which kinds of trap she may use, and whether any of them may be poison. */
        @com.google.gson.annotations.SerializedName("gift_traps") public java.util.List<String> giftTraps = new java.util.ArrayList<>(java.util.List.of("bait", "poison", "edge", "empty"));
        /** How often a gift that is not real is poisoned (0 to 1). */
        @com.google.gson.annotations.SerializedName("gift_poison") public boolean giftPoison = true;

        static java.util.Map<String, Double> defaultGiftReal() {
            return new java.util.LinkedHashMap<>(java.util.Map.of("friend", 0.85, "pet", 0.7, "rival", 0.5, "stranger", 0.5, "obsession", 0.5, "obsession_low", 0.2, "prey", 0.2, "enemy", 0.05));
        }

        /** What each thing a player does is worth: affection, fear, respect, interest, grudge. */
        public java.util.Map<String, double[]> changes = defaultChanges();

        static java.util.Map<String, double[]> defaultChanges() {
            java.util.Map<String, double[]> m = new java.util.LinkedHashMap<>();
            m.put("escaped", new double[]{0, 1, 3, 1});
            m.put("same_way_again", new double[]{0, 0, -2, 0});
            m.put("caught", new double[]{0, 3, -4, 0});
            m.put("died", new double[]{0, 0, -1, 0});
            m.put("hurt_her", new double[]{-8, -4, 2, 1});
            m.put("den_robbed", new double[]{-30, 0, 0, 5, 40});
            m.put("momoling_hurt", new double[]{-6, 0, 0, 0, 4});
            m.put("momoling_killed", new double[]{-15, 0, 0, 2, 20});
            m.put("picture_struck", new double[]{-10, 0, 0, 1, 12});
            m.put("played_too_hood", new double[]{8, 0, 0, 3});
            m.put("spared_momolings", new double[]{4, 0, 0, 1});
            m.put("walked_up_to_her", new double[]{1, -4, 1, 3});
            m.put("stood_ground", new double[]{0, -3, 1, 1});
            m.put("near_her", new double[]{0, 0, 0, 1});
            m.put("ran", new double[]{0, 2, 0, 0});
            m.put("hid", new double[]{0, 2, 0, 0});
            m.put("found_place", new double[]{0, 0, 3, 1});
            m.put("read_paper", new double[]{0, 0, 1, 0.5});
            m.put("survived", new double[]{0, 0, 2, 0});
            m.put("keeps_playing", new double[]{0, 0, 0, 1});
            m.put("stayed_away", new double[]{0, 0, 0, -6});
            m.put("left_her", new double[]{-6, 0, 0, -2});
            // texts (only with the phone mod)
            m.put("texted", new double[]{0, 0, 0, 0.5});
            m.put("quick_reply", new double[]{0, 0, 0, 0.5});
            m.put("kind_text", new double[]{2, 0, 0, 0.5});
            m.put("kind_only_when_close", new double[]{0.6, 1, 0, 0});
            m.put("cruel_text", new double[]{-3, 0, 0, 0});
            m.put("swore_at_her", new double[]{-4, 0, 0, 0});
            m.put("stream_of_insults", new double[]{-6, 0, 0, 0, 15});
            m.put("fearful_text", new double[]{0, 2, 0, 0});
            m.put("bold_text", new double[]{0, -3, 1, 1});
            m.put("calm_when_close", new double[]{0, -1, 0, 0});
            m.put("answered_her", new double[]{2, 0, 0, 2});
            m.put("lied_well", new double[]{0, 0, 2, 0});
            m.put("lied_badly", new double[]{-1, 0, -2, 0});
            m.put("saw_through_her", new double[]{0, 0, 2, 0});
            m.put("ignored_her", new double[]{0, 1, 0, -1});
            m.put("silent_for_days", new double[]{0, 0, 0, -3});
            m.put("phonk_mentioned", new double[]{-1, 0, 0, 0});
            m.put("likes_phonk", new double[]{-5, 0, 0, 0});
            m.put("played_phonk", new double[]{-6, 0, 0, 1});
            // gifts
            m.put("gave_her_something", new double[]{7, 0, 0, 2});
            m.put("liked_her_gift", new double[]{4, 0, 0, 1});
            m.put("disliked_her_gift", new double[]{-3, 0, 0, 0});
            m.put("fell_for_it", new double[]{0, 1, -1, 1});
            m.put("friend_of_favourite", new double[]{-3, 0, 0, 4});
            return m;
        }

        void fill() {
            if (changes == null) changes = defaultChanges();
            if (giftReal == null) giftReal = defaultGiftReal();
            defaultGiftReal().forEach(giftReal::putIfAbsent);
            if (giftTraps == null) giftTraps = new java.util.ArrayList<>(java.util.List.of("bait", "poison", "edge", "empty"));
            defaultChanges().forEach(changes::putIfAbsent);
        }
    }

    /** Ticks between two rolls for her to come, for each player in the backrooms (20 are a second). */
    public int spawnCheckIntervalTicks = 600;
    /** Chance per roll that something happens (a real encounter or a false sighting). */
    public double spawnChance = 0.4;
    /** Of those, the share that are only a distant apparition. */
    public double apparitionChance = 0.25;
    /** Minimum time between real encounters for one player. */
    public int encounterCooldownTicks = 3000;
    /** Minimum time between false sightings for one player. */
    public int apparitionCooldownTicks = 2400;
    /** The most of her near one player at once. */
    public int maxActiveMomo = 1;
    /** She never spawns closer than this to a player. */
    public double minSpawnDistance = 18;
    /** Rolls only happen if at least this many connected sections surround the player (1 = just their own). */
    public int minConnectedSections = 1;

    // ---- the entity
    /** Hit points (a player has 20). */
    public double maxHealth = 150;
    /** How fast she walks (a player is 0.1, a zombie .23). */
    public double movementSpeed = 0.32;
    /** What one blow does, in hit points. */
    public double attackDamage = 8;
    /** How far she notices and tracks players. */
    public double detectionRange = 45;
    /** Beyond this from her target she gives up and vanishes. */
    public double stalkingRange = 60;
    /** Approach an observing Momo closer than this and she vanishes. */
    public double vanishWhenApproachedWithin = 8;

    // ---- behaviour
    /** Base chance a stalk turns into a hunt (scaled by the encounter stage, see below). */
    public double huntProbability = 0.35;
    /** After a hunt breaks off, the chance she comes back hunting from somewhere else. */
    public double resumeHuntChance = 0.25;
    /** Chance per tick that a hunt simply stops (about once every 25 s on average). */
    public double huntRandomBreakOffChancePerTick = 0.0006;
    /** A hunt ends if she has had no sight of the player, and is over 16 blocks away, for this long. */
    public int huntLoseTrackTicks = 220;

    // ---- environment
    /** Average ticks between distorted ambient sounds while she is near a player. */
    public int ambientSoundIntervalTicks = 90;
    /** Average ticks between bursts of footsteps from an adjacent corridor. */
    public int footstepIntervalTicks = 160;
    /** Average ticks between light disturbances around her. */
    public int lightFlickerIntervalTicks = 70;
    /** Chance per light disturbance during a hunt that nearby players get brief Darkness. */
    public double darknessChance = 0.3;

    /**
     * Encounter progression. A player's Nth real encounter uses stage min(N, last).
     * Chances are rolled when she spawns (opening) and while she stalks (hunt).
     */
    public List<Stage> stages = defaultStages();

    public static final class Stage {
        /** What this step is, for whoever reads the file. */
        public String note = "";
        /** Distance band for observation sightings. */
        public double observeMinDistance, observeMaxDistance;
        /** Chance the encounter opens with stalking instead of observation. */
        public double openWithStalkChance;
        /** Chance the encounter opens with a hunt. */
        public double openWithHuntChance;
        /** Chance an observation turns into stalking instead of her vanishing. */
        public double observeThenStalkChance;
        /** Multiplier on huntProbability while stalking (0 = never hunts). */
        public double huntMultiplier;

        Stage() {}

        Stage(String note, double min, double max, double stalk, double hunt, double thenStalk, double huntMul) {
            this.note = note;
            observeMinDistance = min;
            observeMaxDistance = max;
            openWithStalkChance = stalk;
            openWithHuntChance = hunt;
            observeThenStalkChance = thenStalk;
            huntMultiplier = huntMul;
        }
    }

    private static List<Stage> defaultStages() {
        List<Stage> s = new ArrayList<>();
        s.add(new Stage("1st encounter: she only watches from a distance, and leaves", 30, 44, 0.0, 0.0, 0.0, 0.0));
        s.add(new Stage("2nd: she watches, and may follow you for a while; never hunts", 26, 40, 0.15, 0.0, 0.35, 0.0));
        s.add(new Stage("3rd: watches or follows; never hunts", 22, 36, 0.25, 0.0, 0.45, 0.0));
        s.add(new Stage("4th: watches or follows; never hunts", 20, 34, 0.3, 0.0, 0.5, 0.0));
        s.add(new Stage("5th: watches or follows; never hunts", 18, 32, 0.35, 0.0, 0.55, 0.0));
        s.add(new Stage("6th: from now on she may hunt, now and then", 16, 30, 0.35, 0.08, 0.6, 0.6));
        s.add(new Stage("7th+: hunts happen, but most encounters are still watching or following", 14, 28, 0.35, 0.15, 0.65, 0.9));
        return s;
    }

    /** How a Momo can look. */
    public enum Look { REAL, BIRD, CLASSIC }

    /** Which look is this Momo's (the "look" setting; with "random", by her id: 95 in 100 real, and the other five shared by the older two). */
    public static Look look(java.util.UUID id) {
        return switch (get().look == null ? "random" : get().look) {
            case "real" -> Look.REAL;
            case "classic" -> Look.CLASSIC;
            case "new" -> Look.BIRD;
            default -> {
                long n = Math.floorMod(id.getLeastSignificantBits(), 1000L);
                yield n < 25 ? Look.CLASSIC : n < 50 ? Look.BIRD : Look.REAL;
            }
        };
    }

    /** Whether this Momo wears her original look. */
    public static boolean classicLook(java.util.UUID id) {
        return look(id) == Look.CLASSIC;
    }

    /** Whether this Momo uses the classic sounds, by the "sounds" setting. */
    public static boolean classicSounds(java.util.UUID id) {
        return switch (get().sounds == null ? "match" : get().sounds) {
            case "classic" -> true;
            case "new" -> false;
            default -> classicLook(id);
        };
    }

    /** For sounds with no Momo behind them (her young, the jumpscare): classic only if the setting forces it. */
    public static boolean classicSoundsForced() {
        return "classic".equals(get().sounds);
    }

    public Stage stage(int encounters) {
        return stages.get(Math.max(0, Math.min(encounters, stages.size() - 1)));
    }

    // ------------------------------------------------------------------ loading

    private static MomoConfig instance = new MomoConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static MomoConfig get() {
        return instance;
    }

    /** Test/command hook: replace the live settings. */
    public static void set(MomoConfig config) {
        instance = config;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("backrooms-momo.json");
    }

    public static void load() {
        Path file = path();
        MomoConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(r, MomoConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }
        if (loaded != null && loaded.configVersion < CURRENT_VERSION) {
            BackroomsMod.LOGGER.info("{} was written for older Momo defaults; replacing it with the current ones", file.getFileName());
            loaded = null;
        }
        if (loaded == null) {
            loaded = new MomoConfig();
            loaded.configVersion = CURRENT_VERSION;
        }
        if (loaded.relationship == null) loaded.relationship = new Relationship();
        loaded.relationship.fill();
        if (loaded.phone == null) loaded.phone = new Phone();
        if (loaded.phone.topics == null) loaded.phone.topics = new Phone.Topics();
        if (loaded.phone.corruptionSanity == null || loaded.phone.corruptionSanity.length < 3) loaded.phone.corruptionSanity = new Phone().corruptionSanity;
        if (loaded.phone.corruptionNear == null || loaded.phone.corruptionNear.length < 2) loaded.phone.corruptionNear = new Phone().corruptionNear;
        if (loaded.phone.fourthWall == null) loaded.phone.fourthWall = new Phone.FourthWall();
        if (loaded.stages == null || loaded.stages.isEmpty()) loaded.stages = defaultStages();
        instance = loaded;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(loaded, w);   // writes defaults / fills in new fields
            }
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }
}
