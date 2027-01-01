package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Papers found in the backrooms' containers, about the place they're found in: the Department of Spatial Research's reports,
 * and the journals of people who got lost, which don't always agree with them. About Momo nobody agrees on anything.
 */
public final class Lore {
    private Lore() {}

    /** One container in this many has a paper in it. */
    public static int ODDS = 9;
    /** Test hook. */
    public static int found;

    /** Where each kind of paper turns up. */
    public static final String LEVEL0 = "level0", MILL = "fisher_mill", POTHOLES = "potholes", LEVEL1 = "level1", POOLS = "poolrooms",
            MOTION = "motion", COLLECTIVE = "collective", CAMP = "camp", DREAM = "dreamworld", LATTICE = "lattice", CLOCK = "clock", STUDIO = "studio", WATER = "water", BASEMENT = "basement", OFFICES = "offices", HOME = "home", FUN = "fun", STAIR = "stair", PIPES = "pipes";

    /** A paper: where it turns up, its title, its pages, and the story it's part of (or null). */
    record Entry(String place, String title, String[] pages, String series) {
        Entry(String place, String title, String[] pages) {
            this(place, title, pages, null);
        }
    }

    static final List<Entry> BASE = List.of(
            // ---------------------------------------------------------------- Level 0
            new Entry(LEVEL0, "DSR Orientation Sheet", new String[]{
                    "DEPARTMENT OF SPATIAL RESEARCH\nOrientation, Level 0 posting\n\n1. The rooms are not the same rooms twice. Do not draw maps; draw the lamps.\n2. The hum is the lamps. If the hum stops, stop walking.\n3. Almond Water is issued at every station. Drink it before you need it.",
                    "4. Personnel who report a woman at the end of a corridor are to be relieved of corridor duty, not of their post.\n5. There is no exit by walking. There are exits. They are classified above your clearance.\n\nWelcome to the project."}),
            new Entry(LEVEL0, "Journal, torn (first page)", new String[]{
                    "I leaned on a wall at work and it wasn't there. That's all. That's the whole story of how I got here.\n\nThe carpet is wet in places and dry in others and I can't find a pattern. The lights buzz in a key I almost recognise.",
                    "Day 2 (I think). Found a box of crackers and two bottles of something that smells like almonds. Drank one. Felt like myself again, for a while. I'm writing that down because I don't think I will remember it."}),
            new Entry(LEVEL0, "Memo: The Twelve Floors", new String[]{
                    "Survey confirms what the stairwell crews suspected: Level 0 is stacked. Twelve floors at least, possibly more above the ceiling we cannot reach.\n\nThe floors do not agree with each other. A wall on floor 3 is a corridor on floor 4.",
                    "Holes between floors have been observed opening and closing. Teams are to mark any hole with tape and report it. Do not climb down. Do not lean over to look.\n\n- Survey Section B"}),
            new Entry(LEVEL0, "Report: Thermostat Anomaly", new String[]{
                    "Several wall thermostats on Level 0 display the word MOMO in place of a temperature. Maintenance found no fault.\n\nThe display returns to normal when the area is clear. We have started using the thermostats as an early warning. Nobody has told the thermostats.",
                    "Correction: they return to normal when SHE is clear. Somebody made a note that the thermostats were never wired to anything. Somebody else crossed it out."}),
            new Entry(LEVEL0, "Wanderer's Note: The Woman", new String[]{
                    "She was standing at the end of the hall. Tall. Her head was wrong. I looked at her and she didn't move and I thought, she's waiting for me to look away.\n\nSo I didn't. I walked backwards for an hour.",
                    "When I finally turned round to see where I was going she was gone, and I was more scared of that than anything. Where do you go when nobody is looking at you?"}),
            new Entry(LEVEL0, "Supply Log, Station 4", new String[]{
                    "Crackers: 41 boxes. Almond Water: 63. Flashlights: 2 (one broken). Batteries: 9.\n\nNote: stock goes missing between counts. Not taken. Missing. The boxes are still taped shut.",
                    "We have moved the supplies into the stockrooms and stopped counting them. Whatever is taking them can have them. It never takes the last one."}),
            new Entry(LEVEL0, "Intercom Transcript 7", new String[]{
                    "The Level 0 PA plays music nobody here recorded. Logged tracks include 'All That Follows Is True' and 'Old Home Not Yet Built'.\n\nThe speakers are not connected to anything we can find. One crew traced a cable for three days. It went up.",
                    "When a cassette is fed into an input panel the speakers play the tape instead. The broadcast does not stop; it waits. Whatever is playing the songs is patient."}),
            new Entry(LEVEL0, "Journal: Flickering Wall", new String[]{
                    "There's a patch of wallpaper that flickers like a bad screen. I put my hand on it and my hand went through.\n\nOn the other side there were cars. A parking garage, concrete, dripping, hot. I came back. I don't know why I came back.",
                    "If you find this and you want to go: lean into the flickering bit and walk. It's warm down there and there's water in the puddles, but don't drink it. Trust me on that one."}),

            // ---------------------------------------------------------------- the Fisher Mill
            new Entry(MILL, "DSR Site Report: The Fisher Mill", new String[]{
                    "The Fisher Mill is entered through crawl holes low in Level 0's walls. It is an industrial complex of corrugated sheds, offices and stairwells, apparently abandoned mid-shift.\n\nThe Mill is dark. Bring light. The Mill is HERS.",
                    "Every sighting of the entity designated MOMO in the Mill exceeds the Level 0 rate by a factor of four. The research team has asked to be moved. The request is under review. It has been under review for some time."}),
            new Entry(MILL, "Shift Ledger (Water-Damaged)", new String[]{
                    "MON - line 3 down. Fisher says leave it.\nTUE - line 3 down. Fisher says leave it.\nWED - nobody came in.\nTHU - I came in. The machines were running. Line 3 was fine.\nFRI - I don't think I'm going home.",
                    "(The last page is a drawing of a tall figure with too many folds in its face, standing in a doorway. Under it, very small: she clocks in after we clock out.)"}),
            new Entry(MILL, "Report: The Den", new String[]{
                    "Below the Mill's floors, behind a heavy door, there is a nest. Bedding of torn insulation. A hoard: crackers, bottles, a child's shoe, tags from DSR uniforms.\n\nSmall things live there. We are calling them momolings. They squeak when picked up and bite when they are not.",
                    "Theory A: the den is hers, and the momolings are hers.\nTheory B: the den was here first, and she is theirs.\nTheory C (Dr. Hale): there is no she. There are only them, and when enough of them are frightened at once, they stand up."}),
            new Entry(MILL, "Wanderer's Note: Momolings", new String[]{
                    "Found a little one in a box. Fits in my hands. Big eyes, folded face. It followed me for a day.\n\nThen she was at the end of the hall again, and the little one ran to her, and she picked it up, and I swear she nodded at me.",
                    "So maybe she isn't what everyone says. Or maybe that's what she wants me to write. I don't know anymore. Leave the little ones alone, that's all I'm saying."}),
            new Entry(MILL, "Report: Lifeform B-7", new String[]{
                    "The flooded basement of the Mill contains an organism we have designated the Lifeform: a mass of slime that beats like a heart, and a tall three-legged figure made of the same material.\n\nThe figure has no face. It moves when the mass beats.",
                    "Samples taken from the mass re-joined it overnight, through a closed container and a locked door. Recommendation: stop taking samples. Recommendation: stop going into the basement. Recommendation was noted."}),
            new Entry(MILL, "Journal: The Basement", new String[]{
                    "The heartbeat is louder down here than the generators. The water is warm. Something tall walks in it without splashing.\n\nI think it's slow. I thought it was slow. Don't let it near you, it isn't slow, it was only waiting.",
                    "The moss down there glows a little when the thing passes. Watch the moss. I wish someone had told me to watch the moss."}),
            new Entry(MILL, "Notice: Ward Candles", new String[]{
                    "The rusted chests in the Mill sometimes contain a candle that does not burn down. Staff report that MOMO will not approach a lit ward candle.\n\nDo not rely on it. It has not been tested. Nobody volunteered.",
                    "Addendum: someone tested it. The candle works. Ask them how; they will not tell you, and they keep a candle lit in their room at all times now, even on Level 0, even in daylight, even though there is no daylight."}),
            new Entry(MILL, "Old Bell, Tagged", new String[]{
                    "A luggage tag tied to a small brass bell, the kind on a shop door:\n\n'If you ring it she comes. If you want her to come. I don't know why anyone would. I'm leaving it here so I'm not tempted.'",
                    "On the back, different handwriting: 'She came anyway.'"}),

            // ---------------------------------------------------------------- the Potholes
            new Entry(POTHOLES, "DSR Survey: The Potholes", new String[]{
                    "Reached through a sewer grate in the Mill's flooded basement. A dark plain of broken asphalt under a sky that is not a sky. Dust storms without warning.\n\nThe obelisks predate the project. They predate the asphalt.",
                    "Glyphs on the obelisks match no language on file. One linguist claimed to read a single word, 'return'. She requested transfer the next day and has not returned."}),
            new Entry(POTHOLES, "Journal: Storm", new String[]{
                    "The dust came in like a wall. I couldn't see my hands. I lay flat and pulled my shirt over my face and counted.\n\nWhen it cleared I had moved. Not much. A few hundred metres. I hadn't moved.",
                    "The reliquaries out here hold things people left. Water, food, a photograph of a house. I took the water. I left the photograph. Someone might come back for it."}),
            new Entry(POTHOLES, "Classified: Generator Recovery", new String[]{
                    "One supply box in roughly five hundred on Level 0 contains a portable Potholes Generator. They were not issued by this department.\n\nWe do not know who is building them. We do not know who is putting them in boxes. They work.",
                    "Every recovered generator bears the same maker's mark: a ring with a gap in it. The RDD programme adopted that mark eighteen months before the first generator was found. Nobody here designed it."}),
            new Entry(POTHOLES, "Field Notes: Obelisk 3", new String[]{
                    "Stood by Obelisk 3 for an hour. The glyphs change when you're not looking. I photographed them. The photographs are of a wall in an office, yellow, with a lamp.\n\nI'm going to stop photographing them.",
                    "Hale thinks the obelisks are markers, like the stones on a road. A road to where. Hale doesn't answer that one."}),
            new Entry(POTHOLES, "Wanderer's Note: Lights", new String[]{
                    "Out on the asphalt at night I saw lights moving in a line, like people with torches, walking very slowly.\n\nI shouted. The lights stopped. All of them turned toward me at once. I didn't shout again.",
                    "If you see them don't call out. Get low, put your light out, and wait until they're gone. They don't look for long. I think they're looking for someone in particular."}),

            // ---------------------------------------------------------------- Level 1 (the Parking Lot)
            new Entry(LEVEL1, "DSR Report: Level 1", new String[]{
                    "Level 1 is a parking structure of indefinite extent. Fog, heat, failing lights, standing water.\n\nThe water causes hydrolitis. Do not drink it. Do not let anyone drink it. The thirst down here is worse than the water.",
                    "Blackouts are periodic. During a blackout, staff are to stand still with a light on. Staff who did not stand still are listed in Appendix C. Appendix C is long."}),
            new Entry(LEVEL1, "Journal: Smiles", new String[]{
                    "In the blackout I saw teeth. Just teeth, white, in the dark, smiling. Then a second set beside it.\n\nI put my flashlight on them and they were gone, and there was a sound like a laugh going backwards.",
                    "Lights are everything here. The outlets on the pillars still have power, you can charge a flashlight on them. Somebody built this place to be used. Somebody still pays the electric bill."}),
            new Entry(LEVEL1, "Maintenance Order 1-118", new String[]{
                    "Lockers on Level 1 to be checked weekly. Contents to be logged.\n\nLog: scrap alloy, pipe, a crowbar, a jacket that fits nobody on staff, a set of car keys for a car that is parked on every floor.",
                    "The car keys open every car. Every car is the same car. Nobody has driven one. Nobody wants to find out where it would go."}),
            new Entry(LEVEL1, "Wanderer's Note: Cars", new String[]{
                    "Sat in one of the cars to get out of the heat. The radio came on by itself. It was playing the song from the Level 0 speakers, the one about the old home.\n\nI turned it off. It turned itself back on, quieter.",
                    "I've been here long enough to know that's not a threat. It's company. That's worse."}),
            new Entry(LEVEL1, "DSR Memo: Heat", new String[]{
                    "Temperature spikes on Level 1 exceed 50 C for minutes at a time, with no source. The thermometers agree. The air does not feel hot to the people who have been here longest.\n\nThat should concern us more than it does.",
                    "Issue water. Issue fans. Rotate staff out every shift. Do not let anyone get used to it."}),

            // ---------------------------------------------------------------- the poolrooms
            new Entry(POOLS, "DSR Survey: The Poolrooms", new String[]{
                    "White tile, warm water, light from nowhere. The poolrooms go down further than we have gone.\n\nNo hostile entity has ever been recorded here. Morale is excellent. Staff ask to be posted here. That is what worries us.",
                    "Two surveyors swam down a drain in the blue sector to see where it went. Their lines came back up cut clean. The water there tastes faintly of chlorine and almonds."}),
            new Entry(POOLS, "Journal: Calm", new String[]{
                    "It's so quiet. The water laps. Somewhere a shower is running. I could stay here. That's the thought I keep having: I could stay here.\n\nI've been here three days and I haven't been hungry once.",
                    "I'm leaving tomorrow. I wrote that yesterday too. I'm writing it down so I can't pretend I didn't."}),
            new Entry(POOLS, "Lifeguard's Whistle (Note Inside)", new String[]{
                    "A whistle, and a slip of paper rolled inside it:\n\n'Blow it if you're lost. Someone answered once. Not a person. It whistled back from the deep end, the same note, then a different note, like it was learning.'",
                    "'I stopped blowing it. It didn't stop.'"}),
            new Entry(POOLS, "DSR Note: Chlorine", new String[]{
                    "Chlorine tablets recovered in the poolrooms restore clarity of thought in personnel who have been posted too long. The effect is similar to Almond Water.\n\nWe do not know who stocks the poolrooms with chlorine. The tablets are always fresh.",
                    "Everything down here is maintained. The tiles, the water, the towels. Every DSR site has the same question, but here it's sharpest: who is the staff, and when do they come in?"}),
            new Entry(POOLS, "Wanderer's Note: The Deep End", new String[]{
                    "Way down, past the blue cathedral, the pools get dark and the water gets cold. I saw a shape under the water, very big, very still. A building. A whole building, drowned, with the lights on.",
                    "There were people in the windows. They waved. I waved back. I wish I hadn't. I haven't been able to stop thinking that they were waiting for someone to wave back."}),

            // ---------------------------------------------------------------- Motion
            new Entry(MOTION, "DSR Report: Motion", new String[]{
                    "Formerly Level 94. A town of small cream houses, rolling green hills, a castle on a mountain of glass.\n\nIt is daytime. It is always daytime until the siren, and then it is night, and the Animations come out.",
                    "The Animations are tall, thin and green, and they glide. They stare before they come. They hate real light: a flashlight held on one for two seconds and it comes apart. Staff are issued two flashlights each."}),
            new Entry(MOTION, "Journal: The Siren", new String[]{
                    "There's a tune before the siren. Cheerful, like an ice cream van. Then the siren, then the dark comes down like a lid.\n\nThe houses are safe if you shut the door. I think. I've only been in three houses. The fourth one had someone already in it.",
                    "They sat at the table and they were made of the same stuff as the hills. They smiled at me. I left. I'm not going into houses anymore."}),
            new Entry(MOTION, "Castle Visitor's Pamphlet", new String[]{
                    "WELCOME TO THE CASTLE\nPlease enjoy the colourful rooms.\nPlease do not touch the mirrors.\nPlease do not look into the mirrors for longer than it looks back.\nPlease enjoy your stay.",
                    "(Handwritten underneath: there's no gift shop. I looked. There's no way out of the gift shop either.)"}),
            new Entry(MOTION, "DSR Memo: Vehicles", new String[]{
                    "The milk vans and cars on Motion's roads are full size and solid. None have engines. All have milk.\n\nThe milk is fine. It is, by every test we have, milk. It is always cold.",
                    "We have stopped drinking it. Not because of the tests. Because of the way the Animations watch us drink it."}),

            // ---------------------------------------------------------------- the Collective
            new Entry(COLLECTIVE, "DSR Report: The Collective", new String[]{
                    "Concrete, on concrete, on concrete. Brutalist halls of every kind, joined end to end without end, marked in a script none of us can read.\n\nThe Collective is still being built. There are no builders.",
                    "Sector codes repeat. Sector contents do not. The survey teams left notes for each other; we include them in the archive. Some of the notes are in our handwriting and were left before we arrived."}),
            new Entry(COLLECTIVE, "Journal: The Endless Hall", new String[]{
                    "I walked the pillar hall for a whole day in a straight line. The pillars never changed. At the end of the day I found my own chalk mark on a pillar.\n\nIt was old. Faded. Like it had been there for years.",
                    "I've decided not to make any more marks. I don't want to find out how old the next one would be."}),
            new Entry(COLLECTIVE, "DSR Memo: Who Built This", new String[]{
                    "Hale's theory, recorded at her request: the Collective, the Mill, the PA, the supply boxes, the generators with our mark on them - these are not separate things. Something is building a place for people to be lost in, and it is getting better at it.",
                    "And Momo? Asked by a junior researcher. Hale did not answer for a long time. Then she said: 'Every building needs someone to watch the doors.' She resigned the next week. Her office was found empty, the light on, a thermostat on the wall reading MOMO."}),

            // ---------------------------------------------------------------- camps (anyone's)
            new Entry(CAMP, "Camp Rules (Pinned Up)", new String[]{
                    "1. Tripwires at every way in. Cans on the wire.\n2. One person awake at all times.\n3. If you see her, say her name out loud so the others know. Don't run. Don't scream. Running is what she likes.",
                    "4. Share the almond water.\n5. If someone leans on a wall and doesn't come back, don't go after them. You won't find the same wall twice.\n6. Leave the camp better than you found it. Someone else will need it."}),
            new Entry(CAMP, "Letter, Never Sent", new String[]{
                    "Mum, I'm okay. That's the first thing. There's food if you look and water that tastes like almonds and other people sometimes.\n\nI saw the thing they all talk about. She didn't hurt me. She just watched me eat. I think she was hungry too. Or lonely. Or she wanted me to think so.",
                    "Everyone tells a different story about her. The researchers say she's a hunter. The people in the camps say she keeps the little ones safe. I don't know which one's true. Maybe they're both true. Maybe she's whatever you're most afraid she is. I love you. I'm going to find a way home."}));

    /** Every paper: the first forty, then the stories and the rest (Stories). */
    static final List<Entry> ENTRIES = new java.util.ArrayList<>(BASE) {{ addAll(Stories.all()); }};

    /** The papers, as documents (their place in RddDocs.ALL starts at {@link #FIRST}). */
    static List<RddDocs.Doc> docs() {
        List<RddDocs.Doc> out = new ArrayList<>();
        for (Entry e : ENTRIES) out.add(new RddDocs.Doc(-2, e.title, List.of(e.pages)));
        return out;
    }

    /** Where the first lore paper is in RddDocs.ALL. */
    public static final int FIRST = 21;

    /** Its title, or "". */
    public static String titleOf(int doc) { int i = doc - FIRST; return i >= 0 && i < ENTRIES.size() ? ENTRIES.get(i).title : ""; }
    public static java.util.Set<String> places() { return BY_PLACE.keySet(); }
    /** The papers that turn up in a place, as documents. */
    public static List<Integer> at(String place) { return BY_PLACE.getOrDefault(place, List.of()); }

    static final Map<String, List<Integer>> BY_PLACE = new HashMap<>();

    /** Each story's parts, in order (as documents), and the order the stories are listed in. */
    public static final Map<String, List<Integer>> SERIES = new java.util.LinkedHashMap<>();

    static {
        for (int i = 0; i < ENTRIES.size(); i++) {
            BY_PLACE.computeIfAbsent(ENTRIES.get(i).place, k -> new ArrayList<>()).add(FIRST + i);
            if (ENTRIES.get(i).series != null) SERIES.computeIfAbsent(ENTRIES.get(i).series, k -> new ArrayList<>()).add(FIRST + i);
        }
    }

    /** The story a document is part of, or null. */
    public static String seriesOf(int doc) {
        int i = doc - FIRST;
        return i >= 0 && i < ENTRIES.size() ? ENTRIES.get(i).series : null;
    }

    /** Where a document turns up (a lore paper), or null. */
    public static String placeOf(int doc) {
        int i = doc - FIRST;
        return i >= 0 && i < ENTRIES.size() ? ENTRIES.get(i).place : null;
    }

    public static int count() {
        return ENTRIES.size();
    }

    /** One part of a story, whichever. */
    public static ItemStack of(String series, RandomSource r) {
        List<Integer> parts = SERIES.get(series);
        if (parts == null) return null;
        found++;
        return Rdd.document(choose(parts, r));
    }

    /** Who has just reached into something, and on which tick: what they find is for them. */
    private static java.util.UUID finder;
    private static long when;

    public static void init() {
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p, l, hand, hit) -> { reaching(p); return net.minecraft.world.InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> { reaching(p); return net.minecraft.world.InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, be) -> { reaching(p); return true; });
    }

    public static void reaching(net.minecraft.world.entity.player.Player p) {
        if (p instanceof net.minecraft.server.level.ServerPlayer s) { finder = s.getUUID(); when = s.level().getServer().getTickCount(); server = s.level().getServer(); }
    }
    private static net.minecraft.server.MinecraftServer server;

    /** One of these; and one that whoever's looking hasn't read, and isn't carrying, while there are any [ANSWER 30 Dec]. */
    private static int choose(List<Integer> pool, RandomSource r) {
        var p = server != null && server.isSameThread() && server.getTickCount() == when ? server.getPlayerList().getPlayer(finder) : null;
        if (p != null) {
            java.util.Set<Integer> had = new java.util.HashSet<>(Papers.read(p));
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { Integer d = p.getInventory().getItem(i).get(Rdd.DOCUMENT); if (d != null) had.add(d); }
            List<Integer> fresh = pool.stream().filter(d -> !had.contains(d)).toList();
            if (!fresh.isEmpty()) pool = fresh;
        }
        return pool.get(r.nextInt(pool.size()));
    }

    /** Always a paper about this place (for something that holds exactly one: a sheet lying on the ground). */
    public static void pick(String place, RandomSource r, List<ItemStack> out) {
        List<Integer> pool = BY_PLACE.get(place);
        if (pool == null || pool.isEmpty()) return;
        out.add(Rdd.document(choose(pool, r)));
        found++;
    }

    /** Now and then, a paper about this place among what a container holds. */
    public static void maybe(String place, RandomSource r, List<ItemStack> out) {
        if (r.nextInt(ODDS) != 0) return;
        List<Integer> pool = BY_PLACE.get(place);
        if (pool == null || pool.isEmpty()) return;
        out.add(Rdd.document(choose(pool, r)));
        found++;
    }
}
