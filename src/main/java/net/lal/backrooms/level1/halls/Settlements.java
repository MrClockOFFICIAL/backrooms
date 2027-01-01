package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Entities;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.SurvivorEntity;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The three groups, and somebody: what they think of them, what they'll do for them (talk, trade, mend, put them up for the night), and the small jobs there are to do; and what they
 * leave under their colours.
 */
public final class Settlements {
    private Settlements() {}

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    /** What each group thinks of somebody, -100 to 100. */
    public static final AttachmentType<List<Integer>> STANDING = AttachmentRegistry.create(id("standing"), b -> b.initializer(() -> List.of(0, 0, 0)).persistent(Codec.INT.listOf()).copyOnDeath());
    /** The job somebody has: "group;what;how many or where;done", or nothing. And when each group will have another (game time). */
    public static final AttachmentType<String> JOB = AttachmentRegistry.create(id("settlement_job"), b -> b.initializer(() -> "").persistent(Codec.STRING).copyOnDeath());
    public static final AttachmentType<List<Long>> NEXT_JOB = AttachmentRegistry.create(id("settlement_next_job"), b -> b.initializer(() -> List.of(0L, 0L, 0L)).persistent(Codec.LONG.listOf()).copyOnDeath());
    /** The parcels somebody has had the things out of; and those they've left as they were, or filled. */
    public static final AttachmentType<List<Long>> TOOK = AttachmentRegistry.create(id("cloth_took"), b -> b.initializer(List::of).persistent(Codec.LONG.listOf()).copyOnDeath());
    public static final AttachmentType<List<Long>> LEFT = AttachmentRegistry.create(id("cloth_left"), b -> b.initializer(List::of).persistent(Codec.LONG.listOf()).copyOnDeath());
    public static final AttachmentType<List<Long>> GAVE = AttachmentRegistry.create(id("cloth_gave"), b -> b.initializer(List::of).persistent(Codec.LONG.listOf()).copyOnDeath());
    /** Till when somebody's bunk at the Counting House is paid for. */
    public static final AttachmentType<Long> PAID = AttachmentRegistry.create(id("bunk_paid"), b -> b.initializer(() -> 0L).persistent(Codec.LONG).copyOnDeath());

    /** From here on they'd sooner you had it than anyone; and from here down they'd sooner you left. [DEFAULT] */
    public static final int LIKED = 20, SHUNNED = -20;
    /** What things are worth. [DEFAULT] */
    static final int HIT = -10, KILLED = -30, STOLE = -4, LEFT_IT = 1, FILLED = 2, SUPPLIED = 8, CHECKED = 10, ESCORTED = 3;
    /** Ticks: a bunk's night; between two jobs of one group's; till somebody takes a dead one's place. [DEFAULT] */
    private static final int NIGHT = 24000, REST = 6000, REPLACED = 24000;

    /** Test hook: nobody comes to live there. */
    public static boolean empty;
    private static final Map<BlockPos, Long> DEAD = new HashMap<>();

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Talk.TYPE, Talk.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Talk.Say.TYPE, Talk.Say.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Talk.Say.TYPE, (s, ctx) -> said(ctx.player(), s));
    }

    public static void forget() { DEAD.clear(); Patrols.forget(); }

    // ------------------------------------------------------------------ what they think

    public static int standing(ServerPlayer p, int group) { List<Integer> l = p.getAttachedOrCreate(STANDING); return group < l.size() ? l.get(group) : 0; }

    public static void add(ServerPlayer p, int group, int by) {
        Integer[] n = new Integer[3];
        for (int g = 0; g < 3; g++) n[g] = Math.clamp(standing(p, g) + (g == group ? (int) Math.round(by * (by > 0 ? HallsConfig.get().standingGains : HallsConfig.get().standingLosses)) : 0), -100, 100);
        p.setAttached(STANDING, List.of(n));
    }

    private static boolean shunned(ServerPlayer p, int g) { return standing(p, g) <= SHUNNED; }
    private static boolean liked(ServerPlayer p, int g) { return standing(p, g) >= LIKED; }
    private static String one(ServerPlayer p, String[] of) { return of[p.getRandom().nextInt(of.length)]; }

    /** Somebody has hit (or killed) one of them. Those who see it aren't having that. */
    public static void hit(ServerLevel L, SurvivorEntity e, ServerPlayer p, boolean dead) {
        if (p.isCreative()) return;
        add(p, e.group(), dead ? KILLED : HIT);
        if (dead && e.post != null) DEAD.put(e.post, L.getGameTime());
        p.sendOverlayMessage(Component.literal(one(p, Lines.HURT)));
        for (SurvivorEntity o : L.getEntitiesOfClass(SurvivorEntity.class, e.getBoundingBox().inflate(24, 4, 24), q -> q.isAlive() && q.group() == e.group() && (q == e || q.hasLineOfSight(p)))) o.anger(p);
    }

    /** Somebody has opened one of the crates in their store. */
    public static void took(ServerPlayer p, BlockPos at) {
        if (p.isCreative() || !Bases.in(p.level(), at)) return;
        Bases.Base a = Bases.of(p.level()).at(at.getX(), at.getY(), at.getZ(), 0);
        if (a == null || p.level().getEntitiesOfClass(SurvivorEntity.class, new AABB(at).inflate(24, 4, 24)).isEmpty()) return;
        add(p, a.group(), STOLE);
        p.sendOverlayMessage(Component.literal(one(p, Lines.THIEF)));
    }

    // ------------------------------------------------------------------ talking

    /** One of them talks to somebody, or does what they've asked for. */
    public static void talk(ServerPlayer p, SurvivorEntity e, String what) {
        int g = e.group();
        String name = e.getDisplayName().getString();
        if (shunned(p, g)) { send(p, e, name, Lines.COLD[g], List.of("bye:Leave")); return; }
        String words = switch (what) {
            case "talk" -> { int n = p.getRandom().nextInt(Lines.TALK[g].length); yield Lines.TALK[g][n]; }
            case "heal" -> heal(p, g);
            case "job" -> job(p, g);
            case "give" -> give(p, g);
            case "drop" -> { p.setAttached(JOB, ""); yield "All right. Somebody'll get to it."; }
            case "bunk" -> bunk(p);
            case "come" -> Patrols.come(p, e);
            case "trade" -> { e.trade(p); yield null; }
            default -> one(p, liked(p, g) && p.getRandom().nextInt(3) > 0 ? Lines.WARM[g] : Lines.HELLO[g]);
        };
        if (words == null) return;
        List<String> a = new ArrayList<>();
        if (e.does() == SurvivorEntity.TRADER) a.add("trade:Trade");
        if (e.does() == SurvivorEntity.MEDIC) a.add("heal:I'm hurt");
        if (e.does() == SurvivorEntity.PATROL && Patrols.free(e)) a.add("come:Walk me to Lantern Hall");
        String j = p.getAttachedOrCreate(JOB);
        if (j.startsWith(g + ";")) { a.add("give:" + (j.contains(";cloth;") ? "About that cloth" : "Here's what you wanted")); a.add("drop:I can't do that job"); }
        else if (j.isEmpty() && e.does() != SurvivorEntity.PATROL) a.add("job:Need a hand?");
        if (g == Bases.EVEN_TRADE && !paid(p)) a.add("bunk:A bunk for the night");
        a.add("talk:Talk");
        a.add("bye:Goodbye");
        send(p, e, name, words, a);
    }

    private static void send(ServerPlayer p, SurvivorEntity e, String name, String words, List<String> answers) { ServerPlayNetworking.send(p, new Talk(e.getId(), e.blockPosition(), e.group(), name, words, answers)); }

    private static void said(ServerPlayer p, Talk.Say s) {
        if (p.level().dimension() == net.lal.backrooms.clock.ClockDimension.KEY) { net.lal.backrooms.clock.TownTalk.said(p, s); return; }
        if (!p.isAlive() || p.isSpectator() || p.level().dimension() != Level1.KEY) return;
        if (s.who() < 0) { if (p.blockPosition().closerThan(s.at(), 7)) cloth(p, s.at(), s.what()); return; }
        if (p.level().getEntity(s.who()) instanceof SurvivorEntity e && e.isAlive() && !e.angry() && !e.isTrading() && e.distanceTo(p) < 9 && asked(e, s.what())) talk(p, e, s.what());
    }

    /** Whether that's something you can ask this one. */
    private static boolean asked(SurvivorEntity e, String what) {
        return switch (what) {
            case "trade" -> e.does() == SurvivorEntity.TRADER;
            case "heal" -> e.does() == SurvivorEntity.MEDIC;
            case "come" -> e.does() == SurvivorEntity.PATROL;
            case "bunk" -> e.group() == Bases.EVEN_TRADE;
            case "job" -> e.does() != SurvivorEntity.PATROL;
            case "talk", "give", "drop" -> true;
            default -> false;
        };
    }

    // ------------------------------------------------------------------ the Ward

    private static String heal(ServerPlayer p, int g) {
        boolean cut = p.removeEffect(HallItems.BLEEDING), shakes = p.removeEffect(Level1Items.HYDROLITIS), leaves = Garden.gone(p) > 0;
        boolean hurt = p.getHealth() < p.getMaxHealth();
        for (var bad : List.of(net.minecraft.world.effect.MobEffects.POISON, net.minecraft.world.effect.MobEffects.NAUSEA, net.minecraft.world.effect.MobEffects.WEAKNESS)) p.removeEffect(bad);
        Garden.cure(p);
        p.heal(p.getMaxHealth());
        p.setTicksFrozen(0);
        if (cut || shakes || leaves || hurt) { net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "medic"); Sanity.add(p, 5); p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, .7f, 1.1f); }
        return leaves ? "You've been in the green place. Sit under the lamp. Don't pull at them. There: that's the last of the leaves." : shakes ? "That's the brown water. Drink this, all of it. The shaking will stop before you've finished being cross about the taste."
                : cut ? "Hold still. There. That'll close by itself now. It would've rather not." : hurt ? "A few bruises and no sleep. There. Mind how you go." : "There's nothing wrong with you that I can mend.";
    }

    // ------------------------------------------------------------------ the Even Trade

    private static boolean paid(ServerPlayer p) { return p.getAttachedOrCreate(PAID) > p.level().getGameTime(); }

    private static String bunk(ServerPlayer p) {
        if (paid(p)) return "It's still yours.";
        for (Item i : new Item[]{SanityItems.ALMOND_WATER, HallItems.FLASK, Level1Items.SCRAP_ALLOY}) {
            int n = i == Level1Items.SCRAP_ALLOY ? 3 : 1;
            if (p.getInventory().countItem(i) < n) continue;
            take(p, i, n);
            p.setAttached(PAID, p.level().getGameTime() + NIGHT);
            return "Done. Any one that hasn't got somebody in it. A night's a night; I'll tell you when it's over.";
        }
        return "A bottle of water, or three of alloy. That's a bunk for the night. It's a good bunk.";
    }

    /** Whether somebody may lie down in one of a group's beds. */
    static boolean mayLie(ServerPlayer p, int group) {
        if (p.isCreative() || Bases.in(p) == null) return true;
        String no = shunned(p, group) ? "Somebody's bag is on it. It wasn't there a moment ago." : group == Bases.EVEN_TRADE && !paid(p) ? "There's a price on a tag at the end of it: one water, or three alloy. Ask anyone." : null;
        if (no != null) p.sendOverlayMessage(Component.literal(no));
        return no == null;
    }

    private record Deal(Item a, int n, Item b, int m, Item get, int many, int stock) {}
    /** Things for things. [DEFAULT] What a trader has: the first few of each list are every trader's, and each has some of the rest. */
    private static final Deal[] DEALS = {
            new Deal(Level1Items.SCRAP_ALLOY, 3, null, 0, SanityItems.ALMOND_WATER, 1, 6), new Deal(Level1Items.SCRAP_ALLOY, 2, null, 0, FisherMillItems.CANNED_PEACHES, 1, 8), new Deal(SanityItems.ALMOND_WATER, 1, null, 0, Lights.BATTERY, 2, 6),
            new Deal(HallItems.ROBOT, 1, null, 0, FisherMillItems.CANNED_PEACHES, 3, 4), new Deal(Level1Items.YARN_BALL, 1, null, 0, FisherMillItems.CANNED_PEACHES, 4, 2), new Deal(Level1Items.SCRAP_ALLOY, 4, Lights.BATTERY, 1, Lights.FLASHLIGHT, 1, 2),
            new Deal(Level1Items.SCRAP_ALLOY, 8, HallItems.ROBOT, 1, HallItems.BACKPACK, 1, 1), new Deal(SanityItems.ALMOND_WATER, 1, null, 0, HallItems.MAP, 1, 3), new Deal(Level1Items.SCRAP_ALLOY, 4, null, 0, Level1Items.POCKET_FAN, 1, 2),
            new Deal(Lights.BATTERY, 2, null, 0, HallItems.BANDAGE, 2, 4), new Deal(HallItems.NAILS, 2, null, 0, Level1Items.SCRAP_ALLOY, 1, 6), new Deal(HallItems.BANDAGE, 2, null, 0, HallItems.FLASK, 2, 4), new Deal(Level1Items.ALLOY_PIPE, 1, null, 0, Level1Items.GLOW_STICK, 3, 4)};
    private static final int ALWAYS = 3;

    /** What this one has for this player: a better price (one less) for somebody they like. */
    public static void offers(ServerPlayer p, SurvivorEntity e, MerchantOffers to) {
        to.clear();
        var r = new java.util.Random(e.getUUID().getLeastSignificantBits() ^ e.day * 31);
        List<Integer> some = new ArrayList<>();
        for (int k = ALWAYS; k < DEALS.length; k++) some.add(k);
        java.util.Collections.shuffle(some, r);
        List<Integer> all = new ArrayList<>(List.of(0, 1, 2));
        all.addAll(some.subList(0, 6));
        int off = liked(p, e.group()) ? 1 : 0;
        for (int k = 0; k < all.size(); k++) {
            Deal d = DEALS[all.get(k)];
            to.add(new MerchantOffer(new ItemCost(d.a, Math.max(1, d.n - off)), d.b == null ? java.util.Optional.empty() : java.util.Optional.of(new ItemCost(d.b, d.m)), new ItemStack(d.get, d.many), Math.min(e.sold[k], d.stock), d.stock, 0, 0f));
        }
    }

    /** Every fourth trade they think a little better of you. */
    public static void traded(ServerPlayer p, int g, MerchantOffer o) { net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.TRADED, p, "settlement"); if (p.getRandom().nextInt(4) == 0) add(p, g, 1); }

    // ------------------------------------------------------------------ jobs

    private static final Item[][] WANTED = {{Lights.BATTERY, SanityItems.ALMOND_WATER, Level1Items.GLOW_STICK}, {Level1Items.SCRAP_ALLOY, HallItems.ROBOT, HallItems.NAILS}, {HallItems.BANDAGE, SanityItems.ALMOND_WATER, HallItems.FLASK}};
    private static final int[][] MANY = {{2, 3, 2}, {6, 1, 3}, {3, 3, 3}};
    /** What they give for it. */
    private static final Item[] THANKS = {Lights.BATTERY, FisherMillItems.CANNED_PEACHES, HallItems.BANDAGE};

    private static String job(ServerPlayer p, int g) {
        if (!p.getAttachedOrCreate(JOB).isEmpty()) return "You've something on already. Finish that first.";
        if (p.level().getGameTime() < p.getAttachedOrCreate(NEXT_JOB).get(g) ) return "Not just now. You've done your bit. Come back in a while.";
        BlockPos c = p.getRandom().nextBoolean() ? someCloth(p, g) : null;
        if (c != null) {
            p.setAttached(JOB, g + ";cloth;" + c.asLong() + ";0");
            Bases.Base a = Bases.in(p);
            return "Go and look at one of our cloths. Out of the gate, with your back to it: " + way(p.level(), a.gate(), Direction.SOUTH, c) + " See that it's still tied, and come and tell us.";
        }
        int k = p.getRandom().nextInt(3);
        p.setAttached(JOB, g + ";" + k + ";" + MANY[g][k] + ";0");
        return "We're short of a few things. " + (MANY[g][k] == 1 ? "One " : "Bring us " + MANY[g][k] + " of these: ") + WANTED[g][k].getDefaultInstance().getHoverName().getString() + ". Out of the crates, off the cars, I won't ask.";
    }

    /** One of a group's cloths, not far from where somebody is, or null. */
    private static BlockPos someCloth(ServerPlayer p, int g) {
        Bases.Base a = Bases.in(p);
        if (a == null) return null;
        List<BlockPos> all = new ArrayList<>();
        HallBuilder h = Level1.builder(p.level()).halls;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { Region r = h.ready((a.ri() + i) * 3, (a.rj() + j) * 3); if (r != null) all.addAll(r.marks.getOrDefault("cloth " + g, List.of())); }
        return all.isEmpty() ? null : all.get(p.getRandom().nextInt(all.size()));
    }

    private static String give(ServerPlayer p, int g) {
        String[] j = p.getAttachedOrCreate(JOB).split(";");
        if (j.length < 4 || !j[0].equals("" + g)) return "Give me what?";
        if (j[1].equals("cloth")) {
            if (!j[3].equals("1")) return "You haven't been. I can always tell. " + (Bases.in(p) == null ? "" : "Out of the gate, with your back to it: " + way(p.level(), Bases.in(p).gate(), Direction.SOUTH, BlockPos.of(Long.parseLong(j[2]))));
            done(p, g, CHECKED);
            return "Still there? Good. You wouldn't think a bit of cloth could matter so much. Here.";
        }
        int k = Integer.parseInt(j[1]), n = Integer.parseInt(j[2]);
        if (p.getInventory().countItem(WANTED[g][k]) < n) return "That's not all of it. It was " + n + ": " + WANTED[g][k].getDefaultInstance().getHoverName().getString() + ".";
        take(p, WANTED[g][k], n);
        done(p, g, SUPPLIED);
        return "That's the lot. You've no idea. Here, this is for you.";
    }

    private static void done(ServerPlayer p, int g, int worth) {
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "job_done");
        p.setAttached(JOB, "");
        List<Long> next = new ArrayList<>(p.getAttachedOrCreate(NEXT_JOB));
        next.set(g, p.level().getGameTime() + REST);
        p.setAttached(NEXT_JOB, List.copyOf(next));
        add(p, g, worth);
        get(p, new ItemStack(THANKS[g], 2));
        get(p, new ItemStack(SanityItems.ALMOND_WATER));
    }

    private static void take(ServerPlayer p, Item i, int n) { for (int k = 0; k < p.getInventory().getContainerSize() && n > 0; k++) { ItemStack s = p.getInventory().getItem(k); if (s.is(i)) { int t = Math.min(n, s.getCount()); s.shrink(t); n -= t; } } }
    private static void get(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.spawnAtLocation(p.level(), s); }

    // ------------------------------------------------------------------ the way there

    /** How to walk from one place to another, for somebody standing there looking that way: so many pillars, so many floors. (Whether it's still so when they try is another matter.) */
    static String way(ServerLevel L, BlockPos from, Direction looking, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        Direction right = looking.getClockWise();
        int ahead = dx * looking.getStepX() + dz * looking.getStepZ(), side = dx * right.getStepX() + dz * right.getStepZ();
        String a = pillars(ahead, looking.getAxis() == Direction.Axis.X), s = pillars(side, right.getAxis() == Direction.Axis.X);
        int f = Halls.floorOf(from.getY() + .5), t = Halls.floorOf(to.getY() + .5);
        String w = (a == null ? "" : a + (ahead > 0 ? " ahead" : " behind you")) + (a != null && s != null ? ", then " : "") + (s == null ? "" : s + (side > 0 ? " to the right" : " to the left"));
        if (w.isEmpty()) w = "you're as good as there";
        return w + (f == t ? ", on this floor (" + Halls.letter(f) + ")." : ", " + Math.abs(t - f) + (Math.abs(t - f) == 1 ? " floor " : " floors ") + (t > f ? "up" : "down") + ", on " + Halls.letter(t) + ".");
    }

    private static String pillars(int blocks, boolean x) { int n = (int) Math.round(Math.abs(blocks) / (x ? 8. : 20.)); return n == 0 ? null : n + (n == 1 ? " pillar" : " pillars"); }

    /** A map: how to get from here to the nearest settlement that isn't this one (of a group's, or -1). */
    static void map(ServerPlayer p, int group) {
        if (p.level().dimension() != Level1.KEY || Level1.inCorridors(p)) { p.sendOverlayMessage(Component.literal("None of it is anywhere like here.")); return; }
        Direction d = p.getDirection();
        StringBuilder w = new StringBuilder();
        Bases.Base in = Bases.in(p);
        List<Bases.Base> all = new ArrayList<>();
        for (int g = 0; g < 3; g++) { Bases.Base a = Bases.of(p.level()).nearest(g, p.getX(), p.getZ()); if (a != null && a != in && !a.equals(in) && (group < 0 || g != group)) all.add(a); }
        all.sort(java.util.Comparator.comparingDouble(a -> a.far(p.getX(), p.getZ())));
        for (Bases.Base a : group < 0 ? all.subList(0, Math.min(1, all.size())) : all) w.append(w.isEmpty() ? "" : " ").append(Character.toUpperCase(Bases.NAMES[a.group()].charAt(0))).append(Bases.NAMES[a.group()].substring(1)).append(": ").append(way(p.level(), p.blockPosition(), d, a.gate()));
        if (w.isEmpty()) w.append("Somebody has rubbed all of it out.");
        ServerPlayNetworking.send(p, new Talk(-1, p.blockPosition(), all.isEmpty() ? 0 : all.getFirst().group(), group < 0 ? "A scrap of a map, held the way you're facing" : "The big map, from where you're standing", w.toString(), List.of("bye:Put it down")));
    }

    // ------------------------------------------------------------------ what's under the cloth

    private static boolean has(AttachmentType<List<Long>> of, ServerPlayer p, BlockPos at) { return p.getAttachedOrCreate(of).contains(at.asLong()); }
    private static void put(AttachmentType<List<Long>> of, ServerPlayer p, BlockPos at) { List<Long> l = new ArrayList<>(p.getAttachedOrCreate(of)); l.add(at.asLong()); p.setAttached(of, List.copyOf(l.size() > 200 ? l.subList(l.size() - 200, l.size()) : l)); }

    /** The note under one of a group's cloths. */
    static void parcel(ServerPlayer p, BlockPos at, BlockState s) {
        int g = s.getValue(HallBlocks.GROUP);
        Direction d = s.getValue(HallBlocks.FACING);
        Bases.Base a = Bases.of(p.level()).nearest(g, at.getX(), at.getZ());
        if (a == null) return;
        if (net.lal.backrooms.achieve.Feats.counts(p)) net.lal.backrooms.achieve.Tally.of(p).put("cloths." + g, Long.toString(at.asLong()));
        boolean full = s.getValue(HallBlocks.FULL);
        String w = switch (g) { case 0 -> "If you're lost, this is for you. "; case 1 -> "One lot, no charge, this once. We do better at home. "; default -> "Drink the water first. Slowly. Then come and see us. "; }
                + Character.toUpperCase(Bases.NAMES[g].charAt(0)) + Bases.NAMES[g].substring(1) + ": put your back to this cloth, and it's " + way(p.level(), at, d, a.gate()) + (g == 0 ? " Look for this colour on the way." : "");
        List<String> l = new ArrayList<>();
        if (full && !has(TOOK, p, at)) l.add("take:Take what's here");
        if (!full) l.add("fill:Leave food and water");
        l.add(full ? "leave:Leave it for someone" : "bye:Put the note back");
        ServerPlayNetworking.send(p, new Talk(-1, at, g, "A note, under the cloth", w, l));
    }

    private static void cloth(ServerPlayer p, BlockPos at, String what) {
        BlockState s = p.level().getBlockState(at);
        if (!s.is(HallBlocks.PARCEL)) return;
        int g = s.getValue(HallBlocks.GROUP);
        boolean full = s.getValue(HallBlocks.FULL);
        switch (what) {
            case "take" -> {
                if (!full || has(TOOK, p, at)) return;
                put(TOOK, p, at);
                p.level().setBlock(at, s.setValue(HallBlocks.FULL, false), Block.UPDATE_ALL);
                for (Item i : new Item[]{SanityItems.ALMOND_WATER, FisherMillItems.CANNED_PEACHES}) get(p, new ItemStack(i));
                p.level().playSound(null, at, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, .8f, .9f);
            }
            case "leave" -> { if (full && !has(LEFT, p, at) && !has(TOOK, p, at)) { put(LEFT, p, at); add(p, g, LEFT_IT); } }
            case "fill" -> {
                if (full) return;
                ItemStack drink = find(p, i -> i.is(SanityItems.ALMOND_WATER) || i.is(HallItems.FLASK)), food = find(p, i -> i.has(net.minecraft.core.component.DataComponents.FOOD) && !i.is(SanityItems.ALMOND_WATER) && !i.is(HallItems.FLASK) && !i.is(Items.ROTTEN_FLESH) && !i.is(Items.SPIDER_EYE));
                if (drink == null || food == null) { p.sendOverlayMessage(Component.literal("You'd want something to drink and something to eat, to leave it as it was.")); return; }
                drink.shrink(1); food.shrink(1);
                p.level().setBlock(at, s.setValue(HallBlocks.FULL, true), Block.UPDATE_ALL);
                p.level().playSound(null, at, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, .8f, .9f);
                if (!has(GAVE, p, at)) { put(GAVE, p, at); add(p, g, FILLED); }
            }
            default -> {}
        }
    }

    private static ItemStack find(ServerPlayer p, java.util.function.Predicate<ItemStack> is) { for (int k = 0; k < p.getInventory().getContainerSize(); k++) { ItemStack i = p.getInventory().getItem(k); if (!i.isEmpty() && is.test(i)) return i; } return null; }

    // ------------------------------------------------------------------ now and then

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        Patrols.tick(L);
        for (ServerPlayer p : L.players()) Lifts.tick(L, net.lal.backrooms.level1.Level1.builder(L).halls, p);
        if (now % 20 != 13) return;
        for (ServerPlayer p : L.players()) {
            String j = p.getAttachedOrCreate(JOB);
            if (j.contains(";cloth;") && j.endsWith(";0")) {
                BlockPos c = BlockPos.of(Long.parseLong(j.split(";")[2]));
                if (p.blockPosition().closerThan(c, 5) && Math.abs(p.getY() - c.getY()) < 3) { p.setAttached(JOB, j.substring(0, j.length() - 1) + "1"); p.sendOverlayMessage(Component.literal("Still tied. The knot's a good one.")); }
            }
            if (now % 100 != 13 || p.isSpectator() || Level1.inCorridors(p)) continue;
            Bases.Base a = Bases.of(L).nearest(-1, p.getX(), p.getZ());
            if (a != null && a.far(p.getX(), p.getZ()) < 90 && Math.abs(p.getY() - a.y()) < 40) people(L, a);
        }
    }

    private static final String[] DOES = {"member", "leader", "guard", "trader", "medic"};

    /** Whoever ought to be in a settlement, and isn't. */
    static void people(ServerLevel L, Bases.Base a) {
        if (empty) return;
        Region g = Level1.builder(L).halls.ready(a.ri() * 3, a.rj() * 3);
        if (g == null) return;
        Map<BlockPos, SurvivorEntity> here = new HashMap<>();
        for (SurvivorEntity e : L.getEntitiesOfClass(SurvivorEntity.class, new AABB(a.x() - 30, a.y() - 8, a.z() - 30, a.x() + Bases.W + 30, a.y() + 12, a.z() + Bases.D + 30)))
            if (e.post != null && here.putIfAbsent(e.post, e) != null) e.discard();                          // (never two in one place)
        int n = 0;
        for (int d = 0; d < DOES.length; d++) for (BlockPos post : g.marks.getOrDefault("post " + DOES[d], List.of())) {
            n++;
            if (here.containsKey(post) || !L.isLoaded(post) || !L.areEntitiesLoaded(ChunkPos.containing(post).pack()) || !L.isPositionEntityTicking(post) || !L.getBlockState(post).isAir()) continue;
            if (L.getGameTime() - DEAD.getOrDefault(post, Long.MIN_VALUE / 2) < REPLACED) continue;
            SurvivorEntity e = make(L, a.group(), d, n + (int) (a.x() / 8L), post);
            if (e != null) { e.post = post; e.home(); L.addFreshEntity(e); }
        }
    }

    static SurvivorEntity make(ServerLevel L, int group, int does, int which, BlockPos at) {
        SurvivorEntity e = Level1Entities.SURVIVOR.create(L, EntitySpawnReason.EVENT);
        if (e == null) return null;
        String[] names = Lines.NAMES[group];
        e.be(group, Math.floorMod(which, SurvivorEntity.LOOKS), does);
        e.setCustomName(Component.literal(names[Math.floorMod(which, names.length)]));
        e.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, L.getRandom().nextFloat() * 360, 0);
        return e;
    }
}
