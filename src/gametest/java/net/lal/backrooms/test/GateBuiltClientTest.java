package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateBlocks.Kind;
import net.lal.backrooms.gate.GateBuild;
import net.lal.backrooms.gate.GateFrame;
import net.lal.backrooms.gate.GateMachine;
import net.lal.backrooms.gate.GateSim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What a device has to have since 31 Dec: scaffolding and bolted feet; and what it needn't: the ramp and the coil towers. Machines two blocks wide, old and new. */
public class GateBuiltClientTest implements FabricClientGameTest {
    private static final BlockPos O = new BlockPos(400, 120, 400);

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    private static GateFrame look(ServerLevel l, BlockPos k) { return GateFrame.look(l, k); }

    private static String why(GateFrame f) { return f.problems.stream().map(x -> x.getString()).toList().toString(); }

    private static int drops(ServerLevel l, Kind k, int t) {
        int n = 0;
        for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, new AABB(O).inflate(30))) { if (e.getItem().is(GateBlocks.of(k, t).asItem())) n += e.getItem().getCount(); e.discard(); }
        return n;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        towers();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 404 124 410");
            ctx.waitTicks(20);
            BlockPos k = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(O.offset(-10, -1, -9), O.offset(20, -1, 14))) s.overworld().setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                return GateBuild.build(s.overworld(), O, 1, true);
            });
            ctx.waitTicks(25);
            server.runOnServer(s -> {
                ServerLevel l = s.overworld();
                GateFrame f = look(l, k);
                check(f.ready(), "built whole, and not ready: " + why(f));
                check(f.steadied && f.towers.size() == 2, "two towers up, and the field isn't steadied: " + f.towers);
                // each of the bolted-down pieces, taken away
                for (Kind w : new Kind[]{Kind.FRAME, Kind.FOOT}) for (BlockPos p : w == Kind.FRAME ? GateFrame.columns(O, Direction.Axis.X) : GateFrame.feet(O, Direction.Axis.X)) {
                    var st = l.getBlockState(p);
                    check(st.is(GateBlocks.of(w, 1)), "no " + w + " at " + p);
                    l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    GateFrame g = look(l, k);
                    check(!g.whole && why(g).contains("bolted down") && why(g).contains(p.getX() + " " + p.getY() + " " + p.getZ()), "without the " + w + " at " + p + ": " + why(g));
                    l.setBlock(p, st, 3);
                }
                check(look(l, k).ready(), "put back, and not ready");
                // the ramp and the towers it can do without
                for (int i = 3; i <= 5; i++) for (int d : new int[]{-2, -1, 1, 2}) l.setBlock(O.offset(i, 0, d), Blocks.AIR.defaultBlockState(), 3);
                check(look(l, k).ready(), "it wants a ramp: " + why(look(l, k)));
                l.destroyBlock(O.offset(-5, 2, 0), true);
                GateFrame g = look(l, k);
                check(g.ready() && !g.steadied && g.towers.size() == 1, "one tower down: " + why(g) + " " + g.towers);
                for (int y = 0; y < 4; y++) check(l.getBlockState(O.offset(-5, y, 0)).isAir(), "part of the tower's still up at " + y);
            });
            ctx.waitTicks(25);
            check(!server.computeOnServer(s -> ((GateMachine) s.overworld().getBlockEntity(k)).sim.towers), "the machine still thinks both towers are up");
            // breaking either half takes both, and gives one back; so does any part of a tower
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                ServerLevel l = s.overworld();
                ServerPlayer me = s.getPlayerList().getPlayers().getFirst();
                me.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                BlockPos w = O.offset(0, 0, 11);
                for (Kind q : new Kind[]{Kind.GENERATOR, Kind.PUMP}) for (int t = 1; t <= 3; t++) for (int half = 0; half < 2; half++) for (Direction d : Direction.Plane.HORIZONTAL) {
                    drops(l, q, t);
                    me.snapTo(w.getX() + .5, w.getY() + 3, w.getZ() + 1.5);
                    var st = GateBlocks.of(q, t).defaultBlockState().setValue(GateBlocks.FACING, d);
                    l.setBlock(w, st, 3);
                    BlockPos o = GateBlocks.Tank.other(st, w);
                    l.setBlock(o, st.setValue(GateBlocks.MAIN, false), 3);
                    check(GateBlocks.Tank.other(l.getBlockState(o), o).equals(w), "the halves don't agree where each other is");
                    me.gameMode.destroyBlock(half == 0 ? w : o);
                    check(l.getBlockState(w).isAir() && l.getBlockState(o).isAir(), q + " " + t + " " + d + ": half of it is still there");
                    int n = drops(l, q, t);
                    check(n == 1, q + " " + t + " " + d + " half " + half + " gave back " + n);
                }
                for (int y = 0; y < 4; y++) {
                    drops(l, Kind.TOWER, 1);
                    // put up by hand
                    for (int j = 0; j < 4; j++) l.setBlock(w.above(j), Blocks.AIR.defaultBlockState(), 3);
                    me.snapTo(w.getX() + .5, w.getY(), w.getZ() + 2.5);
                    me.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GateBlocks.of(Kind.TOWER, 1)));
                    me.gameMode.useItemOn(me, l, me.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(w.below()).add(0, .5, 0), Direction.UP, w.below(), false));
                    for (int j = 0; j < 4; j++) check(l.getBlockState(w.above(j)).is(GateBlocks.of(Kind.TOWER, 1)) && l.getBlockState(w.above(j)).getValue(GateBlocks.PART) == j, "a tower put up by hand has no part " + j);
                    me.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                    me.gameMode.destroyBlock(w.above(y));
                    for (int j = 0; j < 4; j++) check(l.getBlockState(w.above(j)).isAir(), "tower broken at " + y + ", part " + j + " still there");
                    int n = drops(l, Kind.TOWER, 1);
                    check(n == 1, "a tower broken at part " + y + " gave back " + n);
                }
                me.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            // one from before they were two wide: no other half in the world; it grows one, unless there's something there
            BlockPos gen = server.computeOnServer(s -> {
                ServerLevel l = s.overworld();
                BlockPos g = look(l, k).generator, o = GateBlocks.Tank.other(l.getBlockState(g), g);
                l.setBlock(o, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                check(l.getBlockState(g).is(GateBlocks.of(Kind.GENERATOR, 1)), "losing its other half took the first with it");
                GateFrame f = look(l, k);
                check(!f.whole && why(f).contains("two blocks wide"), "no room for the other half, and it doesn't say so: " + why(f));
                return g;
            });
            ctx.waitTicks(25);
            server.runOnServer(s -> {
                ServerLevel l = s.overworld();
                BlockPos o = GateBlocks.Tank.other(l.getBlockState(gen), gen);
                check(l.getBlockState(o).is(Blocks.STONE), "it grew through a stone");
                l.setBlock(o, Blocks.AIR.defaultBlockState(), 3);
            });
            ctx.waitTicks(25);
            server.runOnServer(s -> {
                GateFrame f = look(s.overworld(), k);
                check(f.ready(), "room made, and it never grew its other half: " + why(f));
                check(((GateBlocks.TankEntity) s.overworld().getBlockEntity(gen)).left > 0, "it lost its fuel");
            });
        }
        System.out.println("[gate] built: all of it holds");
    }

    /** The towers slow the field's drift, and only the field's. */
    private static void towers() {
        double[][] went = new double[2][GateSim.NEEDLES];
        for (int w = 0; w < 2; w++) {
            GateSim s = new GateSim();
            java.util.Random r = new java.util.Random(5);
            s.towers = w == 1;
            s.start(1, r);
            for (int i = 0; i < 4000; i++) {
                if (s.phase == GateSim.Phase.PRIMING) { s.second(r, true, true); continue; }
                s.phase = GateSim.Phase.OPENING;
                s.held = 0;
                s.strain = 0;
                for (int n = 0; n < GateSim.NEEDLES; n++) s.at[n] = 50;
                s.second(r, true, true);
                for (int n = 0; n < GateSim.NEEDLES; n++) went[w][n] += Math.abs(s.at[n] - 50);
            }
        }
        System.out.printf("[gate] drift without and with towers: power %.0f %.0f, field %.0f %.0f, alignment %.0f %.0f%n", went[0][0], went[1][0], went[0][1], went[1][1], went[0][3], went[1][3]);
        check(Math.abs(went[1][1] / went[0][1] - .5) < .02, "the towers don't halve the field's drift");
        check(Math.abs(went[1][0] / went[0][0] - 1) < .02 && Math.abs(went[1][3] / went[0][3] - 1) < .02, "the towers touch the other needles");
    }
}
