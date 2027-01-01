package net.lal.backrooms.clock.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.clock.TownBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The hands of every clock on every wall near the player: they all keep the tower's time, except in one house in thirty, today. */
final class TownClocks {
    private TownClocks() {}

    private static final int REACH = 26, UP = 7, DOWN = 6;
    private record Dial(BlockPos at, Direction face) {}
    private static List<Dial> now = new ArrayList<>(), next = new ArrayList<>();
    private static int layer = -DOWN;
    private static BlockPos mid = BlockPos.ZERO;

    /** A layer of blocks a tick: the whole of what's round the player every fourteen. */
    static void tick(boolean here) {
        Minecraft mc = Minecraft.getInstance();
        if (!here || mc.player == null) { now.clear(); next.clear(); layer = -DOWN; return; }
        if (layer == -DOWN) mid = mc.player.blockPosition();
        ClientLevel l = mc.level;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            BlockState s = l.getBlockState(m.set(mid.getX() + x, mid.getY() + layer, mid.getZ() + z));
            if (s.is(TownBlocks.CLOCK)) next.add(new Dial(m.immutable(), s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        if (++layer > UP) { layer = -DOWN; now = next; next = new ArrayList<>(); }
    }

    /** How wrong the clocks of that house are today, in hours: nearly always not at all. */
    static double wrong(BlockPos b, long day) {
        long h = (b.getX() >> 4) * 341873128712L ^ (b.getZ() >> 4) * 132897987541L ^ day * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return Math.floorMod(h, 30) == 0 ? 1 + Math.floorMod(h >> 8, 4400) / 400.0 : 0;
    }

    static void draw(PoseStack pose, SubmitNodeCollector out, double time, Vec3 cam) {
        ClientLevel l = Minecraft.getInstance().level;
        long day = (long) Math.floor((time + 6000) / 24000);
        for (Dial d : now) {
            if (cam.distanceToSqr(Vec3.atCenterOf(d.at)) > 40 * 40) continue;
            int light = l.getBrightness(LightLayer.SKY, d.at) << 20 | l.getBrightness(LightLayer.BLOCK, d.at) << 4;
            double off = TownSky.thirteenth >= 0 ? 0 : wrong(d.at, day), t = time + off * 1000;
            pose.pushPose();
            pose.translate(d.at.getX() + .5, d.at.getY() + .5, d.at.getZ() + .5);
            pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-d.face.toYRot())));
            hand(pose, out, TownSky.hour(t) * 30, .2f, .055f, -.385f, light);
            hand(pose, out, TownSky.minute(t) * 30, .31f, .036f, -.37f, light);
            pose.popPose();
        }
    }

    private static void hand(PoseStack pose, SubmitNodeCollector out, double degrees, float len, float wide, float z, int light) {
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotationZ((float) -Math.toRadians(degrees)));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(TownSky.tex("metal")), (p, vc) -> TownSky.quad(vc, p.pose(), -wide / 2, -.05f, wide / 2, len, z, 0, 0, .5f, 1, 0xFF2A282C, light));
        pose.popPose();
    }
}
