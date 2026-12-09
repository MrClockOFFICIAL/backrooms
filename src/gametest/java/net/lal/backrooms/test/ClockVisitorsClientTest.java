package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;
import net.lal.backrooms.lattice.Oosna;
import net.lal.backrooms.lattice.OosnaBrain;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.world.entity.EntitySpawnReason;

/** Oosna: residents gather and ignore the player. Momo: civilians flee, soldiers shoot. Hunters follow you through the crack. */
public class ClockVisitorsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ClockManEntity man(net.minecraft.server.level.ServerLevel L, double x, double z, Occupation job) {
        ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.COMMAND);
        e.setJob(job);
        e.setPos(x, 64, z);
        L.addFreshEntity(e);
        return e;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            // a hunter follows you through the crack
            server.computeOnServer(s -> {
                var P = s.getPlayerList().getPlayers().get(0);
                var ow = s.overworld();
                MomoEntity m = MomoEntities.MOMO.create(ow, EntitySpawnReason.COMMAND);
                m.setPos(P.getX() + 6, P.getY(), P.getZ());
                ow.addFreshEntity(m);
                m.begin(P, MomoState.HUNTING);
                ClockDimension.enter(P, ow, P.blockPosition());
                return 0;
            });
            ctx.waitTicks(5);
            int followed = server.computeOnServer(s -> ClockDimension.level(s).getEntities(MomoEntities.MOMO, x -> true).size());
            System.out.println("VISIT follow momoInClock=" + followed);
            check(followed == 1, "a hunting Momo should follow you through the crack");
            server.computeOnServer(s -> { ClockDimension.level(s).getEntities(MomoEntities.MOMO, x -> true).forEach(e -> e.discard()); return 0; });
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 30, 66, 20, 0);
                return 0;
            });
            ctx.waitTicks(20);
            // Momo among a civilian and a soldier
            String r = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                man(L, 20, 20, Occupation.RESIDENT);
                man(L, 22, 22, Occupation.SOLDIER);
                MomoEntity m = MomoEntities.MOMO.create(L, EntitySpawnReason.COMMAND);
                m.setPos(34, 64, 20);
                L.addFreshEntity(m);
                return "ok";
            });
            ctx.waitTicks(120);
            String m = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                float hp = -1;
                for (var e : L.getEntities(MomoEntities.MOMO, x -> true)) hp = e.getHealth();
                boolean panic = false;
                for (var e : L.getEntities(ClockMen.TYPE, x -> x.job() == Occupation.RESIDENT)) panic = e.panicUntil > L.getGameTime() - 100;
                return "momoHealth=" + hp + " residentPanicked=" + panic;
            });
            System.out.println("VISIT momo " + m);
            check(m.contains("residentPanicked=true"), "civilians should flee Momo: " + m);
            check(!m.contains("momoHealth=20.0"), "soldier should hurt or drive off Momo: " + m);
            server.computeOnServer(s -> { var L = ClockDimension.level(s); L.getEntities(MomoEntities.MOMO, x -> true).forEach(e -> e.discard()); L.getEntities(ClockMen.TYPE, x -> true).forEach(e -> e.discard()); return 0; });
            ctx.waitTicks(10);
            // Oosna: residents gather round him
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int k = 0; k < 6; k++) man(L, 30 + (k - 3) * 8, 2.5, k == 0 ? Occupation.POLICE : Occupation.RESIDENT);
                OosnaEntity o = Oosna.TYPE.create(L, EntitySpawnReason.COMMAND);
                o.phase = OosnaBrain.OUT;
                o.setPos(30, 64, 2.5);
                L.addFreshEntity(o);
                return 0;
            });
            ctx.waitTicks(400);
            String o = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                OosnaEntity oo = L.getEntities(Oosna.TYPE, x -> true).get(0);
                double sum = 0; int n = 0;
                for (var e : L.getEntities(ClockMen.TYPE, x -> true)) { sum += e.distanceTo(oo); n++; }
                return "avgDist=" + (sum / Math.max(1, n)) + " n=" + n;
            });
            System.out.println("VISIT oosna " + o);
            double avg = Double.parseDouble(o.substring(8, o.indexOf(" n=")));
            check(avg < 9, "residents should gather round Oosna: " + o);
            server.runCommand("execute in backrooms:clock run tp @p 30 66 14 180 10");
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("998_oosna_gathering").withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
    }
}
