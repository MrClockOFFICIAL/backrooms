package net.lal.backrooms.fun.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.PartygoerEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A Partygoer: about 44 model pixels tall (sixteen to a block), all arms and legs, a big square head. Its height, arms, thinness, eyes and hat come from its seed. */
public class PartygoerModel extends EntityModel<PartygoerModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "partygoer"), "main");

    public static class State extends LivingEntityRenderState {
        public int kind, act;
        public float actAge, time, stoop;
        public PartygoerEntity.Look look = PartygoerEntity.look(0, 0);
    }

    private static final float LEG = 17, BODY = 15, ARM = 7.5f;
    private final ModelPart hips, body, neck, head, hat, torn, chef, apron, balloon, string;
    private final ModelPart[] eye = new ModelPart[2], arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2], leg = new ModelPart[2], shin = new ModelPart[2];

    public PartygoerModel(ModelPart root) {
        super(root);
        hips = root.getChild("hips");
        body = hips.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        hat = head.getChild("hat");
        torn = head.getChild("torn");
        chef = head.getChild("chef");
        apron = body.getChild("apron");
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            eye[i] = head.getChild("eye_" + s);
            arm[i] = body.getChild("arm_" + s);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            leg[i] = hips.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
        }
        string = hand[1].getChild("string");
        balloon = string.getChild("balloon");
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) { return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d); }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition hips = mesh.getRoot().addOrReplaceChild("hips", CubeListBuilder.create(), PartPose.offset(0, 24 - LEG, 0));
        PartDefinition body = hips.addOrReplaceChild("body", box(0, 22, -3.5f, -BODY, -2.2f, 7, BODY, 4.4f), PartPose.ZERO);
        body.addOrReplaceChild("apron", box(64, 16, -3.4f, -12.5f, -2.8f, 6.8f, 19, .5f), PartPose.ZERO);
        PartDefinition neck = body.addOrReplaceChild("neck", box(26, 22, -1.2f, -2.6f, -1.2f, 2.4f, 3.4f, 2.4f), PartPose.offset(0, -BODY, 0));
        PartDefinition head = neck.addOrReplaceChild("head", box(0, 0, -4.75f, -10.5f, -4.75f, 9.5f, 10.5f, 8.5f), PartPose.offset(0, -1.6f, 0));
        CubeListBuilder cone = CubeListBuilder.create(), half = CubeListBuilder.create(), chef = CubeListBuilder.create();
        for (int q = 0; q < 6; q++) { float s = 6.4f - q * 1.05f; cone.texOffs(64, 0).addBox(-s / 2, -1.5f * (q + 1), -s / 2, s, 1.5f, s); }
        for (int q = 0; q < 3; q++) { float s = 6.4f - q * 1.05f; half.texOffs(96, 0).addBox(-s / 2, -1.5f * (q + 1), -s / 2, s, 1.5f, s); }
        chef.texOffs(64, 24).addBox(-4.4f, -2.8f, -4, 8.8f, 2.8f, 8).texOffs(64, 24).addBox(-5.4f, -7, -4.9f, 10.8f, 4.3f, 9.8f);
        head.addOrReplaceChild("hat", cone, PartPose.offsetAndRotation(1, -10.5f, -.3f, 0, 0, .14f));
        head.addOrReplaceChild("torn", half, PartPose.offsetAndRotation(-1.2f, -10.5f, -.3f, 0, 0, -.2f));
        head.addOrReplaceChild("chef", chef, PartPose.offset(0, -10.5f, -.3f));
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float x = i == 0 ? -1 : 1;
            head.addOrReplaceChild("eye_" + s, box(64, 40, -.6f, -.9f, -.2f, 1.2f, 1.8f, .4f), PartPose.offset(x * 2.2f, -7, -4.85f));
            PartDefinition a = body.addOrReplaceChild("arm_" + s, box(28, 30, -1.05f, 0, -1.1f, 2.1f, ARM, 2.2f), PartPose.offset(x * 4.6f, -BODY + .7f, 0));
            PartDefinition f = a.addOrReplaceChild("fore", box(38, 30, -.9f, 0, -.95f, 1.8f, ARM, 1.9f), PartPose.offset(0, ARM, 0));
            PartDefinition h = f.addOrReplaceChild("hand", box(48, 30, -1.3f, 0, -.8f, 2.6f, 2.4f, 1.6f).texOffs(48, 36).addBox(-1.2f, 2.4f, -.45f, .7f, 1.5f, .9f).texOffs(52, 36).addBox(-.35f, 2.4f, -.45f, .7f, 1.8f, .9f).texOffs(56, 36).addBox(.5f, 2.4f, -.45f, .7f, 1.4f, .9f),
                    PartPose.offset(0, ARM, 0));
            if (i == 1) {
                PartDefinition t = h.addOrReplaceChild("string", box(72, 40, -.1f, -20, -.1f, .2f, 21, .2f), PartPose.offset(0, 1, 0));
                t.addOrReplaceChild("balloon", box(104, 16, -3.2f, -8.4f, -3.2f, 6.4f, 8.4f, 6.4f).texOffs(104, 16).addBox(-2.2f, -9.2f, -2.2f, 4.4f, .8f, 4.4f).texOffs(104, 32).addBox(-.6f, 0, -.6f, 1.2f, .8f, 1.2f), PartPose.offset(0, -20, 0));
            }
            PartDefinition l = hips.addOrReplaceChild("leg_" + s, box(0, 44, -1.3f, 0, -1.4f, 2.6f, LEG / 2, 2.8f), PartPose.offset(x * 1.9f, 0, 0));
            l.addOrReplaceChild("shin", box(12, 44, -1.15f, 0, -1.2f, 2.3f, LEG / 2, 2.4f).texOffs(24, 44).addBox(-1.5f, LEG / 2 - 1.5f, -3.4f, 3, 1.5f, 4.8f), PartPose.offset(0, LEG / 2, 0));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(State s) {
        super.setupAnim(s);
        var k = s.look;
        boolean baker = s.kind == PartygoerEntity.BAKER;
        hat.visible = s.kind == PartygoerEntity.GREETER;
        torn.visible = s.kind == PartygoerEntity.HUNTER;
        chef.visible = apron.visible = baker;
        string.visible = s.kind == PartygoerEntity.GREETER;
        // who it is
        body.xScale = k.thin();
        body.zScale = Mth.lerp(.6f, 1, k.thin());
        neck.xScale = 1 / k.thin() * (baker ? 1.25f : 1);
        neck.zScale = 1 / body.zScale;
        for (int i = 0; i < 2; i++) {
            arm[i].xScale = leg[i].xScale = 1;
            arm[i].xScale = 1 / k.thin() * (float) Math.sqrt(k.thin());
            arm[i].zScale = (float) Math.sqrt(k.thin()) / body.zScale;
            arm[i].yScale = k.arms();
            hand[i].yScale = 1 / k.arms();
            leg[i].x *= Mth.lerp(.8f, 1, k.thin());
            leg[i].xScale = leg[i].zScale = (float) Math.sqrt(k.thin());
            eye[i].x = (i == 0 ? -1 : 1) * k.gap();
            eye[i].xScale = eye[i].yScale = k.eyes();
        }
        // how it stands
        float t = s.time, walk = s.walkAnimationPos * .55f, much = Math.min(1, s.walkAnimationSpeed * 1.6f), y = s.yRot * Mth.DEG_TO_RAD, breath = Mth.sin(t * .07f) * .02f;
        head.yRot = Mth.clamp(y, -1.2f, 1.2f);
        head.xRot = s.xRot * Mth.DEG_TO_RAD * .8f;
        head.zRot = k.tilt() * .6f;
        arm[0].zRot = .08f + breath;
        arm[1].zRot = -.08f - breath;
        fore[0].xRot = fore[1].xRot = -.12f;
        for (int i = 0; i < 2; i++) {
            float ph = walk + i * Mth.PI, c = Mth.cos(ph);
            leg[i].xRot = c * .75f * much;
            shin[i].xRot = Math.max(0, Mth.sin(ph)) * .9f * much;
            arm[i].xRot = -c * .55f * much;
        }
        hips.y -= Math.abs(Mth.sin(walk)) * 1.6f * much;                                         // a little too much spring in it
        body.zRot = Mth.sin(walk) * .07f * much;
        body.xRot = .06f;
        switch (s.act) {
            case PartygoerEntity.RUN -> {
                body.xRot = .42f;
                head.xRot -= .4f;
                for (int i = 0; i < 2; i++) { arm[i].xRot = -1.25f + Mth.cos(walk + i * Mth.PI) * .3f; fore[i].xRot = -.5f; arm[i].zRot = (i == 0 ? 1 : -1) * .2f; leg[i].xRot *= 1.35f; }
            }
            case PartygoerEntity.WAVE -> { arm[0].zRot = 2.45f + Mth.sin(t * .42f) * .28f; arm[0].xRot = 0; fore[0].xRot = 0; fore[0].zRot = Mth.sin(t * .42f - .5f) * .35f; head.zRot += .12f; }
            case PartygoerEntity.BECKON -> { arm[0].xRot = -1.35f; arm[0].zRot = .1f; fore[0].xRot = -.55f - (Mth.sin(t * .2f) * .5f + .5f) * .95f; hand[0].xRot = -.4f - Mth.sin(t * .2f) * .3f; head.zRot -= .16f; }
            case PartygoerEntity.PEEK_LEFT, PartygoerEntity.PEEK_RIGHT -> {
                int q = s.act == PartygoerEntity.PEEK_LEFT ? 1 : -1;
                hips.x += q * 3;
                body.zRot = q * .3f;
                head.zRot = q * .22f;
                int i = q > 0 ? 1 : 0;                                                             // one hand on the corner
                arm[i].zRot = -q * 1.15f;
                arm[i].xRot = -.6f;
                fore[i].xRot = -.7f;
            }
            case PartygoerEntity.GRAB -> { for (int i = 0; i < 2; i++) { arm[i].xRot = -1.45f; arm[i].zRot = (i == 0 ? -1 : 1) * .18f; fore[i].xRot = -.25f; } body.xRot = .25f; head.xRot -= .2f; }
            case PartygoerEntity.SING -> { body.zRot = Mth.sin(t * .08f) * .16f; head.zRot = Mth.sin(t * .08f + .6f) * .25f; for (int i = 0; i < 2; i++) { arm[i].xRot = -.5f; fore[i].xRot = -1.5f; arm[i].zRot = (i == 0 ? -1 : 1) * .25f; } }
            case PartygoerEntity.TILT -> head.zRot = Math.min(1, s.actAge / 8) * (k.tilt() < 0 ? -.75f : .75f);
            default -> { }
        }
        if (s.stoop > 0) { body.xRot = Mth.lerp(s.stoop, body.xRot, 1.02f); head.xRot -= .8f * s.stoop; for (int i = 0; i < 2; i++) { leg[i].xRot -= .5f * s.stoop; shin[i].xRot += .75f * s.stoop; arm[i].xRot -= .8f * s.stoop; } hips.y += 2.2f * s.stoop; hips.z += 3 * s.stoop; }
        // the balloon goes straight up, whatever the arm does
        if (string.visible) { string.xRot = -(body.xRot + arm[1].xRot + fore[1].xRot) + Mth.sin(t * .05f) * .1f + much * .3f; string.zRot = -(body.zRot + arm[1].zRot) + Mth.cos(t * .043f) * .1f; string.xScale = string.zScale = 1; }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
