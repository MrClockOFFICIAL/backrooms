package net.lal.backrooms.stilllife.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillSkin;
import net.lal.backrooms.stilllife.StillTraits;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * An ordinary Minecraft player, made wrong: the same cuboids and the same skin layout, then every part put out of place, stretched or
 * doubled as its {@link StillTraits} say. A stretched part is a scaled part, so its piece of the skin is pulled with it, pixels and all.
 * The hands and feet are cubes of their own (so a fist can be bigger than its arm). Also drives the armour an impostor copies.
 */
public class StillLifeModel extends HumanoidModel<StillLifeState> {
    public static final ModelLayerLocation WIDE = layer("still_life"), SLIM = layer("still_life_slim");
    private final ModelPart neck, head2, arm3;
    private final ModelPart[] limb = new ModelPart[5];

    private static ModelLayerLocation layer(String n) { return new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n), "main"); }

    public StillLifeModel(ModelPart root) {
        super(root);
        neck = opt(root, "neck");
        head2 = opt(root, "head2");
        arm3 = opt(root, "arm3");
        limb[0] = rightArm; limb[1] = leftArm; limb[2] = rightLeg; limb[3] = leftLeg; limb[4] = arm3;
    }

    private static ModelPart opt(ModelPart p, String n) { return p.hasChild(n) ? p.getChild(n) : null; }

    public static LayerDefinition wide() { return create(false); }
    public static LayerDefinition slim() { return create(true); }

    private static LayerDefinition create(boolean slim) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation hat = new CubeDeformation(0.5f), coat = new CubeDeformation(0.25f);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, hat), PartPose.ZERO);
        PartDefinition second = root.addOrReplaceChild("head2", CubeListBuilder.create().texOffs(StillSkin.HEAD2_U, StillSkin.HEAD2_V).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        second.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, hat), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("outer", CubeListBuilder.create().texOffs(16, 32).addBox(-4, 0, -2, 8, 12, 4, coat), PartPose.ZERO);
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(StillSkin.NECK_U, StillSkin.NECK_V).addBox(-2, 0, -2, 4, 4, 4), PartPose.ZERO);
        int w = slim ? 3 : 4;
        limb(root, "right_arm", 0, 40, 16, 40, 32, slim ? -2 : -3, -2, w, PartPose.offset(-5, 2, 0));
        limb(root, "left_arm", 1, 32, 48, 48, 48, -1, -2, w, PartPose.offset(5, 2, 0));
        limb(root, "arm3", 1, 32, 48, 48, 48, -1, -2, w, PartPose.offset(5, 2, 0));
        limb(root, "right_leg", 2, 0, 16, 0, 32, -2, 0, 4, PartPose.offset(-1.9f, 12, 0));
        limb(root, "left_leg", 3, 16, 48, 0, 48, -2, 0, 4, PartPose.offset(1.9f, 12, 0));
        return LayerDefinition.create(mesh, StillSkin.W, StillSkin.H);
    }

    /** A limb in two pieces: the first eight pixels, and the last four on a joint of their own. The outer layers don't overlap where the two meet. */
    private static void limb(PartDefinition root, String name, int n, int u, int v, int ou, int ov, float x, float y, int w, PartPose at) {
        CubeDeformation g = new CubeDeformation(0.25f, 0.125f, 0.25f);
        PartDefinition p = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, -2, w, 8, 4), at);
        p.addOrReplaceChild("outer", CubeListBuilder.create().texOffs(ou, ov).addBox(x, y - 0.125f, -2, w, 8, 4, g), PartPose.ZERO);
        float cx = x + w / 2f;
        PartDefinition e = p.addOrReplaceChild("end", CubeListBuilder.create().texOffs(StillSkin.endU(n), StillSkin.endV(false)).addBox(-w / 2f, 0, -2, w, 4, 4), PartPose.offset(cx, y + 8, 0));
        e.addOrReplaceChild("outer", CubeListBuilder.create().texOffs(StillSkin.endU(n), StillSkin.endV(true)).addBox(-w / 2f, 0.125f, -2, w, 4, 4, g), PartPose.ZERO);
    }

    @Override
    public void setupAnim(StillLifeState s) {
        resetPose();
        StillTraits t = s.traits;
        if (t == null) return;
        float ground = 24, hip = ground - t.hip(), top = hip - 12 * t.body, crouch = s.isCrouching && !s.dead ? 1 : 0;
        if (s.stance == StillLifeEntity.SIT) { hip = ground - 10; top = hip - 12 * t.body; }

        body.y = top;
        body.yScale = t.body;
        body.xRot = t.stoop + crouch * 0.4f;
        body.zRot = t.lean;
        float sx = Mth.sin(body.zRot) * 0, front = Mth.sin(body.xRot) * 12 * t.body;                       // the shoulders come forward with a stoop: the body turns about the hips
        body.z = -front;
        float neckY = top + (1 - Mth.cos(body.xRot)) * 12 * t.body;
        body.y = neckY;

        float baseY = neckY - t.neck + t.headY * -1 * 0 + t.headY;
        head.setPos(t.headX + sx, baseY + 0.2f, t.headZ - front);
        scale(head, t.head, t.head, t.head);
        // the head stays level, as if carried; the wrongness of its angle never straightens
        head.xRot = s.xRot * Mth.DEG_TO_RAD + t.headPitch;
        head.yRot = Math.clamp(s.yRot, -75, 75) * Mth.DEG_TO_RAD + t.headYaw;
        head.zRot = t.headRoll + s.tilt;
        if (neck != null) {
            neck.visible = t.neck > 0.4f || t.headY < -0.4f;
            float len = Math.max(0.5f, t.neck - Math.min(0, t.headY)) + 1.2f;
            neck.setPos(t.headX * 0.4f, neckY - len + 0.8f, -front + t.headZ * 0.4f);
            neck.yScale = len / 4;
            neck.zRot = t.neck > 0 ? t.headRoll * 0.25f : 0;
            neck.xScale = neck.zScale = Math.min(1.2f, t.head);
        }
        if (head2 != null) {
            head2.visible = t.twoHeads;
            head2.setPos(t.h2X, baseY + 0.2f + t.h2Y, t.h2Z - front);
            scale(head2, t.head * 0.985f, t.head * 0.985f, t.head * 0.985f);
            // it looks about on its own, a little late and not where the first one is looking
            head2.yRot = t.h2Yaw + (s.dead ? 0 : Mth.sin(s.time * 0.021f + t.seed % 7) * 0.45f);
            head2.xRot = t.h2Pitch + head.xRot * 0.4f;
            head2.zRot = t.h2Roll;
        }

        for (int i = 0; i < 2; i++) {
            ModelPart a = limb[i], l = limb[2 + i];
            int sg = i == 0 ? -1 : 1;
            a.setPos(sg * 5, neckY + 2 * t.arm[i] + t.shoulder[i], -front);
            a.yScale = t.arm[i];
            a.xRot = t.armX[i];
            a.zRot = t.armZ[i];
            l.setPos(sg * 1.95f, hip, crouch * 3);
            l.yScale = t.leg[i];
            l.xRot = t.legX[i];
            l.zRot = t.legZ[i];
            end(a, t.fist[i], t.arm[i], false);
            end(l, t.boot[i], t.leg[i], true);
        }
        if (arm3 != null) {
            arm3.visible = t.thirdArm;
            arm3.setPos(t.arm3Side * 3.6f, neckY + t.arm3Y + 2, 0.6f - front);
            arm3.xRot = t.arm3X;
            arm3.zRot = -t.arm3Side * t.arm3Roll;
            arm3.yScale = 1.05f;
        }
        for (int i = 0; i < 4; i++) if (t.flat == i) limb[i].zScale = 0.1f;
        if (t.bare >= 0) {
            ModelPart p = limb[t.bare];
            if (p.hasChild("outer")) for (ModelPart o : new ModelPart[]{p.getChild("outer"), p.getChild("end").getChild("outer")}) {
                o.visible = t.floating;
                if (t.floating) scale(o, 1.35f, 1, 1.35f);
            }
        }
        stand(s);
        if (s.act == StillLifeEntity.RUSH && !s.dead) rush(s); else walk(s);
        if (s.reach > 0) for (int i = 0; i < 2; i++) { limb[i].xRot = Mth.lerp(s.reach, limb[i].xRot, -1.45f); limb[i].zRot = Mth.lerp(s.reach, limb[i].zRot, 0); }
        else if (s.swingAnimation > 0) limb[0].xRot -= Mth.sin(s.swingAnimation * Mth.PI) * 1.2f;
        if (arm3 != null && t.thirdArm) arm3.xRot += limb[t.arm3Side < 0 ? 0 : 1].xRot * 0.6f;            // the spare one follows, out of step
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    /** A hand or a foot of its own size. A foot stands on the floor and grows up and forward; a fist hangs. */
    private static void end(ModelPart p, float size, float length, boolean foot) {
        if (!p.hasChild("end")) {
            return;
        }
        ModelPart e = p.getChild("end");
        if (size < 1.05f) return;
        scale(e, size, size / length, size);
        if (foot) { e.y = 12 - 4 * size / length; e.z = -(size - 1) * 2.4f; }
    }

    private static void scale(ModelPart p, float x, float y, float z) { p.xScale = x; p.yScale = y; p.zScale = z; }

    /** The pose it was made in. Nothing here moves by itself: no breath, no sway. */
    private void stand(StillLifeState s) {
        ModelPart r = limb[0], l = limb[1];
        float a = s.actAge;
        switch (s.stance) {
            case StillLifeEntity.WAVE -> { r.xRot = 0; r.zRot = 2.55f + (s.dead ? 0 : Math.round(Mth.sin(a * 0.16f) * 3) / 3f * 0.28f); }          // slowly, stiffly, and for too long
            case StillLifeEntity.REACH -> { r.xRot = -1.35f; r.yRot = 0.12f; }
            case StillLifeEntity.BOTH_OUT -> { r.xRot = -0.5f; l.xRot = -0.5f; r.zRot += 0.5f; l.zRot -= 0.5f; }
            case StillLifeEntity.BELLY -> { r.xRot = -0.75f; r.yRot = -0.55f; }
            case StillLifeEntity.TYPE -> { float k = s.dead ? 0 : (int) (a / 4) % 2 * 0.16f; r.xRot = -1.1f - k; l.xRot = -1.26f + k; r.yRot = -0.2f; l.yRot = 0.2f; head.xRot += 0.25f; }
            case StillLifeEntity.POUR -> { float k = s.dead ? 0.6f : Math.clamp(Mth.sin(a * 0.05f) * 1.6f, 0, 1); r.xRot = -1.2f; r.zRot = -0.75f * k; l.xRot = -0.9f; l.yRot = 0.35f; head.xRot += 0.3f; }
            case StillLifeEntity.DRAWER -> { float k = s.dead ? 0 : Math.max(0, Mth.sin(a * 0.11f)); r.xRot = -0.8f - 0.55f * k; head.xRot += 0.35f; }
            case StillLifeEntity.MOP -> { float k = s.dead ? 0 : Mth.sin(a * 0.09f) * 0.25f; r.xRot = -0.9f + k; l.xRot = -1.15f + k; r.yRot = -0.4f; l.yRot = 0.5f; head.xRot += 0.3f; }
            case StillLifeEntity.BOW -> { head.xRot += 0.7f; }
            case StillLifeEntity.SIT -> { for (int i = 2; i < 4; i++) { limb[i].xRot = -1.45f; limb[i].yRot = (i == 2 ? 1 : -1) * 0.12f; } r.xRot = -0.55f; l.xRot = -0.55f; }
            case StillLifeEntity.DANCE -> { r.zRot = 1.75f; l.zRot = -1.2f; l.xRot = -0.3f; limb[3].zRot = -0.28f; }
            default -> {}
        }
    }

    /** Stiff and a little too even; the arms hardly swing. */
    private void walk(StillLifeState s) {
        float p = s.walkAnimationPos, k = Math.min(1, s.walkAnimationSpeed * 1.5f);
        if (k < 0.01f) return;
        float step = Math.clamp(Mth.cos(p * 0.6662f) * 1.5f, -1, 1);
        limb[2].xRot += step * 0.62f * k;
        limb[3].xRot -= step * 0.62f * k;
        if (s.stance == 0) { limb[0].xRot += Mth.cos(p * 0.6662f + 0.9f) * 0.1f * k; limb[1].xRot += Mth.cos(p * 0.41f) * 0.13f * k; }       // out of time with the legs
    }

    /** Frames missing: every few ticks it is simply in another pose. */
    private void rush(StillLifeState s) {
        int f = (int) (s.actAge / 2.6f);
        java.util.Random r = new java.util.Random(f * 7919L + s.traits.seed);
        float side = f % 2 == 0 ? 1 : -1;
        limb[2].xRot = side * (0.9f + r.nextFloat() * 0.5f);
        limb[3].xRot = -side * (0.9f + r.nextFloat() * 0.5f);
        limb[0].xRot = -side * (0.5f + r.nextFloat() * 1.3f);
        limb[1].xRot = side * (0.2f + r.nextFloat() * 1.6f);
        limb[0].zRot = r.nextFloat() * 0.7f;
        limb[1].zRot = -r.nextFloat() * 0.7f;
        head.zRot += (r.nextFloat() - 0.5f) * 0.9f;
        head.xRot += (r.nextFloat() - 0.5f) * 0.5f;
        body.zRot += (r.nextFloat() - 0.5f) * 0.14f;
    }
}
