package net.lal.backrooms.client;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level0.HomeBlocks;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import static net.lal.backrooms.client.OldPaper.cloud;
import static net.lal.backrooms.client.OldPaper.roll;

/**
 * How Level 0's floors are drawn, over their ordinary models. The pile itself is a plain little texture; everything you
 * would notice is put on here, from where in the world it is, so that nothing of it repeats:
 * <ul>
 *   <li>damp patches some blocks wide, with a tide line round them, more of them out from certain walls;</li>
 *   <li>worn paths, flat and pale, down the middle of halls and through doorways;</li>
 *   <li>the seams between the strips it was laid in, four blocks wide, and here and there one has lifted
 *       (in concrete they are saw cuts, both ways);</li>
 *   <li>dirt where the floor meets the wall, and now and then a small mark: a burn, dents, a rust ring.</li>
 * </ul>
 * It is only drawn: the blocks are what they always were, so rooms already built have it too.
 */
public final class LaidFloor {
    private LaidFloor() {}

    /** @param damp how readily it stains: 0 never, 1 like the main carpet
     *  @param strip how wide the strips it was laid in are, or 0 for none
     *  @param marks the marks it can have, by their place in the picture
     *  @param dirt how dark the edge by a wall is */
    private record Kind(float damp, int strip, boolean slabs, int[] marks, float dirt, boolean wide, boolean worn) {}

    private static final int[] ON_CARPET = {8, 8, 8, 9, 9, 9, 10, 11, 11, 12, 15}, ON_WOOD = {8, 10, 13, 13, 13, 15, 15}, ON_CONCRETE = {7, 7, 14, 14, 10, 11, 13};
    /** One block of floor in this many has a mark on it. */
    private static final int MARKED = 45;
    /** One block of seam in this many has come up. */
    private static final int LIFTED = 40;

    public static void init() {
        Kind carpet = new Kind(1, 4, false, ON_CARPET, .62f, false, true), wood = new Kind(.35f, 0, false, ON_WOOD, .62f, true, true);
        Map<Block, Kind> kinds = new java.util.HashMap<>();
        for (Block b : List.of(BackroomsMod.LEVEL0_CARPET, BackroomsMod.LEVEL0_CARPET_SLAB, BackroomsMod.LEVEL0_CARPET_MUSTARD, BackroomsMod.LEVEL0_CARPET_MUSTARD_SLAB,
                BackroomsMod.LEVEL0_CARPET_PALE, BackroomsMod.LEVEL0_CARPET_PALE_SLAB)) kinds.put(b, carpet);
        for (Block b : List.of(BackroomsMod.LEVEL0_FLOOR_WOOD, BackroomsMod.LEVEL0_FLOOR_WOOD_SLAB)) kinds.put(b, wood);
        for (Block b : List.of(BackroomsMod.LEVEL0_CONCRETE, BackroomsMod.LEVEL0_CONCRETE_SLAB)) kinds.put(b, new Kind(.8f, 4, true, ON_CONCRETE, .72f, false, false));
        for (Block b : List.of(BackroomsMod.LEVEL0_CARPET_STORE, BackroomsMod.LEVEL0_CARPET_STORE_SLAB)) kinds.put(b, new Kind(.4f, 4, false, ON_CARPET, .55f, false, true));
        kinds.put(HomeBlocks.RED_CARPET, new Kind(.4f, 0, false, ON_CARPET, .55f, false, true));
        for (Block b : List.of(BackroomsMod.LEVEL0_CARPET_TAN, BackroomsMod.LEVEL0_CARPET_TAN_SLAB)) kinds.put(b, new Kind(0, 0, false, new int[0], .35f, false, false));   // The Photo's: as plain as in the photograph
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, ctx) -> {
            Kind k = kinds.get(ctx.state().getBlock());
            if (k == null) return model;
            var bake = ctx.baker().materials();
            return new Floor(model, k, bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_floor_marks")), () -> "level0 floor marks"),
                    k.wide ? bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_floor_wood_wide")), () -> "level0 strip floor") : null);
        }));
    }

    /** How wet the floor is at a point, before the walls are counted; it is wet above {@link #WET}. */
    static float damp(double x, int y, double z) {
        return cloud(x, y * 3, z, 4.6, 101) * .56f + cloud(x, y * 3, z, 1.7, 102) * .28f + cloud(x, y * 3, z, .62, 103) * .16f + (cloud(x, y * 3, z, 34, 104) - .5f) * .16f;
    }

    static final float WET = .672f;

    /** Whether somebody standing here stands in one of the wet patches. */
    static boolean wetAt(double x, int y, double z) { return damp(x, y, z) > WET + .004f; }

    private record Floor(BlockStateModel plain, Kind kind, Material.Baked marks, Material.Baked wide) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> out) { plain.collectParts(random, out); }

        @Override
        public Material.Baked particleMaterial() { return plain.particleMaterial(); }

        @Override
        public int materialFlags() { return plain.materialFlags() | 1; }

        /** It depends on where it is, so nothing may be reused from one place to another. */
        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) { return null; }

        @Override
        public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cull) {
            boolean half = state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
            boolean top = half ? !wall(level, pos.above()) : !cull.test(Direction.UP);
            out.pushTransform(q -> q.nominalFace() != Direction.UP);                                      // its sides are its own; the top is laid here
            plain.emitQuads(out, level, pos, state, random, cull);
            out.popTransform();
            if (top) lay(out, level, pos, state, half ? .5f : 1, half);
        }

        private static boolean wall(BlockAndTintGetter level, BlockPos at) { return level.getBlockState(at).isSolidRender(); }

        private void lay(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, float h, boolean half) {
            int X = pos.getX(), Y = pos.getY(), Z = pos.getZ();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            float[] worn = new float[4], seep = new float[4];                                             // at its four corners: x, then z
            for (int i = 0; i < 4; i++) {
                int cx = X + (i & 1), cz = Z + (i >> 1);
                if (kind.worn) worn[i] = path(level, p, cx, Y + 1, cz);
                if (kind.damp > 0) seep[i] = seep(level, p, cx, Y + 1, cz);
            }
            int n = 1;
            if (kind.damp > 0) {                                                                          // where a tide line crosses it, it takes finer pieces to draw it
                float lo = 9, hi = -9;
                for (int i = 0; i < 9; i++) {
                    float v = wet(X, Y, Z, i % 3 / 2f, i / 3 / 2f, seep);
                    lo = Math.min(lo, v); hi = Math.max(hi, v);
                }
                if (hi > -.03f && lo < .03f) n = 5;
            }
            int turn = wide != null ? 0 : (int) (roll(X, Y, Z, 111) * 4);
            Material.Baked m = wide != null ? wide : plain.particleMaterial();
            for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) {
                for (int v = 0; v < 4; v++) {
                    float x = (a + (v >= 2 ? 1 : 0)) / (float) n, z = (b + (v == 1 || v == 2 ? 1 : 0)) / (float) n;
                    out.pos(v, x, h, z);
                    out.normal(v, 0, 1, 0);
                    if (wide != null) out.uv(v, (Math.floorMod(X, 4) + x) / 4, (Math.floorMod(Z, 4) + z) / 4);
                    else out.uv(v, switch (turn) { case 0 -> x; case 1 -> z; case 2 -> 1 - x; default -> 1 - z; }, switch (turn) { case 0 -> z; case 1 -> 1 - x; case 2 -> 1 - z; default -> x; });
                    out.color(v, tint(X, Y, Z, x, z, worn, seep));
                }
                done(out, m, h);
            }
            float up = h + .0012f;
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (wall(level, p.set(X + d.getStepX(), Y + 1, Z + d.getStepZ()))) {                       // the dirt no vacuum cleaner reaches
                    int c = 5 + (roll(X, Y, Z, 121 + d.get2DDataValue()) < .5f ? 0 : 1);
                    strip(out, d.getStepX(), d.getStepZ(), .5f, .5f - 5 / 16f, up, c, 0, 1, kind.dirt * (.65f + .7f * cloud(X, Y * 3, Z, 3, 122)), h);
                }
            for (Direction d : Direction.Plane.HORIZONTAL) if (step(level, p, X + d.getStepX(), Y, Z + d.getStepZ(), half)) nosing(out, d.getStepX(), d.getStepZ(), up + .0006f, h);
            if (kind.strip > 0) {
                boolean alongX = kind.slabs || roll(Math.floorDiv(X, 64), Y, Math.floorDiv(Z, 64), 131) < .5f;
                if (alongX && Math.floorMod(Z, kind.strip) == 0) seam(out, level, p, pos, state, Direction.NORTH, up, h);
                if ((kind.slabs || !alongX) && Math.floorMod(X, kind.strip) == 0) seam(out, level, p, pos, state, Direction.WEST, up, h);
            }
            if (kind.marks.length > 0 && roll(X, Y, Z, 141) * MARKED < 1) {
                int c = kind.marks[(int) (roll(X, Y, Z, 142) * kind.marks.length)];
                int t = (int) (roll(X, Y, Z, 143) * 4);
                for (int v = 0; v < 4; v++) {
                    float x = v >= 2 ? 1 : 0, z = v == 1 || v == 2 ? 1 : 0;
                    out.pos(v, x, up + .0008f, z);
                    out.normal(v, 0, 1, 0);
                    cell(out, v, c, switch (t) { case 0 -> x; case 1 -> z; case 2 -> 1 - x; default -> 1 - z; }, switch (t) { case 0 -> z; case 1 -> 1 - x; case 2 -> 1 - z; default -> x; });
                    out.color(v, -1);
                }
                done(out, marks, h);
            }
        }

        private void done(QuadEmitter out, Material.Baked m, float h) {
            out.materialBake(m, MutableQuadView.BAKE_NORMALIZED);
            out.cullFace(h == 1 ? Direction.UP : null);
            out.emit();
        }

        private static void cell(QuadEmitter out, int v, int c, float u, float w) { out.uv(v, (c % 4 + .004f + u * .992f) / 4, (c / 4 + .004f + w * .992f) / 4); }

        /** A strip lying along one side of the block, from {@code from} to {@code to} blocks out of its middle toward that side; t0 to t1 of the picture's height. */
        private void strip(QuadEmitter out, int dx, int dz, float from, float to, float up, int c, float t0, float t1, float alpha, float h) {
            int rx = -dz, rz = dx;
            for (int v = 0; v < 4; v++) {
                boolean end = v >= 2, far = v == 0 || v == 3;
                float s = end ? .5f : -.5f, o = far ? from : to;
                out.pos(v, .5f + rx * s + dx * o, up, .5f + rz * s + dz * o);
                out.normal(v, 0, 1, 0);
                cell(out, v, c, end ? 1 : 0, far ? t0 : t1);
                out.color(v, (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | 0xFFFFFF);
            }
            done(out, marks, h);
        }

        /** Whether the floor goes half a block down here. */
        private static boolean step(BlockAndTintGetter level, BlockPos.MutableBlockPos p, int x, int y, int z, boolean half) {
            BlockState b = level.getBlockState(p.set(x, y, z));
            if (!half) return b.getBlock() instanceof SlabBlock && b.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
            return b.isAir() && wall(level, p.set(x, y - 1, z));
        }

        /** The edge of a step, where feet have been: the same pile, trodden dark. */
        private void nosing(QuadEmitter out, int dx, int dz, float up, float h) {
            int rx = -dz, rz = dx;
            for (int v = 0; v < 4; v++) {
                float s = v >= 2 ? .5f : -.5f, o = v == 0 || v == 3 ? .5f : .5f - 2 / 16f, x = .5f + rx * s + dx * o, z = .5f + rz * s + dz * o;
                out.pos(v, x, up, z);
                out.normal(v, 0, 1, 0);
                out.uv(v, x, z);
                out.color(v, rgb(.60f, .57f, .52f));
            }
            done(out, plain.particleMaterial(), h);
        }

        /** The join along the block's north or west side: half of its picture is drawn by the block on each side of it. */
        private void seam(QuadEmitter out, BlockAndTintGetter level, BlockPos.MutableBlockPos p, BlockPos pos, BlockState state, Direction d, float up, float h) {
            int X = pos.getX(), Y = pos.getY(), Z = pos.getZ();
            BlockState beside = level.getBlockState(p.setWithOffset(pos, d));
            if (beside != state || wall(level, p.move(Direction.UP))) return;
            int c = kind.slabs ? 4 : (int) (roll(X, Y, Z, 151) * 4);
            strip(out, d.getStepX(), d.getStepZ(), .5f + 3 / 16f, .5f - 3 / 16f, up + .0004f, c, .3125f, .6875f, kind.slabs ? .8f : .16f + .30f * cloud(X, Y * 3, Z, 5, 157), h);
            if (kind.slabs || roll(X, Y, Z, 152) * LIFTED >= 1) return;
            // the edge has come up: a low arch of carpet, with the dark under it
            float high = (.55f + .75f * roll(X, Y, Z, 153)) / 16, deep = (1.6f + 1.6f * roll(X, Y, Z, 154)) / 16, from = .06f + .2f * roll(X, Y, Z, 155), to = .72f + .22f * roll(X, Y, Z, 156);
            int dx = d.getStepX(), dz = d.getStepZ(), rx = -dz, rz = dx, parts = 6;
            for (int i = 0; i < parts; i++) {
                float s0 = from + (to - from) * i / parts, s1 = from + (to - from) * (i + 1) / parts;
                float y0 = high * (float) Math.sin(Math.PI * i / parts), y1 = high * (float) Math.sin(Math.PI * (i + 1) / parts);
                float[][] flap = {{s0, .5f, y0}, {s0, .5f - deep, 0}, {s1, .5f - deep, 0}, {s1, .5f, y1}}, gap = {{s1, .5f, y1}, {s1, .5f, 0}, {s0, .5f, 0}, {s0, .5f, y0}};
                for (int side = 0; side < 2; side++) {
                    for (int v = 0; v < 4; v++) {
                        float[] q = (side == 0 ? flap : gap)[v];
                        float x = .5f + rx * (q[0] - .5f) + dx * q[1], z = .5f + rz * (q[0] - .5f) + dz * q[1];
                        out.pos(v, x, h + .003f + q[2], z);
                        out.normal(v, side == 0 ? 0 : dx, side == 0 ? 1 : 0, side == 0 ? 0 : dz);
                        out.uv(v, Math.clamp(x, 0, 1), Math.clamp(z, 0, 1));
                        float k = side == 0 ? .90f + .10f * q[2] / high : .36f;
                        out.color(v, rgb(k, k * .98f, k * .94f));
                    }
                    out.materialBake(plain.particleMaterial(), MutableQuadView.BAKE_NORMALIZED);
                    out.emit();
                }
            }
        }

        /** How worn it is at a corner between four blocks: 1 in the middle of a hall or a doorway, 0 by the walls and in open rooms. */
        private static float path(BlockAndTintGetter level, BlockPos.MutableBlockPos p, int cx, int y, int cz) {
            int w = clear(level, p, cx, y, cz, -1, 0), e = clear(level, p, cx, y, cz, 1, 0), n = clear(level, p, cx, y, cz, 0, -1), s = clear(level, p, cx, y, cz, 0, 1);
            return Math.max(lane(w, e, n + s), lane(n, s, w + e));
        }

        private static float lane(int a, int b, int run) { return a + b > 4 || a == 0 || b == 0 || run < 5 ? 0 : 1 - .8f * Math.abs(a - b) / (a + b); }

        /** How many blocks are open from a corner one way, looking at both of the rows that meet in it, up to four. */
        private static int clear(BlockAndTintGetter level, BlockPos.MutableBlockPos p, int cx, int y, int cz, int dx, int dz) {
            for (int k = 0; k < 4; k++)
                for (int side = -1; side <= 0; side++)
                    if (wall(level, dx != 0 ? p.set(cx + (dx > 0 ? k : -1 - k), y, cz + side) : p.set(cx + side, y, cz + (dz > 0 ? k : -1 - k)))) return k;
            return 4;
        }

        /** Some walls let the wet in: how much more of it there is at a corner that touches one. */
        private static float seep(BlockAndTintGetter level, BlockPos.MutableBlockPos p, int cx, int y, int cz) {
            float bad = cloud(cx, y * 3, cz, 9, 161) - .60f;
            if (bad <= 0) return 0;
            for (int i = 0; i < 4; i++) if (wall(level, p.set(cx - (i & 1), y, cz - (i >> 1)))) return Math.min(.16f, bad * 1.1f);
            return 0;
        }

        private float wet(int X, int Y, int Z, float x, float z, float[] seep) {
            return damp(X + x, Y, Z + z) + mix(seep, x, z) - WET - (1 - kind.damp) * .10f;
        }

        private static float mix(float[] c, float x, float z) { return (c[0] * (1 - x) + c[1] * x) * (1 - z) + (c[2] * (1 - x) + c[3] * x) * z; }

        private int tint(int X, int Y, int Z, float x, float z, float[] worn, float[] seep) {
            float soil = cloud(X + x, Y * 3, Z + z, 6.5, 171), path = mix(worn, x, z);
            float k = .81f + .09f * (1 - soil) + .17f * path;
            float r = k, g = k * (1 - .02f * soil), b = k * (1 - .07f * soil + .05f * path);
            if (kind.damp > 0) {
                float v = wet(X, Y, Z, x, z, seep);
                float in = smooth(v / .030f), line = Math.max(0, 1 - Math.abs(v - .004f) / .016f), old = v < 0 ? Math.max(0, 1 + v / .035f) : 0;
                r *= 1 - .30f * in - .16f * line - .05f * old; g *= 1 - .335f * in - .20f * line - .07f * old; b *= 1 - .37f * in - .30f * line - .13f * old;
            }
            return rgb(r, g, b);
        }

        private static float smooth(float t) { t = Math.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

        private static int rgb(float r, float g, float b) {
            return 0xFF000000 | Math.clamp(Math.round(r * 255), 0, 255) << 16 | Math.clamp(Math.round(g * 255), 0, 255) << 8 | Math.clamp(Math.round(b * 255), 0, 255);
        }
    }
}
