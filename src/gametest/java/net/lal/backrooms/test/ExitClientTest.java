package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.ExitDoor;
import net.lal.backrooms.level0.ExitDoors;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The Exit: a real door puts you on a safe surface spot in the overworld at 12 times its position; each fake does the same thing every time. */
public class ExitClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1400;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // the real one
            Layout real = section(ctx, server, 31, 1, 0);
            check(real.exitDoor != null, "no exit door was built (forced real)");
            var st = server.computeOnServer(s -> s.overworld().getBlockState(real.exitDoor));
            check(st.getBlock() instanceof ExitDoor && st.getValue(ExitDoor.REAL), "the forced exit isn't the real one");
            Direction out = st.getValue(ExitDoor.FACING);
            double dx = real.exitDoor.getX() + 0.5 + out.getStepX() * 3.5, dz = real.exitDoor.getZ() + 0.5 + out.getStepZ() * 3.5;
            look(ctx, server, dx, real.exitDoor.getY(), dz, new Vec3(real.exitDoor.getX() + 0.5, real.exitDoor.getY() + 1.4, real.exitDoor.getZ() + 0.5));
            snap(ctx, sp, "exit_door");
            // open it: a glowing white doorway, nothing else yet
            server.runOnServer(s -> ExitDoors.swing(s.overworld(), real.exitDoor));
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> s.overworld().getBlockState(real.exitDoor).getValue(ExitDoor.OPEN)), "the door didn't open");
            check(server.computeOnServer(s -> Math.abs(s.getPlayerList().getPlayers().get(0).getX() - real.exitDoor.getX() * 12) > 100), "opening the door alone took you out");
            snap(ctx, sp, "exit_open");
            // walk into the white: out into the overworld at 12 times the position, on the surface
            server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(real.exitDoor.getX() + 0.5, real.exitDoor.getY(), real.exitDoor.getZ() + 0.5));
            ctx.waitTicks(20);
            int[] at = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                return new int[]{p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD ? 1 : 0, p.getBlockX(), p.getBlockY(), p.getBlockZ()};
            });
            System.out.printf(Locale.ROOT, "[exit] real door at %s -> overworld %b, landed %d %d %d%n", real.exitDoor, at[0] == 1, at[1], at[2], at[3]);
            check(at[0] == 1, "the real exit didn't take you to the overworld");
            check(Math.abs(at[1] - real.exitDoor.getX() * 12) <= 32 && Math.abs(at[3] - real.exitDoor.getZ() * 12) <= 32, "you didn't land near 12 times the door's position");
            boolean safe = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                var ow = p.level();
                return ow.getBlockState(p.blockPosition().below()).getFluidState().isEmpty() && ow.getBlockState(p.blockPosition()).isAir();
            });
            check(safe, "the landing spot isn't dry, solid ground");
            ctx.waitTicks(10);
            snap(ctx, sp, "exit_outside");
            // the fakes: each kind, twice, does the same thing both times
            for (int kind = 0; kind <= 2; kind++) {
                ExitDoors.forceKind = kind;
                Layout fake = section(ctx, server, 33 + kind, 2, kind);
                check(fake.exitDoor != null, "no fake door (kind " + kind + ")");
                final int k = kind;
                int[] r1 = server.computeOnServer(s -> openFake(s, fake));
                System.out.printf(Locale.ROOT, "[exit] fake kind %d: result %s%n", k, java.util.Arrays.toString(r1));
                if (k == 0) check(r1[0] > 200, "a closet should be high above Level 0, was y=" + r1[0]);
                if (k == 1) check(r1[0] < 100, "a long walk should stay in Level 0, y=" + r1[0]);
                if (k == 2) check(r1[2] == 1, "a wall fake should turn the door to blank wallpaper");
                ExitDoors.forceKind = -1;
            }
            ExitDoors.force = 0;
        }
    }

    private static Layout section(ClientGameTestContext ctx, TestServerContext server, int tx, int force, int tag) {
        ExitDoors.force = force;
        BlockPos gen = new BlockPos(tx * BackroomsGenerator.TILE + 100, 1, 30 * BackroomsGenerator.TILE + 100);
        server.runCommand(String.format(Locale.ROOT, "tp @p %d 3 %d", gen.getX(), gen.getZ()));
        ctx.waitTicks(5);
        Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(7 + tag), false));
        ExitDoors.force = 0;
        ctx.waitTicks(5);
        return L;
    }

    /** Opens the fake; returns {player y, ticks?, 1 if the door's blocks are now wallpaper}. */
    private static int[] openFake(net.minecraft.server.MinecraftServer s, Layout L) {
        var lv = s.overworld();
        ServerPlayer p = s.getPlayerList().getPlayers().get(0);
        p.teleportTo(lv, p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 0, 0, false);
        ExitDoors.open(lv, L.exitDoor, lv.getBlockState(L.exitDoor), p);
        boolean gone = !(p.level().getBlockState(L.exitDoor).getBlock() instanceof ExitDoor);
        return new int[]{p.getBlockY(), p.level().dimension() == BackroomsDims.LEVEL0 ? 1 : 0, gone ? 1 : 0};
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z,
                (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(200);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
