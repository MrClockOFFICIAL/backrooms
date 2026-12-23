package net.lal.backrooms.stilllife.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.stilllife.StillLifeConfig;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillSkin;
import net.lal.backrooms.stilllife.StillSkins;
import net.lal.backrooms.stilllife.StillTraits;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class StillLifeRenderer extends MobRenderer<StillLifeEntity, StillLifeState, StillLifeModel> {
    private static final Identifier NONE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/still_life_none.png");
    private final StillLifeModel wide, slim;

    public StillLifeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new StillLifeModel(ctx.bakeLayer(StillLifeModel.WIDE)), 0.45f);
        wide = model;
        slim = new StillLifeModel(ctx.bakeLayer(StillLifeModel.SLIM));
        addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(net.minecraft.client.model.geom.ModelLayers.PLAYER_ARMOR, ctx.getModelSet(), StillLifeModel::new), ctx.getEquipmentRenderer()));
        addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public StillLifeState createRenderState() { return new StillLifeState(); }

    @Override
    public void extractRenderState(StillLifeEntity e, StillLifeState s, float pt) {
        super.extractRenderState(e, s, pt);
        HumanoidMobRenderer.extractHumanoidRenderState(e, s, pt, itemModelResolver);
        StillSkin skin = StillTextures.skin(e.skin());
        s.dead = e.dead();
        s.slim = skin != null && skin.slim;
        s.traits = e.seed() == 0 ? StillTraits.plain() : skin == null ? e.traits() : traits(e, skin.faceless);
        s.texture = skin == null ? null : StillTextures.of(e.skin(), e.seed(), e.scars(), s.traits, s.dead);
        s.act = e.act();
        s.stance = e.stance();
        s.actAge = e.actAge + pt;
        s.tilt = s.dead ? 0 : e.tilt(pt);
        s.time = s.dead || s.act == StillLifeEntity.DORMANT ? 0 : e.tickCount + pt;
        s.reach = s.act == StillLifeEntity.GRAB ? Math.clamp(s.actAge / 20, 0, 1) : 0;
        s.hasRedOverlay = false;                                                                      // there is nothing red in it
        if (s.dead) s.walkAnimationSpeed = 0;
    }

    private static final java.util.Map<Long, StillTraits> TRAITS = new java.util.LinkedHashMap<>(64, 0.7f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, StillTraits> e) { return size() > 200; }
    };

    private static StillTraits traits(StillLifeEntity e, boolean faceless) {
        return TRAITS.computeIfAbsent(e.seed() * 2L + (faceless ? 1 : 0), k -> StillTraits.of(e.seed(), faceless, StillLifeConfig.get().extremeness));
    }

    @Override
    public void submit(StillLifeState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.texture == null) return;                                                                // its skin is still on the way
        model = s.slim ? slim : wide;
        super.submit(s, pose, out, cam);
        model = wide;
    }

    @Override
    public Identifier getTextureLocation(StillLifeState s) { return s.texture == null ? NONE : s.texture; }

    /** Arms and heads go a long way outside where it stands. */
    @Override
    protected AABB getBoundingBoxForCulling(StillLifeEntity e, float pt) { return super.getBoundingBoxForCulling(e, pt).inflate(1.5, 1.2, 1.5); }

    // ------------------------------------------------------------------ the name of whoever it copies, not quite right

    @Override
    protected boolean shouldShowName(StillLifeEntity e, double d) { return e.impostor() && !e.dead() && e.seed() != 0 && d < 64 * 64; }

    @Override
    protected Component getNameTag(StillLifeEntity e) { return tag(StillSkins.title(e.skin()), e.seed()); }

    /** A tiny bit too low, or one letter a shade off. */
    public static Component tag(String name, int seed) {
        if (seed % 2 == 0 || name.isEmpty()) return Component.literal(name);
        int i = Math.floorMod(seed / 2, name.length());
        MutableComponent c = Component.literal(name.substring(0, i));
        return c.append(Component.literal(name.substring(i, i + 1)).withStyle(q -> q.withColor(TextColor.fromRgb(0xD8D2C2)))).append(name.substring(i + 1));
    }

    @Override
    protected void extractNameTags(StillLifeEntity e, StillLifeState s, float pt) {
        super.extractNameTags(e, s, pt);
        if (s.nameTag != null && s.nameTagAttachment != null) s.nameTagAttachment = s.nameTagAttachment.add(0, Math.max(0, s.traits == null ? 0 : e.traits().height() / 16 - e.getBbHeight()) - (e.seed() % 2 == 0 ? 0.09 : 0), 0);
    }
}
