package net.lal.backrooms.longstair.client;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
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
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;

/**
 * Being moved along the staircase without seeing it. The game works out what can be seen from a new place in the background, and only then builds it: a white
 * screen for a frame or more. So here nothing is worked out (it's a shaft: next to nothing hides anything), everything near enough and in front of you is drawn;
 * and the stretch you're about to be moved to is built beforehand, a little a frame.
 */
public final class StairView {
    private StairView() {}

    /** Sections (16 blocks) either way that are drawn: as far as the fog lets you see. */
    private static final int R = 7;
    private static final int A_FRAME = 10;
    private static Vec3 eye = Vec3.ZERO;
    private static long at;

    private static boolean here(ClientLevel l) { return l != null && LongStair.in(l); }

    /** Whether the camera is in another section than last time. */
    public static boolean moved(ClientLevel l, Camera c) {
        if (!here(l)) return false;
        eye = c.position();
        long s = SectionPos.asLong(SectionPos.blockToSectionCoord(eye.x), SectionPos.blockToSectionCoord(eye.y), SectionPos.blockToSectionCoord(eye.z));
        boolean m = s != at;
        at = s;
        return m;
    }

    public static void visible(ClientLevel l, LevelRenderer r, Frustum f) {
        ViewArea v = r.viewArea();
        if (!here(l) || v == null) return;
        r.clearVisibleSections();
        record Near(RenderSection s, double d) {}
        List<Near> all = new ArrayList<>();
        each(v, eye.y, s -> { if (f.isVisible(s.getBoundingBox())) all.add(new Near(s, s.getBoundingBox().getCenter().distanceToSqr(eye))); });
        all.sort(java.util.Comparator.comparingDouble(Near::d));
        for (Near n : all) {
            r.visibleSections().add(n.s);
            if (n.d < 32 * 32) r.nearbyVisibleSections().add(n.s);
        }
    }

    private static void each(ViewArea v, double y, java.util.function.Consumer<RenderSection> then) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -R; dy <= R; dy++) {
            int by = (int) Math.floor(y) + dy * 16;
            if (by < LongStair.MIN_Y || by >= LongStair.MIN_Y + LongStair.HIGH) continue;
            for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
                RenderSection s = v.getRenderSectionAt(m.set(Math.floor(eye.x) + dx * 16, by, Math.floor(eye.z) + dz * 16));
                if (s != null) then.accept(s);
            }
        }
    }

    /** The stretch on the far side of the next move, if that's near. */
    public static void ahead(ClientLevel l, LevelRenderer r, SectionUpdateTracker t, List<SectionUpdateRenderState> out) {
        if (!here(l) || t == null || r.viewArea() == null || eye.x < LongStair.ROOM_END && Math.hypot(eye.x, eye.z) > 60) return;
        double y = eye.y > Columns.EDGE - 200 ? eye.y - Columns.SHIFT : eye.y < -Columns.EDGE + 200 ? eye.y + Columns.SHIFT
                : eye.x < LongStair.ROOM_END && StairClient.where() != null && !StairClient.where().base().equals(net.lal.backrooms.longstair.Num.ZERO) && Math.abs(eye.y) < Columns.NEAR + 120 ? eye.y + Math.signum(eye.y) * Columns.SHIFT : Double.NaN;
        if (Double.isNaN(y)) return;
        RenderRegionCache cache = new RenderRegionCache();
        int[] left = {A_FRAME};
        each(r.viewArea(), y, s -> {
            if (left[0] <= 0) return;
            var d = t.getDirtyState(s.getSectionNode());
            if (d == null || !d.isDirty() || s.getSectionMesh() == CompiledSectionMesh.UNCOMPILED && !t.hasAllNeighbors(l, s.getSectionNode())) return;
            out.add(new SectionUpdateRenderState(s.getSectionNode(), false, cache.createRegion(l, s.getSectionNode())));
            d.setNotDirty();
            left[0]--;
        });
    }

    /** Whether the place you're standing in has been built and can be drawn. */
    static boolean ready(LevelRenderer r, BlockPos p) {
        RenderSection s = r.viewArea() == null ? null : r.viewArea().getRenderSectionAt(p);
        return s != null && s.getSectionMesh() != CompiledSectionMesh.UNCOMPILED;
    }
}
