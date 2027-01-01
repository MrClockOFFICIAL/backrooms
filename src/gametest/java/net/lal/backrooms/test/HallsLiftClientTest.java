package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Lifts;
import net.lal.backrooms.offices.OfficeLift;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The Halls' lifts: one is called to where you are, comes, opens, and takes you to the next floor. */
public class HallsLiftClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.getInput().resizeWindow(1280, 716);
            c.runOnClient(mc -> mc.options.renderDistance().set(5));
            BlockPos at = w.getServer().computeOnServer(s -> {
                ServerLevel L = Level1.level(s);
                BlockPos q = Level1.builder(L).halls.lifts(new BlockPos(0, Halls.floorY(1), 0)).getFirst();
                Level1.buildAround(L, (int) (q.getX()), (int) (q.getZ()), 1);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(L, q.getX() + .5, q.getY(), q.getZ() + .5, java.util.Set.of(), 180, 5, true);
                return q;
            });
            BlockPos shaft = at.offset(0, 0, -4);
            OfficeLift[] car = new OfficeLift[1];
            for (int k = 0; k < 60 && car[0] == null; k++) { c.waitTicks(20); car[0] = w.getServer().computeOnServer(s -> Lifts.car(Level1.level(s), shaft)); }
            if (car[0] == null) throw new AssertionError("no car in the shaft at " + shaft);
            c.waitTicks(200);
            c.takeScreenshot("lift_shut");
            int want = w.getServer().computeOnServer(s -> { boolean ok = OfficeLift.callTo(Level1.level(s), shaft.offset(-2, 0, 3).atY(at.getY() + 1)); if (!ok) throw new AssertionError("nobody answers the button"); return at.getY(); });
            until(c, w, car[0], want);
            c.waitTicks(20);
            c.takeScreenshot("lift_open");
            w.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(Level1.level(s), shaft.getX() + .5, want + .05, shaft.getZ() + .5, java.util.Set.of(), 0, 5, true));
            c.waitTicks(10);
            c.takeScreenshot("lift_inside");
            int floor = want;
            for (int ride = 0; ride < 6; ride++) {
                int[] stops = w.getServer().computeOnServer(s -> { car[0].press(s.getPlayerList().getPlayers().getFirst()); return new int[]{car[0].stops(), car[0].stop()}; });
                int pitch = stops[0] == Halls.FLOORS ? 6 : 12, next = floor + (stops[1] + 1 < stops[0] ? pitch : -(stops[0] - 1) * pitch);
                c.waitTicks(60);
                until(c, w, car[0], next);
                c.waitTicks(20);
                double y = w.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY());
                System.out.printf("[lift] %d stops, from %d to %d; the player is at %.2f%n", stops[0], floor, next, y);
                if (ride == 0) c.takeScreenshot("lift_there");
                if (Math.abs(y - next) > .3) throw new AssertionError("the lift went to " + next + ", the player is at " + y);
                floor = next;
            }
        }
    }

    private static void until(ClientGameTestContext c, TestSingleplayerContext w, OfficeLift car, int y) {
        for (int k = 0; k < 80; k++) {
            if (w.getServer().computeOnServer(s -> !car.moving() && Math.abs(car.getY() + .2 - y) < .1)) return;
            c.waitTicks(10);
        }
        throw new AssertionError("the car never came to " + y + "; it's at " + car.getY());
    }
}
