package net.lal.backrooms.clock.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * A clock guy as the author drew them (the sketch, front and back, three of them): a round body (an outline circle with an L on the
 * front, shaded in on the back) on two long thin legs that end in a foot pointing outwards, two thin arms from the sides of the circle,
 * and above it a short bar on a stem. The disc is 16 strips thick-4, widths {@link #STRIP_W}, so it is round; the texture is cut to
 * match by tools/make_clock.py. Three kinds: 0 a middling circle and a bar; 1 a big circle on short wide legs, no bar, with a thin frayed
 * line trailing from the right hand; 2 a small circle on long legs and a high bar.
 */
public class ClockManModel extends EntityModel<ClockManRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_man"), "main");
    public static final int[] STRIP_W = {6, 10, 12, 14, 14, 16, 16, 16, 16, 16, 16, 14, 14, 12, 10, 6};
    private static final int CORD = 3;

    private final ModelPart disc, head, stem, bar, legL, legR, armL, armR;
    private final ModelPart[] cord = new ModelPart[CORD];

    public ClockManModel(ModelPart root) {
        super(root);
        disc = root.getChild("disc");
        head = root.getChild("head");
        stem = head.getChild("stem");
        bar = head.getChild("bar");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        ModelPart p = armR.getChild("hand");
        for (int i = 0; i < CORD; i++) cord[i] = p = p.getChild("c" + i);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // ground is y 24; hips at y 11 (13 px legs); the disc is 16 across and sits on them
        PartDefinition disc = root.addOrReplaceChild("disc", CubeListBuilder.create(), PartPose.offset(0, 4, 0));
        for (int i = 0; i < STRIP_W.length; i++) {
            int w = STRIP_W[i];
            disc.addOrReplaceChild("s" + i, CubeListBuilder.create().texOffs(0, 5 * i).addBox(-w / 2f, -8 + i, -2, w, 1, 4), PartPose.ZERO);
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -4, 0));
        head.addOrReplaceChild("stem", CubeListBuilder.create().texOffs(48, 8).addBox(-0.5f, -3, -0.5f, 1, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(48, 0).addBox(-7, -5, -1, 14, 2, 2), PartPose.ZERO);
        for (int s = 0; s < 2; s++) {
            String n = s == 0 ? "l" : "r";
            float sx = s == 0 ? 1 : -1;
            PartDefinition arm = root.addOrReplaceChild("arm_" + n, CubeListBuilder.create().texOffs(48, 16).addBox(-1, 0, -1, 2, 12, 2), PartPose.offset(8 * sx, 3, 0));
            if (s == 1) {                                                   // a thin line trailing from the right hand: the frayed one of the middle figure
                PartDefinition p = arm.addOrReplaceChild("hand", CubeListBuilder.create(), PartPose.offset(0, 12, 0));
                for (int i = 0; i < CORD; i++) p = p.addOrReplaceChild("c" + i, CubeListBuilder.create().texOffs(48, 40).addBox(-0.5f, 0, -0.5f, 1, 6, 1), PartPose.offset(0, i == 0 ? 0 : 6, 0));
            }
            PartDefinition leg = root.addOrReplaceChild("leg_" + n, CubeListBuilder.create().texOffs(64, 16).addBox(-1, 0, -1, 2, 13, 2), PartPose.offset(3 * sx, 11, 0));
            leg.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(48, 34).addBox(s == 0 ? -1 : -4, 0, -1, 5, 1, 2), PartPose.offset(0, 13, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ClockManRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        // the three figures: [disc scale, leg length scale, arm spread, bar shown, cord shown]
        float ds, ls, spread;
        boolean showBar, showCord;
        switch (s.kind) {
            case 1 -> { ds = 1.22f; ls = 0.8f; spread = 0.85f; showBar = false; showCord = true; }
            case 2 -> { ds = 0.78f; ls = 1.25f; spread = 0.5f; showBar = true; showCord = false; }
            default -> { ds = 1.0f; ls = 1.0f; spread = 0.62f; showBar = true; showCord = false; }
        }
        float legLen = 13 * ls, hip = 24 - legLen;
        float cy = hip - 8 * ds + 1;                                        // the disc rests on the hips, overlapping them a little
        disc.y = cy;
        disc.xScale = disc.yScale = ds;
        disc.zRot = 0.03f * Mth.sin(s.ageInTicks * 0.05f + s.seed);
        head.y = cy - 8 * ds;
        stem.visible = true;
        bar.visible = showBar;
        bar.zRot = (s.kind == 2 ? -0.05f : 0.05f);
        if (!showBar) stem.yScale = 0.35f;
        float swing = s.walkAnimationSpeed, pos = s.walkAnimationPos * 0.9f;
        for (int i = 0; i < 2; i++) {
            ModelPart leg = i == 0 ? legL : legR, arm = i == 0 ? armL : armR;
            float sx = i == 0 ? 1 : -1;
            leg.y = hip;
            leg.yScale = ls;
            leg.zRot = 0.1f * sx;
            leg.xRot = Mth.cos(pos + (i == 0 ? 0 : Mth.PI)) * 1.1f * swing;
            arm.y = cy + 1 * ds;
            arm.x = 8 * ds * sx;
            arm.zRot = -spread * sx;                                        // down and out from the sides of the circle
            arm.xRot = Mth.cos(pos + (i == 0 ? Mth.PI : 0)) * 0.7f * swing;
        }
        for (int k = 0; k < CORD; k++) {
            cord[k].visible = showCord;
            cord[k].zRot = 0.25f * Mth.sin(s.ageInTicks * 0.08f + k * 0.9f + s.seed) - 0.2f;
            cord[k].xRot = 0.15f * Mth.cos(s.ageInTicks * 0.06f + k);
        }
    }
}
