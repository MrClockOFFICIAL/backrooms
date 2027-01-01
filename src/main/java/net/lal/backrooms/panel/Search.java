package net.lal.backrooms.panel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.rdd.Lore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** The box at the top. What it looks through is whatever the mod has registered: nothing here is a list of its own. */
public final class Search {
    /** Something found: what kind it is, what to call it on the wire, what to call it for people, and a line more. */
    public record Hit(String kind, String id, String title, String more) {}

    public interface Source { void each(PanelApi.Caller who, java.util.function.Consumer<Hit> out); }

    private static final Map<String, Source> SOURCES = new LinkedHashMap<>();

    private Search() {}

    public static void source(String kind, Source s) { SOURCES.put(kind, s); }

    public static String words(String id) {
        String s = id.replace('_', ' ').replace('/', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Which level a paper's from: a few of the places papers go by have other words than the levels do. */
    public static String paper(String place) {
        String word = switch (place) {
            case "level1" -> "parking_lot"; case "home" -> "liminal_home"; case "fun" -> "level_fun"; case "stair" -> "level_64bit"; case "pipes" -> "pipe_dreams"; case "water" -> "water_damage"; default -> place;
        };
        Locator.Lvl v = Locator.level(word);
        return v != null ? v.title() : words(place);
    }

    /** A name, or if the game hasn't one, the words of its id. */
    public static String name(String name, String id) { return name.contains(".backrooms.") ? words(id) : name; }

    static void init() {
        source("player", (w, out) -> { for (var p : w.server().getPlayerList().getPlayers()) out.accept(new Hit("player", p.getUUID().toString(), p.getGameProfile().name(), "Player")); });
        source("level", (w, out) -> { for (var l : Locator.LEVELS) if (!l.secret() || w.rank().secrets()) out.accept(new Hit("level", l.word(), l.title(), "Level")); });
        source("creature", (w, out) -> {
            for (var t : BuiltInRegistries.ENTITY_TYPE) {
                var id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
                if (id.getNamespace().equals(BackroomsMod.MOD_ID) && (w.rank().secrets() || !Secrets.entity(id.getPath()))) out.accept(new Hit("creature", id.getPath(), name(t.getDescription().getString(), id.getPath()), "Creature"));
            }
        });
        source("event", (w, out) -> {
            for (var e : net.lal.backrooms.LevelEvents.all()) {
                Locator.Lvl v = Locator.level(e.level());
                if (w.rank().secrets() || (v == null || !v.secret()) && !Secrets.event(e.id())) out.accept(new Hit("event", e.id(), e.title(), v == null ? "Event" : "Event, " + v.title()));
            }
        });
        source("place", (w, out) -> {
            for (var l : Locator.LEVELS) if (!l.secret() || w.rank().secrets())
                for (String t : Locator.things(l.word(), w.rank().secrets())) out.accept(new Hit("place", l.word() + "/" + t, words(t), l.title()));
        });
        source("item", (w, out) -> {
            if (w.rank().secrets()) for (var i : BuiltInRegistries.ITEM) {
                var id = BuiltInRegistries.ITEM.getKey(i);
                if (id.getNamespace().equals(BackroomsMod.MOD_ID)) out.accept(new Hit("item", id.getPath(), name(i.getName(i.getDefaultInstance()).getString(), id.getPath()), "Item"));
            }
        });
        source("paper", (w, out) -> {
            for (int d = Lore.FIRST; d < Lore.FIRST + Lore.count(); d++)
                if (w.rank().secrets() || !Secrets.place(Lore.placeOf(d))) out.accept(new Hit("paper", "" + d, Lore.titleOf(d), "Paper, " + paper(Lore.placeOf(d))));
        });
        source("setting", (w, out) -> {
            if (w.rank().secrets() && Settings.ready()) for (var f : Settings.all().values()) {
                out.accept(new Hit("setting", f.id(), f.title(), "Settings"));
                for (var o : Settings.in(f)) out.accept(new Hit("setting", f.id() + "." + o.path(), o.title(), "Setting, " + f.title()));
            }
        });
        source("tape", (w, out) -> { if (w.rank().secrets()) Things.tapes((id, title) -> out.accept(new Hit("tape", id, title, "Tape"))); });
        source("sound", (w, out) -> {
            if (w.rank().secrets()) for (var s : BuiltInRegistries.SOUND_EVENT.keySet())
                if (s.getNamespace().equals(BackroomsMod.MOD_ID)) out.accept(new Hit("sound", s.getPath(), s.getPath(), "Sound"));
        });
    }

    /** The best {@code n}: a title that starts with it, then one with a word that does, then anywhere in it. */
    static CompoundTag find(PanelApi.Caller who, String text, int n) {
        String q = text.strip().toLowerCase(Locale.ROOT);
        List<List<Hit>> by = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        if (!q.isEmpty()) for (Source s : SOURCES.values()) {
            int[] had = new int[4];
            s.each(who, h -> {
                String t = h.title.toLowerCase(Locale.ROOT);
                int at = t.startsWith(q) ? 0 : t.contains(" " + q) ? 1 : t.contains(q) ? 2 : h.id.contains(q) ? 3 : -1;
                if (at >= 0 && had[at]++ < 8) by.get(at).add(h);                                      // (so that one kind can't fill it all)
            });
        }
        ListTag l = new ListTag();
        for (var list : by) for (Hit h : list) {
            if (l.size() >= n) break;
            CompoundTag t = new CompoundTag();
            t.putString("kind", h.kind);
            t.putString("id", h.id);
            t.putString("title", h.title);
            t.putString("more", h.more);
            l.add(t);
        }
        CompoundTag d = new CompoundTag();
        d.put("hits", l);
        return d;
    }
}
