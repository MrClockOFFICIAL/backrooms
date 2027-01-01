package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** Lines in the world itself, for whoever switches them on: where one piece of a level ends and the next begins, and what the places round you are called. */
final class Lines {
    private Lines() {}

    private static final int FAR = 96;
    static boolean borders, names;
    /** How many lines and names there were last time (for the tests). */
    static int drawn;
    private static CompoundTag level;
    private static List<CompoundTag> labels = List.of();
    private static int floor, y0, y1, t;
    private static boolean asked;

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Lines::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { borders = names = asked = false; level = null; labels = List.of(); });
    }

    private static void tick(Minecraft mc) {
        if (!borders && !names || mc.player == null) { level = null; drawn = 0; return; }
        if (t++ % 20 == 0 && !asked) ask(mc);
        CompoundTag l = level;
        if (l == null || !l.getStringOr("dim", "").equals(mc.level.dimension().identifier().toString())) { drawn = 0; return; }
        int n = 0;
        try (var c = mc.collectPerTickGizmos()) {
            BlockPos at = mc.player.blockPosition();
            int g = Math.max(16, l.getIntOr("piece", 64)), low = Math.max(y0 - 1, at.getY() - 3), high = Math.min(y1 + 1, at.getY() + 6);
            if (borders) {
                for (int a = Math.floorDiv(at.getX() - FAR, g) + 1; a * g <= at.getX() + FAR; a++) for (int z = at.getZ() - FAR; z < at.getZ() + FAR; z += 16) n += pane(a * g, z, a * g, z + 16, low, high);
                for (int b = Math.floorDiv(at.getZ() - FAR, g) + 1; b * g <= at.getZ() + FAR; b++) for (int x = at.getX() - FAR; x < at.getX() + FAR; x += 16) n += pane(x, b * g, x + 16, b * g, low, high);
            }
            if (names) for (CompoundTag q : labels) {
                double x = q.getDoubleOr("x", 0), z = q.getDoubleOr("z", 0);
                if (Math.abs(x - at.getX()) > FAR || Math.abs(z - at.getZ()) > FAR) continue;
                Gizmos.billboardText(q.getStringOr("t", ""), new Vec3(x, at.getY() + 2.2, z), TextGizmo.Style.forColorAndCentered(0xFFFFE27A).withScale(.6f)).setAlwaysOnTop();
                n++;
            }
        }
        drawn = n;
    }

    /** The edge along the floor and the ceiling, and a post where it begins. */
    private static int pane(int x, int z, int x1, int z1, int low, int high) {
        int c = 0xFFD9C35A;
        Gizmos.line(new Vec3(x, low + 1.02, z), new Vec3(x1, low + 1.02, z1), c, 2).setAlwaysOnTop();
        Gizmos.line(new Vec3(x, high, z), new Vec3(x1, high, z1), c, 2).setAlwaysOnTop();
        Gizmos.line(new Vec3(x, low + 1.02, z), new Vec3(x, high, z), c, 2).setAlwaysOnTop();
        return 3;
    }

    /** Which level this is, which floor, and what's near. */
    private static void ask(Minecraft mc) {
        asked = true;
        String me = mc.player.getUUID().toString();
        int px = mc.player.getBlockX(), pz = mc.player.getBlockZ();
        Link.ask("map.where", Link.args("id", me), w -> Link.ask("maps", new CompoundTag(), d -> {
            asked = false;
            level = null;
            for (CompoundTag l : d.getListOrEmpty("levels").compoundStream().toList()) if (l.getStringOr("word", "").equals(w.getStringOr("level", " "))) level = l;
            if (level == null) return;
            floor = w.getIntOr("floor", 0);
            var f = level.getListOrEmpty("floors").compoundStream().toList();
            if (f.isEmpty()) return;
            y0 = f.get(Math.min(floor, f.size() - 1)).getIntOr("y0", 0);
            y1 = f.get(Math.min(floor, f.size() - 1)).getIntOr("y1", 0);
            if (!names) return;
            int s = level.getIntArray("sizes").orElse(new int[]{1024, 128})[1], ci = Math.floorDiv(px, s), cj = Math.floorDiv(pz, s), r = Math.max(1, Math.min(2, FAR / s));
            List<CompoundTag> now = new ArrayList<>();
            int[] left = {(2 * r + 1) * (2 * r + 1)};
            for (int i = ci - r; i <= ci + r; i++) for (int j = cj - r; j <= cj + r; j++) Link.ask("map.tile", Link.args("level", level.getStringOr("word", ""), "floor", floor, "detail", 1, "i", i, "j", j), q -> {
                now.addAll(q.getListOrEmpty("l").compoundStream().toList());
                for (CompoundTag o : q.getListOrEmpty("p").compoundStream().toList()) if (!o.getStringOr("t", "").isEmpty()) now.add(o);
                if (--left[0] == 0) labels = now;
            }, e -> { if (--left[0] == 0) labels = now; });
        }, e -> asked = false), e -> asked = false);
    }
}
