package net.lal.backrooms.clock.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.lal.backrooms.clock.ClockBlocks;
import net.lal.backrooms.clock.ClockBlocks.CrackBlock;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownBurrow;
import net.lal.backrooms.clock.TownWorks.Wheel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * A tear in the air [ANSWER 30 Dec: "a tall, glassy tear that you can see the town through"]: a jagged pane of somewhere else, that keeps its place
 * as you walk past it like a view through a window does, with bright edges and splinters hanging round it. And the wheels on the tunnels' walls.
 */
public final class Tear implements BlockEntityRenderer<ClockBlocks.Drawn, Tear.State> {
    /** What's on the other side (tools/make_tear.py: each picture is squeezed towards its edges, so that it goes all the way round to the side). */
    static final Identifier TOWN = TownMachines.tex("tear_town"), DEN = TownMachines.tex("tear_den"), HOME = TownMachines.tex("tear_home"), LIGHT = TownMachines.tex("tear_light");
    private static final int FULL = 0xF000F0, ROWS = 26;
    /** How quickly the view goes to the side: the same number as in the script. */
    private static final float WIDE = .7f;

    static void init() {
        net.lal.backrooms.client.Renderers.blockEntity(ClockBlocks.TEAR, c -> new Tear());
        net.lal.backrooms.client.Renderers.blockEntity(ClockBlocks.GEAR, c -> new Wheels());
        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {                               // the ground comes with the blocks but not with what hangs on them
            var all = chunk.getSections();
            for (int i = 0; i < all.length; i++) {
                if (all[i].hasOnlyAir() || !all[i].maybeHas(Tear::drawn)) continue;
                int y0 = chunk.getSectionYFromSectionIndex(i) << 4, x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) if (drawn(all[i].getBlockState(x, y, z))) chunk.getBlockEntity(new BlockPos(x0 + x, y0 + y, z0 + z), net.minecraft.world.level.chunk.LevelChunk.EntityCreationType.IMMEDIATE);
            }
        });
    }

    private static boolean drawn(BlockState s) { return s.is(ClockBlocks.CLOCK_CRACK) || s.getBlock() instanceof TownBurrow.Gear; }

    public static class State extends BlockEntityRenderState {
        int tile = 1, seed;
        boolean alongX;
        float time, open;
        Vec3 eye = Vec3.ZERO;
        Identifier view = TOWN;
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(ClockBlocks.Drawn b, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(b, s, crumble);
        BlockState q = b.getBlockState();
        if (b.getLevel() == null || !q.is(ClockBlocks.CLOCK_CRACK)) { s.tile = 1; return; }
        long now = b.getLevel().getGameTime();
        if (b.since < 0) b.since = now;
        s.tile = q.getValue(CrackBlock.TILE);
        s.alongX = q.getValue(CrackBlock.AXIS) == Direction.Axis.X;
        s.time = now % 240000 + pt;
        float o = Math.min(1, (now - b.since + pt) / (s.tile == 0 ? 26 : 12));
        s.open = 1 - (1 - o) * (1 - o) * (1 - o);
        BlockPos p = b.getBlockPos();
        s.seed = p.getX() * 31 + p.getZ() * 17 + p.getY();
        s.eye = cam.subtract(p.getX() + .5, p.getY(), p.getZ() + .5);
        s.view = b.getLevel().dimension() != ClockDimension.KEY ? TOWN : s.tile == 0 ? HOME : DEN;
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }
    @Override
    public int getViewDistance() { return 96; }

    private static float rnd(int a, int b) { return Mth.frac(Mth.sin(a * 12.9898f + b * 78.233f) * 43758.547f); }

    /** How far it reaches to one side at a height (0 its foot, 1 its top). */
    private static float reach(boolean great, int row, int side, int seed, float open) {
        float t = row / (float) ROWS;
        if (row == 0 || row == ROWS) return 0;
        if (great) return Math.min(2.5f, (2.25f * (float) Math.pow(1 - Math.pow(Math.abs(t * 2 - 1), 3.2), .5) + rnd(row, side) * .42f) * open);
        return (.72f * (float) Math.pow(Math.sin(Math.PI * Math.pow(t, .82)), .75) * (.72f + rnd(row + seed, side) * .42f) + (row % 5 == side + 2 ? .1f : 0)) * open;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.tile != 0 && s.tile != 9 || s.open < .02f) return;
        boolean great = s.tile == 0;
        float tall = great ? 5 : 3.05f, foot = great ? 0 : .04f;
        pose.pushPose();
        pose.translate(.5f, foot + tall * (1 - s.open) / 2 * .4f, .5f);
        if (!s.alongX) pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-90)));       // local x runs along it
        float ex = (float) (s.alongX ? s.eye.x : s.eye.z), en = (float) (s.alongX ? s.eye.z : -s.eye.x), ey = (float) s.eye.y - foot;
        float from = en >= 0 ? 1 : -1, far = Math.max(.12f, Math.abs(en));
        float grow = .6f + .4f * s.open;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.view), (p, vc) -> {
            Matrix4f m = p.pose();
            for (int i = 0; i < ROWS; i++) {
                float y0 = tall * grow * i / ROWS, y1 = tall * grow * (i + 1) / ROWS;
                float l0 = -reach(great, i, 0, s.seed, s.open), l1 = -reach(great, i + 1, 0, s.seed, s.open), r0 = reach(great, i, 1, s.seed, s.open), r1 = reach(great, i + 1, 1, s.seed, s.open);
                int cuts = great ? 10 : 4;
                for (int k = 0; k < cuts; k++) {
                    float a = k / (float) cuts, b = (k + 1) / (float) cuts;
                    pane(vc, m, Mth.lerp(a, l0, r0), y0, Mth.lerp(b, l0, r0), y0, Mth.lerp(b, l1, r1), y1, Mth.lerp(a, l1, r1), y1, 0, from, ex, ey, far, s.time, 0, 0xFFFFFFFF);
                }
            }
            // splinters: they show a bit of the same place, not quite in line
            for (int i = 0; i < (great ? 16 : 9); i++) {
                int side = i % 2 == 0 ? 1 : -1;
                float t = .08f + .84f * rnd(i, 5), at = side * (reach(great, Math.round(t * ROWS), side > 0 ? 1 : 0, s.seed, 1) + (great ? -.35f : .12f) + rnd(i, 6) * .3f) * s.open, y = t * tall + Mth.sin(s.time * .03f + i * 2) * .05f, z = (rnd(i, 7) - .5f) * .5f;
                float w = .03f + rnd(i, 8) * .07f, h = .07f + rnd(i, 9) * .17f, lean = (rnd(i, 10) - .5f) * .12f;
                pane(vc, m, at - w, y - h * .3f, at + w * .4f, y - h, at + w + lean, y + h * .4f, at + lean, y + h, z, from, ex, ey, far, s.time, .06f + rnd(i, 11) * .12f, 0xFFEFEAFF);
            }
        });
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(LIGHT), (p, vc) -> {
            Matrix4f m = p.pose();
            float beat = .82f + .18f * Mth.sin(s.time * .09f);
            for (int side = 0; side < 2; side++) for (int i = 0; i < ROWS; i++) {
                float g = side == 0 ? -1 : 1, y0 = tall * grow * i / ROWS, y1 = tall * grow * (i + 1) / ROWS, a = g * reach(great, i, side, s.seed, s.open), b = g * reach(great, i + 1, side, s.seed, s.open);
                float edge = great ? .05f : .035f, wide = great ? .34f : .22f;
                for (int e = -1; e <= 1; e += 2) {
                    strip(vc, m, a - g * edge, y0, a + g * edge * .4f, y0, b + g * edge * .4f, y1, b - g * edge, y1, e * .02f, 0xFFF6F2FF, .02f, .06f);                         // the edge itself
                    strip(vc, m, a, y0, a + g * wide, y0, b + g * wide, y1, b, y1, e * .018f, alpha(0xB9A8FF, .55f * beat), .1f, .98f);                                       // and the light that comes off it
                    strip(vc, m, a, y0, a - g * wide * .7f, y0, b - g * wide * .7f, y1, b, y1, e * .022f, alpha(0xD8E6FF, .4f * beat), .1f, .98f);
                }
            }
            // glass: a sheen that slides over it
            float slide = Mth.frac(s.time / 170f) * 2.4f - .7f;
            for (int i = 1; i < ROWS - 1; i++) {
                float y0 = tall * grow * i / ROWS, y1 = tall * grow * (i + 1) / ROWS, w = great ? .5f : .16f, reach = great ? 4.4f : 1.3f;
                float c0 = (slide - i / (float) ROWS * .6f) * reach - reach * .2f, c1 = (slide - (i + 1) / (float) ROWS * .6f) * reach - reach * .2f;
                float l0 = -reach(great, i, 0, s.seed, s.open), l1 = -reach(great, i + 1, 0, s.seed, s.open), r0 = reach(great, i, 1, s.seed, s.open), r1 = reach(great, i + 1, 1, s.seed, s.open);
                float a0 = Mth.clamp(c0 - w, l0, r0), b0 = Mth.clamp(c0 + w, l0, r0), a1 = Mth.clamp(c1 - w, l1, r1), b1 = Mth.clamp(c1 + w, l1, r1);
                if (b0 - a0 > .02f && b1 - a1 > .02f) for (int e = -1; e <= 1; e += 2) strip(vc, m, a0, y0, b0, y0, b1, y1, a1, y1, e * .026f, alpha(0xFFFFFF, .22f), .3f, .3f);
            }
        });
        pose.popPose();
    }

    private static int alpha(int c, float a) { return Math.round(a * 255) << 24 | c; }

    /** Four corners of the pane, seen from both sides; each shows what is straight through it from where you stand. */
    private static void pane(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float z, float from, float ex, float ey, float far, float time, float off, int c) {
        float[] x = {x0, x1, x2, x3}, y = {y0, y1, y2, y3};
        for (int e = 0; e < 2; e++) for (int i = 0; i < 4; i++) {
            int k = e == 0 ? i : 3 - i;
            float a = (x[k] - ex) / far * from + off + Mth.sin(time * .05f + y[k] * 3.1f) * .012f, b = (y[k] - ey) / far + off * .5f + Mth.cos(time * .04f + x[k] * 4.3f) * .012f;
            put(vc, m, x[k], y[k], z + (e == 0 ? .004f : -.004f), c, .5f + .49f * squeeze(a), .5f - .49f * squeeze(b));
        }
    }

    private static float squeeze(float a) { a *= WIDE; return a / Mth.sqrt(1 + a * a); }

    private static void strip(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float z, int c, float u0, float u1) {
        boolean turn = (x1 - x0 >= 0) == z > 0;
        if (turn) { put(vc, m, x0, y0, z, c, u0, .1f); put(vc, m, x1, y1, z, c, u1, .1f); put(vc, m, x2, y2, z, c, u1, .9f); put(vc, m, x3, y3, z, c, u0, .9f); }
        else { put(vc, m, x3, y3, z, c, u0, .9f); put(vc, m, x2, y2, z, c, u1, .9f); put(vc, m, x1, y1, z, c, u1, .1f); put(vc, m, x0, y0, z, c, u0, .1f); }
    }

    private static void put(VertexConsumer vc, Matrix4f m, float x, float y, float z, int c, float u, float v) {
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, c, u, v, OverlayTexture.NO_OVERLAY, FULL, 0, 1, 0);
    }

    /** The wheels on the walls of the deep tunnels: the same gears as in the Works, by the same clock. */
    static final class Wheels implements BlockEntityRenderer<ClockBlocks.Drawn, Wheels.Turn> {
        private static final float[] BIG = {.55f, 1.45f, 2.6f, 3.6f};

        static class Turn extends BlockEntityRenderState { int size = -1; Direction face = Direction.NORTH; double time; boolean back; }

        @Override
        public Turn createRenderState() { return new Turn(); }

        @Override
        public void extractRenderState(ClockBlocks.Drawn b, Turn s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(b, s, crumble);
            BlockState q = b.getBlockState();
            if (!(q.getBlock() instanceof TownBurrow.Gear)) { s.size = -1; return; }
            s.size = q.getValue(TownBurrow.Gear.SIZE);
            s.face = q.getValue(BlockStateProperties.HORIZONTAL_FACING);
            s.time = b.getLevel() != null && b.getLevel().dimension() == ClockDimension.KEY ? TownMachines.time(pt) : b.getLevel() == null ? 0 : (b.getLevel().getGameTime() + pt) / 3;
            s.back = (b.getBlockPos().getX() + b.getBlockPos().getZ() & 1) == 0;
        }

        @Override
        public boolean shouldRenderOffScreen() { return true; }
        @Override
        public int getViewDistance() { return 72; }

        @Override
        public void submit(Turn s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
            if (s.size < 0) return;
            float root = BIG[s.size], tip = root * 1.17f, thick = .16f + root * .05f;
            Wheel w = new Wheel(0, 0, 0, 0, false, root, tip, s.size == 0 ? 9 : 10 + s.size * 5, .5f, (s.back ? -1 : 1) * (30f + 40 * root), thick, false);
            pose.pushPose();
            pose.translate(.5f - s.face.getStepX() * (.42f - thick), .5f, .5f - s.face.getStepZ() * (.42f - thick));
            if (s.face.getAxis() == Direction.Axis.X) pose.mulPose(new Matrix4f().rotationY((float) Math.PI / 2));
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(TownMachines.tex("metal")), (p, vc) -> TownMachines.gear(vc, p.pose(), w, w.angle(s.time)));
            pose.popPose();
        }
    }
}
