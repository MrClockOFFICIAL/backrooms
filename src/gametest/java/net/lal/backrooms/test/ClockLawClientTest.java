package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;

/** Law: hurting a resident makes you wanted; police tase and arrest you; you are released later; residents are mortal. */
public class ClockLawClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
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
            server.runCommand("gamemode survival @p");
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                var P = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(P, L, 5, 66, 5, 0);
                return 0;
            });
            ctx.waitTicks(40);
            // a police officer and a bystander beside the player, then the player strikes the bystander
            String r = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                ClockManEntity victim = ClockMen.TYPE.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                victim.setPos(P.getX() + 2, P.getY(), P.getZ());
                L.addFreshEntity(victim);
                ClockManEntity cop = ClockMen.TYPE.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                cop.setJob(Occupation.POLICE);
                cop.setPos(P.getX() - 4, P.getY(), P.getZ());
                L.addFreshEntity(cop);
                victim.hurtServer(L, L.damageSources().playerAttack(P), 4f);
                return "wanted=" + ClockLaw.isWanted(P) + " victimHealth=" + victim.getHealth();
            });
            System.out.println("LAW hit " + r);
            check(r.contains("wanted=true"), "striking a resident should make you wanted: " + r);
            check(!r.contains("victimHealth=20.0"), "residents should be mortal: " + r);
            ctx.waitTicks(200);
            String a = server.computeOnServer(s -> {
                var P = s.getPlayerList().getPlayers().get(0);
                return "wanted=" + ClockLaw.isWanted(P) + " held=" + ClockLaw.isHeld(P) + " hp=" + P.getHealth();
            });
            System.out.println("LAW chase " + a);
            check(a.contains("held=true") || a.contains("hp=") && !a.contains("hp=20.0"), "police should tase or arrest: " + a);
        }
    }
}
