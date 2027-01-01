package net.lal.backrooms.level1.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.level1.halls.Crates;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What's in an open crate, lying in the straw. */
public class CrateRenderer implements BlockEntityRenderer<Crates.Inside, CrateRenderer.State> {
    private static final int MOST = 9;
    private final ItemModelResolver models;

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState[] item = new ItemStackRenderState[MOST];
        int n, size, seed;
        float turn;

        State() { for (int i = 0; i < MOST; i++) item[i] = new ItemStackRenderState(); }
    }

    public CrateRenderer(BlockEntityRendererProvider.Context c) { models = c.itemModelResolver(); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Crates.Inside c, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(c, s, crumble);
        s.n = 0;
        var b = c.getBlockState();
        if (!b.getValue(HallBlocks.OPEN)) return;
        s.size = b.getValue(Crates.SIZE); s.turn = -b.getValue(HallBlocks.FACING).toYRot(); s.seed = c.getBlockPos().hashCode();
        for (ItemStack i : c.seen()) for (int q = 0; !i.isEmpty() && q < Math.min(3, i.getCount()) && s.n < MOST; q++) models.updateForTopItem(s.item[s.n++], i, ItemDisplayContext.FIXED, c.getLevel(), null, q);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        double w = new double[]{.5, .72, .84}[s.size], l = new double[]{.36, .56, .8}[s.size], y = new double[]{8, 11, 15}[s.size] / 16 * .6;
        for (int i = 0; i < s.n; i++) {
            java.util.Random r = new java.util.Random(s.seed * 31L + i);
            r.nextInt();
            ps.pushPose();
            ps.translate(.5, 0, .5);
            ps.rotateDegrees(Axis.YP, s.turn);
            ps.translate(((i % 3) / 2.0 - .5) * (w - .3) + r.nextDouble(-.03, .03), y + i * .012 + .02, ((i / 3 % 3) / 2.0 - .5) * (l - .26) + r.nextDouble(-.03, .03));
            ps.rotateDegrees(Axis.YP, r.nextInt(360));
            ps.rotateDegrees(Axis.XP, 90 + r.nextInt(-14, 15));
            ps.scale(.36f, .36f, .36f);
            s.item[i].submit(ps, out, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            ps.popPose();
        }
    }
}
