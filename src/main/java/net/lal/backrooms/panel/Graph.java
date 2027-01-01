package net.lal.backrooms.panel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** The levels and the ways between them, out of {@link Locator#LEVELS} and {@link LevelLinks}. */
final class Graph {
    private Graph() {}

    static void init() { PanelApi.op("graph", Rank.VIEWER, "Every level, how many players are in it, and every way between them.", (w, a) -> of(w)); }

    private static CompoundTag of(PanelApi.Caller w) {
        boolean all = w.rank().secrets();
        Map<String, Integer> here = new HashMap<>();
        for (var p : w.server().getPlayerList().getPlayers()) here.merge(LevelLinks.word(p.level(), p.getY()), 1, Integer::sum);
        ListTag nodes = new ListTag(), links = new ListTag();
        Set<String> known = new HashSet<>();
        nodes.add(node(LevelLinks.OUT, "Overworld", 0x8FA6BD, here));
        known.add(LevelLinks.OUT);
        for (Locator.Lvl l : Locator.LEVELS) {
            if (l.secret() && !all) continue;
            nodes.add(node(l.word(), l.title(), l.colour(), here));
            known.add(l.word());
        }
        for (LevelLinks.Link l : LevelLinks.all()) {
            if (l.secret() && !all || !known.contains(l.from()) || !known.contains(l.to())) continue;
            CompoundTag t = new CompoundTag();
            t.putString("id", l.id());
            t.putString("from", l.from());
            t.putString("to", l.to());
            t.putString("how", l.how());
            t.putString("rarity", l.rarity().get());
            t.putBoolean("back", l.back());
            links.add(t);
        }
        CompoundTag d = new CompoundTag();
        d.put("nodes", nodes);
        d.put("links", links);
        return d;
    }

    private static CompoundTag node(String word, String title, int colour, Map<String, Integer> here) {
        CompoundTag t = new CompoundTag();
        t.putString("word", word);
        t.putString("title", title);
        t.putInt("colour", 0xFF000000 | colour);
        t.putInt("players", here.getOrDefault(word, 0));
        return t;
    }
}
