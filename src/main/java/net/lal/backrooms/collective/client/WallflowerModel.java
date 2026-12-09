package net.lal.backrooms.collective.client;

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
 * The Wallflower: a gaunt, stooped, faceless figure about 2.7 blocks tall, all ribs and joints, with a long neck, arms that hang past
 * its knees in three segments (upper arm, forearm, hand with three clawed fingers) and legs with locked knees and long flat feet.
 * Built from the author's three reference pictures (8 Dec). The texture layout is mirrored in {@code tools/make_wallflower.py}.
 */
public class WallflowerModel extends EntityModel<WallflowerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "wallflower"), "main");

    private final ModelPart body, chest, neck, head;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart backRibs;
    private final ModelPart[] flap = new ModelPart[2];
    private final ModelPart[] leg = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];

    public WallflowerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        chest = body.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        backRibs = chest.getChild("back_ribs");
        flap[0] = chest.getChild("flap_r");
        flap[1] = chest.getChild("flap_l");
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            arm[i] = chest.getChild("arm_" + s);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            leg[i] = root.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // ground is y 24; hips at y 6 (18 px up); the whole figure is about 43 px (2.7 blocks)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 16).addBox(-2.5f, -6, -1.5f, 5, 6, 3), PartPose.offset(0, 6, 0));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 16).addBox(-3.5f, -8, -2, 7, 8, 4), PartPose.offset(0, -6, 0));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(20, 0).addBox(-1, -3, -1, 2, 3, 2), PartPose.offset(0, -8, 0));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -8, -2.5f, 5, 8, 5), PartPose.offset(0, -3, 0));
        // the inside of the unfolded block: a spine and rows of ribs on the panel, more ribs on the two flaps (hinged where the renderer hinges them)
        PartDefinition inner = chest.addOrReplaceChild("back_ribs", CubeListBuilder.create().texOffs(40, 4).addBox(-0.5f, -17, -1.5f, 1, 18, 1), PartPose.offset(0, 0, 4.8f));
        for (int i = 0; i < 8; i++) {
            float y = -1 - 2.1f * i;
            rib(inner, "rib" + i + "_0", 1, y, i * 2);
            rib(inner, "rib" + i + "_1", -1, y, i * 2 + 1);
        }
        for (int i = 0; i < 2; i++) {
            float dir = i == 0 ? 1 : -1;
            PartDefinition fl = chest.addOrReplaceChild("flap_" + (i == 0 ? "r" : "l"), CubeListBuilder.create(), PartPose.offset(dir * 7.2f, 0, 4.8f));
            for (int k = 0; k < 8; k++) rib(fl, "rib" + k, dir, -1 - 2.1f * k, 20 + k * 2 + i);
        }
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float sx = i == 0 ? -1 : 1;
            PartDefinition a = chest.addOrReplaceChild("arm_" + s, CubeListBuilder.create().texOffs(0, 30).addBox(-1, 0, -1, 2, 9, 2), PartPose.offset(sx * 4.5f, -6.5f, 0));
            PartDefinition f = a.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(10, 30).addBox(-1, 0, -1, 2, 10, 2), PartPose.offset(0, 9, 0));
            PartDefinition h = f.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(20, 30).addBox(-1.5f, 0, -1, 3, 3, 2), PartPose.offset(0, 10, 0));
            for (int k = 0; k < 3; k++) h.addOrReplaceChild("finger" + k, CubeListBuilder.create().texOffs(30, 30).addBox(-0.5f, 0, -0.5f, 1, 4, 1), PartPose.offset(-1 + k, 3, 0));
            PartDefinition l = root.addOrReplaceChild("leg_" + s, CubeListBuilder.create().texOffs(0, 44).addBox(-1.5f, 0, -1.5f, 3, 8, 3), PartPose.offset(sx * 2, 6, 0));
            PartDefinition sh = l.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(14, 44).addBox(-1, 0, -1, 2, 8, 2), PartPose.offset(0, 8, 0));
            sh.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(24, 44).addBox(-1.5f, 0, -4, 3, 2, 6), PartPose.offset(0, 8, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** One bent, tapering rib: three segments, each shorter than the last and hooked further, no two alike (n picks its own bends). */
    private static void rib(PartDefinition parent, String name, float dir, float y, int n) {
        float r1 = frac(n * 0.618f), r2 = frac(n * 0.382f + 0.3f), r3 = frac(n * 0.737f + 0.6f);
        float len = (1.0f - 0.05f * (n % 8)) * (n % 5 == 3 ? 0.55f : 1f);          // the lower ones and some at random are cut short
        CubeListBuilder cube = CubeListBuilder.create().texOffs(40, 0).addBox(dir > 0 ? 0 : -7, -0.5f, -1.5f, 7, 1, 1);
        PartDefinition a = parent.addOrReplaceChild(name, cube, PartPose.offsetAndRotation(0, y, 0, 0, dir * (-0.1f + 0.2f * r1), (r2 - 0.5f) * 0.3f).scaled(len, 1, 1));
        PartDefinition b = a.addOrReplaceChild("b", cube, PartPose.offsetAndRotation(dir * 7, 0, 0, 0, dir * (0.45f + 0.35f * r2), (r3 - 0.4f) * 0.7f).scaled(0.75f, 1, 1));
        b.addOrReplaceChild("c", cube, PartPose.offsetAndRotation(dir * 7, 0, 0, 0, dir * (0.8f + 0.5f * r3), (r1 - 0.3f) * 0.9f).scaled(0.5f, 1, 1));   // the hooked tip
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    /** Rigid, quantised poses: it never eases between them, it snaps (the "wrong" gait). */
    private static float snap(float v, float step) {
        return Math.round(v / step) * step;
    }

    @Override
    public void setupAnim(WallflowerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float k = Math.min(1f, s.walkAnimationSpeed * 2f);
        float phase = snap(s.walkAnimationPos * 0.45f, 0.5f);               // the stride advances in jumps
        float stride = Mth.sin(phase * 2f) >= 0 ? 1f : -1f;                  // two poses only, no in-between
        if (s.form == 1) {                                                   // crouched: only the legs show, short quick stiff steps
            body.visible = false;
            backRibs.visible = flap[0].visible = flap[1].visible = false;
            for (int i = 0; i < 2; i++) {
                leg[i].yScale = shin[i].yScale = 1f;
                leg[i].y = 13.5f;                                            // hips lowered so the legs are short and the block sits on them
                leg[i].xScale = leg[i].zScale = 0.9f;
                leg[i].yScale = 0.62f;
                leg[i].xRot = (i == 0 ? stride : -stride) * 0.55f * k;
            }
            return;
        }
        body.visible = true;
        boolean open = s.form == 2;
        backRibs.visible = flap[0].visible = flap[1].visible = open;
        float sway = Mth.sin(s.ageInTicks * 0.2f) * 4f;
        flap[0].yRot = -(50f + sway) * Mth.DEG_TO_RAD;
        flap[1].yRot = (50f + sway) * Mth.DEG_TO_RAD;
        body.xRot = 0.32f + 0.12f * k;                                       // stooped, more so when it moves
        chest.xRot = 0.28f;
        neck.xRot = 0.35f;                                                   // the head hangs forward on a long neck
        head.xRot = -0.25f + s.xRot * Mth.DEG_TO_RAD * 0.3f;
        for (int i = 0; i < 2; i++) {
            float sgn = i == 0 ? 1f : -1f;
            leg[i].xRot = sgn * stride * 0.7f * k - 0.12f;                   // straight-legged, locked knees
            shin[i].xRot = 0.12f;
            foot[i].xRot = -sgn * stride * 0.3f * k;
            arm[i].zRot = sgn * 0.12f;
            if (k > 0.05f) {
                float tick = snap(s.ageInTicks, 3f);                         // every three ticks it twitches
                boolean beat = (int) (tick / 3) % 2 == 0;
                arm[i].xRot = -0.9f + (beat == (i == 0) ? 0.2f : -0.1f);     // reaching ahead, the two arms out of step
                fore[i].xRot = -0.55f + (beat == (i == 0) ? -0.15f : 0.1f);
                hand[i].xRot = -0.4f;
                head.zRot = ((int) (tick / 6) % 2 == 0 ? 0.3f : -0.3f) * k;
            } else {
                arm[i].xRot = 0.05f;                                         // hanging, a little bent, the hands curled
                fore[i].xRot = -0.25f;
                hand[i].xRot = -0.3f;
            }
        }
    }
}
