package net.lal.backrooms.level1.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.halls.Garden;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;

/** What the Garden does to somebody, as it's seen: vines at the edges, leaves on them, and what's left standing. */
public final class GardenClient {
    private GardenClient() {}

    private static final ModelLayerLocation SPROUTS = new ModelLayerLocation(id("garden_sprouts"), "main"), SLIM = new ModelLayerLocation(id("garden_sprouts_slim"), "main");
    private static final Identifier VINES = id("textures/gui/garden_vines.png");
    private static float shown;

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }
    private static Identifier leaves(int k) { return id("textures/entity/garden/sprouts_" + k + ".png"); }

    static void init() {
        ModelLayerRegistry.registerModelLayer(SPROUTS, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(.34f), false), 64, 64));
        ModelLayerRegistry.registerModelLayer(SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(.34f), true), 64, 64));
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, r, helper, ctx) -> {
            if (r instanceof AvatarRenderer<?> a) helper.register(new Leaves(a, new PlayerModel(ctx.bakeLayer(SPROUTS), false), new PlayerModel(ctx.bakeLayer(SLIM), true)));
        });
        net.lal.backrooms.client.Renderers.blockEntity(Garden.WHO, Rooted::new);
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, id("garden_vines"), (g, delta) -> {
            if (shown <= .01f || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
            int w = g.guiWidth(), h = g.guiHeight(), out = (int) ((1 - shown) * w * .16f);                    // they come in from outside
            g.blit(RenderPipelines.GUI_TEXTURED, VINES, -out, -out * h / w, 0, 0, w + 2 * out, h + 2 * out * h / w, w + 2 * out, h + 2 * out * h / w, ARGB.white(Math.min(1, shown * 1.4f)));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            float v = mc.player == null || mc.player.isSpectator() ? 0 : Garden.shown(mc.player);
            shown = Mth.approach(shown, v < Garden.VINES ? 0 : .2f + .8f * (float) ((v - Garden.VINES) / (1 - Garden.VINES)), .02f);
            if (mc.player != null && v >= Garden.NO_RUNNING && mc.player.isSprinting()) mc.player.setSprinting(false);
        });
    }

    /** Test hook: how far in the vines are. */
    public static float vines() { return shown; }

    private static final class Leaves extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PlayerModel wide, slim;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Leaves(LivingEntityRenderer r, PlayerModel wide, PlayerModel slim) { super((RenderLayerParent<AvatarRenderState, PlayerModel>) (RenderLayerParent) r); this.wide = wide; this.slim = slim; }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
            Minecraft mc = Minecraft.getInstance();
            if (s.isInvisible || mc.level == null || !(mc.level.getEntity(s.id) instanceof net.minecraft.world.entity.player.Player p)) return;
            float v = Garden.shown(p);
            if (v < Garden.LEAVES) return;
            out.submitModel(s.skin != null && s.skin.model() == PlayerModelType.SLIM ? slim : wide, s, pose, RenderTypes.entityCutout(leaves(v < .8f ? 0 : v < .9f ? 1 : 2)), light, OverlayTexture.NO_OVERLAY, s.outlineColor);
        }
    }

    public static final class State extends BlockEntityRenderState {
        final AvatarRenderState as = new AvatarRenderState();
        PlayerSkinRenderCache.RenderInfo skin;
        float turn;
    }

    /** Somebody's shape, in their own skin gone green, and leaves. */
    private static final class Rooted implements BlockEntityRenderer<Garden.Who, State> {
        private final PlayerModel wide, slim, leavesWide, leavesSlim;
        private final PlayerSkinRenderCache skins;

        Rooted(BlockEntityRendererProvider.Context c) {
            wide = new PlayerModel(c.bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
            leavesWide = new PlayerModel(c.bakeLayer(SPROUTS), false);
            leavesSlim = new PlayerModel(c.bakeLayer(SLIM), true);
            skins = c.playerSkinRenderCache();
        }

        @Override
        public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(Garden.Who w, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(w, s, crumble);
            s.skin = w.of() == null ? null : skins.getOrDefault(w.of());
            s.turn = w.getBlockState().getValue(HallBlocks.FACING).toYRot();
        }

        @Override
        public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
            if (s.skin == null) return;
            boolean thin = s.skin.playerSkin().model() == PlayerModelType.SLIM;
            s.as.skin = s.skin.playerSkin();
            s.as.xRot = 14;                                                                                    // (looking down, at where their feet were)
            ps.pushPose();
            ps.translate(.5, 1.5, .5);
            ps.rotateDegrees(Axis.YP, 180 - s.turn);
            ps.scale(-1, -1, 1);
            out.submitModel(thin ? slim : wide, s.as, ps, s.skin.renderType(), s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFF7E9C58, null, 0);
            out.submitModel(thin ? leavesSlim : leavesWide, s.as, ps, RenderTypes.entityCutout(leaves(2)), s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            ps.popPose();
        }
    }
}
