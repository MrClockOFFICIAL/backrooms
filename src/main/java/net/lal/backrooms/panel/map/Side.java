package net.lal.backrooms.panel.map;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.panel.PanelConfig;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** How a level stacks, seen from the side: the ways between its floors, who's on which, and a cut through the plan along a line. */
final class Side {
    private Side() {}

    static final int MOST = 480;

    static void init() {
        PanelApi.op("side", Rank.VIEWER, "A {level} from the side: the ways between its floors and to the levels over and under it, everybody in it at the height they're at, and, for the endless staircase, its shafts.", (w, a) -> {
            Locator.Lvl v = level(w, a);
            ServerLevel L = w.server().getLevel(v.dim());
            CompoundTag d = new CompoundTag();
            d.putString("dim", v.dim().identifier().toString());
            ListTag up = new ListTag(), ways = new ListTag();
            for (Locator.Lvl q : Locator.LEVELS) {
                if (q.dim() != v.dim() || q.secret() && !w.rank().secrets() || Maps.of(q.word()) == null) continue;
                MapSource s = Maps.of(q.word());
                String c = s.climbs();
                if (c == null) continue;
                CompoundTag t = new CompoundTag();
                t.putString("word", q.word());
                for (MapSource.Kind k : s.kinds()) if (k.id().equals(c)) { t.putString("title", k.title()); t.putInt("colour", k.colour()); }
                up.add(t);
            }
            for (LevelLinks.Link l : LevelLinks.all()) {
                Locator.Lvl p = Locator.level(l.from()), q = Locator.level(l.to());
                if (p == null || q == null || p == q || p.dim() != v.dim() || q.dim() != v.dim() || !w.rank().secrets() && (l.secret() || p.secret() || q.secret())) continue;
                CompoundTag t = new CompoundTag();
                t.putString("from", p.word());
                t.putString("to", q.word());
                t.putString("how", l.how());
                t.putString("rarity", l.rarity().get());
                t.putBoolean("back", l.back());
                ways.add(t);
            }
            d.put("climbs", up);
            d.put("ways", ways);
            d.put("l", Live.see(L, new AABB(-3.2e7, L.getMinY() - 64, -3.2e7, 3.2e7, L.getMaxY() + 64, 3.2e7), w.rank().secrets()).getListOrEmpty("l"));
            if (v.dim() == LongStair.KEY) d.put("stair", net.lal.backrooms.longstair.StairView.of(L));
            return d;
        });
        PanelApi.later("side.cut", Rank.VIEWER, true, "The plan of a {level} cut along a line on its map, from {x0}, {z0} to {x1}, {z1}: what every floor has along it.", (w, a) -> {
            Locator.Lvl v = level(w, a);
            ServerLevel L = w.server().getLevel(v.dim());
            int x0 = a.getIntOr("x0", 0), z0 = a.getIntOr("z0", 0), x1 = a.getIntOr("x1", 0), z1 = a.getIntOr("z1", 0), far = PanelConfig.get().mapReach;
            double long_ = Math.hypot(x1 - (double) x0, z1 - (double) z0);
            if (Math.max(Math.max(Math.abs((long) x0), Math.abs((long) x1)), Math.max(Math.abs((long) z0), Math.abs((long) z1))) > far) throw new PanelApi.Refused("That's too far out.");
            if (long_ > 2000) throw new PanelApi.Refused("That line is longer than 2,000 blocks.");
            int n = Math.clamp((int) long_, 2, MOST);
            int[] x = new int[n], z = new int[n];
            for (int i = 0; i < n; i++) { x[i] = (int) Math.round(x0 + (x1 - x0) * i / (n - 1.)); z[i] = (int) Math.round(z0 + (z1 - z0) * i / (n - 1.)); }
            List<Locator.Lvl> here = Locator.LEVELS.stream().filter(q -> q.dim() == v.dim() && (!q.secret() || w.rank().secrets()) && Maps.of(q.word()) != null).toList();
            CompletableFuture<ListTag> all = CompletableFuture.completedFuture(new ListTag());
            for (Locator.Lvl q : here) {
                Supplier<MapSource.Slice[]> s = Maps.of(q.word()).slice(L, x, z);
                if (s == null) continue;
                all = all.thenApplyAsync(l -> {
                    MapSource.Slice[] f = s.get();
                    for (int k = 0; k < f.length; k++) {
                        if (f[k] == null) continue;
                        CompoundTag t = new CompoundTag();
                        t.putString("word", q.word());
                        t.putInt("floor", k);
                        t.putByteArray("w", f[k].what());
                        if (f[k].top() != null) { int[] h = new int[n]; for (int i = 0; i < n; i++) h[i] = f[k].top()[i]; t.putIntArray("h", h); }
                        l.add(t);
                    }
                    return l;
                }, Maps.pool);
            }
            return all.thenApply(l -> { CompoundTag d = new CompoundTag(); d.put("floors", l); d.putInt("n", n); return d; });
        });
    }

    private static Locator.Lvl level(PanelApi.Caller w, CompoundTag a) {
        Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
        if (v == null || v.secret() && !w.rank().secrets() || Maps.of(v.word()) == null) throw new PanelApi.Refused("There's no such level.");
        return v;
    }
}
