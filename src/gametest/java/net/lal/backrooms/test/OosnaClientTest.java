package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.Oosna;
import net.lal.backrooms.lattice.OosnaDen;
import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** Oosna and his den: one of each per world, in the Lattice, far from the origin; he is neutral, caged and cannot die. */
public class OosnaClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("effect give @p resistance 99999 255 true");
            // ---- the den: far from the origin, built as you arrive, with exactly one Oosna
            int[] o = server.computeOnServer(s -> OosnaDen.origin(Lattice.level(s).getSeed()));
            double dist = Math.sqrt((double) o[0] * o[0] + (double) o[2] * o[2]);
            System.out.println("[oosna] den at " + o[0] + " " + o[1] + " " + o[2] + ", " + (int) dist + " blocks from the origin");
            check(dist >= 1900, "the den should be 2000 or more blocks out");
            BlockPos door = server.computeOnServer(s -> OosnaDen.doorSpot(Lattice.level(s).getSeed()));
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                Lattice.ensureAround(L, door.getX(), door.getZ(), 3);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(p, L, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, -90);
                return 0;
            });
            ctx.waitTicks(40);
            int count = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).size());
            System.out.println("[oosna] Oosnas near the den: " + count);
            check(count == 1, "there should be exactly one Oosna");
            // building more around it must not make a second
            server.computeOnServer(s -> { Lattice.ensureAround(Lattice.level(s), door.getX() + 100, door.getZ(), 3); return 0; });
            check(server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(200)).size()) == 1, "a second Oosna appeared");
            // the structure: the door, the levers, the bars, the roof hole, a floor gap
            var checks = server.computeOnServer(s -> {
                var L = Lattice.level(s);
                int[] od = OosnaDen.origin(L.getSeed());
                java.util.function.BiFunction<int[], Void, Object> unused = null;
                return new boolean[]{
                    L.getBlockState(new BlockPos(od[0] + 27, od[1] + 2, od[2] + 5)).is(net.minecraft.world.level.block.Blocks.IRON_DOOR),
                    L.getBlockState(new BlockPos(od[0] + 26, od[1] + 3, od[2] + 5)).is(net.minecraft.world.level.block.Blocks.LEVER),
                    L.getBlockState(new BlockPos(od[0] + 28, od[1] + 3, od[2] + 5)).is(net.minecraft.world.level.block.Blocks.LEVER),
                    L.getBlockState(new BlockPos(od[0] + 30, od[1] + 3, od[2] + 2)).is(net.minecraft.world.level.block.Blocks.IRON_BARS),
                    L.getBlockState(new BlockPos(od[0] + 5, od[1] + 11, od[2] + 5)).isAir(),
                    L.getBlockState(new BlockPos(od[0] + 13, od[1] + 0, od[2] + 3)).isAir(),
                    !L.getBlockState(new BlockPos(od[0] + 13, od[1] + 0, od[2] + 8)).isAir(),
                    L.getBlockState(new BlockPos(od[0] + 20, od[1] + 3, od[2] + 2)).isAir()};
            });
            System.out.println("[oosna] den parts (door, lever out, lever in, bars, roof hole, floor gap, floor kept, corridor open): " + java.util.Arrays.toString(checks));
            for (boolean b : checks) check(b, "a part of the den is missing: " + java.util.Arrays.toString(checks));
            // ---- he is neutral, caged and cannot die
            var states = server.computeOnServer(s -> {
                var L = Lattice.level(s);
                OosnaEntity e = L.getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                double x0 = e.getX(), z0 = e.getZ();
                e.hurtServer(L, L.damageSources().playerAttack(p), 5000f);
                boolean alive = e.isAlive() && e.getHealth() > 0;
                boolean flinched = e.flinchTicks() > 0;
                return new Object[]{alive, flinched, x0, z0, (double) e.getHealth()};
            });
            System.out.println("[oosna] after a 5000-damage blow: alive " + states[0] + ", flinched " + states[1] + ", health " + states[4]);
            check((boolean) states[0], "he must not die");
            check((boolean) states[1], "he should flinch");
            // ---- noticing: a survival player at the door; his state follows
            server.runCommand("gamemode survival @p");
            ctx.waitTicks(40);
            var near = server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                return new int[]{e.watching(), (int) (e.glow() * 100), s.getPlayerList().getPlayers().get(0).getId()};
            });
            System.out.println("[oosna] debug: " + server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                var p = s.getPlayerList().getPlayers().get(0);
                return "player " + p.position() + " in " + p.level().dimension().identifier() + " mode " + p.gameMode() + " | oosna " + e.position() + " tick " + e.tickCount + " dist " + e.distanceTo(p);
            }));
            System.out.println("[oosna] watching " + near[0] + " (player " + near[2] + "), glow " + near[1]);
            check(near[0] == near[2], "he should be watching the player at the door");
            check(near[1] > 20, "his belly should glow as someone comes close");
            // ---- he never moves out of the cage, and never hurts anyone
            ctx.waitTicks(200);
            var after = server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                var p = s.getPlayerList().getPlayers().get(0);
                var spot = OosnaDen.oosnaSpot(Lattice.level(s).getSeed());
                return new double[]{e.distanceToSqr(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5), p.getHealth()};
            });
            System.out.println("[oosna] after 10 s: " + after[0] + " from his spot, player health " + after[1]);
            check(after[0] < 4, "he left his spot");
            check(after[1] >= 20, "he hurt the player");
            // ---- stills
            server.runCommand("gamemode creative @p");
            server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                e.testState(-1, 0);                                             // idle, belly at its faintest
                return 0;
            });
            at(server, ctx, door.getX() + 1.5, door.getY(), door.getZ() + 0.5, -90, -6);
            shot(ctx, "980_oosna_idle");
            at(server, ctx, door.getX() + 4.5, door.getY(), door.getZ() - 1.5, -45, -8);
            shot(ctx, "981_oosna_idle_closer");
            double[] op = server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                return new double[]{e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getEyeY()};
            });
            System.out.println("[oosna] at " + op[0] + " " + op[1] + " " + op[2] + " yaw " + op[3] + " eye " + op[4]);
            at(server, ctx, op[0] - 2.0, op[1] + 1.4, op[2], -90, -42);
            shot(ctx, "979_oosna_face");
            at(server, ctx, op[0] - 2.4, op[1] + 1.4, op[2], -90, 0);
            shot(ctx, "979_oosna_torso");
            // watching the player: tentacles drift towards them, the belly glows
            server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                e.testState(s.getPlayerList().getPlayers().get(0).getId(), 70);
                return 0;
            });
            ctx.waitTicks(120);
            shot(ctx, "982_oosna_watching");
            at(server, ctx, door.getX() + 6.5, door.getY(), door.getZ() - 1.8, 0, -8);
            shot(ctx, "982_reach_side");
            at(server, ctx, door.getX() + 0.5, door.getY() + 9, door.getZ() + 0.5, -90, 80);
            shot(ctx, "982_reach_top");
            at(server, ctx, door.getX() + 8.5, door.getY(), door.getZ() + 0.5, 90, -8);
            shot(ctx, "982_reach_back");
            for (int g = 1; g <= 2; g++) {
                int gg = g;
                server.computeOnServer(s -> {
                    OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                    e.testState(-1, 0);
                    e.testGait(gg);
                    return 0;
                });
                ctx.waitTicks(60);
                at(server, ctx, door.getX() + 6.5, door.getY(), door.getZ() - 1.8, 0, -8);
                shot(ctx, "982_gait" + g + "_side");
                ctx.waitTicks(3);
                shot(ctx, "982_gait" + g + "_side_b");
            }
            // from the side and from behind, to see the tentacles
            server.computeOnServer(s -> {
                OosnaEntity e = Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).get(0);
                e.testState(-1, 0);
                return 0;
            });
            ctx.waitTicks(100);
            at(server, ctx, door.getX() + 6.5, door.getY(), door.getZ() - 1.8, 0, -8);
            shot(ctx, "983_oosna_side");
            at(server, ctx, door.getX() + 8.5, door.getY(), door.getZ() + 0.5, 90, -8);
            shot(ctx, "984_oosna_back");
            // the den from outside and above: the beam's top and the hole to drop through
            BlockPos ent = server.computeOnServer(s -> OosnaDen.entrance(Lattice.level(s).getSeed()));
            at(server, ctx, ent.getX() - 6.5, ent.getY() + 4, ent.getZ() + 0.5, -90, 25);
            shot(ctx, "985_den_roof");
            at(server, ctx, door.getX() - 14.5, door.getY(), door.getZ() + 0.5, -90, 0);
            shot(ctx, "986_den_corridor");
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                int[] oo = OosnaDen.origin(L.getSeed());
                for (int rz : new int[]{0, 1, 2}) {
                    StringBuilder sb = new StringBuilder("[oosna] rz" + rz + "\n");
                    for (int ry = 9; ry >= 2; ry--) {
                        for (int rx = 18; rx <= 24; rx++) {
                            var b = L.getBlockState(new BlockPos(oo[0] + rx, oo[1] + ry, oo[2] + rz)).getBlock();
                            sb.append(b == net.minecraft.world.level.block.Blocks.AIR ? '.' : b == net.minecraft.world.level.block.Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK) ? 'B' : '#');
                        }
                        sb.append('\n');
                    }
                    System.out.println(sb);
                }
                return 0;
            });
            // the clock men carved on the long walls (front on the north wall, back on the south wall)
            at(server, ctx, door.getX() - 2.5, door.getY(), door.getZ() + 4.0, 180, 0);
            shot(ctx, "987_clock_men_north");
            at(server, ctx, door.getX() - 0.5, door.getY(), door.getZ() - 2.5, 0, 0);
            shot(ctx, "988_clock_men_south");
        }
    }

    private static void at(TestServerContext server, ClientGameTestContext ctx, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format("execute in backrooms:lattice run tp @p %f %f %f %f %f", x, y, z, yaw, pitch));
        ctx.waitTicks(30);
        System.out.println("[oosna] camera at " + server.computeOnServer(s -> {
            var p = s.getPlayerList().getPlayers().get(0);
            return p.position() + " yaw " + p.getYRot() + " pitch " + p.getXRot() + " eye block " + p.level().getBlockState(p.blockPosition().above()).getBlock() + " feet block " + p.level().getBlockState(p.blockPosition()).getBlock() + " dim " + p.level().dimension().identifier();
        }));
    }
}
