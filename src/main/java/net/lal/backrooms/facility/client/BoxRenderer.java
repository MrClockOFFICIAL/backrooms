package net.lal.backrooms.facility.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.facility.BoxBlock;
import net.lal.backrooms.facility.BoxEntity;
import net.lal.backrooms.facility.Opener;
import net.lal.backrooms.facility.ReaderEntity;
import net.lal.backrooms.facility.KeypadEntity;
import net.lal.backrooms.gate.client.GateMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The boxes on the walls by the doors. The light says what the door's doing: green open, red shut, amber moving, flashing red locked or blocked. */
public final class BoxRenderer<T extends BoxEntity> implements BlockEntityRenderer<T, BoxRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        GateMesh mesh;
        String lamp = "lamp_o", in = "", text = "";
        float yaw;
        boolean reader;
    }

    @Override
    public State createRenderState() { return new State(); }

    /** Which light is lit on a box: "lamp_g", "lamp_r", "lamp_a", or "lamp_o" for none. */
    public static String lamp(BoxEntity e, long time) {
        Opener d = e.door();
        boolean flash = time % 10 < 5;
        if (e instanceof ReaderEntity r && r.saying > 0) return r.said == 1 ? "lamp_g" : time % 6 < 3 ? "lamp_r" : "lamp_o";
        if (e.kind() == BoxBlock.Kind.STATUS && d != null && d.timed()) {
            if (d.held()) return flash ? "lamp_r" : "lamp_o";
            if (d.cycling() || d.other() instanceof Opener o && o.cycling()) return flash ? "lamp_a" : "lamp_o";
            return d.motion().want ? "lamp_g" : d.motion().moving() ? "lamp_a" : "lamp_r";
        }
        if (e instanceof KeypadEntity k) {
            if (k.out() || k.say == KeypadEntity.Say.DENIED) return time % 6 < 3 ? "lamp_r" : "lamp_o";
            if (k.say == KeypadEntity.Say.GRANTED || k.say == KeypadEntity.Say.SET) return "lamp_g";
            if (d != null && !k.set) return flash ? "lamp_a" : "lamp_o";                                       // (it wants a code set)
        }
        if (d == null) return "lamp_o";
        if (!d.timed()) return d.motion().want ? flash ? "lamp_r" : "lamp_o" : "lamp_g";
        if (d.blocked() || d.held()) return flash ? "lamp_r" : "lamp_o";
        if (d.motion().moving() || d.cycling()) return "lamp_a";
        if (d.motion().at >= 1) return "lamp_g";
        return d.locked() ? flash ? "lamp_r" : "lamp_o" : "lamp_r";
    }

    /** What a keypad's display says to anybody who looks at it: never which numbers. */
    static String text(KeypadEntity k) {
        if (k.out()) return tr("out");
        return switch (k.say) {
            case GRANTED -> tr("granted"); case DENIED -> tr("denied"); case SET -> tr("set"); case DIFFERENT -> tr("different"); case SHORT -> tr("short"); case OUT -> tr("out"); case CARD -> tr("card"); case LOCKED -> tr("locked"); case NO_DOOR -> tr("no_door");
            case NONE -> k.dots > 0 ? "•".repeat(Math.min(k.dots, 8)) : "";
        };
    }

    static String tr(String k) { return Component.translatable("keypad.backrooms." + k).getString(); }

    @Override
    public void extractRenderState(T e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.mesh = GateMesh.of("box_" + e.kind().name().toLowerCase(java.util.Locale.ROOT), true);
        s.yaw = (float) Math.toRadians(-e.getBlockState().getValue(BoxBlock.FACING).toYRot());
        s.lamp = lamp(e, e.getLevel().getGameTime());
        s.in = e.pressed <= 0 ? "" : e.kind() == BoxBlock.Kind.KEYPAD ? "k" + (e.key == KeypadEntity.CLEAR ? "c" : e.key == KeypadEntity.ENTER ? "e" : e.key < 10 ? e.key : "?") : "button";
        s.text = e instanceof KeypadEntity k ? text(k) : e instanceof ReaderEntity r ? "" + r.least() : "";
        s.reader = e instanceof ReaderEntity;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
            Vector3f n = new Vector3f();
            for (GateMesh.Group g : s.mesh.groups) {
                boolean lamp = g.name().startsWith("lamp"), in = g.name().equals(s.in);
                if (lamp && !g.name().equals(s.lamp)) continue;
                int light = lamp && !g.name().equals("lamp_o") || in && s.in.startsWith("k") ? GateMesh.FULL : s.lightCoords;
                float z = in ? -.4f / 16 : 0;
                for (int i = 0, v = 0; i < g.lit().length; i++) {
                    p.pose().transformDirection(g.normal()[i * 3], g.normal()[i * 3 + 1], g.normal()[i * 3 + 2], n).normalize();
                    for (int c = 0; c < 4; c++, v += 7)
                        vc.addVertex(p.pose(), g.at()[v], g.at()[v + 1], g.at()[v + 2] + z).setColor(0xFFFFFFFF).setUv(g.at()[v + 3], g.at()[v + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
                }
            }
        });
        if (!s.text.isEmpty()) {
            Font f = Minecraft.getInstance().font;
            float w = f.width(s.text), k = Math.min(1.1f / 16 / 8, 3.6f / 16 / w);
            if (s.reader) pose.translate(9.35f / 16, 7.3f / 16, 3.08f / 16); else pose.translate(7.25f / 16, 11.6f / 16, 2.58f / 16);
            pose.scale(k, -k, k);
            out.submitText(pose, -w / 2, -4, Component.literal(s.text).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, GateMesh.FULL, 0xFFFFC247, 0, 0);
        }
        pose.popPose();
    }
}
