package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.level1.halls.Talk;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Talking with the residents: what they think of you, what they say, the favours they ask, and the room you can have in the end. */
public final class TownTalk {
    private TownTalk() {}

    public static final Item LETTER = item("town_letter", 1), DOOR_KEY = item("town_key", 1), FLOUR = item("town_flour", 1), BOARDS = item("town_boards", 1), SECOND_HAND = item("town_second_hand", 1);

    private static Item item(String n, int stack) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n));
        return Registry.register(BuiltInRegistries.ITEM, k, new Item(new Item.Properties().setId(k).stacksTo(stack)));
    }

    static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!(world instanceof ServerLevel L) || L.dimension() != ClockDimension.KEY || !(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || p.isSpectator()) return InteractionResult.PASS;
            if (p.getMainHandItem().is(BOARDS) && mend(L, p, hit.getBlockPos().relative(hit.getDirection()))) return InteractionResult.SUCCESS;
            String n = BuiltInRegistries.BLOCK.getKey(L.getBlockState(hit.getBlockPos()).getBlock()).getPath();
            if (n.contains("_bed") && !p.isShiftKeyDown() && p.getMainHandItem().isEmpty()) { sleep(L, p, hit.getBlockPos()); return InteractionResult.SUCCESS; }
            return InteractionResult.PASS;
        });
    }

    // ------------------------------------------------------------------ the time, in words

    private static final String[] N = {"twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "a quarter", "sixteen", "seventeen", "eighteen", "nineteen", "twenty"};

    private static String num(int n) { return n <= 20 ? N[n] : "twenty-" + N[n - 20]; }

    /** "Ten past eight", "a quarter to nine", "seven minutes past two". */
    static String time(double h) {
        int m = (int) (h % 1 * 60), k = (int) h % 12;
        if (m == 0) return N[k] + " o'clock";
        if (m == 30) return "half past " + N[k];
        boolean to = m > 30;
        int q = to ? 60 - m : m;
        String s = num(q) + (q % 5 == 0 ? "" : q == 1 ? " minute" : " minutes");
        return s + (to ? " to " + N[(k + 1) % 12] : " past " + N[k]);
    }

    static final String[] DISTRICT = {"Twelve", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven"};
    private static final String[] NICK = {"Softy", "Breather", "Ten Fingers", "Dusty Boots", "Half-Past", "Pockets", "Early Bird", "No-Bar", "Pinky", "Long Hair", "Quick Step", "Ticker", "Visitor", "Weekend", "Warm Hands", "Sprocket"};
    private static final String[] DAYS = {"Oneday", "Twoday", "Threeday", "Fourday", "Fiveday", "Sixday", "Restday"};

    // ------------------------------------------------------------------ what they think of you

    public static int town(ServerPlayer p) { return TownData.get(ClockDimension.level(p.level().getServer())).of(p.getUUID()).town; }

    /** Changes what one resident thinks of a player; the town hears of it, and their nearest hear more. */
    public static void think(ServerLevel L, ServerPlayer p, Person q, int d) {
        if (d == 0) return;
        TownData t = TownData.get(L);
        TownData.Known k = t.of(p.getUUID());
        if (q != null) {
            TownData.View v = t.view(p.getUUID(), q.id);
            v.score = Math.clamp(v.score + d, -100, 100);
            if (d <= -20) v.hurt = true;
            TownLives lives = TownLives.now;
            if (Math.abs(d) >= 5 && lives != null && lives.folk != null) {
                List<Person> tell = new ArrayList<>(lives.folk.friends(q));
                tell.addAll(lives.folk.family(q));
                for (Person o : tell) { TownData.View w = t.view(p.getUUID(), o.id); w.score = Math.clamp(w.score + Integer.signum(d) * Math.max(1, Math.abs(d) / 4), -100, 100); }
            }
        }
        k.town = Math.clamp(k.town + (Math.abs(d) < 5 ? 0 : Integer.signum(d) * Math.max(1, Math.abs(d) / 3)), -100, 100);
        t.setDirty();
    }

    static boolean cold(TownData.Known k, TownData.View v) { return v.score < -12 || k.town < -30 && v.score < 15; }

    // ------------------------------------------------------------------ talking

    static void talk(ServerPlayer p, ClockManEntity c, String what) {
        ServerLevel L = (ServerLevel) p.level();
        TownLives lives = TownLives.now;
        if (lives == null || lives.folk == null) return;
        Person q = lives.person(c);
        if (q == null) return;
        long now = L.getGameTime(), day = TownTime.day(L);
        double h = lives.hour();
        TownDay.Where w = lives.where(q);
        if (c.act == ClockManEntity.SLEEP) { say(p, c, q, "Mmh. " + cap(time(h)) + ". No.", List.of("bye:Leave them be")); return; }
        c.talking = now + 100;
        c.getNavigation().stop();
        c.getLookControl().setLookAt(p, 60, 60);
        TownData data = TownData.get(L);
        TownData.Known k = data.of(p.getUUID());
        TownData.View v = data.view(p.getUUID(), q.id);
        boolean first = v.met == 0;
        long odd = lives.plan.hash(q.id * 7919L + p.getUUID().hashCode(), day, 90);
        boolean blank = !first && v.last < day && Math.floorMod(odd, 24) == 0 && k.favour == null, known = first && Math.floorMod(odd, 30) == 1;      // now and then somebody has you muddled
        if (v.last != day) { v.last = day; v.met++; if (!cold(k, v)) v.score = Math.min(100, v.score + ClockConfig.get().standingGreeting); }
        if (v.nick.isEmpty() && v.met >= 2 && v.score > 0) v.nick = NICK[(int) Math.floorMod(lives.plan.hash(p.getUUID().hashCode(), q.id % 5, 91), NICK.length)];
        data.setDirty();
        if (cold(k, v)) { say(p, c, q, fill(L, lives, p, q, v, one(p, c.panicUntil > now ? TownLines.FEAR : TownLines.COLD)), List.of("sorry:I'm sorry", "bye:Leave")); if (what.equals("sorry") && Math.floorMod(odd, 3) == 0 && v.last != -9) { v.score += 2; } return; }
        TownData.Dead gone = lost(lives, data, q, day);
        String s;
        List<String> a = new ArrayList<>();
        switch (what) {
            case "time" -> s = cap(time(h)) + ". " + one(p, new String[]{"Exactly.", "By the tower.", "And counting.", "Always glad to be asked.", "You could look up, you know. But I like being asked."});
            case "talk" -> s = one(p, p.getRandom().nextInt(4) == 0 && k.town > 10 ? TownLines.ABOUT_YOU : TownLines.TALK);
            case "gossip" -> s = one(p, TownLines.GOSSIP);
            case "work" -> s = one(p, q.rich ? TownLines.RICH : q.job.isEmpty() ? TownLines.IDLE_JOB : TownLines.WORK.getOrDefault(q.job, TownLines.IDLE_JOB));
            case "night" -> s = night(L, lives, p, k, q, day);
            case "favour" -> s = ask(L, lives, p, k, q, day);
            case "give" -> s = give(L, lives, p, k, q, day);
            case "drop" -> { undo(L, p, k); s = "Oh. Well. It'll keep. " + cap(time(h)) + ", if you were wondering."; }
            case "room" -> s = room(L, lives, p, k, q);
            case "second" -> {
                if (!q.job.equals("keeper") || !has(p, SECOND_HAND)) s = "I'm sorry?";
                else if (k.keys.contains(TownTower.DOOR)) s = "Up the ladder, then. And don't let it hear you.";
                else {
                    k.keys.add(TownTower.DOOR);
                    data.setDirty();
                    p.addItem(named(DOOR_KEY, "Key to the door behind the Twelve", "Up the ladder in the clock room"));
                    s = "That's. That's hers. That's the tower's. They told me it was melted. There is a key, I lied about the key. Up the ladder behind the Twelve: put it back on its axle. She won't miss a second with that on, and it's the missed ones that add up.";
                }
            }
            default -> {
                boolean late = w.walking() && w.far() < w.way().length() - 25;
                s = one(p, gone != null ? TownLines.SAD : L.getGameTime() - TownLaw.lastHurt < 6000 && p.getRandom().nextInt(3) == 0 ? TownLines.SCARED : TownOdd.looked > now - 900 ? TownLines.LOOKED : blank ? TownLines.STRANGE : known ? TownLines.FAMILIAR : first ? TownLines.NEW
                        : late && p.getRandom().nextInt(2) == 0 ? TownLines.LATE : TownNight.night(h) ? TownLines.NIGHT : v.score > 25 && p.getRandom().nextInt(2) == 0 ? TownLines.WARM
                        : h >= 20 && p.getRandom().nextInt(3) == 0 ? TownLines.TIRED : h < 11 ? TownLines.MORNING : h < 17.5 ? TownLines.DAY : TownLines.EVENING);
                if (blank) { say(p, c, q, fill(L, lives, p, q, v, s), List.of("time:What time is it?", "bye:Never mind")); return; }
            }
        }
        if (k.favour != null && !k.favour.kind.isEmpty()) {
            if (hand(p, k.favour, q)) a.add("give:" + switch (k.favour.kind) { case "letter" -> "I've a letter for you"; case "flour" -> k.favour.state.isEmpty() ? "The bakery's flour, please" : "Here's your flour"; case "pet" -> "I found your cat"; case "fence" -> "The fence is mended"; default -> "All sold"; });
            if (k.favour.by == q.id) a.add("drop:I can't do that favour");
        } else if (!TownNight.night(h) && favour(lives, q, day) != null) a.add("favour:Need a hand?");
        if (q.job.equals("keeper") && has(p, SECOND_HAND)) a.add("second:I found this...");
        a.add("time:What time is it?");
        if (a.size() < 6) a.add("talk:Talk");
        a.add("gossip:Any news?");
        a.add("work:How's work?");
        if (data.s.thirteenDay >= 0 && day - data.s.thirteenDay <= 3 || old(lives) == q) a.add("night:About the other night");
        if (k.let == null && k.town >= 15 && !q.child) a.add("room:Is there a room to let?");
        a.add("bye:Goodbye");
        while (a.size() > 8) a.remove(a.size() - 3);
        say(p, c, q, fill(L, lives, p, q, v, s), a);
    }

    private static void say(ServerPlayer p, ClockManEntity c, Person q, String s, List<String> a) {
        c.playSound(ClockMen.TICK, .8f, .9f + (q.look & 15) / 40f);
        ServerPlayNetworking.send(p, new Talk(c.getId(), c.blockPosition(), 0, q.name() + ", " + TownFolk.trade(q), s, a));
    }

    /** An answer from the talk window. */
    public static void said(ServerPlayer p, Talk.Say s) {
        if (p.level() instanceof ServerLevel here && here.dimension() == ClockDimension.KEY && TownLaw.answer(here, p, s.what())) return;
        if (p.level().getEntity(s.who()) instanceof ClockManEntity c && c.isAlive() && c.distanceTo(p) < 9 && !s.what().equals("bye") && !s.what().equals("hello")) talk(p, c, s.what());
        else if (p.level().getEntity(s.who()) instanceof ClockManEntity c) c.talking = 0;
    }

    private static String one(ServerPlayer p, String[] l) { return l[p.getRandom().nextInt(l.length)]; }

    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    /** Somebody of their own household, a friend or a near neighbour who died in the last three days. */
    private static TownData.Dead lost(TownLives t, TownData d, Person q, long day) {
        for (TownData.Dead x : d.s.dead) if (day - x.day <= 3 && (x.household == q.household || t.folk.beds.get(x.bed).at().distSqr(q.bed.at()) < 22 * 22)) return x;
        return null;
    }

    static String fill(ServerLevel L, TownLives t, ServerPlayer p, Person q, TownData.View v, String s) {
        double h = t.hour();
        TownFolk f = t.folk;
        List<Person> fr = f.friends(q);
        Person pal = fr.isEmpty() ? q : fr.get(p.getRandom().nextInt(fr.size())), who = null;
        for (int i = 0; i < 40 && (who == null || who == q || who == pal || who.child); i++) who = f.all.get(Math.floorMod(q.id + p.getRandom().nextInt(401) - 200, f.all.size()));
        if (who == null) who = pal;
        String tm = time(h);
        TownData.Dead gone = lost(t, TownData.get(L), q, TownTime.day(L));
        StringBuilder b = new StringBuilder(s);
        for (int i; (i = b.indexOf("{t}")) >= 0; ) b.replace(i, i + 3, i == 0 || i > 1 && ".!?".indexOf(b.charAt(i - 2)) >= 0 ? cap(tm) : tm);
        return b.toString().replace("{me}", q.name()).replace("{you}", v.nick.isEmpty() ? "stranger" : v.nick).replace("{who}", who.name()).replace("{whose}", cap(TownFolk.trade(who))).replace("{pal}", pal.first)
                .replace("{hour}", DISTRICT[who.home == null ? 0 : Math.floorMod(who.home.hour(), 12)]).replace("{dead}", gone == null ? "Somebody" : gone.name.split(" ")[0]).replace("{day}", DAYS[(int) Math.floorMod(plan(t, q, 92), 7)]);
    }

    private static long plan(TownLives t, Person q, int salt) { return t.plan.hash(q.id, TownTime.day(t.L), salt); }

    // ------------------------------------------------------------------ the thirteenth hour, and the one who'll talk of it

    /** The oldest in the Low Town: always the same one. */
    static Person old(TownLives t) {
        for (Person q : t.folk.all) if (q != null && !q.child && q.home != null && q.home.hour() == TownPlan.LOW_TOWN && q.job.isEmpty()) return q;
        return null;
    }

    private static String night(ServerLevel L, TownLives t, ServerPlayer p, TownData.Known k, Person q, long day) {
        if (old(t) != q) return one(p, TownLines.THIRTEEN);
        if (TownData.get(L).s.thirteenDay < 0) return "What night? There's only ever been the ordinary ones. Come and see me if there's another sort.";
        if (k.toldDay == day) return "Not today. I've said today's.";
        String s = TownLines.OLD[Math.min(k.told, TownLines.OLD.length - 1)];
        k.told++;
        k.toldDay = day;
        TownData.get(L).setDirty();
        return s;
    }

    // ------------------------------------------------------------------ favours

    /** What this one would like done today, or null. */
    static String favour(TownLives t, Person q, long day) {
        long r = t.plan.hash(q.id, day, 93);
        if (q.job.equals("post")) return "letter";
        if (q.job.equals("baker")) return "flour";
        if (q.home == null || q.job.equals("soldier") || q.job.equals("police") || Math.floorMod(r, 100) >= 40) return null;
        if (q.job.equals("cashier") && q.place != null && q.place.hour() == TownPlan.MARKET) return "stall";
        int k = (int) Math.floorMod(r >> 8, 3);
        return q.child || k == 0 ? "pet" : k == 1 && fence(t, q) != null ? "fence" : "letter";
    }

    private static BlockPos fence(TownLives t, Person q) {
        if (q.home == null) return null;
        for (int r = 1; r < 22; r++) for (int k = 0; k < r * 8; k++) {
            int s = k / (r * 2), o = k % (r * 2) - r, x = q.home.cx() + (s == 0 ? o : s == 1 ? r : s == 2 ? -o : -r), z = q.home.cz() + (s == 0 ? -r : s == 1 ? o : s == 2 ? r : -o);
            if (t.plan.ground(x, z) == TownPlan.FENCE) return new BlockPos(x, TownPlan.Y, z);
        }
        return null;
    }

    private static String ask(ServerLevel L, TownLives t, ServerPlayer p, TownData.Known k, Person q, long day) {
        String kind = favour(t, q, day);
        if (kind == null || k.favour != null && !k.favour.kind.isEmpty()) return "Not today, thank you.";
        TownData.Favour f = new TownData.Favour();
        f.kind = kind;
        f.by = q.id;
        f.day = day;
        String s;
        switch (kind) {
            case "letter" -> {
                Person to = null;
                for (int i = 0; i < 60 && to == null; i++) { Person o = t.folk.all.get((int) Math.floorMod(t.plan.hash(q.id * 100L + i, day, 94), t.folk.all.size())); if (o != null && o != q && o.home != null && !o.child && !o.job.equals("soldier") && o.bed.at().closerThan(q.bed.at(), 420)) to = o; }
                if (to == null) return "It'll wait.";
                f.to = to.id;
                ItemStack st = named(LETTER, "Letter for " + to.name(), where(to.home));
                p.addItem(st);
                s = "This is for " + to.name() + ". " + cap(where(to.home)) + ". It has to be put in their hand, mind, not through the door.";
            }
            case "pet" -> {
                List<TownPlan.Thing> l = t.plan.things.stream().filter(x -> x.kind() == 10 && Math.abs(x.x() - q.bed.at().getX()) < 130 && Math.abs(x.z() - q.bed.at().getZ()) < 130 && Math.abs(x.x() - q.bed.at().getX()) + Math.abs(x.z() - q.bed.at().getZ()) > 30).toList();
                if (l.isEmpty()) return "She'll come home. She always comes home at six.";
                TownPlan.Thing b = l.get((int) Math.floorMod(t.plan.hash(q.id, day, 95), l.size()));
                f.at = new BlockPos(b.x(), TownPlan.Y, b.z()).relative(b.face()).asLong();
                s = "Our cat's gone. Minute, she's called. She doesn't tick, she isn't from here, but we're fond of her. She likes a bench. Try " + way(q.bed.at(), BlockPos.of(f.at)) + " of here.";
            }
            case "fence" -> {
                BlockPos b = fence(t, q);
                f.at = b.asLong();
                if (L.hasChunkAt(b)) L.setBlock(b, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                p.addItem(named(BOARDS, "Fence boards", "For the gap at " + b.getX() + ", " + b.getZ()));
                s = "There's a bit of my fence come down, " + b.getX() + " across and " + b.getZ() + " along. Here are the boards. It only wants putting back. I can't look at it.";
            }
            case "flour" -> s = "We're out of flour. Out! At " + time(t.hour()) + "! Go to any till at the market hall, or a corner shop, and say it's for the bakery. They'll know.";
            default -> {
                TownPlan.Thing b = null;
                double bd = 1e18;
                for (TownPlan.Thing x : t.plan.things) if (x.kind() == 16 && q.bed.at().distSqr(new BlockPos(x.x(), TownPlan.Y, x.z())) < bd) { bd = q.bed.at().distSqr(new BlockPos(x.x(), TownPlan.Y, x.z())); b = x; }
                if (b == null) return "Quiet today, thank you.";
                f.at = new BlockPos(b.x(), TownPlan.Y, b.z()).asLong();
                s = "Would you mind the stall on the square for a minute? The one at " + b.x() + ", " + b.z() + ". Just stand by it. A whole minute, please, by day. People like somebody to be there.";
            }
        }
        k.favour = f;
        TownData.get(L).setDirty();
        return s;
    }

    static ItemStack named(Item i, String n, String lore) {
        ItemStack s = new ItemStack(i);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(n).withStyle(x -> x.withItalic(false)));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(lore).withStyle(ChatFormatting.GRAY))));
        return s;
    }

    /** "The house in the Six at 120, 344". */
    static String where(Lot l) {
        String n = switch (l.type()) { case FLATS -> "the flats"; case SHOP, CORNER_SHOP -> "over the shop"; case PUB -> "over the Slow Hand"; case BAKERY -> "over the bakery"; case DINER -> "over the diner"; case VILLA -> "the big house"; case LODGE -> "the park lodge"; case COTTAGE -> "the cottage"; default -> "the house"; };
        return n + " in the " + DISTRICT[Math.floorMod(l.hour(), 12)] + ", door at " + l.doorX() + ", " + l.doorZ();
    }

    private static String way(BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
        String s = (Math.abs(dz) * 2 > Math.abs(dx) ? dz < 0 ? "north" : "south" : "") + (Math.abs(dx) * 2 > Math.abs(dz) ? dx < 0 ? "west" : "east" : "");
        return (int) Math.round(Math.hypot(dx, dz) / 10) * 10 + " paces " + s;
    }

    /** Whether this resident is the one to hand it to, and it's ready. */
    private static boolean hand(ServerPlayer p, TownData.Favour f, Person q) {
        return switch (f.kind) {
            case "letter" -> f.to == q.id && has(p, LETTER);
            case "flour" -> f.state.isEmpty() ? q.job.equals("cashier") && q.place != null && (q.place.type() == Type.MARKET_HALL || q.place.type() == Type.CORNER_SHOP) : f.by == q.id && has(p, FLOUR);
            default -> f.by == q.id && f.done;
        };
    }

    private static boolean has(ServerPlayer p, Item i) { return p.getInventory().hasAnyMatching(s -> s.is(i)); }

    private static void take(ServerPlayer p, Item i) { p.getInventory().clearOrCountMatchingItems(s -> s.is(i), false, 1, p.inventoryMenu.getCraftSlots()); }

    private static String give(ServerLevel L, TownLives t, ServerPlayer p, TownData.Known k, Person q, long day) {
        TownData.Favour f = k.favour;
        if (f == null || !hand(p, f, q)) return "I'm sorry?";
        if (f.kind.equals("flour") && f.state.isEmpty()) {
            f.state = "got";
            p.addItem(named(FLOUR, "The bakery's flour", "For the baker who asked"));
            TownData.get(L).setDirty();
            return "For the bakery? Quick, then. Don't let it settle.";
        }
        if (f.kind.equals("letter")) take(p, LETTER);
        if (f.kind.equals("flour")) take(p, FLOUR);
        Person by = t.folk.all.get(f.by);
        int gain = ClockConfig.get().standingFavour;
        think(L, p, q, gain);
        if (by != null && by != q) think(L, p, by, gain);
        k.favour = null;
        TownData.View v = TownData.get(L).view(p.getUUID(), q.id);
        ItemStack r = reward(t, q, day, v);
        p.addItem(r);
        L.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, .7f, 1.3f);
        String s = switch (f.kind) {
            case "letter" -> "For me? Let me see. Oh! Oh, that's this week. Thank you.";
            case "flour" -> "In time! Just in time! The best kind of time!";
            case "pet" -> "Minute! Where have you been? You've been gone sixty of you!";
            case "fence" -> "There. Now I can look out of the window again.";
            default -> "You stood there beautifully. I sold eleven.";
        };
        if (v.score >= 25 && q.home != null && !k.keys.contains(q.home.id())) {
            k.keys.add(q.home.id());
            p.addItem(named(DOOR_KEY, "Key to " + q.first + "'s", cap(where(q.home))));
            return s + " And here. It's a key to ours. Come in whenever you like. Wipe your feet.";
        }
        return s + " Here's something for you." + (k.let == null && k.town >= 15 ? " If you wanted to stay, there are rooms, you know. Ask anybody." : "");
    }

    private static ItemStack reward(TownLives t, Person q, long day, TownData.View v) {
        Item[] l = {Items.BREAD, Items.COOKIE, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE, Items.CANDLE, Items.LANTERN, Items.CLOCK, Items.GOLDEN_CARROT, Items.MUSHROOM_STEW, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.SPYGLASS};
        int i = (int) Math.floorMod(t.plan.hash(q.id, day, 96), l.length);
        return new ItemStack(l[i], l[i] == Items.COOKIE ? 6 : l[i] == Items.BREAD || l[i] == Items.COPPER_INGOT ? 3 : 1);
    }

    /** Gives up a favour and tidies after it. */
    static void undo(ServerLevel L, ServerPlayer p, TownData.Known k) {
        if (k.favour == null) return;
        if (k.favour.kind.equals("letter")) take(p, LETTER);
        if (k.favour.kind.equals("flour")) take(p, FLOUR);
        if (k.favour.kind.equals("fence")) { take(p, BOARDS); if (!k.favour.done) back(L, BlockPos.of(k.favour.at)); }
        k.favour = null;
        TownData.get(L).setDirty();
    }

    /** Puts a piece of fence back as the town has it. */
    private static void back(ServerLevel L, BlockPos b) {
        if (L.hasChunkAt(b)) L.setBlock(b, TownGen.at(L, b), Block.UPDATE_ALL);
    }

    private static boolean mend(ServerLevel L, ServerPlayer p, BlockPos at) {
        TownData.Known k = TownData.get(L).of(p.getUUID());
        if (k.favour == null || !k.favour.kind.equals("fence") || k.favour.done || !BlockPos.of(k.favour.at).closerThan(at, 2.5)) return false;
        back(L, BlockPos.of(k.favour.at));
        take(p, BOARDS);
        k.favour.done = true;
        TownData.get(L).setDirty();
        L.playSound(null, at, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, .9f);
        return true;
    }

    /** The cat on her bench, and the minute behind the stall. */
    static void tick(ServerLevel L) {
        if (L.getGameTime() % 20 != 11) return;
        TownData d = TownData.get(L);
        TownLives t = TownLives.now;
        if (t == null || t.folk == null) return;
        for (ServerPlayer p : L.players()) {
            TownData.Known k = d.of(p.getUUID());
            TownData.Favour f = k.favour;
            if (f == null) continue;
            if (TownTime.day(L) - f.day > 4 || f.by >= 0 && t.folk.all.get(f.by) == null) { undo(L, p, k); continue; }
            BlockPos at = BlockPos.of(f.at);
            if (f.kind.equals("pet") && !f.done && p.blockPosition().closerThan(at, 60) && L.hasChunkAt(at)) {
                List<Cat> l = L.getEntitiesOfClass(Cat.class, new net.minecraft.world.phys.AABB(at).inflate(40), c -> c.entityTags().contains("clock_cat"));
                if (l.isEmpty()) {
                    Cat c = EntityTypes.CAT.create(L, EntitySpawnReason.EVENT);
                    if (c == null) continue;
                    c.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
                    c.addTag("clock_cat");
                    c.setCustomName(Component.literal("Minute"));
                    c.setPersistenceRequired();
                    c.setOrderedToSit(true);
                    c.setInSittingPose(true);
                    L.addFreshEntity(c);
                } else if (l.get(0).distanceTo(p) < 2.6) {                                             // she lets you pick her up
                    l.get(0).discard();
                    f.done = true;
                    d.setDirty();
                    L.playSound(null, p.blockPosition(), SoundEvents.CAT_SOUNDS.values().iterator().next().adultSounds().purrSound().value(), SoundSource.NEUTRAL, 1, 1);
                    p.sendOverlayMessage(Component.literal("Minute climbs into your coat."));
                }
            } else if (f.kind.equals("stall") && !f.done && p.blockPosition().closerThan(at, 4.5) && t.hour() >= 7 && t.hour() < 20) {
                if (++f.n % 10 == 0) L.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, .6f, 1.6f);
                if (f.n >= 60) { f.done = true; p.sendOverlayMessage(Component.literal("That's a minute.")); }
                d.setDirty();
            }
        }
    }

    // ------------------------------------------------------------------ a home of your own

    private static String room(ServerLevel L, TownLives t, ServerPlayer p, TownData.Known k, Person q) {
        if (k.let != null) return "You've a place already. " + cap(where(t.plan.lots.get(k.let.lot))) + ".";
        if (k.town < 15) return "Nobody's letting just now.";
        TownData d = TownData.get(L);
        java.util.Set<Integer> full = new java.util.HashSet<>();
        for (int i = 0; i < t.folk.all.size(); i++) { Lot l = t.folk.lotOf(i); if (l != null && (t.folk.all.get(i) != null || d.s.beds.containsKey(i))) full.add(l.id()); }
        Lot best = null;
        BlockPos bed = null;
        double bd = 1e18;
        for (int i = 0; i < t.folk.all.size(); i++) {
            Lot l = t.folk.lotOf(i);
            if (l == null || full.contains(l.id()) || l.type() == Type.BARRACKS || l.type() == Type.FLATS || l.type() == Type.SHOP || l.type() == Type.CORNER_SHOP || TownLives.let(d, l.id())) continue;
            double e = p.blockPosition().distSqr(new BlockPos(l.cx(), l.y(), l.cz()));
            if (e < bd) { bd = e; best = l; bed = t.folk.beds.get(i).at(); }
        }
        if (best == null) return "Every bed in town has somebody in it. Ask again when somebody hasn't.";
        k.let = new TownData.Let();
        k.let.lot = best.id();
        k.let.bed = bed.asLong();
        k.let.since = TownTime.day(L);
        k.keys.add(best.id());
        d.setDirty();
        p.addItem(named(DOOR_KEY, "Key to your front door", cap(where(best))));
        return "There's " + where(best) + ". It's stood empty, and an empty house doesn't keep time. Here's the key. No rent. Just wind the clocks, and be in by nine.";
    }

    /** Your own bed, whatever the hour: through to seven in the morning. */
    static void sleep(ServerLevel L, ServerPlayer p, BlockPos at) {
        TownLives t = TownLives.now;
        if (t == null || t.folk == null) return;
        TownData.Known k = TownData.get(L).of(p.getUUID());
        Lot l = k.let == null ? null : t.plan.lots.get(k.let.lot);
        if (l == null || at.getX() < l.x0() || at.getX() > l.x1() || at.getZ() < l.z0() || at.getZ() > l.z1()) { p.sendOverlayMessage(Component.literal("Not your bed.")); return; }
        if (TownThirteen.on(L) || TownLaw.isWanted(p)) { p.sendOverlayMessage(Component.literal("You can't sleep now.")); return; }
        k.slept = L.getGameTime();
        for (ServerPlayer o : L.players()) if (o != p && !o.isSpectator() && L.getGameTime() - TownData.get(L).of(o.getUUID()).slept > 600) { p.sendOverlayMessage(Component.literal("You lie down. Somebody else is still up.")); return; }
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        p.heal(8);
        long now = L.getDefaultClockTime(), to = now + Math.floorMod(1000 - now, 24000L);
        if (to - now < 200) to += 24000;
        long midnight = now + Math.floorMod(18000 - now, 24000L);
        if (midnight < to && TownThirteen.due(L, Math.floorDiv(midnight + 6000, 24000L))) to = midnight - 60;       // the strikes will wake you
        L.getServer().clockManager().setTotalTicks(TownTime.clock(L.getServer()), to);
        L.playSound(null, at, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, .8f);
    }

    /** Whether they've a key to that door: their own front door, or a friend's. */
    static boolean key(ServerLevel L, BlockPos foot, ServerPlayer p) {
        if (Math.abs(foot.getX()) <= TownTower.HALF && Math.abs(foot.getZ()) <= TownTower.HALF) return TownData.get(L).of(p.getUUID()).keys.contains(TownTower.DOOR);
        for (Lot l : TownPlan.of(L).lotsIn(foot.getX(), foot.getZ())) if (foot.getX() >= l.x0() && foot.getX() <= l.x1() && foot.getZ() >= l.z0() && foot.getZ() <= l.z1()) return TownData.get(L).of(p.getUUID()).keys.contains(l.id());
        return false;
    }
}
