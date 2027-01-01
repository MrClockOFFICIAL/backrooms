package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.level1.halls.Halls;

/** The Halls' other sectors, built and looked at: Gild, Gothic, Ouroboros and Fabled. */
public class HallsSectorsClientTest implements FabricClientGameTest {
    private interface Is { boolean at(Level1Builder b, int x, int z); }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = Level1.pauseBuilding = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(8); });
            String[] names = {"gild", "gothic", "ouroboros", "fabled"};
            Is[] is = {Level1Builder::gild, Level1Builder::gothic, Level1Builder::ouroboros, Level1Builder::fabled};
            for (int k = 0; k < 4; k++) {
                Is what = is[k];
                int[] at = w.getServer().computeOnServer(s -> {
                    Level1Builder b = Level1.builder(Level1.level(s));
                    for (int r = 1; r < 60; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++)
                        if (Math.max(Math.abs(i), Math.abs(j)) == r && what.at(b, i * 48 + 24, j * 48 + 24)) return new int[]{i * 48, j * 48};
                    return null;
                });
                if (at == null) throw new AssertionError("no " + names[k] + " anywhere near");
                boolean tall = k == 0;
                int f = tall ? Halls.TOP - 1 : 1;
                net.minecraft.core.BlockPos p = w.getServer().computeOnServer(s -> Level1.builder(Level1.level(s)).halls.stairs(new net.minecraft.core.BlockPos(at[0] + 24, 0, at[1] + 24), f));
                float[] yaw = {-110, 60, 170};
                for (int q = 0; q < 3; q++) HallsPhotoClientTest.look(c, w, names[k] + "_" + (q + 1), p.getX() + (q == 0 ? 9.5 : q == 1 ? -.5 : 1.5), p.getY() + (q == 2 && tall ? 6 : 0), p.getZ() + .5, yaw[q], q == 2 && tall ? 20 : tall ? -8 : 0, 80);
            }
        }
    }
}
