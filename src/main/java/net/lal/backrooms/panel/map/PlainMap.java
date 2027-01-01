package net.lal.backrooms.panel.map;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Locator;
import net.minecraft.server.level.ServerLevel;

/** For a level nobody has written a map for yet: only its real blocks, where somebody has been, and whatever has been written down there. It says so. */
final class PlainMap implements MapSource {
    private final String word;

    PlainMap(String word) { this.word = word; }

    @Override public List<Floor> floors(ServerLevel L) { return List.of(new Floor("explored", "What's been explored", L.getMinY() + 1, L.getMaxY(), true)); }
    @Override public List<Kind> kinds() { return List.of(new Kind("place", "Places", "place", 0xFF9FD0F0, false, true)); }
    @Override public int size(int detail) { return detail == 0 ? 1024 : 128; }
    @Override public String note() { return "This level has no plan the map can read, so it only shows what has been explored, from above. Turn on \"Real blocks\"."; }

    @Override public Job ask(ServerLevel L, int floor, int detail, int i, int j) {
        int s = size(detail), x0 = i * s, z0 = j * s;
        List<PlanMap.Mark> l = new ArrayList<>();
        Landmarks all = Landmarks.get(L.getServer());
        String dim = L.dimension().identifier().toString();
        for (String k : all.kinds()) for (Landmarks.At a : all.all(k))
            if (a.dimension().equals(dim) && a.pos().getX() >= x0 && a.pos().getX() < x0 + s && a.pos().getZ() >= z0 && a.pos().getZ() < z0 + s && Locator.level(word) != null) l.add(new PlanMap.Mark("place", Level0Map.words(k.substring(k.indexOf(':') + 1)), a.pos()));
        return new Job("plain" + l.hashCode(), c -> { for (PlanMap.Mark m : l) c.point("place", m.title(), m.at().getX() + .5, m.at().getY(), m.at().getZ() + .5); });
    }
}
