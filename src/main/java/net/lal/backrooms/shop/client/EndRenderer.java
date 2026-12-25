package net.lal.backrooms.shop.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.shop.EndBlocks;
import net.lal.backrooms.shop.EndNet;
import net.lal.backrooms.shop.EndProps;
import net.lal.backrooms.shop.EndShops;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The changing sign, which every player's own game draws for them (two people can stand in front of it and read different things); the countdown on the shop computer; and the cameras' eyes, that come round to you. */
public class EndRenderer implements BlockEntityRenderer<EndBlocks.Drawn, EndRenderer.State> {
    static class Piece { final MovingBlockRenderState block = new MovingBlockRenderState(); double x, y, z; }

    public static class State extends BlockEntityRenderState {
        final List<Piece> pieces = new ArrayList<>();
        final Piece eye = new Piece();
        int kind;
        float turn, angle;
        String top, time;
    }

    private final Font font;
    /** Where each camera is looking (degrees), as it was last drawn: they come round to you slowly. */
    private static final java.util.Map<BlockPos, float[]> EYES = new java.util.HashMap<>();

    public EndRenderer(BlockEntityRendererProvider.Context ctx) { font = Minecraft.getInstance().font; }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public int getViewDistance() { return 128; }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    private static void block(MovingBlockRenderState b, ClientLevel L, BlockPos at, BlockState s) {
        b.randomSeedPos = at;
        b.blockPos = at;
        b.blockState = s;
        b.biome = L.getBiome(at);
        b.cardinalLighting = L.cardinalLighting();
        b.lightEngine = L.getLightEngine();
    }

    @Override
    public void extractRenderState(EndBlocks.Drawn t, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(t, s, crumble);
        s.kind = 0;
        s.pieces.clear();
        if (!(t.getLevel() instanceof ClientLevel L)) return;
        BlockState b = t.getBlockState();
        String n = EndProps.name(b);
        Direction f = b.getValue(StudioProps.Prop.FACING);
        s.turn = 180 - f.toYRot();
        EndNet.State st = EndClient.state(t.getBlockPos());
        if (b.is(EndBlocks.SIGN)) {
            s.kind = 1;
            String w = st == null ? EndShops.SIGN : st.sign();
            Direction right = f.getCounterClockWise();
            for (int k = 0; k < w.length(); k++) {
                if (w.charAt(k) == ' ') continue;
                int fell = st == null || st.fallen() == -1 ? -9 : st.fallen() >= 0 ? st.fallen() : -2 - st.fallen();
                if (k == fell && st.fallen() < 0) continue;                                             // (somebody has it in their pocket)
                Piece p = new Piece();
                double x = EndShops.across(w, k);
                boolean small = EndShops.small(w, k), down = k == fell;
                p.x = right.getStepX() * x;
                p.z = right.getStepZ() * x;
                p.y = down ? 1 - net.lal.backrooms.shop.EndShop.H : small && w.charAt(k) == 'A' ? -.52 : small ? -.62 : -.5;
                if (down) { p.x += f.getStepX(); p.z += f.getStepZ(); }
                BlockPos at = t.getBlockPos().offset((int) Math.round(p.x), down ? 1 - net.lal.backrooms.shop.EndShop.H : 0, (int) Math.round(p.z));
                block(p.block, L, at, EndBlocks.Letter.of(w.charAt(k), f, down ? 3 : small ? 1 : st != null && k == st.crooked() ? 2 : 0));
                s.pieces.add(p);
            }
        } else if ("crt".equals(n)) {
            s.kind = 2;
            int left = st == null ? -1 : st.left();
            if (st == null) { s.top = ""; s.time = ""; }
            else if (st.phase() != EndShops.OPEN) { s.top = "STORE"; s.time = "CLOSED"; }
            else { s.top = "STORE CLOSING IN"; int q = (left + 19) / 20; s.time = String.format("%d:%02d", q / 60, q % 60); }
        } else if ("camera".equals(n)) {
            s.kind = 3;
            Vec3 c = Vec3.atCenterOf(t.getBlockPos());
            boolean near = Math.abs(cam.x - c.x) < 28 && Math.abs(cam.z - c.z) < 28;
            float want = (float) Math.toDegrees(Math.atan2(-(cam.x - c.x), cam.z - c.z)), now = (L.getGameTime() % 1_000_000) + pt;
            float[] e = EYES.computeIfAbsent(t.getBlockPos(), k -> new float[]{(k.asLong() * 31 >>> 7) % 360, now});
            float dt = Math.clamp(now - e[1], 0, 20), d = net.minecraft.util.Mth.wrapDegrees(want - e[0]);
            if (near && (st == null || st.phase() != EndShops.CLOSED)) e[0] += Math.clamp(d, -.35f * dt, .35f * dt);                 // 7 degrees a second
            e[1] = now;
            s.angle = 180 - e[0];
            block(s.eye.block, L, t.getBlockPos().below(), EndProps.get("camera_eye").defaultBlockState());
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.kind == 0) return;
        if (s.kind == 1) {
            for (Piece p : s.pieces) {
                ps.pushPose();
                ps.translate(p.x, p.y, p.z);
                out.submitMovingBlock(ps, p.block, 0);
                ps.popPose();
            }
            return;
        }
        ps.pushPose();
        ps.translate(.5, 0, .5);
        ps.rotateDegrees(Axis.YP, s.kind == 3 ? s.angle : s.turn);
        ps.translate(-.5, 0, -.5);
        if (s.kind == 3) out.submitMovingBlock(ps, s.eye.block, 0);
        else {
            ps.translate(.5, 0, 1.85 / 16);
            line(s.top, 10.6 / 16, .0062f, 0xFF7FE8A0, ps, out);
            line(s.time, 8.4 / 16, .015f, 0xFFA8FFC0, ps, out);
        }
        ps.popPose();
    }

    private void line(String t, double y, float k, int colour, PoseStack ps, SubmitNodeCollector out) {
        if (t.isEmpty()) return;
        ps.pushPose();
        ps.translate(0, y, 0);
        ps.rotateDegrees(Axis.YP, 180);
        ps.scale(k, -k, k);
        out.submitText(ps, -font.width(t) / 2f, 0, Component.literal(t).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, colour, 0, 0);
        ps.popPose();
    }
}
