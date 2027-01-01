package net.lal.backrooms.panel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.achieve.Sets;
import net.lal.backrooms.achieve.Tally;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownLaw;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.nirvana.Tolerance;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Papers;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.vitals.Vitals;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Everybody who's been here, and all there is to know of and do to one of them. */
public final class People {
    private People() {}

    /** One of the bars a player has. A new one only has to be declared ({@link #bar}): the panel shows it, sets it and undoes it. */
    public record Bar(String id, String title, int colour, float most, Function<ServerPlayer, Float> get, java.util.function.BiConsumer<ServerPlayer, Float> set) {}

    private static final Map<String, Bar> BARS = new LinkedHashMap<>();

    public static void bar(String id, String title, int colour, float most, Function<ServerPlayer, Float> get, java.util.function.BiConsumer<ServerPlayer, Float> set) { BARS.put(id, new Bar(id, title, colour, most, get, set)); }
    public static List<Bar> bars() { return List.copyOf(BARS.values()); }

    static {
        bar("health", "Health", 0xFFE0655C, 20, ServerPlayer::getHealth, (p, v) -> p.setHealth(Math.max(.5f, v)));
        bar("food", "Food", 0xFFD98F4F, 20, p -> (float) p.getFoodData().getFoodLevel(), (p, v) -> p.getFoodData().setFoodLevel(Math.round(v)));
        bar("sanity", "Sanity", 0xFFAB82D9, Sanity.MAX, Sanity::get, Sanity::set);
        bar("water", "Water", 0xFF74AEE8, Thirst.MAX, Thirst::get, Thirst::set);
        bar("stamina", "Stamina", 0xFF63C98A, Vitals.MAX, Vitals::stamina, Vitals::setStamina);
        bar("tolerance", "Hemp tolerance", 0xFF7FA65A, 1, Tolerance::get, Tolerance::set);
    }

    // ------------------------------------------------------------------ who's been here

    /** Kept with the world: {id, name, when last here, the level they were in, seconds in the backrooms}. */
    private static final class Seen extends SavedData {
        static final SavedDataType<Seen> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel_people"), Seen::new, Codec.STRING.listOf().xmap(Seen::new, Seen::save), null);
        final Map<UUID, String[]> all = new LinkedHashMap<>();
        Seen() {}
        Seen(List<String> l) { for (String s : l) { String[] q = s.split("\\|", 4); try { all.put(UUID.fromString(q[0]), new String[]{q[1], q[2], q[3]}); } catch (RuntimeException e) { /* (not one of ours) */ } } }
        List<String> save() { List<String> l = new ArrayList<>(); all.forEach((u, q) -> l.add(u + "|" + String.join("|", q))); return l; }
        static Seen of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }
    }

    /** Their sanity, every ten seconds, the last twenty minutes of it. */
    private static final Map<UUID, ArrayDeque<Integer>> LATELY = new HashMap<>();
    private static final int EVERY = 200, KEPT = 120;

    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 0) return;
        boolean ten = s.getTickCount() % EVERY == 0;
        Seen d = Seen.of(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            String[] q = d.all.computeIfAbsent(p.getUUID(), k -> new String[]{"", "0", "0"});
            q[0] = p.getGameProfile().name().replace("|", "") + "/" + LevelLinks.word(p.level(), p.getY());
            q[1] = Long.toString(System.currentTimeMillis());
            if (BackroomsDims.isBackrooms(p.level())) q[2] = Long.toString(Long.parseLong(q[2]) + 1);
            if (!ten) continue;
            var l = LATELY.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            l.add(Math.round(Sanity.get(p)));
            if (l.size() > KEPT) l.poll();
        }
        if (ten) d.setDirty();
    }

    private static int[] lately(ServerPlayer p) { return LATELY.getOrDefault(p.getUUID(), new ArrayDeque<>(List.of(Math.round(Sanity.get(p))))).stream().mapToInt(i -> i).toArray(); }

    private static CompoundTag person(PanelApi.Caller w, ServerPlayer p, Seen d) {
        CompoundTag t = Actions.where(w, p);
        t.putBoolean("on", true);
        String[] q = d.all.get(p.getUUID());
        t.putLong("time", q == null ? 0 : Long.parseLong(q[2]));
        t.putIntArray("lately", lately(p));
        t.putString("mode", p.gameMode().getName());
        ListTag b = new ListTag();
        for (Bar v : BARS.values()) {
            CompoundTag e = new CompoundTag();
            e.putString("id", v.id);
            e.putString("title", v.title);
            e.putInt("colour", v.colour);
            e.putFloat("v", v.get.apply(p));
            e.putFloat("most", v.id.equals("health") ? p.getMaxHealth() : v.most);
            b.add(e);
        }
        t.put("bars", b);
        return t;
    }

    // ------------------------------------------------------------------ the operations

    private static CompoundTag ok() { CompoundTag d = new CompoundTag(); d.putBoolean("ok", true); return d; }
    private static String name(ServerPlayer p) { return p.getGameProfile().name(); }
    private static String show(double v) { return v == Math.rint(v) ? Long.toString((long) v) : String.format(Locale.ROOT, "%.2f", v); }

    private static Runnable back(PanelApi.Caller w, ServerPlayer p, java.util.function.Consumer<ServerPlayer> how) {
        UUID id = p.getUUID();
        return () -> { ServerPlayer q = w.server().getPlayerList().getPlayer(id); if (q != null) how.accept(q); };
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(People::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> LATELY.clear());

        PanelApi.op("players", Rank.VIEWER, "Everybody who's on, and everybody who has been: where they are, their bars, how long they've spent in the backrooms, and their sanity over the last twenty minutes.", (w, a) -> {
            Seen d = Seen.of(w.server());
            ListTag l = new ListTag();
            for (ServerPlayer p : w.server().getPlayerList().getPlayers()) l.add(person(w, p, d));
            d.all.entrySet().stream().filter(e -> w.server().getPlayerList().getPlayer(e.getKey()) == null).sorted(java.util.Comparator.comparingLong(e -> -Long.parseLong(e.getValue()[1]))).limit(60).forEach(e -> {
                CompoundTag t = new CompoundTag();
                String[] n = e.getValue()[0].split("/", 2);
                Locator.Lvl v = n.length < 2 ? null : Locator.level(n[1]);
                t.putString("id", e.getKey().toString());
                t.putString("name", n[0]);
                t.putString("title", n.length < 2 ? "" : v != null && v.secret() && !w.rank().secrets() ? "somewhere else" : Actions.title(n[1]));
                t.putLong("seen", Long.parseLong(e.getValue()[1]));
                t.putLong("time", Long.parseLong(e.getValue()[2]));
                l.add(t);
            });
            CompoundTag r = new CompoundTag();
            r.put("players", l);
            return r;
        });
        PanelApi.op("player.sheet", Rank.VIEWER, "All there is to know of player {id}: bars, effects, what they carry, papers, tapes, achievements, what Momo thinks of them, and how they stand with the law of the clock town.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            CompoundTag d = person(w, p, Seen.of(w.server()));
            d.putBoolean("frozen", Actions.frozen(p));
            ListTag l = new ListTag();
            for (var e : p.getActiveEffects()) { CompoundTag t = new CompoundTag(); t.putString("title", e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "")); t.putInt("left", e.getDuration() / 20); t.putBoolean("bad", e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL); l.add(t); }
            d.put("effects", l);
            l = new ListTag();
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.isEmpty()) continue;
                CompoundTag t = new CompoundTag();
                t.putInt("slot", i);
                t.putString("item", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
                t.putInt("n", s.getCount());
                t.putString("title", s.getHoverName().getString());
                l.add(t);
            }
            d.put("carries", l);
            d.putInt("papers", (int) Papers.read(p).stream().filter(q -> q >= Lore.FIRST).count());
            d.putInt("papersOf", Lore.count());
            CompoundTag sets = new CompoundTag();
            for (String s : Sets.names()) {
                if (s.startsWith("secret") && !w.rank().secrets()) continue;
                var all = Sets.of(s);
                sets.putString(s, all.stream().filter(Tally.of(p).all(s)::contains).count() + " of " + all.size());
            }
            d.put("sets", sets);
            l = new ListTag();
            for (AdvancementHolder h : feats(w)) {
                CompoundTag t = new CompoundTag();
                var q = h.value().display().get();
                t.putString("id", h.id().getPath());
                t.putString("title", q.title().getString());
                t.putString("what", q.description().getString());
                t.putBoolean("done", p.getAdvancements().getOrStartProgress(h).isDone());
                l.add(t);
            }
            d.put("feats", l);
            Bonds all = Bonds.get(w.server());
            Bonds.Bond b = all.of(p.getUUID());
            long now = w.server().overworld().getGameTime();
            CompoundTag m = new CompoundTag();
            m.putString("type", b.type().id());
            for (Bonds.Score s : Bonds.Score.values()) m.putDouble(s.name().toLowerCase(Locale.ROOT), all.score(p.getUUID(), s, now));
            m.putDouble("grudge", all.grudge(p.getUUID(), now));
            m.putString("why", b.grudgeWhy());
            m.putString("gift", b.firstGift);
            m.putString("recent", String.join("\n", b.recent().subList(Math.max(0, b.recent().size() - 6), b.recent().size())));
            d.put("momo", m);
            if (w.rank().secrets() && p.level().dimension() == ClockDimension.KEY) { CompoundTag c = new CompoundTag(); c.putBoolean("wanted", TownLaw.isWanted(p)); c.putBoolean("held", TownLaw.isHeld(p)); d.put("clock", c); }
            return d;
        });
        PanelApi.op("player.set", Rank.MODERATOR, "Sets one of player {id}'s bars ({bar}: " + String.join(", ", BARS.keySet()) + ") to a {value}.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            Bar b = BARS.get(a.getStringOr("bar", ""));
            if (b == null) throw new PanelApi.Refused("There's no such bar.");
            float was = b.get.apply(p), v = Math.clamp((float) a.getDoubleOr("value", 0), 0, b.id.equals("health") ? p.getMaxHealth() : b.most);
            b.set.accept(p, v);
            PanelLog.add(w, "player", b.title + " of " + name(p), show(was), show(b.get.apply(p)), back(w, p, q -> b.set.accept(q, was)));
            return ok();
        });
        PanelApi.op("player.feed", Rank.MODERATOR, "Food and water for player {id}.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            int food = p.getFoodData().getFoodLevel();
            float water = Thirst.get(p);
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5);
            Thirst.set(p, Thirst.MAX);
            PanelLog.add(w, "player", "Fed " + name(p), "food " + food + ", water " + show(water), "full", back(w, p, q -> { q.getFoodData().setFoodLevel(food); Thirst.set(q, water); }));
            return ok();
        });
        PanelApi.op("player.clear", Rank.MODERATOR, "Takes every effect off player {id}.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            List<net.minecraft.world.effect.MobEffectInstance> was = p.getActiveEffects().stream().map(net.minecraft.world.effect.MobEffectInstance::new).toList();
            p.removeAllEffects();
            PanelLog.add(w, "player", "Cleared the effects on " + name(p), was.size() + " effects", "none", back(w, p, q -> was.forEach(q::addEffect)));
            return ok();
        });
        PanelApi.op("player.send", Rank.MODERATOR, "Sends player {id} to a {level}, as /backrooms go does.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
            if (v == null || v.secret() && !w.rank().secrets()) throw new PanelApi.Refused("There's no such level.");
            var from = p.level();
            var at = p.position();
            String was = Actions.at(p);
            w.server().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput(), "backrooms go " + v.straight());
            PanelLog.add(w, "player", "Sent " + name(p) + " to " + v.title(), was, "", back(w, p, q -> { LevelLinks.by(q, LevelLinks.COMMAND); q.teleportTo(from, at.x, at.y, at.z, java.util.Set.of(), q.getYRot(), q.getXRot(), true); }));     // [links: back by a command]
            return ok();
        });
        PanelApi.op("player.feat", Rank.ADMIN, "Gives player {id} an achievement ({feat}), or with {on} false takes it away.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            boolean on = a.getBooleanOr("on", true);
            AdvancementHolder h = feats(w).stream().filter(q -> q.id().getPath().equals(a.getStringOr("feat", ""))).findFirst().orElseThrow(() -> new PanelApi.Refused("There's no such achievement."));
            feat(p, h, on);
            PanelLog.add(w, "player", (on ? "Gave " : "Took from ") + name(p) + " \"" + h.value().display().get().title().getString() + "\"", "", "", back(w, p, q -> feat(q, h, !on)));
            return ok();
        });
        PanelApi.op("player.papers", Rank.ADMIN, "Marks every paper read for player {id}, or with {on} false none.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            List<Integer> was = Papers.read(p), is = new ArrayList<>();
            if (a.getBooleanOr("on", true)) for (int i = 0; i < Lore.count(); i++) is.add(Lore.FIRST + i);
            p.setAttached(Papers.READ, List.copyOf(is));
            PanelLog.add(w, "player", "Papers read by " + name(p), "" + was.size(), "" + is.size(), back(w, p, q -> q.setAttached(Papers.READ, was)));
            return ok();
        });
        PanelApi.op("momo.set", Rank.ADMIN, "What Momo feels about player {id}: a {score} (affection, fear, respect, interest: -100 to 100; grudge: 0 to 100) and its {value}. What she makes of them follows after a while.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            Bonds b = Bonds.get(w.server());
            long now = w.server().overworld().getGameTime();
            String s = a.getStringOr("score", "");
            double v = a.getDoubleOr("value", 0), was;
            if (s.equals("grudge")) { was = b.grudge(p.getUUID(), now); v = Math.clamp(v, 0, 100); b.setGrudge(p.getUUID(), v, "command", now); }
            else {
                Bonds.Score k;
                try { k = Bonds.Score.valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { throw new PanelApi.Refused("She has no such feeling."); }
                was = b.score(p.getUUID(), k, now);
                v = Math.clamp(v, -100, 100);
                b.set(p.getUUID(), k, v, now);
            }
            double old = was;
            PanelLog.add(w, "player", "Momo's " + s + " for " + name(p), show(Math.rint(was)), show(Math.rint(v)), () -> {
                long t = w.server().overworld().getGameTime();
                if (s.equals("grudge")) b.setGrudge(p.getUUID(), old, "command", t); else b.set(p.getUUID(), Bonds.Score.valueOf(s.toUpperCase(Locale.ROOT)), old, t);
            });
            return ok();
        });
        PanelApi.op("momo.forget", Rank.ADMIN, "Makes Momo forget player {id} altogether. Can't be taken back.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            Bonds.get(w.server()).forget(p.getUUID());
            net.lal.backrooms.momo.mind.BehavioralMemory.get(w.server()).forget(p.getUUID());
            PanelLog.add(w, "player", "Made Momo forget " + name(p), "", "", null);
            return ok();
        });
        PanelApi.op("clock.free", Rank.MODERATOR, "Lets player {id} out of the clock town's cells, and nobody there is after them.", (w, a) -> {
            ServerPlayer p = Actions.player(w, a, "id");
            if (!w.rank().secrets()) throw new PanelApi.Refused("They aren't in any cell.");
            TownLaw.free(p);
            PanelLog.add(w, "player", "Freed " + name(p), "", "", null);
            return ok();
        });
    }

    private static void feat(ServerPlayer p, AdvancementHolder h, boolean on) {
        var q = p.getAdvancements().getOrStartProgress(h);
        List<String> c = new ArrayList<>();
        (on ? q.getRemainingCriteria() : q.getCompletedCriteria()).forEach(c::add);
        for (String s : c) if (on) p.getAdvancements().award(h, s); else p.getAdvancements().revoke(h, s);
    }

    /** Every achievement of the mod's; without the hidden ones for those who mayn't know. */
    public static List<AdvancementHolder> feats(PanelApi.Caller w) {
        List<AdvancementHolder> l = new ArrayList<>();
        for (AdvancementHolder h : w.server().getAdvancements().getAllAdvancements())
            if (h.id().getNamespace().equals(BackroomsMod.MOD_ID) && h.value().display().isPresent() && (w.rank().secrets() || !h.value().display().get().hidden())) l.add(h);
        l.sort(java.util.Comparator.comparing(h -> h.value().display().get().title().getString()));
        return l;
    }
}
