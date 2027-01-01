package net.lal.backrooms.client;

import java.util.List;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.DoorFrameBlock;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How Level 0's papered walls are drawn, over their ordinary models. Three things a repeating block can't do for itself:
 * <ul>
 *   <li>the paper has yellowed and darkened in big soft clouds that run on from block to block;</li>
 *   <li>here and there a block of wall has a mark of its own: a water run, a tide ring, mildew, a rubbed patch, or a
 *       strip whose edge has come away and curls out;</li>
 *   <li>the crown molding is a real one. It stands out from the wall, runs on along it, turns the corners in a mitre and
 *       is capped where it stops. It is only drawn: the blocks are what they always were, so old worlds have it too;</li>
 *   <li>and so is the baseboard: a moulded top, a flat face, and a quarter-round along the floor. It stops at door casings.</li>
 * </ul>
 */
public final class OldPaper {
    private OldPaper() {}

    /** The molding's section, in sixteenths: out from the wall, and up the block. From the ceiling down to the wall. */
    private static final float[][] SECTION = {{2.7f, 16}, {2.7f, 15.45f}, {2.4f, 15.3f}, {2.2f, 14.75f}, {1.75f, 14.2f}, {1.1f, 13.8f}, {1.25f, 13.45f}, {1.05f, 13.1f}, {0, 12.95f}};
    /** The baseboard's: from the wall over its moulded top, down the face, and out over the quarter-round to the floor. */
    private static final float[][] BOARD = {{0, 2.95f}, {.38f, 2.86f}, {.5f, 2.62f}, {.42f, 2.42f}, {.62f, 2.22f}, {.8f, 1.95f}, {.8f, .62f}, {1.06f, .56f}, {1.25f, .36f}, {1.32f, 0}};
    /** Where each point of a section is down its picture, 0 to 1. */
    private static final float[] DOWN = down(SECTION), BOARD_DOWN = down(BOARD);

    private static float[] down(float[][] section) {
        float[] out = new float[section.length];
        float at = 0;
        for (int i = 1; i < section.length; i++) out[i] = at += Math.hypot(section[i][0] - section[i - 1][0], section[i][1] - section[i - 1][1]);
        for (int i = 1; i < out.length; i++) out[i] /= at;
        return out;
    }

    /** The cream paper of The Photo has no molding in the photograph, and none here. */
    private static final int BARE = 15;

    /** The paper with a stain in its print: only about half its blocks show it, some of them the other way round, so that it isn't the same stain all along a wall. */
    private static final int STAINED = 9;

    public static void init() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, ctx) -> {
            BlockState s = ctx.state();
            Block b = s.getBlock();
            int paper = BackroomsMod.WALLPAPERS.indexOf(b), crown = BackroomsMod.CROWNS.indexOf(b);
            boolean board = BackroomsMod.BASEBOARDS.contains(b), frame = b instanceof DoorFrameBlock;
            if (paper < 0 && crown < 0 && !board && !frame) return model;
            var bake = ctx.baker().materials();
            return new Wall(model, bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_molding")), () -> "level0 molding"),
                    bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_skirting")), () -> "level0 skirting"),
                    bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_paper_marks")), () -> "level0 paper marks"), paper >= 0 && paper != BARE,
                    paper == STAINED || crown == STAINED ? bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0_wallpaper")), () -> "level0 plain paper") : null);
        }));
    }

    /** Whether a block has the molding along its top. */
    static boolean crowned(BlockState s) {
        if (s.getBlock() instanceof DoorFrameBlock f) return f.paper != BARE && s.getValue(DoorFrameBlock.TRIM) == DoorFrameBlock.Trim.CROWN;
        int i = BackroomsMod.CROWNS.indexOf(s.getBlock());
        return i >= 0 && i != BARE;
    }

    /** Whether a crowned block has it on this side: a door frame only has it on the two faces of the wall, not in the doorway. */
    private static boolean on(BlockState s, Direction side) {
        return crowned(s) && !(s.getBlock() instanceof DoorFrameBlock && s.getValue(DoorFrameBlock.FACING).getAxis() == side.getAxis());
    }

    /** Whether a block has a baseboard along its foot. The Photo's cream paper keeps its own thin rail, as in the photograph. */
    static boolean boarded(BlockState s) {
        if (s.getBlock() instanceof DoorFrameBlock f) return f.paper != BARE && s.getValue(DoorFrameBlock.TRIM) == DoorFrameBlock.Trim.BASEBOARD;
        int i = BackroomsMod.BASEBOARDS.indexOf(s.getBlock());
        return i >= 0 && i != BARE;
    }

    /** ... on this side: a door frame has none in the doorway. */
    private static boolean boardOn(BlockState s, Direction side) {
        return boarded(s) && !(s.getBlock() instanceof DoorFrameBlock && s.getValue(DoorFrameBlock.FACING) == side);
    }

    /** What colour each paper is on the whole, in the order of WALLPAPERS (the averages of their pictures), and the paint's own. */
    private static final int[] PAPER = {0xD2BD64, 0xC0B571, 0xC0B272, 0xC3B676, 0xC8BC7C, 0xBAAD67, 0xB5A865, 0xBBAB64, 0xB7AC66, 0xC8B15D, 0xA1A553, 0xDFD4B6, 0xD8C48E, 0xBCBEBD, 0x406747, 0xF0EDB9};
    private static final int PAINT = 0xDDD4B9;
    /** How far the paint on the molding and the boards goes towards the paper's colour [BRIEF 28 Dec: they were too bright, and didn't blend in to the walls]. */
    private static final float BLEND = .72f;
    private static final float[][] TINT = new float[PAPER.length][3];

    static {
        for (int i = 0; i < PAPER.length; i++) for (int c = 0; c < 3; c++) TINT[i][c] = Math.min(1, 1 - BLEND + BLEND * (PAPER[i] >> 16 - 8 * c & 255) / (PAINT >> 16 - 8 * c & 255));
    }

    private static float[] tint(BlockState s, boolean board) {
        int i = s.getBlock() instanceof DoorFrameBlock f ? f.paper : Math.max(BackroomsMod.BASEBOARDS.indexOf(s.getBlock()), BackroomsMod.CROWNS.indexOf(s.getBlock()));
        return i < 0 || board && dark(s) ? new float[]{1, 1, 1} : TINT[i];
    }

    /** The manor's and the waiting rooms' papers have dark wood boards. */
    private static boolean dark(BlockState s) {
        int i = s.getBlock() instanceof DoorFrameBlock f ? f.paper : BackroomsMod.BASEBOARDS.indexOf(s.getBlock());
        return i == 12 || i == 13;
    }

    /** A smooth random field over the world, 0 to 1, with clouds about {@code size} blocks across. */
    static float cloud(double x, double y, double z, double size, int seed) {
        x /= size; y /= size; z /= size;
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        float fx = ease((float) (x - x0)), fy = ease((float) (y - y0)), fz = ease((float) (z - z0)), sum = 0;
        for (int i = 0; i < 8; i++)
            sum += roll(x0 + (i & 1), y0 + (i >> 1 & 1), z0 + (i >> 2), seed) * ((i & 1) == 1 ? fx : 1 - fx) * ((i >> 1 & 1) == 1 ? fy : 1 - fy) * (i >> 2 == 1 ? fz : 1 - fz);
        return sum;
    }

    private static float ease(float t) { return t * t * (3 - 2 * t); }

    static float roll(int x, int y, int z, int seed) {
        long h = x * 341873128712L ^ z * 132897987541L ^ y * 42317861L ^ seed * 0x9E3779B97F4A7C15L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 40) / (float) (1 << 24);
    }

    private static int rgb(float r, float g, float b) {
        return 0xFF000000 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float f) { return Math.max(0, Math.min(255, Math.round(f * 255))); }

    private record Wall(BlockStateModel plain, Material.Baked molding, Material.Baked skirting, Material.Baked marks, boolean marked, Material.Baked unstained) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> out) { plain.collectParts(random, out); }

        @Override
        public Material.Baked particleMaterial() { return plain.particleMaterial(); }

        @Override
        public int materialFlags() { return plain.materialFlags() | (marked ? 1 : 0); }

        /** It depends on where it is, so nothing may be reused from one place to another. */
        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) { return null; }

        @Override
        public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cull) {
            if (!(state.getBlock() instanceof DoorFrameBlock)) {                                         // most of a wall is inside it, and nobody sees that
                boolean seen = false;
                for (Direction d : Direction.values()) if (!cull.test(d)) { seen = true; break; }
                if (!seen) return;
            }
            int[] age = new int[8];                                                                     // how the paper has yellowed at the block's eight corners
            for (int i = 0; i < 8; i++) {
                int x = pos.getX() + (i & 1), y = pos.getY() + (i >> 1 & 1), z = pos.getZ() + (i >> 2);
                float big = cloud(x, y, z, 7, 1), small = cloud(x, y * .6, z, 2.6, 2);
                float old = Math.clamp((big * .62f + small * .38f - .40f) * 2.1f, 0, 1);
                age[i] = rgb(1 - .10f * old, 1 - .15f * old, 1 - .27f * old);
            }
            var from = unstained == null ? null : plain.particleMaterial().sprite();
            out.pushTransform(q -> {
                if (from != null) {
                    float r = roll(pos.getX(), pos.getY(), pos.getZ(), 51 + q.nominalFace().ordinal());
                    var to = r < .5f ? unstained.sprite() : from;
                    for (int v = 0; v < 4; v++) {
                        float a = (q.u(v) - from.getU0()) / (from.getU1() - from.getU0()), b = (q.v(v) - from.getV0()) / (from.getV1() - from.getV0());
                        if (r > .75f) a = 1 - a;
                        q.uv(v, to.getU0() + a * (to.getU1() - to.getU0()), to.getV0() + b * (to.getV1() - to.getV0()));
                    }
                }
                for (int v = 0; v < 4; v++)
                    q.color(v, times(q.color(v), age[(q.x(v) > .5f ? 1 : 0) | (q.y(v) > .5f ? 2 : 0) | (q.z(v) > .5f ? 4 : 0)]));
                return true;
            });
            plain.emitQuads(out, level, pos, state, random, cull);
            out.popTransform();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            boolean crown = crowned(state), board = boarded(state);
            if (crown || board || marked)
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (cull.test(d)) continue;
                    if (crown) {
                        if (on(state, d) && !solid(level, p.setWithOffset(pos, d))) molding(out, level, pos, d, p, state, false);
                    } else if (board) {
                        if (boardOn(state, d) && !solid(level, p.setWithOffset(pos, d))) molding(out, level, pos, d, p, state, true);
                    } else mark(out, level, pos, d);
                }
        }

        private static int times(int a, int b) {
            return a & 0xFF000000 | (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
        }

        private static boolean solid(BlockAndTintGetter level, BlockPos at) { return level.getBlockState(at).isSolidRender(); }

        // ------------------------------------------------------------------ the crown molding and the baseboard

        private static final int PLAIN = 0, INTO = 1, ROUND = 2, STOP = 3, CASING = 4;

        private static boolean has(BlockState s, Direction side, boolean board) { return board ? boardOn(s, side) : on(s, side); }

        /** What the molding (or the board) on side d does at its end toward {@code along}. */
        private static int end(BlockAndTintGetter level, BlockPos pos, Direction d, Direction along, BlockPos.MutableBlockPos p, boolean board) {
            BlockState own = level.getBlockState(pos);
            boolean frame = own.getBlock() instanceof DoorFrameBlock;
            if (board && frame && own.getValue(DoorFrameBlock.FACING) == along) return CASING;            // up against the door's casing
            BlockState beside = level.getBlockState(p.setWithOffset(pos, along)), corner = level.getBlockState(p.move(d));
            if (corner.isSolidRender()) return has(corner, along.getOpposite(), board) ? INTO : PLAIN;    // the room's corner: it meets the other wall's
            if (has(beside, d, board)) return PLAIN;                                                      // it just runs on
            if (!beside.isSolidRender() && (board || !frame) && has(own, along, board)) return ROUND;     // round the outside of a corner
            return STOP;
        }

        private void molding(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, Direction d, BlockPos.MutableBlockPos p, BlockState own, boolean board) {
            Direction right = d.getCounterClockWise();                                                    // as you look at the wall
            float[][] section = board ? BOARD : SECTION;
            float[] down = board ? BOARD_DOWN : DOWN;
            Material.Baked picture = board ? skirting : molding;
            float v0 = board && dark(own) ? .505f : .01f, vs = board ? .485f : .98f;                      // the boards' picture: painted above, dark wood below
            int[] ends = {end(level, pos, d, right.getOpposite(), p, board), end(level, pos, d, right, p, board)};
            int[] light = {light(level, pos, d, right.getOpposite(), p, board), light(level, pos, d, right, p, board)};
            float wx = d.getStepX(), wz = d.getStepZ(), rx = right.getStepX(), rz = right.getStepZ();
            int run = right.getAxis() == Direction.Axis.X ? pos.getX() * right.getStepX() : pos.getZ() * right.getStepZ();
            float u0 = Math.floorMod(run + 7 * (d.getAxis() == Direction.Axis.X ? pos.getX() : pos.getZ()), 4) / 4f;
            float[] tint = tint(own, board);
            float[][] cloud = new float[2][];
            for (int e = 0; e < 2; e++) {
                float s = e - .5f, old = OldPaper.cloud(pos.getX() + .5 + rx * s + wx * .5, pos.getY(), pos.getZ() + .5 + rz * s + wz * .5, 5, 3);
                cloud[e] = new float[]{1 - .12f * old, 1 - .19f * old, 1 - .34f * old};
            }
            for (int i = 0; i + 1 < section.length; i++) {
                float[] a = section[i], b = section[i + 1];
                float n0 = a[1] - b[1], n1 = b[0] - a[0], len = (float) Math.hypot(n0, n1), nOut = n0 / len, nUp = n1 / len;    // the way this strip of it faces
                float shade = board ? .74f + .20f * nOut + .10f * nUp : .80f + .20f * nOut + (nUp < 0 ? .16f : -.04f) * nUp;    // lit from the room; dim where it turns down to the floor
                for (int v = 0; v < 4; v++) {
                    int e = v < 2 ? 0 : 1;
                    float[] c = v == 0 || v == 3 ? a : b;
                    corner(out, v, wx, wz, rx, rz, along(ends[e], e, c[0]), c[0], c[1]);
                    out.normal(v, wx * nOut, nUp, wz * nOut);
                    float t = e == 0 ? 0 : 1;
                    out.uv(v, u0 + (t * .998f + .001f) / 4, v0 + vs * (v == 0 || v == 3 ? down[i] : down[i + 1]));
                    out.color(v, rgb(shade * tint[0] * cloud[e][0], shade * tint[1] * cloud[e][1], shade * tint[2] * cloud[e][2]));
                    out.lightmap(v, light[e]);
                }
                finish(out, picture, d);           // (in the wall's own shade)
                for (int e = 0; e < 2; e++)
                    if (ends[e] == STOP || ends[e] == CASING) {                                                                // the sawn end, back to the wall
                        for (int v = 0; v < 4; v++) {
                            boolean top = v == 0 || v == 3, face = e == 0 ? v >= 2 : v < 2;
                            float[] c = top ? a : b;
                            corner(out, v, wx, wz, rx, rz, along(ends[e], e, 0), face ? c[0] : 0, c[1]);
                            out.normal(v, rx * (e * 2 - 1), 0, rz * (e * 2 - 1));
                            out.uv(v, u0 + (face ? .012f : .004f), v0 + vs * (top ? down[i] : down[i + 1]));
                            out.color(v, rgb(.72f * tint[0] * cloud[e][0], .72f * tint[1] * cloud[e][1], .72f * tint[2] * cloud[e][2]));
                            out.lightmap(v, light[e]);
                        }
                        finish(out, picture, d);
                    }
            }
            if (board) return;
            // its shadow on the paper under it
            Material.Baked paper = plain.particleMaterial();
            for (int v = 0; v < 4; v++) {
                int e = v < 2 ? 0 : 1;
                boolean top = v == 0 || v == 3;
                corner(out, v, wx, wz, rx, rz, ends[e] == INTO ? (e - .5f) * (1 - .06f / 16) : e - .5f, .03f, top ? 13.05f : 11.6f);
                out.normal(v, wx, 0, wz);
                out.uv(v, e, (16 - (top ? 13.05f : 11.6f)) / 16);
                float k = top ? .62f : .97f;
                out.color(v, rgb(k * cloud[e][0], k * cloud[e][1], k * cloud[e][2]));
                out.lightmap(v, light[e]);
            }
            finish(out, paper, d);
        }

        /** How far along the wall, from the middle of the block, a point standing {@code o} sixteenths out is at an end. */
        private static float along(int end, int e, float o) {
            float half = end == INTO ? .5f - o / 16 : end == ROUND ? .5f + o / 16 : end == CASING ? 13.5f / 16 - .5f : .5f;
            return e == 0 ? -half : half;
        }

        private static void corner(QuadEmitter out, int v, float wx, float wz, float rx, float rz, float along, float o, float up) {
            out.pos(v, .5f + rx * along + wx * (.5f + o / 16), up / 16, .5f + rz * along + wz * (.5f + o / 16));
        }

        /** @param shaded the side whose plain shade it takes: up for none, or the wall's own for what lies flat on it */
        private static void finish(QuadEmitter out, Material.Baked m, Direction shaded) {
            out.materialBake(m, net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView.BAKE_NORMALIZED);
            out.shadeDirectionOverride(shaded).ambientOcclusion(TriState.FALSE);
            out.emit();
        }

        /** The light at an end of a face: between the open blocks that meet there, so that it runs smoothly from one block to the next. */
        private static int light(BlockAndTintGetter level, BlockPos pos, Direction d, Direction along, BlockPos.MutableBlockPos p, boolean up) {
            int block = 0, sky = 0, n = 0;
            for (int k = 0; k < 4; k++) {
                p.setWithOffset(pos, d);
                if ((k & 1) == 1) p.move(along);
                if ((k & 2) == 2) p.move(up ? Direction.UP : Direction.DOWN);
                if (solid(level, p)) continue;
                int l = LightCoordsUtil.getLightCoords(level, p);
                block += LightCoordsUtil.smoothBlock(l);
                sky += LightCoordsUtil.smoothSky(l);
                n++;
            }
            return n == 0 ? 0 : LightCoordsUtil.smoothPack(block / n, sky / n);
        }

        // ------------------------------------------------------------------ marks and lifted edges

        /** One face of wall in about 13 has a mark on it, more where the paper is worst; one in about 45 has an edge coming away. */
        private void mark(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, Direction d) {
            float r = roll(pos.getX(), pos.getY(), pos.getZ(), 11 + d.get2DDataValue());
            float bad = OldPaper.cloud(pos.getX(), pos.getY(), pos.getZ(), 7, 1);
            float wx = d.getStepX(), wz = d.getStepZ();
            Direction right = d.getCounterClockWise();
            float rx = right.getStepX(), rz = right.getStepZ();
            if (r < .035f + .13f * Math.max(0, bad - .42f)) {
                int kind = (int) (roll(pos.getX(), pos.getY(), pos.getZ(), 21 + d.get2DDataValue()) * 8);
                boolean flip = kind != 7 && roll(pos.getX(), pos.getY(), pos.getZ(), 31) < .5f;
                for (int v = 0; v < 4; v++) {
                    boolean top = v == 0 || v == 3, end = v >= 2;
                    corner(out, v, wx, wz, rx, rz, end ? .5f : -.5f, .02f, top ? 16 : 0);
                    out.normal(v, wx, 0, wz);
                    out.uv(v, (kind % 4 + (end != flip ? .995f : .005f)) / 4, (kind / 4 + (top ? .005f : .995f)) / 2);
                    out.color(v, -1);
                }
                out.materialBake(marks, net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView.BAKE_NORMALIZED);
                out.cullFace(d);
                out.emit();
            } else if (r > .978f && !solid(level, pos.relative(d).relative(right.getOpposite()))) curl(out, level, pos, d, wx, wz, rx, rz);
        }

        /** The edge of a strip, come unstuck between two heights and curling out from the wall. */
        private void curl(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, Direction d, float wx, float wz, float rx, float rz) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            int light = light(level, pos, d, d.getClockWise(), p, false);
            float low = 2 + 5 * roll(pos.getX(), pos.getY(), pos.getZ(), 41), high = low + 4 + 5 * roll(pos.getX(), pos.getY(), pos.getZ(), 42);
            float mid = (low + high) / 2, wide = 1.6f + 1.8f * roll(pos.getX(), pos.getY(), pos.getZ(), 43);
            Material.Baked paper = plain.particleMaterial();
            float[] ys = {low, low + (mid - low) * .45f, mid, high - (high - mid) * .45f, high}, amount = {0, .72f, 1, .72f, 0};
            for (int i = 0; i < 4; i++) {
                // the bare wall it came off
                float a = -.5f, w0 = wide * amount[i] / 16, w1 = wide * amount[i + 1] / 16;
                quad(out, d, wx, wz, rx, rz, new float[][]{{a, .025f, ys[i + 1]}, {a, .025f, ys[i]}, {a + w0, .025f, ys[i]}, {a + w1, .025f, ys[i + 1]}}, paper, light, .50f, .42f, .33f);
                // the flap: held along the inside of the curl, standing out from the wall at its edge. Its face, and its pale back
                float[][] f = {{a + w1 * .25f, .1f + 1.15f * amount[i + 1], ys[i + 1]}, {a + w0 * .25f, .1f + 1.15f * amount[i], ys[i]}, {a + w0, .035f, ys[i]}, {a + w1, .035f, ys[i + 1]}};
                quad(out, d, wx, wz, rx, rz, f, paper, light, 1, .97f, .90f);
                quad(out, d, wx, wz, rx, rz, new float[][]{f[3], f[2], f[1], f[0]}, paper, light, .93f, .90f, .84f);
            }
        }

        private static void quad(QuadEmitter out, Direction d, float wx, float wz, float rx, float rz, float[][] at, Material.Baked m, int light, float r, float g, float b) {
            for (int v = 0; v < 4; v++) {
                corner(out, v, wx, wz, rx, rz, at[v][0], at[v][1], at[v][2]);
                out.normal(v, wx, 0, wz);
                out.uv(v, Math.clamp(at[v][0] + .5f, 0, 1), 1 - at[v][2] / 16);
                out.color(v, rgb(r, g, b));
                out.lightmap(v, light);
            }
            finish(out, m, d);
        }
    }
}
