package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.client.StormClient;
import net.lal.backrooms.potholes.DustStorm;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.PotholesGeneratorBlock;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Potholes' dust storm: the warning, the wall of dust rolling in (filmed), what it does to you
 * out in the open, and that a deep pothole and a hollow obelisk both keep you safe.
 */
public class StormClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        DustStorm.disabled = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule sendCommandFeedback false");
            // into a Potholes
            server.runOnServer(s -> {
                PotholesData data = PotholesData.get(s);
                int index = data.nextIndex();
                data.add(s.overworld().dimension(), player(s).blockPosition());
                PotholesGeneratorBlock.enter(s.getLevel(PotholesData.DIMENSION), index, player(s));
            });
            ctx.waitTicks(100);
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(60); }
            BlockPos spawn = server.computeOnServer(s -> player(s).blockPosition());
            System.out.println("[storm-test] in the Potholes at " + spawn.toShortString());

            // 1. the warning
            server.runOnServer(s -> DustStorm.start(PH(s), Direction.WEST));
            ctx.waitTicks(30);
            check(StormClient.last().phase() == 1, "no warning on the client: " + StormClient.last());

            // 2. the wall, rolling in from the west: filmed
            server.runCommand("gamemode creative @a");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %d.5 %d %d.5 90 10", spawn.getX(), spawn.getY() + 10, spawn.getZ()));
            server.runCommand("effect give @p night_vision 120 0 true");
            server.runOnServer(s -> DustStorm.placeFront(PH(s), player(s).blockPosition(), Direction.WEST, 125));
            for (int f = 0; f < 70; f++) {
                ctx.waitTicks(2);
                shot(ctx, String.format(Locale.ROOT, "storm_%02d", f));
            }
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %d.5 %d %d.5 90 4", spawn.getX(), spawn.getY() + 14, spawn.getZ()));
            server.runOnServer(s -> DustStorm.placeFront(PH(s), player(s).blockPosition(), Direction.WEST, 60));
            ctx.waitTicks(5);
            int wallsSeen = server.computeOnServer(s -> PH(s).getEntitiesOfClass(net.lal.backrooms.potholes.DustWallEntity.class,
                    new net.minecraft.world.phys.AABB(player(s).blockPosition()).inflate(200)).size());
            int wallsClient = ctx.computeOnClient(c -> {
                int n = 0;
                for (var e : c.level.entitiesForRendering()) if (e instanceof net.lal.backrooms.potholes.DustWallEntity) n++;
                return n;
            });
            System.out.println("[storm-test] dust walls in the world: " + wallsSeen + " (server), " + wallsClient + " (client)");
            check(wallsSeen == 1 && wallsClient == 1, "no wall of dust in the world");
            float d = StormClient.last().distance();
            System.out.println("[storm-test] front " + d + " blocks off after filming; client phase " + StormClient.last().phase());
            check(StormClient.last().phase() == 2 && d < 125, "the storm isn't rolling in: " + StormClient.last());

            // 3. out in it: it strips you away
            server.runCommand("gamemode survival @a");
            server.runCommand("effect clear @a");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %d.5 %d %d.5 -90 0", spawn.getX(), spawn.getY(), spawn.getZ()));
            server.runOnServer(s -> {
                player(s).setHealth(20);
                DustStorm.placeFront(PH(s), player(s).blockPosition(), Direction.WEST, -20);
            });
            ctx.waitTicks(30);
            shot(ctx, "storm_in_it");
            float hp = server.computeOnServer(s -> player(s).getHealth());
            boolean dead = server.computeOnServer(s -> player(s).isDeadOrDying());
            System.out.println("[storm-test] out in the storm 1.5 s: health " + hp + (dead ? " (dead)" : ""));
            check(dead || hp <= 16.5f, "the storm barely hurt: " + hp);
            ctx.waitTicks(80);
            boolean deadNow = server.computeOnServer(s -> player(s).isDeadOrDying() || player(s).isRemoved());
            System.out.println("[storm-test] after 5.5 s out in it: dead " + deadNow);
            check(deadNow, "survived five seconds out in the storm");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                if (p.isDeadOrDying()) s.getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            });
            ctx.waitTicks(40);
            ctx.setScreen(() -> null);
            ctx.waitTicks(20);

            // 4. down a deep pothole: safe
            BlockPos deep = server.computeOnServer(s -> {
                ServerLevel L = PH(s);
                for (int r = 2; r < 120; r++)
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz += (Math.abs(dx) == r ? 1 : 2 * r)) {
                            BlockPos q = new BlockPos(spawn.getX() + dx, net.lal.backrooms.potholes.Potholes.FLOOR - DustStorm.DEEP - 1, spawn.getZ() + dz);
                            if (L.getBlockState(q).isAir() && L.getBlockState(q.above()).isAir() && !L.getBlockState(q.below()).isAir()
                                    && L.getBlockState(q.below()).getCollisionShape(L, q.below()).isEmpty() == false) return q;
                        }
                return null;
            });
            check(deep != null, "no deep pothole near the spawn");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %d.5 %d %d.5 0 -30", deep.getX(), deep.getY(), deep.getZ()));
            server.runCommand("gamemode survival @a");
            ctx.waitTicks(10);
            server.runOnServer(s -> {
                player(s).setHealth(20);
                DustStorm.placeFront(PH(s), player(s).blockPosition(), Direction.WEST, -30);
            });
            ctx.waitTicks(60);
            float hpDeep = server.computeOnServer(s -> player(s).getHealth());
            boolean safeDeep = server.computeOnServer(s -> DustStorm.sheltered(PH(s), player(s).blockPosition()));
            System.out.println("[storm-test] down a pothole at " + deep.toShortString() + ": sheltered " + safeDeep + ", health " + hpDeep);
            check(safeDeep && hpDeep >= 19.5f, "not safe down a deep pothole");
            shot(ctx, "storm_in_pothole");

            // 5. inside a hollow obelisk: safe (they have ladders, and nothing else does)
            BlockPos ladder = server.computeOnServer(s -> {
                ServerLevel L = PH(s);
                BlockPos door = net.lal.backrooms.potholes.Potholes.nearest(L, "hollow_obelisk", spawn);
                for (int r = 0; r < 14; r += 2)
                    for (BlockPos q : BlockPos.betweenClosed(door.offset(-r, 0, -r), door.offset(r, 4, r))) {
                        if (Math.max(Math.abs(q.getX() - door.getX()), Math.abs(q.getZ() - door.getZ())) < r - 1) continue;
                        if (L.getBlockState(q).is(BackroomsMod.POTHOLES_LADDER)) return q.immutable();
                    }
                return null;
            });
            if (ladder == null) System.out.println("[storm-test] no hollow obelisk near enough to check");
            else {
                BlockPos in = server.computeOnServer(s -> {
                    for (Direction dd : Direction.Plane.HORIZONTAL)
                        if (PH(s).getBlockState(ladder.relative(dd)).isAir() && PH(s).getBlockState(ladder.relative(dd).above()).isAir()) return ladder.relative(dd);
                    return ladder;
                });
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %d.5 %d %d.5 0 0", in.getX(), in.getY(), in.getZ()));
                ctx.waitTicks(10);
                server.runOnServer(s -> {
                    player(s).setHealth(20);
                    DustStorm.placeFront(PH(s), player(s).blockPosition(), Direction.WEST, -30);
                });
                ctx.waitTicks(60);
                float hpOb = server.computeOnServer(s -> player(s).getHealth());
                boolean safeOb = server.computeOnServer(s -> DustStorm.sheltered(PH(s), player(s).blockPosition()));
                System.out.println("[storm-test] inside an obelisk at " + in.toShortString() + ": sheltered " + safeOb + ", health " + hpOb);
                check(safeOb && hpOb >= 19.5f, "not safe inside an obelisk");
                shot(ctx, "storm_in_obelisk");
            }
            server.runOnServer(s -> DustStorm.stop(PH(s)));
            ctx.waitTicks(20);
            check(StormClient.last().phase() == 0, "the storm didn't end");
            System.out.println("[storm-test] storm OK");
        } finally {
            DustStorm.disabled = false;
        }
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel PH(MinecraftServer s) {
        return s.getLevel(PotholesData.DIMENSION);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/storm")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
