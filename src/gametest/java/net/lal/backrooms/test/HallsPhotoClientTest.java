package net.lal.backrooms.test;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The Halls, built: the places made after the author's pictures, seen from where they were taken, and a walk round the rest. */
public class HallsPhotoClientTest implements FabricClientGameTest {
    /** Only these (or all), to look at one again: -Dhalls.only=01,nav */
    private static final List<String> ONLY = List.of(System.getProperty("halls.only", "").split(","));

    static void look(ClientGameTestContext c, TestSingleplayerContext w, String name, double x, double y, double z, float yaw, float pitch, int fov) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = Level1.level(s);
            long t = System.nanoTime();
            Level1.buildAround(L, (int) Math.floor(x), (int) Math.floor(z), 1);
            System.out.printf("[halls] %s: built in %.0f ms%n", name, (System.nanoTime() - t) / 1e6);
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(L, x, y, z, java.util.Set.of(), yaw, pitch, false);
        });
        c.runOnClient(mc -> mc.options.fov().set(fov));
        c.waitTicks(140);                                                            // waitForChunksRender gives up when the view distance has been changed
        c.takeScreenshot(TestScreenshotOptions.of("halls_" + name).withSize(1280, 800));
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = Level1.pauseBuilding = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(8); });
            for (String n : List.of("01", "02", "03", "04", "05", "nav", "06", "07", "08", "09", "10")) {
                if (!ONLY.contains("") && !ONLY.contains(n)) continue;
                Region.Shot h = w.getServer().computeOnServer(s -> Level1.builder(Level1.level(s)).halls.picture(n, 0, 0));
                if (h == null) throw new AssertionError("no place for picture " + n);
                System.out.println("[halls] " + h);
                look(c, w, n, h.x(), h.y(), h.z(), h.yaw(), h.pitch(), h.fov());
            }
            if (!ONLY.contains("")) return;
            BlockPos a = w.getServer().computeOnServer(s -> { Level1.buildAround(Level1.level(s), 0, 0, 1); return Level1.arrival(Level1.level(s), 3); });
            look(c, w, "arrival", a.getX() + .5, a.getY(), a.getZ() + .5, -90, 0, 80);
            for (int f = Halls.TOP; f >= Halls.LOW; f--) look(c, w, "floor_" + Halls.letter(f), 28.5, Halls.floorY(f), 70.5, f % 2 == 0 ? -110 : 60, 0, 80);
            Level1Builder b = w.getServer().computeOnServer(s -> Level1.builder(Level1.level(s)));
            BlockPos st = b.stairwellSpots.getFirst(), rp = b.rampSpots.getFirst();
            look(c, w, "stairs", st.getX() + 2.5, st.getY(), st.getZ() - 4.5, 10, 0, 80);
            look(c, w, "ramp", rp.getX() + .5, rp.getY(), rp.getZ() + 3, Level1Builder.cellOf(rp.getX()) >= 0 ? -90 : 90, 0, 80);
            look(c, w, "ramp_back", rp.getX() + .5, rp.getY(), rp.getZ() + 3, 90, 0, 80);
        }
    }
}
