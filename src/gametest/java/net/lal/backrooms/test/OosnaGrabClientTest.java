package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.ClockRdd;
import net.lal.backrooms.lattice.OosnaBrain;
import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Oosna at a person's pace, and a tentacle that has to travel: [ANSWER 11 Dec] he does not run at 24 blocks a second; the tentacle goes out
 * from his shoulder a little each tick, grabs only what it touches, never goes through a block, and a held player is pulled by their own
 * collision, never into a wall. Everything is built on a stone arena high in the Clock dimension.
 */
public class OosnaGrabClientTest implements FabricClientGameTest {
    private static final int Y = 100;

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static OosnaEntity oosna(ServerLevel L) {
        return L.getEntities(net.lal.backrooms.lattice.Oosna.TYPE, x -> true).getFirst();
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
            server.runCommand("gamerule advance_time false");
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                BackroomsDims.send(p, L, 0.5, Y + 1, -8.5, 0);
                return 0;
            });
            ctx.waitTicks(60);
            server.runCommand("gamemode creative @p");
            // the arena: a stone floor and clear air, 100 x 60; its chunks are force-loaded first so nothing unloads under the test
            server.runCommand("execute in backrooms:clock run forceload add -48 -32 64 32");
            ctx.waitTicks(60);
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                for (int x = -40; x <= 60; x += 16)
                    for (int z = -40; z <= 40; z += 16) L.getChunk(new BlockPos(x, Y, z));
                for (int x = -40; x <= 60; x++)
                    for (int z = -30; z <= 30; z++) {
                        L.setBlockAndUpdate(new BlockPos(x, Y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                        for (int y = Y + 1; y <= Y + 8; y++) L.setBlockAndUpdate(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    }
                return 0;
            });
            ctx.waitTicks(10);

            // ---- speed: he runs at a pig 22 blocks away (inside his sight); measure his pace over one second
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                OosnaEntity o = net.lal.backrooms.lattice.Oosna.TYPE.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                o.phase = OosnaBrain.OUT;
                o.setPos(0.5, Y + 1, 0.5);
                o.setYRot(-90);
                boolean ok = L.addFreshEntity(o);
                return 0;
            });
            server.runCommand("execute in backrooms:clock run summon minecraft:pig 22.5 " + (Y + 1) + " 0.5 {NoAI:1b,PersistenceRequired:1b}");
            double x0 = 0, x1 = 0;
            for (int t = 0; t < 50; t++) {
                ctx.waitTicks(1);
                double xx = server.computeOnServer(s -> oosna(ClockDimension.level(s)).getX());
                if (t == 14) x0 = xx;
                if (t == 34) x1 = xx;
            }
            int gait = server.computeOnServer(s -> oosna(ClockDimension.level(s)).gait());
            double speed = (x1 - x0) / 1.0;
            System.out.println("[grab] chase speed " + speed + " blocks/s, gait " + gait);
            check(gait == 2, "he should be running (gait " + gait + ")");
            check(speed > 4.0 && speed < 8.0, "his run should be a person's pace (4-8 blocks/s), measured " + speed);

            // ---- the lash: wait for it, then watch it tick by tick
            double minDist = 1e9;
            boolean seenLash = false, grabbed = false, through = false;
            double maxStep = 0, prev = 0;
            int ticks = 0;
            for (; ticks < 400 && !grabbed; ticks++) {
                ctx.waitTicks(1);
                String st = server.computeOnServer(s -> {
                    ServerLevel L = ClockDimension.level(s);
                    OosnaEntity o = oosna(L);
                    if (o.lashTarget == null) return "none";
                    Vec3 sh = o.shoulder(o.lashSide);
                    Vec3 c = OosnaBrain.centre(o.lashTarget);
                    Vec3 tip = sh.add(c.subtract(sh).normalize().scale(o.lashDist));
                    boolean blocked = L.clip(new ClipContext(sh, tip, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, o)).getType() != HitResult.Type.MISS;
                    return "lash " + o.lashPhase + " " + o.lashDist + " " + (o.grabbed != null) + " " + blocked + " " + o.position().distanceTo(c);
                });
                if (st.startsWith("lash")) {
                    String[] a = st.split(" ");
                    double d = Double.parseDouble(a[2]);
                    if (!seenLash) {
                        seenLash = true;
                        System.out.println("[grab] lash begins, target " + a[5] + " blocks from his feet");
                    } else if (a[1].equals("0")) maxStep = Math.max(maxStep, d - prev);
                    prev = d;
                    if (a[4].equals("true")) through = true;
                    if (a[3].equals("true")) grabbed = true;
                }
            }
            System.out.println("[grab] lash seen " + seenLash + ", grabbed " + grabbed + ", max tip step " + maxStep + ", passed through a block " + through);
            check(seenLash, "the tentacle never went out");
            check(maxStep <= 0.71, "the tip must travel a little each tick (max step " + maxStep + ")");
            check(grabbed, "the tentacle never reached the pig");
            check(!through, "the tentacle passed through a block");

            // ---- stills of the tentacle in flight and holding: slow the game right down and photograph each tick
            server.computeOnServer(s -> {
                for (var e : ClockDimension.level(s).getEntities(net.minecraft.world.entity.EntityTypes.PIG, x -> true)) e.discard();
                OosnaEntity o = oosna(ClockDimension.level(s));
                o.grabbed = null;
                o.setGrabId(-1);
                o.lashTarget = null;
                o.lashDist = 0;
                o.grabCool = 0;
                o.setPos(10.5, Y + 1, 0.5);
                o.setYRot(-90);
                o.yBodyRot = -90;
                return 0;
            });
            server.runCommand("execute in backrooms:clock run summon minecraft:pig 16.5 " + (Y + 1) + " 0.5 {NoAI:1b,PersistenceRequired:1b}");
            server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(p, ClockDimension.level(s), 13.5, Y + 2.2, -6.5, 0);
                return 0;
            });
            boolean started = false;
            for (int t = 0; t < 300 && !started; t++) {
                ctx.waitTicks(1);
                started = server.computeOnServer(s -> oosna(ClockDimension.level(s)).lashTarget != null);
            }
            check(started, "no second lash");
            server.runCommand("tick rate 1");
            for (int k = 0; k < 14; k++) {
                ctx.waitTicks(1);
                shot(ctx, "990_oosna_lash_" + (k < 10 ? "0" : "") + k);
            }
            server.runCommand("tick rate 20");

            // ---- a wall between him and a pig: the tentacle must never start through it
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                for (var e : L.getEntities(net.minecraft.world.entity.EntityTypes.PIG, x -> true)) e.discard();
                OosnaEntity o = oosna(L);
                o.grabbed = null;
                o.setGrabId(-1);
                o.lashTarget = null;
                o.lashDist = 0;
                o.lashPhase = 0;
                o.setPos(-20.5, Y + 1, 0.5);
                for (int z = -12; z <= 12; z++)
                    for (int y = 1; y <= 6; y++)
                        for (int x = -16; x <= -14; x++) L.setBlockAndUpdate(new BlockPos(x, Y + y, z), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                return 0;
            });
            server.runCommand("execute in backrooms:clock run summon minecraft:pig -11.5 " + (Y + 1) + " 0.5 {NoAI:1b,PersistenceRequired:1b}");
            boolean leaked = false;
            int starts = 0;
            for (int t = 0; t < 160; t++) {
                ctx.waitTicks(1);
                String st = server.computeOnServer(s -> {
                    ServerLevel L = ClockDimension.level(s);
                    OosnaEntity o = oosna(L);
                    if (o.lashTarget == null) return "none";
                    Vec3 sh = o.shoulder(o.lashSide);
                    Vec3 tip = sh.add(OosnaBrain.centre(o.lashTarget).subtract(sh).normalize().scale(o.lashDist));
                    boolean blocked = L.clip(new ClipContext(sh, tip, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, o)).getType() != HitResult.Type.MISS;
                    return blocked ? "blocked" : "ok " + (o.grabbed != null);
                });
                if (!st.equals("none")) starts++;
                if (st.equals("blocked") || st.equals("ok true")) leaked = true;
            }
            boolean pigAlive = server.computeOnServer(s -> !ClockDimension.level(s).getEntities(net.minecraft.world.entity.EntityTypes.PIG, x -> true).isEmpty());
            System.out.println("[grab] wall: lash ticks " + starts + ", leaked " + leaked + ", pig alive " + pigAlive);
            check(!leaked, "the tentacle went through the wall");
            check(pigAlive, "the pig behind the wall was killed");
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                for (var e : L.getEntities(net.minecraft.world.entity.EntityTypes.PIG, x -> true)) e.discard();
                for (int z = -12; z <= 12; z++)
                    for (int y = 1; y <= 6; y++)
                        for (int x = -16; x <= -14; x++) L.setBlockAndUpdate(new BlockPos(x, Y + y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                return 0;
            });

            // ---- a player: grabbed, pulled in, never inside a block
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                OosnaEntity o = oosna(L);
                o.grabbed = null;
                o.setGrabId(-1);
                o.lashTarget = null;
                o.lashDist = 0;
                o.lashPhase = 0;
                o.grabCool = 0;
                o.setPos(30.5, Y + 1, 0.5);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 37.5, Y + 1, 0.5, 90);
                // a pillar the player will be pulled past, so a clipping bug would show
                for (int y = 1; y <= 4; y++) L.setBlockAndUpdate(new BlockPos(34, Y + y, 1), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                return 0;
            });
            boolean held = false, inside = false;
            double d0 = -1, d1 = -1;
            for (int t = 0; t < 200 && !held; t++) {
                ctx.waitTicks(1);
                held = server.computeOnServer(s -> oosna(ClockDimension.level(s)).grabbed instanceof ServerPlayer);
            }
            if (!held) System.out.println("[grab] player debug " + server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                OosnaEntity o = oosna(L);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                return "o=" + o.position() + " p=" + p.position() + " pdim=" + p.level().dimension() + " mode=" + p.gameMode() + " lt=" + o.lashTarget + " phase=" + o.lashPhase + " dist=" + o.lashDist + " cool=" + o.grabCool + " hunting=" + o.hunting + " gait=" + o.gait() + " los=" + o.hasLineOfSight(p) + " alive=" + p.isAlive();
            }));
            check(held, "he never grabbed the player");
            for (int t = 0; t < 40; t++) {
                ctx.waitTicks(1);
                String st = server.computeOnServer(s -> {
                    ServerLevel L = ClockDimension.level(s);
                    OosnaEntity o = oosna(L);
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    boolean clear = L.noCollision(p, p.getBoundingBox());
                    return clear + " " + p.distanceTo(o);
                });
                String[] a = st.split(" ");
                if (a[0].equals("false")) inside = true;
                if (t == 2) d0 = Double.parseDouble(a[1]);
                d1 = Double.parseDouble(a[1]);
                if (t == 12) shot(ctx, "990_oosna_player_pull");
            }
            System.out.println("[grab] player held, distance " + d0 + " -> " + d1 + ", inside a block: " + inside);
            check(!inside, "the player was pulled into a block");
            check(d1 < d0 || d1 < 2.5, "the player was not drawn in (" + d0 + " -> " + d1 + ")");
            shot(ctx, "990_oosna_player_held");
            server.computeOnServer(s -> { oosna(ClockDimension.level(s)).struggle = 250f; return 0; });
            ctx.waitTicks(20);
            check(server.computeOnServer(s -> oosna(ClockDimension.level(s)).grabbed == null), "the player did not break free");
            check(server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).isAlive()), "the player died");
        }
    }
}
