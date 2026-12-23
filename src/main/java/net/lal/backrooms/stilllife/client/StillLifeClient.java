package net.lal.backrooms.stilllife.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillLives;
import net.lal.backrooms.stilllife.StillNet;
import net.lal.backrooms.stilllife.StillSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;

public final class StillLifeClient {
    private StillLifeClient() {}

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    static final ModelLayerLocation OUTFIT = new ModelLayerLocation(id("still_life_outfit"), "main"), OUTFIT_SLIM = new ModelLayerLocation(id("still_life_outfit_slim"), "main");

    /** How much the room's own sound is dulled just now: 1 not at all. */
    private static float dull = 1;
    public static float dull() { return dull; }

    public static void init() {
        ModelLayerRegistry.registerModelLayer(StillLifeModel.WIDE, StillLifeModel::wide);
        ModelLayerRegistry.registerModelLayer(StillLifeModel.SLIM, StillLifeModel::slim);
        ModelLayerRegistry.registerModelLayer(OUTFIT, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.27f), false), 64, 64));
        ModelLayerRegistry.registerModelLayer(OUTFIT_SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.27f), true), 64, 64));
        Renderers.entity(StillLives.TYPE, StillLifeRenderer::new);
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id("still_life_cloth"), Cloth.CODEC);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, r, helper, ctx) -> {
            if (r instanceof AvatarRenderer<?> a) helper.register(new Outfit(a, new PlayerModel(ctx.bakeLayer(OUTFIT), false), new PlayerModel(ctx.bakeLayer(OUTFIT_SLIM), true)));
        });
        ClientPlayNetworking.registerGlobalReceiver(StillNet.SkinData.TYPE, (m, c) -> StillTextures.got(m));
        ClientPlayNetworking.registerGlobalReceiver(StillNet.Reloaded.TYPE, (m, c) -> StillTextures.clear());
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(StillTextures::clear));
        ClientTickEvents.END_CLIENT_TICK.register(StillLifeClient::tick);
    }

    private static void tick(Minecraft mc) {
        float to = 1;
        if (mc.player != null && mc.level != null) {
            if (mc.player.tickCount % 200 == 0) StillTextures.tick();
            for (StillLifeEntity e : mc.level.getEntitiesOfClass(StillLifeEntity.class, mc.player.getBoundingBox().inflate(9), e -> !e.dead() && e.seed() != 0)) to = Math.min(to, 0.55f + 0.05f * Math.min(9, e.distanceTo(mc.player)));
        }
        dull += (to - dull) * 0.04f;
    }

    /** The shirt's colour (0) or the trousers' (1), out of the skin it was copied from. */
    public record Cloth(int part) implements ItemTintSource {
        public static final MapCodec<Cloth> CODEC = Codec.INT.fieldOf("part").xmap(Cloth::new, Cloth::part);

        @Override
        public int calculate(ItemStack s, ClientLevel level, LivingEntity e) {
            String n = s.get(StillLives.WORN_SKIN);
            StillSkin k = n == null ? null : StillTextures.skin(n);
            return k == null ? part == 0 ? 0xFF8C8C94 : 0xFF3C3E4A : k.cloth()[part];
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() { return CODEC; }
    }

    /** Somebody wearing a Still Life's clothes. */
    private static final class Outfit extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PlayerModel wide, slim;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Outfit(LivingEntityRenderer r, PlayerModel wide, PlayerModel slim) {
            super((RenderLayerParent<AvatarRenderState, PlayerModel>) (RenderLayerParent) r);
            this.wide = wide;
            this.slim = slim;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
            // (the game leaves chest items without an armour model of their own out of the state)
            ItemStack worn = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(s.id) instanceof LivingEntity who ? who.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST) : s.chestEquipment;
            if (s.isInvisible || !worn.is(StillLives.CLOTHES)) return;
            String n = worn.get(StillLives.WORN_SKIN);
            boolean thin = s.skin != null && s.skin.model() == PlayerModelType.SLIM;
            Identifier t = n == null ? null : StillTextures.worn(n, thin);
            if (t != null) out.submitModel(thin ? slim : wide, s, pose, RenderTypes.entityCutout(t), light, OverlayTexture.NO_OVERLAY, s.outlineColor);
        }
    }
}
