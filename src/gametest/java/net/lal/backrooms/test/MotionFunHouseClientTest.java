package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Blocks;
import net.lal.backrooms.level94.MotionCastle;
import net.lal.backrooms.level94.MotionFun;
import net.lal.backrooms.level94.MotionPlan;
import net.minecraft.core.BlockPos;

/** The castle's fun-house: two floors of rooms, ball pits, stairs up, and a clear way from the door to the ladder. */
public class MotionFunHouseClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set 2000");
            server.runCommand("gamerule advance_time false");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.computeOnServer(s -> Level94.enter(s.getPlayerList().getPlayers().get(0)));
            int cx = MotionPlan.CASTLE_X, cz = MotionPlan.CASTLE_Z, F = MotionFun.FLOOR;
            String wrong = server.computeOnServer(s -> {
                var L = Level94.level(s);
                int pits = 0;
                for (BlockPos q : BlockPos.betweenClosed(cx - 12, F - 1, cz - 32, cx + 48, F, cz + 28)) if (L.getBlockState(q).is(Level94Blocks.BALL_PIT)) pits++;
                System.out.println("[funhouse] ball pit blocks: " + pits);
                if (pits < 150) return "only " + pits + " blocks of ball pit";
                // from the square: up the mountain, into the castle, to the King, up to the hall, and all the way down to the fun-house and its rooms
                Set<BlockPos> seen = walk(L, MotionPlan.SPAWN);
                System.out.println("[funhouse] places you can walk to: " + seen.size());
                Map<String, BlockPos> want = new LinkedHashMap<>();
                want.put("the castle gate", MotionCastle.GATE_AT);
                want.put("the King", MotionCastle.KING_AT);
                want.put("the great hall", new BlockPos(cx + 3, MotionCastle.TOP + 12, cz - 2));
                want.put("the castle wall's walk", new BlockPos(cx + 17, MotionCastle.TOP + 8, cz));
                want.put("the fun-house", new BlockPos(cx - 5, F, cz - 4));
                want.put("the first deck", new BlockPos(cx + 14, F + 4, cz + 2));
                want.put("the second deck", new BlockPos(cx + 18, F + 8, cz + 2));
                want.put("the third deck", new BlockPos(cx + 18, F + 12, cz + 2));
                want.put("the top deck", new BlockPos(cx + 18, F + 16, cz + 2));
                for (int k = 0; k < 5; k++) want.put("side room " + k, new BlockPos(cx - (MotionFun.U0 + 6 + k * 11), F, cz - 22));
                StringBuilder out = new StringBuilder();
                want.forEach((n, p) -> { if (seen.stream().noneMatch(q -> q.distManhattan(p) <= 2)) out.append(n).append("; "); });
                return out.isEmpty() ? null : "you can't get to: " + out;
            });
            System.out.println("[funhouse] " + (wrong == null ? "everywhere can be reached" : wrong));
            if (wrong != null) throw new AssertionError(wrong);
        } finally {
            Level94.noSpawns = false;
        }
    }

    /** Everywhere you can walk, jump, climb or drop (up to three blocks) to from here, within the box round the castle and the square. */
    static Set<BlockPos> walk(net.minecraft.server.level.ServerLevel L, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(from);
        seen.add(from);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            double y = top(L, p);
            boolean ladder = L.getBlockState(p).is(net.minecraft.tags.BlockTags.CLIMBABLE);
            if (ladder) for (BlockPos q : new BlockPos[]{p.above(), p.below()}) if (open(L, q) && seen.add(q)) todo.add(q);
            for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(dir);
                if (Math.abs(n.getX()) > 100 || n.getZ() > 30 || n.getZ() < -300) continue;
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos q = n.above(dy);
                    if (!open(L, q) || !L.getBlockState(q).is(net.minecraft.tags.BlockTags.CLIMBABLE) && top(L, q) < 0) continue;
                    if (!ladder && top(L, q) - y > 1.2) break;
                    boolean way = true;                                                     // room to step across at the higher of the two
                    for (int k = dy + 1; dy < 0 && k <= 1; k++) way &= clear(L, n.above(k));
                    if (dy == 1) way &= clear(L, p.above(2));
                    if (way && seen.add(q)) todo.add(q);
                    break;
                }
            }
        }
        return seen;
    }

    private static boolean skip(net.minecraft.world.level.block.state.BlockState s) {
        return s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.is(Level94Blocks.GATE_BARS) || s.is(net.minecraft.tags.BlockTags.CLIMBABLE);
    }

    /** How high you'd stand in this block: on something low in it, or on what's under it; -1 for nothing there. */
    private static double top(net.minecraft.server.level.ServerLevel L, BlockPos p) {
        var s = L.getBlockState(p);
        double h = skip(s) ? 0 : at(L, p);
        if (h > 0) return p.getY() + h;
        double u = skip(L.getBlockState(p.below())) ? 0 : at(L, p.below());
        return u >= 1 ? p.getY() : -1;
    }

    /** The top of what's solid at the middle of this block. */
    private static double at(net.minecraft.server.level.ServerLevel L, BlockPos p) {
        double[] m = {0};
        L.getBlockState(p).getCollisionShape(L, p).forAllBoxes((a, b, c, d, e, f) -> { if (a <= .5 && d >= .5 && c <= .5 && f >= .5) m[0] = Math.max(m[0], e); });
        return m[0];
    }

    /** Room to stand here: nothing over half a block high underfoot, or a whole one with two open above. */
    private static boolean open(net.minecraft.server.level.ServerLevel L, BlockPos p) {
        var s = L.getBlockState(p);
        double h = skip(s) ? 0 : at(L, p);
        return h < 1 && clear(L, p.above()) && (h <= .2 || clear(L, p.above(2)));
    }

    private static boolean clear(net.minecraft.server.level.ServerLevel L, BlockPos p) { return skip(L.getBlockState(p)) || at(L, p) <= .1; }
}
