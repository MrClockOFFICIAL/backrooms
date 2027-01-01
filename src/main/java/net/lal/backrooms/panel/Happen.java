package net.lal.backrooms.panel;

import java.util.HashMap;
import java.util.Map;

import net.lal.backrooms.LevelEvents;
import net.lal.backrooms.LevelEvents.Event;
import net.lal.backrooms.LevelEvents.Of;
import net.lal.backrooms.LevelEvents.Opt;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Starting and ending what's in {@link LevelEvents}. */
final class Happen {
    private Happen() {}

    /** How far off a place on the map somebody can be for something to happen to them there. */
    private static final double NEAR = 96;

    private static boolean secret(Event e) { Locator.Lvl v = Locator.level(e.level()); return v != null && v.secret() || Secrets.event(e.id()); }

    static ServerLevel level(PanelApi.Caller w, Event e) { Locator.Lvl v = Locator.level(e.level()); return v == null ? null : w.server().getLevel(v.dim()); }

    private static Event event(PanelApi.Caller w, CompoundTag a) {
        Event e = LevelEvents.get(a.getStringOr("event", ""));
        if (e == null || secret(e) && !w.rank().secrets()) throw new PanelApi.Refused("There's no such event.");
        return e;
    }

    static void init() {
        PanelApi.op("events", Rank.VIEWER, "Everything that can be made to happen: where, to whom, what it can be told, and whether it's on now.", (w, a) -> {
            ListTag l = new ListTag();
            for (Event e : LevelEvents.all()) {
                if (secret(e) && !w.rank().secrets()) continue;
                ServerLevel L = level(w, e);
                if (L == null && !e.level().isEmpty()) continue;
                CompoundTag t = new CompoundTag();
                t.putString("id", e.id());
                t.putString("title", e.title());
                t.putString("about", e.about());
                t.putString("level", e.level());
                t.putString("where", e.level().isEmpty() ? "Anywhere" : Actions.title(e.level()));
                t.putString("of", e.of().name().toLowerCase(java.util.Locale.ROOT));
                t.putBoolean("place", e.of() != Of.LEVEL);
                t.putBoolean("stops", e.stop() != null);
                t.putInt("left", L == null ? 0 : (int) Math.clamp(e.left().applyAsLong(L), -1, Integer.MAX_VALUE));
                ListTag o = new ListTag();
                for (Opt q : e.opts()) {
                    CompoundTag n = new CompoundTag();
                    n.putString("id", q.id());
                    n.putString("title", q.title());
                    n.putInt("least", q.least());
                    n.putInt("most", q.most());
                    n.putInt("usual", q.usual());
                    ListTag c = new ListTag();
                    for (String s : q.choices()) c.add(StringTag.valueOf(s));
                    n.put("choices", c);
                    o.add(n);
                }
                t.put("opts", o);
                l.add(t);
            }
            CompoundTag d = new CompoundTag();
            d.put("events", l);
            return d;
        });
        PanelApi.op("event.start", Rank.MODERATOR, "Makes {event} happen: to {player} (you, if it's left out), or at {x}, {z} on a {floor}; anything it can be told goes by its own name.", (w, a) -> {
            Event e = event(w, a);
            ServerLevel L = level(w, e);
            ServerPlayer p = null;
            BlockPos at = null;
            if (a.contains("x") && L != null) {
                MapSource s = Maps.of(e.level());
                int k = a.getIntOr("floor", 0);
                if (s == null || k < 0 || k >= s.floors(L).size() || !a.getStringOr("level", e.level()).equals(e.level())) throw new PanelApi.Refused("That doesn't happen there.");
                at = new BlockPos(a.getIntOr("x", 0), s.floors(L).get(k).y0() + 1, a.getIntOr("z", 0));
                if (!L.isLoaded(at)) throw new PanelApi.Refused("Nobody is near there.");
            }
            if (e.of() == Of.PLAYER) {
                if (at != null) {
                    double least = NEAR * NEAR;
                    for (ServerPlayer q : L.players()) { double d = q.blockPosition().distSqr(at); if (d < least && LevelLinks.word(L, q.getY()).equals(e.level())) { least = d; p = q; } }
                    if (p == null) throw new PanelApi.Refused("It happens to somebody, and nobody is near there.");
                } else p = a.getStringOr("player", "").isEmpty() ? w.player() : Actions.player(w, a, "player");
                if (p == null) throw new PanelApi.Refused("To whom?");
                if (!e.level().isEmpty() && !LevelLinks.word(p.level(), p.getY()).equals(e.level())) throw new PanelApi.Refused(Actions.name(p) + " isn't in " + Actions.title(e.level()) + ".");
                if (L == null) L = p.level();
                at = p.blockPosition();
            } else if (e.of() == Of.PLACE && at == null) {
                p = a.getStringOr("player", "").isEmpty() ? w.player() : Actions.player(w, a, "player");
                if (p == null || p.level() != L) throw new PanelApi.Refused("Where? Somebody has to be in " + Actions.title(e.level()) + ", or it has to be a place on its map.");
                at = p.blockPosition();
            }
            Map<String, Integer> told = new HashMap<>();
            StringBuilder how = new StringBuilder();
            for (Opt o : e.opts()) {
                int n = Math.clamp(a.getIntOr(o.id(), o.usual()), o.least(), o.most());
                told.put(o.id(), n);
                how.append(how.isEmpty() ? "" : ", ").append(o.title().toLowerCase(java.util.Locale.ROOT)).append(": ").append(o.choices().isEmpty() ? n + " s" : o.choices().get(n));
            }
            String no = e.go().apply(L, new LevelEvents.Go(L, p, at, told));
            if (no != null) throw new PanelApi.Refused(no);
            ServerLevel in = L;
            PanelLog.add(w, "event", "Started " + e.title() + (p == null ? "" : " for " + Actions.name(p)), "", how.toString(), e.stop() == null ? null : () -> e.stop().accept(in));
            return new CompoundTag();
        });
        PanelApi.op("event.stop", Rank.MODERATOR, "Ends {event} early, where it can be.", (w, a) -> {
            Event e = event(w, a);
            ServerLevel L = level(w, e);
            if (e.stop() == null || L == null) throw new PanelApi.Refused("That can't be ended early.");
            if (e.left().applyAsLong(L) == 0) throw new PanelApi.Refused("It isn't on.");
            e.stop().accept(L);
            PanelLog.add(w, "event", "Ended " + e.title(), "", "", null);
            return new CompoundTag();
        });
    }
}
