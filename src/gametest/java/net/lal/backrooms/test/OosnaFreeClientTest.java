package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.scare.client.Scares;
import net.lal.backrooms.lattice.Lair;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaBrain;
import net.lal.backrooms.lattice.OosnaDen;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.scare.JumpscarePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Oosna breaks out of a broken cage, lifts himself out of the hole, crawls, grabs a mob and a player; the jumpscare. */
public class OosnaFreeClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static OosnaEntity oosna(ServerLevel L, BlockPos door) {
        var l = L.getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(80));
        if (l.isEmpty()) System.out.println("[free] no Oosna near the door; all: " + L.getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(3000)).stream().map(x -> x.position() + " alive=" + x.isAlive()).toList());
        return l.getFirst();
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p resistance 99999 255 true");
            BlockPos door = server.computeOnServer(s -> OosnaDen.doorSpot(Lattice.level(s).getSeed()));
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                Lattice.ensureAround(L, door.getX(), door.getZ(), 3);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(p, L, door.getX() - 6.5, door.getY(), door.getZ() + 0.5, -90);
                return 0;
            });
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> oosna(Lattice.level(s), door).phase) == OosnaBrain.CAGED, "he should start caged");
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> oosna(Lattice.level(s), door).phase) == OosnaBrain.CAGED, "a closed cage must keep him caged");
            // break one bar of the cage (not the door)
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                int[] o = OosnaDen.origin(L.getSeed());
                BlockPos bar = new BlockPos(o[0] + Lair.CX + 3, o[1] + Lair.CY + 2, o[2] + Lair.CZ);
                check(L.getBlockState(bar).is(Blocks.IRON_BARS), "the bar to break is not there");
                L.setBlock(bar, Blocks.AIR.defaultBlockState(), 3);
                return 0;
            });
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> oosna(Lattice.level(s), door).phase) >= OosnaBrain.BREAKING, "breaking a bar did not free him");
            int phase = 0, shots = 0;
            for (int t = 0; t < 120 && phase < OosnaBrain.OUT; t++) {
                ctx.waitTicks(20);
                phase = server.computeOnServer(s -> oosna(Lattice.level(s), door).phase);
                if (phase == OosnaBrain.CLIMB && shots < 3) {
                    shots++;
                    server.computeOnServer(s -> {
                        var L = Lattice.level(s);
                        OosnaEntity e = oosna(L, door);
                        BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, e.getX() - 4.5, e.getY() + 1.2, e.getZ() - 4.5, -45);
                        s.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SPECTATOR);   // (hangs where it's put, to watch him go by)
                        return 0;
                    });
                    ctx.waitTicks(18);
                    shot(ctx, "989_oosna_climb_" + shots);
                    server.computeOnServer(s -> { s.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return 0; });
                }
            }
            System.out.println("[free] phase " + phase);
            check(phase == OosnaBrain.OUT, "he never got out (phase " + phase + ")");
            double y = server.computeOnServer(s -> oosna(Lattice.level(s), door).getY());
            int[] o = server.computeOnServer(s -> OosnaDen.origin(Lattice.level(s).getSeed()));
            System.out.println("[free] y " + y + " roof " + (o[1] + Lair.H));
            check(y >= o[1] + Lair.H - 1, "he is not on the roof");
            // the player is near: he comes for them and grabs; the bar fills with presses; a struggle frees them
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                OosnaEntity e = oosna(L, door);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, e.getX() + 6.5, e.getY(), e.getZ() + 0.5, 90);
                return 0;
            });
            boolean held = false;
            for (int t = 0; t < 60 && !held; t++) {
                ctx.waitTicks(5);
                held = server.computeOnServer(s -> oosna(Lattice.level(s), door).grabbed instanceof ServerPlayer);
            }
            System.out.println("[free] player held: " + held);
            check(held, "he did not grab the player");
            ctx.waitTicks(25);
            shot(ctx, "989_oosna_grab_player");
            server.computeOnServer(s -> { oosna(Lattice.level(s), door).struggle = 250f; return 0; });
            ctx.waitTicks(20);
            check(server.computeOnServer(s -> oosna(Lattice.level(s), door).grabbed == null), "the player did not break free");
            check(server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).isAlive()), "the player died");
            // an unwatched, creative visitor: crawling with his tentacles drawn in
            server.runCommand("gamemode creative @p");
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                OosnaEntity e = oosna(L, door);
                e.crawling = true;
                e.wanderTicks = 400;
                e.wanderTo = new net.minecraft.world.phys.Vec3(e.getX() + 8, e.getY(), e.getZ());
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, e.getX() + 2.5, e.getY(), e.getZ() + 4.5, 180);
                return 0;
            });
            ctx.waitTicks(40);
            System.out.println("[free] gait " + server.computeOnServer(s -> oosna(Lattice.level(s), door).gait()) + " retract " + server.computeOnServer(s -> oosna(Lattice.level(s), door).retract()));
            shot(ctx, "989_oosna_crawl");
            // a pig comes near: he grabs it and it dies
            server.runCommand("execute in backrooms:lattice as @p at @p run summon minecraft:pig ~ ~ ~-3");
            boolean dead = false;
            for (int t = 0; t < 40 && !dead; t++) {
                ctx.waitTicks(10);
                if (t == 3) shot(ctx, "989_oosna_grab_pig");
                dead = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(door).inflate(120),
                        m -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals("pig")).isEmpty());
            }
            System.out.println("[free] pig killed: " + dead);
            check(dead, "he did not grab and kill the pig");
            // the jumpscare
            ctx.runOnClient(mc -> { Scares.frozenAt = 0; Scares.pretend(new JumpscarePayload("backrooms:oosna", 0)); });
            for (long ms : new long[]{400, 1100, 1900, 2600}) {
                ctx.runOnClient(mc -> Scares.frozenAt = ms);
                ctx.waitTicks(2);
                shot(ctx, "989_oosna_scare_" + ms);
            }
            ctx.runOnClient(mc -> { Scares.stop(); Scares.frozenAt = -1; });
        }
    }
}
