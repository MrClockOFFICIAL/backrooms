package net.lal.backrooms.shop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.shop.EndShop.Shop;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The shops that have been built, and what goes on in each: the countdown, closing time, the sign (each player's own), what's been taken. */
public final class EndShops {
    private EndShops() {}

    public static final int OPEN = 0, CLOSING = 1, CLOSED = 2, REOPENING = 3;
    public static final int BOOK = 1, BOARD = 2, TAPE = 4, DESK = 8;
    /** The shop's name for its sign: what it said before, and says again. */
    public static final String SIGN = "THE END IS NEAR";
    /** The announcements [ANSWER 24 Dec: the author records them]: 0-17 ordinary, 18-26 odd, 27 the last one. */
    public static final List<String> LINES = List.of("Attention shoppers. The store will be closing soon.", "All remaining stock is now final sale.", "Please bring your purchases to the front.",
            "We'd like to thank you for shopping with us.", "The store is now closing. Please make your way to the exits.", "All shelving, tables and displays are for sale. Please ask at the service desk.",
            "Would the owner of a grey umbrella please come to the service desk.", "Gift cards can no longer be accepted.", "Children should be with an adult at all times.",
            "Please remember that there are no returns or exchanges.", "The restrooms are now closed.", "A member of staff will be with you shortly.", "Please do not remove the yellow tags.",
            "Cleaner to the children's section, please.", "Thank you for twelve wonderful years.", "If you need help carrying a fixture to your car, please ask.", "Today is our last day.",
            "We hope you found what you were looking for.", "There are no exits.", "Attention shoppers. The end is near.", "Would the last customer please turn to face the service desk.",
            "Today is our last day. Yesterday was our last day.", "A member of staff has always been with you.", "Please return the book you haven't found yet.", "We know you're still reading.",
            "The children's section is not empty. Thank you.", "The store closed some time ago. Please continue shopping.", "The store is now closed. Thank you.");
    public static final int ORDINARY = 18, LAST = 27;

    /** One player and one shop. */
    static final class Visitor {
        String sign = SIGN;
        int crooked = -1, fallen = -1;
        /** When they left it (game time), or -1 while they're in it. */
        long out = -1;
        /** Game time of the last word sent to them about it (not saved). */
        long told;
    }

    public static final class Rec {
        final int tx, tz, y0;
        int left = full(), phase = OPEN, row, empty, loot;
        final Map<UUID, Visitor> visitors = new HashMap<>();
        // not saved
        int step, say = 400;
        Shop shop;
        List<List<BlockPos>> rows;

        Rec(int tx, int tz, int y0) { this.tx = tx; this.tz = tz; this.y0 = y0; }

        public int left() { return left; }

        public int phase() { return phase; }

        public int row() { return row; }

        public int y0() { return y0; }

        public boolean took(int what) { return (loot & what) != 0; }

        public Shop shop(ServerLevel L) { return shop != null ? shop : (shop = EndShop.of(L.getSeed(), tx, tz)); }

        List<List<BlockPos>> rows(ServerLevel L) { return rows != null ? rows : (rows = EndShop.rows(L, shop(L), y0)); }
    }

    static int full() { return Math.max(20, (int) (L0Config.get().endCountdown * 1200)); }

    // ------------------------------------------------------------------ saved with the world

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, Data::write);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "end_shops"), Data::new, CODEC, null);
        final Map<Long, Rec> shops = new LinkedHashMap<>();

        public Data() {}

        private Data(List<String> in) {
            for (String e : in) {
                String[] p = e.split("\\|", -1);
                int tx = Integer.parseInt(p[1]), tz = Integer.parseInt(p[2]);
                if (p[0].equals("s")) {
                    Rec r = new Rec(tx, tz, Integer.parseInt(p[3]));
                    r.left = Integer.parseInt(p[4]); r.phase = Integer.parseInt(p[5]); r.row = Integer.parseInt(p[6]); r.empty = Integer.parseInt(p[7]); r.loot = Integer.parseInt(p[8]);
                    shops.put(key(tx, tz), r);
                } else if (shops.get(key(tx, tz)) instanceof Rec r) {
                    Visitor v = new Visitor();
                    v.sign = p[4]; v.crooked = Integer.parseInt(p[5]); v.fallen = Integer.parseInt(p[6]); v.out = Long.parseLong(p[7]);
                    r.visitors.put(UUID.fromString(p[3]), v);
                }
            }
        }

        private List<String> write() {
            List<String> out = new ArrayList<>();
            for (Rec r : shops.values()) {
                String at = "|" + r.tx + "|" + r.tz + "|";
                out.add("s" + at + r.y0 + "|" + r.left + "|" + r.phase + "|" + r.row + "|" + r.empty + "|" + r.loot);
                r.visitors.forEach((id, v) -> out.add("v" + at + id + "|" + v.sign + "|" + v.crooked + "|" + v.fallen + "|" + v.out));
            }
            return out;
        }

        static long key(int tx, int tz) { return (long) tx << 32 | tz & 0xFFFFFFFFL; }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        public Rec at(int tx, int tz) { return shops.get(key(tx, tz)); }
    }

    /** A section with a shop has just been put up: the shop itself, over the solid block left for it. */
    public static void built(ServerLevel L, Shop s, int y0) {
        EndShop.build(L, s, y0, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        Data d = Data.get(L);
        d.shops.put(Data.key(s.tx(), s.tz()), new Rec(s.tx(), s.tz(), y0));
        d.setDirty();
    }

    /** The shop a place is inside of (only one that's really there), or null. */
    public static Rec inside(ServerLevel L, BlockPos at) {
        if (!net.lal.backrooms.Strata.isLevel0Dim(L)) return null;
        Rec r = Data.get(L).at(Math.floorDiv(at.getX(), BackroomsGenerator.TILE), Math.floorDiv(at.getZ(), BackroomsGenerator.TILE));
        return r != null && at.getY() >= r.y0 - 1 && at.getY() <= r.y0 + EndShop.H + 2 && r.shop(L) != null && r.shop(L).has(at.getX(), at.getZ()) ? r : null;
    }

    /** While its lights are on, Momo stays out [DEFAULT]; once it's closed she can come, as anywhere in Level 0 [ANSWER 24 Dec]. */
    public static boolean lit(Level l, BlockPos at) { return l instanceof ServerLevel L && inside(L, at) instanceof Rec r && r.phase != CLOSED; }

    // ------------------------------------------------------------------ as time goes by

    public static void tick(MinecraftServer server) {
        ServerLevel L = Level0Dimension.level(server);
        if (L == null) return;
        Data d = Data.get(L);
        if (d.shops.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (Rec r : d.shops.values()) {
            if (r.shop(L) == null) continue;
            BlockPos mid = r.shop.at(r.y0, EndShop.W / 2, 2, EndShop.D / 2);
            List<ServerPlayer> in = new ArrayList<>(), near = new ArrayList<>();
            for (ServerPlayer p : L.players()) {
                if (Math.abs(p.getX() - mid.getX()) > 140 || Math.abs(p.getZ() - mid.getZ()) > 140) continue;
                near.add(p);
                if (inside(L, p.blockPosition()) == r) in.add(p);
            }
            if (!near.isEmpty() || !in.isEmpty() || r.phase != OPEN || r.left < full()) one(L, d, r, in, near, now);
        }
    }

    private static void one(ServerLevel L, Data d, Rec r, List<ServerPlayer> in, List<ServerPlayer> near, long now) {
        RandomSource x = L.getRandom();
        for (ServerPlayer p : near) {
            Visitor v = r.visitors.get(p.getUUID());
            boolean here = in.contains(p);
            if (here && v == null) r.visitors.put(p.getUUID(), v = new Visitor());
            else if (here && v.out >= 0) {
                if (now - v.out >= L0Config.get().endSignAway * 20) change(v, p, x);
                v.out = -1;
                v.told = 0;
            }
            if (v == null) v = new Visitor();
            else if (!here && v.out < 0) { v.out = now; d.setDirty(); }
            if (now - v.told >= 20 || v.told == 0) { v.told = now; tell(p, r, v); }
        }
        for (var e : r.visitors.entrySet()) if (e.getValue().out < 0 && in.stream().noneMatch(p -> p.getUUID().equals(e.getKey()))) e.getValue().out = now;      // (went by some other way: /go, a noclip, the game closed)
        if (r.phase == REOPENING) {
            if (loaded(L, r)) reopen(L, r);
            d.setDirty();
            return;
        }
        if (in.isEmpty()) {
            if (r.phase == CLOSING) { closing(L, r); }
            if (++r.empty >= L0Config.get().endReset * 1200 && r.phase != CLOSING && (r.phase == CLOSED || r.left < full())) { r.phase = REOPENING; r.empty = 0; }
            if (r.empty % 100 == 0) d.setDirty();
            return;
        }
        r.empty = 0;
        if (r.phase == CLOSING) closing(L, r);
        else if (r.phase == OPEN) {
            if (--r.left <= 0) close(L, r, in);
            else if (--r.say <= 0) {
                double t = L0Config.get().endAnnounce;
                r.say = t <= 0 ? 1200 : (int) (20 * t * (.6 + .8 * x.nextDouble()));
                if (t > 0 && r.left > 200) say(in, x.nextInt(Math.max(1, L0Config.get().endAnnounceOdd)) == 0 ? ORDINARY + x.nextInt(LAST - ORDINARY) : x.nextInt(ORDINARY));
            }
        }
        if (now % 100 == 0) d.setDirty();
    }

    public static void say(List<ServerPlayer> to, int line) { for (ServerPlayer p : to) ServerPlayNetworking.send(p, new EndNet.Say(line)); }

    static void tell(ServerPlayer p, Rec r, Visitor v) { ServerPlayNetworking.send(p, new EndNet.State(r.tx, r.tz, r.y0, r.left, Math.min(r.phase, CLOSED), v.sign, v.crooked, v.fallen, r.shop.at(r.y0, 18, EndShop.H, 43).asLong())); }

    /** Everyone near it hears about it at once. */
    private static void tellAll(ServerLevel L, Rec r) {
        for (ServerPlayer p : L.players()) if (r.visitors.get(p.getUUID()) instanceof Visitor v && v.out < 0) tell(p, r, v);
    }

    // ------------------------------------------------------------------ closing time

    /** Zero: the last announcement, and then the rows of lights, front to back. */
    /** Closes the shop somebody is in so many ticks from now; false if they aren't in one that's open. */
    public static boolean closeIn(ServerLevel L, BlockPos at, int ticks) {
        Rec r = inside(L, at);
        if (r == null || r.phase != OPEN) return false;
        r.left = Math.max(1, ticks);
        for (ServerPlayer p : L.players()) if (inside(L, p.blockPosition()) == r && r.visitors.get(p.getUUID()) instanceof Visitor v) tell(p, r, v);
        return true;
    }

    static void close(ServerLevel L, Rec r, List<ServerPlayer> in) {
        r.left = 0;
        r.phase = CLOSING;
        r.row = 0;
        for (ServerPlayer p : in) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "closing_time");
        r.step = 90;                                                                                        // (once the announcement's been said)
        say(in, LAST);
        tellAll(L, r);
    }

    private static void closing(ServerLevel L, Rec r) {
        if (--r.step > 0) return;
        r.step = 20;
        if (!loaded(L, r)) return;
        List<List<BlockPos>> rows = r.rows(L);
        if (r.row < rows.size()) {
            List<BlockPos> row = rows.get(r.row++);
            light(L, r, row, false);
            sound(L, row.get(row.size() / 2), EndSounds.BANK, 3f);
            return;
        }
        r.phase = CLOSED;
        EndShop.door(L, r.shop(L), r.y0, true, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        sound(L, r.shop.at(r.y0, EndShop.DOOR_U, 1, EndShop.BACK), EndSounds.DOOR, 1.6f);
        tellAll(L, r);
    }

    private static void light(ServerLevel L, Rec r, List<BlockPos> row, boolean on) { for (BlockPos q : row) EndShop.lamp(L, q, r.y0, on); }

    /** Nobody has been there for a while: the lights are on again and the clock is back. What was taken stays taken. */
    static void reopen(ServerLevel L, Rec r) {
        for (List<BlockPos> row : r.rows(L)) light(L, r, row, true);
        EndShop.door(L, r.shop(L), r.y0, false, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        r.left = full();
        r.phase = OPEN;
        r.row = 0;
        r.say = 400;
    }

    private static boolean loaded(ServerLevel L, Rec r) {
        Shop s = r.shop(L);
        for (int u = 0; u <= EndShop.W; u += 12) for (int v = 0; v <= EndShop.D; v += 12) if (!L.isLoaded(s.at(r.y0, Math.min(u, EndShop.W - 1), 1, Math.min(v, EndShop.D - 1)))) return false;
        return true;
    }

    static void sound(ServerLevel L, BlockPos at, SoundEvent e, float v) { L.playSound(null, at, e, SoundSource.BLOCKS, v, .97f + L.getRandom().nextFloat() * .06f); }

    /** Tests, and nothing else: so many ticks until closing. */
    public static void left(ServerLevel L, Rec r, int ticks) { r.left = ticks; }

    public static void empty(Rec r, int ticks) { r.empty = ticks; }

    // ------------------------------------------------------------------ the sign

    /** They've been away, and something about it is different (or, more and more likely the longer it's been wrong, it's right again). THE END, over the back of the shop, is never touched. */
    static void change(Visitor v, ServerPlayer p, RandomSource r) {
        L0Config c = L0Config.get();
        if (r.nextDouble() >= c.endSignChange) return;
        String was = v.sign + v.crooked + "," + v.fallen;
        for (int t = 0; t < 8 && was.equals(v.sign + v.crooked + "," + v.fallen); t++) pick(v, p.getGameProfile().name(), r, c.endSignName > 0 && r.nextInt(c.endSignName) == 0);
        v.told = 0;
    }

    static void pick(Visitor v, String name, RandomSource r, boolean own) {
        v.crooked = v.fallen = -1;
        v.sign = SIGN;
        if (own) {
            StringBuilder b = new StringBuilder();
            for (char ch : name.toUpperCase(Locale.ROOT).toCharArray()) if (EndBlocks.Letter.GLYPHS.indexOf(ch) >= 0) b.append(ch);
            if (!b.isEmpty()) { v.sign = "THE END IS " + b; return; }
        }
        switch (r.nextInt(8)) {
            case 0, 1 -> { int[] at = {14, 14, 13, 12, 11, 6, 4, 2}; v.fallen = at[r.nextInt(at.length)]; }                 // one on the floor below
            case 2 -> v.sign = "THE END IS HERE";
            case 3 -> v.sign = "THE END IS NEAR YOU";
            case 4 -> v.sign = "THE END WAS NEAR";
            case 5 -> { int[] at = {0, 4, 11, 12, 14}; v.crooked = at[r.nextInt(at.length)]; }                              // one slipping
            case 6 -> v.sign = new String[]{"THE END IS NAER", "THE EDN IS NEAR", "THE END SI NEAR", "HTE END IS NEAR"}[r.nextInt(4)];   // two swapped
            default -> {}                                                                                                     // back to normal
        }
    }

    /** What a player reads there now (tests, and the client's first look). */
    public static String reads(Rec r, UUID who) { return r.visitors.get(who) instanceof Visitor v ? v.sign + (v.crooked >= 0 ? " ~" + v.crooked : "") + (v.fallen != -1 ? " -" + v.fallen : "") : SIGN; }

    /** Changes a player's sign now (tests). */
    public static String turn(Rec r, String name, UUID who, RandomSource x, boolean own) { Visitor v = r.visitors.computeIfAbsent(who, k -> new Visitor()); pick(v, name, x, own); v.told = 0; return reads(r, who); }

    /** The block a sign's fallen letter lies on (the carpet under where it hung): on the client and the server alike. */
    public static BlockPos under(Shop s, int y0, String sign, int k) { return s.at(y0, (int) Math.floor(EndShop.SIGN_U + .5 + across(sign, k)), 0, EndShop.SIGN_V - 1); }

    /** Where the middle of a letter is along the sign, in blocks from the sign's own middle, to the right. */
    public static double across(String sign, int k) {
        double x = 0, at = 0;
        for (int i = 0; i < sign.length(); i++) {
            double w = wide(sign, i);
            if (i == k) at = x + w / 2;
            x += w;
        }
        return at - x / 2;
    }

    /** How much room a letter takes; the second word of the shop's own is off some smaller sign, and so is the A of NEAR. */
    public static double wide(String sign, int k) {
        char c = sign.charAt(k);
        double w = c == ' ' ? .6 : c == 'I' || c == '1' || c == '.' || c == '\'' || c == '!' ? .55 : .92;
        return small(sign, k) ? w * .58 : w;
    }

    public static boolean small(String sign, int k) {
        int word = 0;
        for (int i = 0; i < k; i++) if (sign.charAt(i) == ' ') word++;
        return word == 2 || word == 3 && sign.charAt(k) == 'A' && sign.startsWith("THE END IS NEA");
    }

    /** They reached down for it. */
    static boolean pickUp(ServerLevel L, ServerPlayer p, BlockPos on) {
        Rec r = inside(L, on.above());
        if (r == null || !(r.visitors.get(p.getUUID()) instanceof Visitor v) || v.fallen < 0 || !under(r.shop, r.y0, v.sign, v.fallen).equals(on)) return false;
        var st = EndBlocks.Letter.item(EndBlocks.Letter.GLYPHS.indexOf(v.sign.charAt(v.fallen)));
        if (!p.getInventory().add(st)) p.spawnAtLocation(L, st);
        v.fallen = -2 - v.fallen;
        Data.get(L).setDirty();
        tell(p, r, v);
        return true;
    }

    public static void init() {
        EndProps.init();
        EndBlocks.init();
        EndSounds.init();
        EndNet.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(EndShops::tick);
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (l instanceof ServerLevel L && p instanceof ServerPlayer sp && hand == net.minecraft.world.InteractionHand.MAIN_HAND && L.getBlockState(hit.getBlockPos()).getBlock() instanceof Block b
                    && (b == EndBlocks.CARPET || b == EndBlocks.CARPET_WORN || b == EndBlocks.CARPET_TRIM || b == EndBlocks.CARPET_KIDS) && pickUp(L, sp, hit.getBlockPos())) return net.minecraft.world.InteractionResult.SUCCESS;
            return net.minecraft.world.InteractionResult.PASS;
        });
    }
}
