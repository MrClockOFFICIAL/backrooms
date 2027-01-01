package net.lal.backrooms.facility.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.FrameBlock;
import net.lal.backrooms.facility.ShutterBlock;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.Wear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Dents, claw marks and scorching on reinforced blocks near enough to see. (Those on a door go with its leaves: {@link DoorRenderer}.) */
final class WearRenderer {
    private WearRenderer() {}

    private static final Identifier MARKS = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/door_damage.png");
    private static final int FAR = 40;

    private record Mark(BlockPos at, Direction face, int kind, int stage, int light) {}
    private static List<Mark> near = List.of();

    static void init() { LevelRenderEvents.COLLECT_SUBMITS.register(WearRenderer::submit); }

    /** Twice a second: which there are. */
    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { near = List.of(); return; }
        if (mc.level.getGameTime() % 10 != 0) return;
        List<Mark> l = new ArrayList<>();
        BlockPos o = mc.player.blockPosition();
        for (int cx = o.getX() - FAR >> 4; cx <= o.getX() + FAR >> 4; cx++) for (int cz = o.getZ() - FAR >> 4; cz <= o.getZ() + FAR >> 4; cz++) {
            var c = mc.level.getChunkSource().getChunkNow(cx, cz);
            List<Integer> all = c == null ? null : c.getAttached(Wear.MARKS);
            if (all == null) continue;
            for (int m : all) {
                BlockPos p = Wear.pos(m, cx, cz);
                Direction f = Wear.face(m);
                if (!p.closerThan(o, FAR)) continue;
                BlockState s = mc.level.getBlockState(p);
                if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FrameBlock || s.getBlock() instanceof ShutterBlock || !Wear.shows(s) || !s.isFaceSturdy(mc.level, p, f)) continue;
                int light = LightCoordsUtil.getLightCoords(mc.level, p.relative(f));
                for (int k = 0; k < 3; k++) if (Wear.stage(m, k) > 0) l.add(new Mark(p, f, k, Wear.stage(m, k), light));
            }
        }
        near = l;
    }

    private static void submit(LevelRenderContext c) {
        List<Mark> l = near;
        if (l.isEmpty()) return;
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        PoseStack pose = c.poseStack();
        c.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityTranslucent(MARKS), (p, vc) -> {
            for (Mark m : l) {
                Direction f = m.face, r = f.getAxis() == Direction.Axis.Y ? Direction.EAST : f.getClockWise(), u = f.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
                float out = .5f + .003f + m.kind * .0006f, x = (float) (m.at.getX() + .5 - cam.x), y = (float) (m.at.getY() + .5 - cam.y), z = (float) (m.at.getZ() + .5 - cam.z);
                float turn = (m.at.hashCode() & 1) == 0 ? 1 : -1;                                                        // (not every one the same way round)
                for (int i = 0; i < 4; i++) {
                    float a = i == 1 || i == 2 ? .5f : -.5f, b = i >= 2 ? .5f : -.5f;
                    if (back(r, u, f)) a = -a;
                    vc.addVertex(p.pose(), x + f.getStepX() * out + r.getStepX() * a + u.getStepX() * b, y + f.getStepY() * out + r.getStepY() * a + u.getStepY() * b, z + f.getStepZ() * out + r.getStepZ() * a + u.getStepZ() * b)
                            .setColor(-1).setUv((m.kind + .5f + a * turn) / 3, (m.stage - 1 + .5f - b) / 3).setOverlay(OverlayTexture.NO_OVERLAY).setLight(m.light).setNormal(p, f.getStepX(), f.getStepY(), f.getStepZ());
                }
            }
        });
    }

    /** Whether going right, then up, faces away from {@code f} (so the corners have to go the other way about). */
    private static boolean back(Direction r, Direction u, Direction f) {
        var n = r.getUnitVec3i().cross(u.getUnitVec3i());
        return n.getX() * f.getStepX() + n.getY() * f.getStepY() + n.getZ() * f.getStepZ() < 0;
    }

    /** What a door's leaves have been through: {x, y, 1 from in front, kind, stage}. */
    static List<int[]> on(DoorEntity d) {
        List<int[]> l = null;
        for (int v = 0; v < d.kind().h(); v++) for (int u = 1; u <= d.kind().w(); u++) for (int side = 0; side < 2; side++) {
            int m = Wear.on(d.getLevel(), DoorBlock.cell(d.getBlockPos(), d.facing(), u, v), side == 1 ? d.facing() : d.facing().getOpposite());
            if (m != 0) for (int k = 0; k < 3; k++) if (Wear.stage(m, k) > 0) { if (l == null) l = new ArrayList<>(); l.add(new int[]{u, v, side, k, Wear.stage(m, k)}); }
        }
        return l == null ? List.of() : l;
    }
}
