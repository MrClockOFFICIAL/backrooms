package net.lal.backrooms.facility.client;

import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.DoorKind.Style;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Industrial doors. The leaves go into the wall: they're cut off at the inside edge of the frame as they pass it, so nothing ever shows beside it. */
public final class DoorRenderer implements BlockEntityRenderer<DoorEntity, DoorRenderer.State> {
    private static final Identifier WEAR = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/door_wear.png");

    /** Where a style's words go: the middle of the first line, up from the floor as a share of the height, the letters' height in blocks, how far out from the middle, and the colour. */
    private record Words(float y, float size, float z, int colour) {}

    private static Words words(DoorKind k) {
        return switch (k.style()) {
            case FACILITY -> new Words(.17f, .075f, 3.35f, 0xFF9A9A94);
            case BULKHEAD -> new Words(.47f, Math.min(.44f, k.w() * .115f), 4.9f, 0xFFCECAC2);
            case BOLTED -> new Words(.70f, k.h() * .055f, 4.95f, 0xFFB8B4AA);
            case CHEVRON -> new Words(.12f, .1f, 4.3f, 0xFFB8B4AA);
            case BLAST -> new Words(.80f, .09f, 4.4f, 0xFF7A7C80);
            case VAULT -> new Words(.80f, .12f, 5.1f, 0xFFB8B4AA);
        };
    }

    public static final class State extends BlockEntityRenderState {
        GateMesh mesh;
        DoorKind kind;
        List<DoorKind.Leaf> leaves;
        float at, bolts, yaw;
        boolean lift, warn;
        double clock;
        String[] words;
        long seed;
        /** What it's been through: {x, y, 1 from in front or 0, kind, stage} for each. */
        List<int[]> marks = List.of();
        int[] light;
        List<Piece> worn = List.of();
        List<Letter> letters = List.of();
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 160; }

    @Override
    public void extractRenderState(DoorEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.mesh = null;
        if (e.getLevel() == null) return;
        var at = e.getLevel().getBlockState(e.getBlockPos());                       // (one door put where another was, both in a tick: the game keeps the old one's works in a cell that isn't its first)
        if (!(at.getBlock() instanceof DoorBlock) || at.getValue(DoorBlock.U) != 1 || at.getValue(DoorBlock.V) != 0) return;
        DoorKind k = s.kind = e.kind();
        s.mesh = GateMesh.of("door_" + k.id(), true);
        s.lift = e.lift();
        s.leaves = k.leaves(s.lift);
        s.at = (float) (e.was + (e.motion().drawn() - e.was) * pt);
        s.bolts = (float) (e.wasBolts + (e.motion().bolts - e.wasBolts) * pt);
        s.warn = e.motion().moving() || e.blocked();
        s.clock = e.getLevel().getGameTime() + pt;
        s.words = e.words();
        s.seed = e.getBlockPos().asLong() * 0x9E3779B97F4A7C15L;
        Direction f = e.facing();
        s.yaw = (float) Math.toRadians(-f.toYRot());
        s.marks = WearRenderer.on(e);
        s.worn = worn(e, s);
        s.letters = letters(e, s);
        int w = k.w() + 2, h = k.h() + 1;
        int[] l = new int[w * h * 2];
        for (int v = 0; v < h; v++) for (int u = 0; u < w; u++) {
            BlockPos p = DoorBlock.cell(e.getBlockPos(), f, u, v);
            l[(v * w + u) * 2] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(f));
            l[(v * w + u) * 2 + 1] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(f.getOpposite()));
        }
        s.light = l;
    }

    /** What falls on this spot (in blocks from the left of the frame), from in front of the door or behind it. */
    private static int light(State s, float x, float y, float nz) {
        int w = s.kind.w() + 2, h = s.kind.h() + 1, i = (Math.clamp((int) Math.floor(y), 0, h - 1) * w + Math.clamp((int) Math.floor(x), 0, w - 1)) * 2;
        return nz > .4f ? s.light[i] : nz < -.4f ? s.light[i + 1] : LightCoordsUtil.max(s.light[i], s.light[i + 1]);
    }

    /** How a part of the door sits now: {@code at} open, {@code bolts} drawn back. Null: it doesn't move. */
    static Matrix4f moved(State s, GateMesh.Group g) {
        String n = g.name();
        if (n.equals("still") || n.startsWith("amber")) return null;
        if (n.startsWith("clamp")) return new Matrix4f().translate(g.px(), g.py(), g.pz()).rotateY((float) Math.toRadians(g.speed()) * s.bolts).translate(-g.px(), -g.py(), -g.pz());   // (on the frame: it swings clear and stays there)
        DoorKind k = s.kind;
        int i = n.endsWith("b") && s.leaves.size() > 1 ? 1 : 0;
        DoorKind.Leaf f = s.leaves.get(i);
        Matrix4f m = new Matrix4f().translate((float) f.dx() * s.at, (float) f.dy() * s.at, 0);
        boolean single = s.leaves.size() == 1;
        if (k.style() == Style.VAULT) {                                                                          // it rolls aside, on its edge
            float r = k.w() / 2f;
            m.translate(1 + r, r, 0).rotateZ(-(float) f.dx() * s.at / r).translate(-1 - r, -r, 0);
        }
        if (n.startsWith("pin")) {
            float d = g.amp() * s.bolts;
            if (g.axis() == 1) m.translate(0, d, 0); else m.translate(d, 0, 0);
        } else if (n.startsWith("wheel")) m.translate(g.px(), g.py(), g.pz()).rotateZ((float) Math.toRadians(g.speed()) * s.bolts).translate(-g.px(), -g.py(), -g.pz());
        return m;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.mesh == null) return;
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-1.5f, 0, -.5f);                                                                          // the left side of the frame is at nothing
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
            for (GateMesh.Group g : s.mesh.groups) {
                boolean on = g.name().startsWith("amber") ? s.warn && s.clock % 14 < 8 : !s.warn || s.clock % 10 < 5;    // (the lights at a bulkhead's seam burn, and blink while it moves)
                Matrix4f m = moved(s, g);
                draw(vc, p.pose(), m, g, s, on, m != null && !g.name().startsWith("clamp"));
            }
        });
        wear(s, pose, out);
        letters(s, pose, out);
        pose.popPose();
    }

    private static void draw(VertexConsumer vc, Matrix4f pose, Matrix4f m, GateMesh.Group g, State s, boolean on, boolean cut) {
        float[] q = new float[10 * 5], r = new float[10 * 5];
        Vector3f p = new Vector3f(), n = new Vector3f(), wn = new Vector3f();
        float x0 = 1, x1 = s.kind.w() + 1, y1 = s.kind.h();
        for (int i = 0, v = 0; i < g.lit().length; i++, v += 28) {
            n.set(g.normal()[i * 3], g.normal()[i * 3 + 1], g.normal()[i * 3 + 2]);
            if (m != null) m.transformDirection(n);
            boolean lit = on && g.lit()[i];
            float ax = 9e9f, bx = -9e9f, by = -9e9f;
            for (int c = 0; c < 4; c++) {
                int a = v + c * 7;
                p.set(g.at()[a], g.at()[a + 1], g.at()[a + 2]);
                if (m != null) m.transformPosition(p);
                q[c * 5] = p.x; q[c * 5 + 1] = p.y; q[c * 5 + 2] = p.z;
                q[c * 5 + 3] = g.at()[a + (lit ? 5 : 3)];
                q[c * 5 + 4] = g.at()[a + (lit ? 6 : 4)];
                ax = Math.min(ax, p.x); bx = Math.max(bx, p.x); by = Math.max(by, p.y);
            }
            int count = 4;
            float[] from = q;
            if (cut && (ax < x0 || bx > x1 || by > y1)) {
                if (bx <= x0 + 1e-4f || ax >= x1 - 1e-4f) continue;
                count = clip(q, 4, r, 0, x0, 1);
                count = clip(r, count, q, 0, x1, -1);
                count = clip(q, count, r, 1, y1, -1);
                from = r;
                if (count < 3) continue;
            }
            pose.transformDirection(n, wn).normalize();
            for (int c = 1; c + 1 < count; c += 2) {
                put(vc, pose, from, 0, wn, n.z, s, lit);
                put(vc, pose, from, c, wn, n.z, s, lit);
                put(vc, pose, from, c + 1, wn, n.z, s, lit);
                put(vc, pose, from, Math.min(c + 2, count - 1), wn, n.z, s, lit);
            }
        }
    }

    private static void put(VertexConsumer vc, Matrix4f pose, float[] q, int c, Vector3f n, float nz, State s, boolean lit) {
        int i = c * 5;
        vc.addVertex(pose, q[i], q[i + 1], q[i + 2]).setColor(0xFFFFFFFF).setUv(q[i + 3], q[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(lit ? GateMesh.FULL : light(s, q[i], q[i + 1], nz)).setNormal(n.x, n.y, n.z);
    }

    /** Keeps the part of a shape on one side of a plane: {@code side} 1 keeps what's above {@code at}, -1 what's below. Returns how many corners are left. */
    static int clip(float[] in, int n, float[] out, int axis, float at, int side) {
        int k = 0;
        for (int i = 0; i < n; i++) {
            int a = i * 5, b = (i + 1) % n * 5;
            float da = (in[a + axis] - at) * side, db = (in[b + axis] - at) * side;
            if (da >= 0) { System.arraycopy(in, a, out, k++ * 5, 5); }
            if (da >= 0 != db >= 0) {
                float t = da / (da - db);
                for (int j = 0; j < 5; j++) out[k * 5 + j] = in[a + j] + (in[b + j] - in[a + j]) * t;
                k++;
            }
        }
        return k;
    }

    private static final Identifier DAMAGE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/door_damage.png");

    /** A piece of a mark, already cut to the steel it's on: which leaf, which side, and its corners as the door stands shut (x, y, z, u, v). */
    private record Piece(int leaf, boolean front, boolean damage, float[] q, int n) {}
    /** What's on one door, worked out once: again only if it has been hit since, or is another door by now. */
    private record Worn(GateMesh mesh, long seed, int marks, List<Piece> pieces) {}
    private static final java.util.Map<DoorEntity, Worn> WORN = new java.util.WeakHashMap<>();
    /** The flat steel of each leaf that marks can be on, by mesh: [leaf * 2 + 1 in front or 0], each {x, y} for four corners and z. */
    private static final java.util.Map<GateMesh, List<List<float[]>>> STEEL = new java.util.WeakHashMap<>();

    static List<List<float[]>> steel(GateMesh mesh, DoorKind k, int leaves) {
        return STEEL.computeIfAbsent(mesh, m -> {
            List<List<float[]>> l = new java.util.ArrayList<>();
            for (int i = 0; i < 4; i++) l.add(new java.util.ArrayList<>());
            for (GateMesh.Group g : m.groups) {
                String n = g.name();
                if (n.equals("still") || n.startsWith("amber") || n.startsWith("clamp") || n.startsWith("pin") || n.startsWith("wheel")) continue;
                int leaf = n.endsWith("b") && leaves > 1 ? 1 : 0;
                for (int f = 0; f < g.lit().length; f++) {
                    float nz = g.normal()[f * 3 + 2];
                    if (Math.abs(nz) < .999f || g.lit()[f]) continue;
                    float z = g.at()[f * 28 + 2];
                    if ((z - .5f) * nz < face(k) - 1.6f / 16) continue;                                          // (deep in the works: nothing gets at it)
                    float[] q = new float[9];
                    for (int c = 0; c < 4; c++) { q[c * 2] = g.at()[f * 28 + c * 7]; q[c * 2 + 1] = g.at()[f * 28 + c * 7 + 1]; }
                    q[8] = z;
                    l.get(leaf * 2 + (nz > 0 ? 1 : 0)).add(q);
                }
            }
            return l;
        });
    }

    /** No two alike: scratches, dents and grime, the same ones for ever at one spot in the world. And over them what's been done to it since. */
    private static List<Piece> worn(DoorEntity e, State s) {
        DoorKind k = s.kind;
        if (k.style() == Style.VAULT) return List.of();
        int marks = java.util.Arrays.deepHashCode(s.marks.toArray());
        Worn w = WORN.get(e);
        if (w != null && w.mesh == s.mesh && w.seed == s.seed && w.marks == marks) return w.pieces;
        List<List<float[]>> steel = steel(s.mesh, k, s.leaves.size());
        List<Piece> l = new java.util.ArrayList<>();
        Random r = new Random(s.seed);
        for (int i = 0, all = k.w() * k.h() * 2 + 2; i < all; i++) {
            int leaf = r.nextInt(s.leaves.size()), kind = r.nextInt(8);
            boolean front = r.nextBoolean();
            float size = .25f + r.nextFloat() * .4f, x = 1 + r.nextFloat() * k.w(), y = r.nextFloat() * k.h(), a = r.nextFloat() * 6.28f;
            patch(l, steel, leaf, front, false, i, x, y, a, size, kind % 4 / 4f, kind / 4 / 2f, 1 / 4f, 1 / 2f);
        }
        int i = 40;
        for (int[] m : s.marks) for (int leaf = 0; leaf < s.leaves.size(); leaf++) patch(l, steel, leaf, m[2] == 1, true, i++, m[0] + .5f, m[1] + .5f, 0, 1, m[3] / 3f, (m[4] - 1) / 3f, 1 / 3f, 1 / 3f);
        WORN.put(e, new Worn(s.mesh, s.seed, marks, l));
        return l;
    }

    /** One mark on one leaf: only where there's steel under it, and lying on that steel, so nothing of it hangs in the air when the leaf moves. */
    private static void patch(List<Piece> out, List<List<float[]>> steel, int leaf, boolean front, boolean damage, int i, float x, float y, float a, float size, float u0, float v0, float du, float dv) {
        float[] q = new float[80], t = new float[80], whole = new float[20];
        for (int c = 0; c < 4; c++) {
            float cx = c == 1 || c == 2 ? .5f : -.5f, cy = c >= 2 ? .5f : -.5f;
            whole[c * 5] = x + (cx * (float) Math.cos(a) - cy * (float) Math.sin(a)) * size;
            whole[c * 5 + 1] = y + (cx * (float) Math.sin(a) + cy * (float) Math.cos(a)) * size;
            whole[c * 5 + 3] = u0 + (cx + .5f) * du;
            whole[c * 5 + 4] = v0 + (.5f - cy) * dv;
        }
        for (float[] f : steel.get(leaf * 2 + (front ? 1 : 0))) {
            float z = f[8] + (front ? 1 : -1) * (.002f + i * .0001f), turn = 0;
            for (int c = 0; c < 4; c++) { int d = (c + 1) % 4; turn += f[c * 2] * f[d * 2 + 1] - f[d * 2] * f[c * 2 + 1]; }
            System.arraycopy(whole, 0, q, 0, 20);
            int n = 4;
            for (int c = 0; c < 4 && n >= 3; c++) {
                int d = (c + 1) % 4;
                n = cut(q, n, t, f[c * 2], f[c * 2 + 1], f[d * 2], f[d * 2 + 1], turn > 0 ? 1 : -1);
                float[] o = q; q = t; t = o;
            }
            if (n < 3) continue;
            float[] keep = java.util.Arrays.copyOf(q, n * 5);
            for (int c = 0; c < n; c++) keep[c * 5 + 2] = z;
            out.add(new Piece(leaf, front, damage, keep, n));
        }
    }

    /** Keeps what's on the inner side of the line from a to b. */
    private static int cut(float[] in, int n, float[] out, float ax, float ay, float bx, float by, int side) {
        int k = 0;
        for (int i = 0; i < n; i++) {
            int a = i * 5, b = (i + 1) % n * 5;
            float da = ((bx - ax) * (in[a + 1] - ay) - (by - ay) * (in[a] - ax)) * side, db = ((bx - ax) * (in[b + 1] - ay) - (by - ay) * (in[b] - ax)) * side;
            if (da >= 0) System.arraycopy(in, a, out, k++ * 5, 5);
            if (da >= 0 != db >= 0) { float t = da / (da - db); for (int j = 0; j < 5; j++) out[k * 5 + j] = in[a + j] + (in[b + j] - in[a + j]) * t; k++; }
        }
        return k;
    }

    /** For tests: every mark's corners as the door stands shut (x, y, z in blocks from the left of the frame), and whether the mark is on the second leaf. */
    public static java.util.Map<float[], Boolean> marksOn(DoorEntity e) {
        DoorRenderer r = new DoorRenderer();
        State s = r.createRenderState();
        r.extractRenderState(e, s, 0, Vec3.ZERO, null);
        java.util.Map<float[], Boolean> m = new java.util.LinkedHashMap<>();
        for (Piece p : s.worn) { float[] q = new float[p.n * 3]; for (int c = 0; c < p.n; c++) System.arraycopy(p.q, c * 5, q, c * 3, 3); m.put(q, p.leaf == 1); }
        return m;
    }

    /** For tests: the middle of every letter as the door stands shut {x, y, z, half its width, half its height}, and whether it's on the second leaf. */
    public static java.util.Map<float[], Boolean> lettersOn(DoorEntity e) {
        DoorRenderer r = new DoorRenderer();
        State s = r.createRenderState();
        r.extractRenderState(e, s, 0, Vec3.ZERO, null);
        java.util.Map<float[], Boolean> m = new java.util.LinkedHashMap<>();
        for (Letter l : s.letters) m.put(new float[]{1 + l.x, l.y, .5f + l.side * words(e.kind()).z / 16, l.wide / 2, l.px * 3.5f}, l.leaf == 1);
        return m;
    }

    private static void wear(State s, PoseStack pose, SubmitNodeCollector out) {
        if (s.worn.isEmpty()) return;
        for (int kind = 0; kind < 2; kind++) {
            boolean damage = kind == 1;
            if (damage && s.marks.isEmpty()) continue;
            out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(damage ? DAMAGE : WEAR), (p, vc) -> {
                float[] q = new float[80], t = new float[80];
                Vector3f n = new Vector3f();
                for (Piece w : s.worn) {
                    if (w.damage != damage) continue;
                    DoorKind.Leaf f = s.leaves.get(w.leaf);
                    System.arraycopy(w.q, 0, t, 0, w.n * 5);
                    for (int c = 0; c < w.n; c++) { t[c * 5] += (float) f.dx() * s.at; t[c * 5 + 1] += (float) f.dy() * s.at; }
                    int m = clip(t, w.n, q, 0, 1, 1);                                                            // and cut off where the leaf goes into the wall
                    m = clip(q, m, t, 0, s.kind.w() + 1, -1);
                    m = clip(t, m, q, 1, s.kind.h(), -1);
                    if (m < 3) continue;
                    p.pose().transformDirection(0, 0, w.front ? 1 : -1, n).normalize();
                    for (int c = 1; c + 1 < m; c += 2) for (int d : new int[]{0, c, c + 1, Math.min(c + 2, m - 1)}) put(vc, p.pose(), q, d, n, w.front ? 1 : -1, s, false);
                }
            });
        }
    }

    /** How far out from the middle most of a leaf's face is. */
    private static float face(DoorKind k) {
        return (switch (k.style()) { case FACILITY -> 3.1f; case BOLTED -> 4.9f; case CHEVRON -> 4.05f; case BULKHEAD -> 4.55f; case BLAST -> 4.05f; case VAULT -> 5f; }) / 16;
    }

    /** One letter: how far along the opening its middle is as the door stands shut, how high, which leaf it's painted on, and which side (1 in front, -1 behind). */
    private record Letter(String c, float x, float y, float wide, float px, int leaf, int side) {}
    private record Said(GateMesh mesh, String words, boolean lift, List<Letter> letters) {}
    private static final java.util.Map<DoorEntity, Said> SAID = new java.util.WeakHashMap<>();

    /** Where the letters go. Two leaves share the words between them, and they keep clear of the seam: each letter wholly on one leaf, with steel behind it and nothing before it. */
    private static List<Letter> letters(DoorEntity e, State s) {
        String all = s.words[0] + "\n" + s.words[1];
        Said was = SAID.get(e);
        if (was != null && was.mesh == s.mesh && was.lift == s.lift && was.words.equals(all)) return was.letters;
        List<Letter> l = new java.util.ArrayList<>();
        DoorKind k = s.kind;
        Words w = words(k);
        Font font = Minecraft.getInstance().font;
        List<List<float[]>> steel = steel(s.mesh, k, s.leaves.size());
        for (int line = 0; line < 2; line++) {
            String t = s.words[line];
            if (t.isBlank()) continue;
            float size = line == 0 ? w.size : w.size * .5f, y = w.y * k.h() - (line == 0 ? 0 : w.size * .95f);
            List<Letter> best = null;
            int least = Integer.MAX_VALUE;
            for (int step = 0; step <= (s.leaves.size() > 1 ? 20 : 0) && least > 0; step++) {
                float apart = step / 32f, px = Math.min(size / 7, (k.w() - .5f - 2 * apart) / font.width(t)), x = -font.width(t) * px / 2;
                List<Letter> now = new java.util.ArrayList<>();
                int bad = 0;
                for (int i = 0; i < t.length(); i++) {
                    String c = t.substring(i, i + 1);
                    float cw = font.width(c) * px, mid = x + cw / 2;
                    x += cw;
                    if (!c.isBlank()) for (int side = -1; side < 2; side += 2) {
                        float at = k.w() / 2f + side * mid;
                        int leaf = s.leaves.size() > 1 && at > k.w() / 2f + k.zigzag(y) ? 1 : 0;
                        if (s.leaves.size() > 1) at += leaf == 1 ? apart : -apart;
                        now.add(new Letter(c, at, y, cw, px, leaf, side));
                        for (int dx = -1; dx < 2; dx += 2) for (int dy = -1; dy < 2; dy += 2) if (!backed(steel.get(leaf * 2 + (side == 1 ? 1 : 0)), 1 + at + dx * cw * .42f, y + dy * px * 3.2f, .5f + side * w.z / 16, side)) bad++;
                    }
                }
                if (bad < least) { least = bad; best = now; }
            }
            l.addAll(best);
        }
        SAID.put(e, new Said(s.mesh, all, s.lift, l));
        return l;
    }

    /** Whether there's steel close behind this spot, and none before it. */
    private static boolean backed(List<float[]> steel, float x, float y, float z, int side) {
        boolean behind = false;
        for (float[] f : steel) {
            boolean plus = true, minus = true;
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) % 4;
                float t = (f[d * 2] - f[c * 2]) * (y - f[c * 2 + 1]) - (f[d * 2 + 1] - f[c * 2 + 1]) * (x - f[c * 2]);
                if (t < -1e-4f) plus = false;
                if (t > 1e-4f) minus = false;
            }
            if (!plus && !minus) continue;
            float out = (z - f[8]) * side;                                                                          // how far the letter stands off this piece
            if (out < 0) return false;
            if (out < .04f) behind = true;
        }
        return behind;
    }

    private static void letters(State s, PoseStack pose, SubmitNodeCollector out) {
        DoorKind k = s.kind;
        Words w = words(k);
        Font font = Minecraft.getInstance().font;
        for (Letter l : s.letters) {
            DoorKind.Leaf f = s.leaves.get(l.leaf);
            float now = l.x + (float) f.dx() * s.at, up = l.y + (float) f.dy() * s.at;
            if (now - l.wide / 2 < 0 || now + l.wide / 2 > k.w() || up + l.px * 7 > k.h()) continue;                    // gone into the wall
            pose.pushPose();
            pose.translate(1 + now, up, .5f + l.side * w.z / 16);
            if (l.side == -1) pose.mulPose(new Matrix4f().rotationY((float) Math.PI));
            pose.scale(l.px, -l.px, l.px);
            out.submitText(pose, -font.width(l.c) / 2f, -4, Component.literal(l.c).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, light(s, 1 + now, up, l.side), w.colour, 0, 0);
            pose.popPose();
        }
    }
}
