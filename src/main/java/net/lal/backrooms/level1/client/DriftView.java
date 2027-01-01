package net.lal.backrooms.level1.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.halls.Drift;
import net.minecraft.client.Camera;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.SectionUpdateRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * The other half of {@link Drift}: the place somebody's about to be moved to is built beforehand, a little a frame; and for a moment after, everything near is
 * drawn, whether or not the game has worked out yet that it can be seen from there (it does that in the background, and until then there'd be holes).
 */
public final class DriftView {
    private DriftView() {}

    /** Sections (16 blocks) each way: along the floor, and up and down. */
    private static final int R = 6, UP = 1, A_FRAME = 8;
    /** How long an announced move is waited for, and how long everything's drawn after one (milliseconds). */
    private static final long WAIT = 12_000, AFTER = 1_500;
    private static Vec3 eye = Vec3.ZERO;
    /** Where they may be moved to, any of them, and when each was last said. */
    private record Place(int x, int y, int z) {}
    private static final java.util.Map<Place, Long> SOON = new java.util.LinkedHashMap<>();
    private static long told, moved;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Drift.Soon.TYPE, (m, c) -> { told = System.currentTimeMillis(); SOON.values().removeIf(t -> told - t > WAIT); SOON.put(new Place(m.dx(), m.dy(), m.dz()), told); });
    }

    private static boolean here(ClientLevel l) { return told != 0 && l != null && l.dimension() == Level1.KEY; }
    private static boolean after() { return System.currentTimeMillis() - moved < AFTER; }

    /** Every frame, before anything's looked at. True: look again at what's in view. */
    public static boolean moved(ClientLevel l, Camera c) {
        if (!here(l)) return false;
        Vec3 was = eye;
        eye = c.position();
        if (System.currentTimeMillis() - told < WAIT) for (Place p : SOON.keySet()) if (Math.abs(eye.x - was.x - p.x) < 3 && Math.abs(eye.y - was.y - p.y) < 3 && Math.abs(eye.z - was.z - p.z) < 3 && p.x * p.x + p.y * p.y + p.z * p.z > 0) { moved = System.currentTimeMillis(); SOON.clear(); break; }
        return after();
    }

    public static void visible(ClientLevel l, LevelRenderer r, Frustum f) {
        ViewArea v = r.viewArea();
        if (!here(l) || v == null || !after()) return;
        r.clearVisibleSections();
        record Near(RenderSection s, double d) {}
        List<Near> all = new ArrayList<>();
        each(v, 0, 0, 0, s -> { if (f.isVisible(s.getBoundingBox())) all.add(new Near(s, s.getBoundingBox().getCenter().distanceToSqr(eye))); });
        all.sort(java.util.Comparator.comparingDouble(Near::d));
        for (Near n : all) {
            r.visibleSections().add(n.s);
            if (n.d < 32 * 32) r.nearbyVisibleSections().add(n.s);
        }
    }

    private static void each(ViewArea v, int ox, int oy, int oz, java.util.function.Consumer<RenderSection> then) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int q = 0; q <= R; q++) for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {                // from the middle out
            if (Math.max(Math.abs(x), Math.abs(z)) != q) continue;
            for (int y = -UP; y <= UP; y++) {
                RenderSection s = v.getRenderSectionAt(m.set(Math.floor(eye.x) + ox + x * 16, Math.floor(eye.y) + oy + y * 16, Math.floor(eye.z) + oz + z * 16));
                if (s != null) then.accept(s);
            }
        }
    }

    public static void ahead(ClientLevel l, LevelRenderer r, SectionUpdateTracker t, List<SectionUpdateRenderState> out) {
        if (!here(l) || t == null || r.viewArea() == null || SOON.isEmpty() || System.currentTimeMillis() - told > WAIT) return;
        RenderRegionCache cache = new RenderRegionCache();
        int[] left = {A_FRAME};
        for (Place p : SOON.keySet()) each(r.viewArea(), p.x, p.y, p.z, s -> {
            if (left[0] <= 0) return;
            var d = t.getDirtyState(s.getSectionNode());
            if (d == null || !d.isDirty() || s.getSectionMesh() == CompiledSectionMesh.UNCOMPILED && !t.hasAllNeighbors(l, s.getSectionNode())) return;
            out.add(new SectionUpdateRenderState(s.getSectionNode(), false, cache.createRegion(l, s.getSectionNode())));
            d.setNotDirty();
            left[0]--;
        });
    }
}
