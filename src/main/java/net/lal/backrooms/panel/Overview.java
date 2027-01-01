package net.lal.backrooms.panel;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** What the first tab says. */
final class Overview {
    private Overview() {}

    static void init() { PanelApi.op("overview", Rank.VIEWER, "How things are: the cards on the first tab.", (w, a) -> now(w)); }

    private static void card(ListTag l, String name, String value, String more) {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putString("value", value);
        t.putString("more", more);
        l.add(t);
    }

    private static CompoundTag now(PanelApi.Caller w) {
        var players = w.server().getPlayerList().getPlayers();
        Set<Object> where = new HashSet<>();
        int in = 0;
        for (var p : players) if (BackroomsDims.isBackrooms(p.level())) { in++; where.add(p.level().dimension()); }
        ListTag l = new ListTag();
        card(l, "Players online", "" + players.size(), "of " + w.server().getPlayerList().getMaxPlayers());
        card(l, "In the backrooms", "" + in, where.size() == 1 ? "1 level" : where.size() + " levels");
        double ms = w.server().getAverageTickTimeNanos() / 1e6;
        card(l, "Tick time", String.format(Locale.ROOT, ms < 10 ? "%.1f ms" : "%.0f ms", ms), "of 50 ms");
        CompoundTag d = new CompoundTag();
        d.put("cards", l);
        return d;
    }
}
