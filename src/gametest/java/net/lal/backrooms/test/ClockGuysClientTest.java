package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.ClockManEntity;
import net.lal.backrooms.clock.ClockMen;
import net.lal.backrooms.clock.Occupation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The clock guys to look at: the sketch's three from the front and from behind, their poses, a crowd, a small one, and the Hourless; and that a look is kept when saved. */
public class ClockGuysClientTest implements FabricClientGameTest {
    private static final int Y = 200;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"gamemode creative @p", "time set noon", "weather clear", "fill -14 199 -8 14 199 12 minecraft:smooth_quartz", "fill -14 200 5 14 208 5 minecraft:white_concrete",
                    "tp @p 0 201 -4 0 0"}) server.runCommand(c);
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> { mc.options.fov().set(50); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("gamemode spectator @p");
            // the sketch: front and back
            for (int back = 0; back < 2; back++) {
                float yaw = back == 0 ? 180 : 0;
                server.computeOnServer(s -> { for (int k = 0; k < 3; k++) put(s, 2.6 - 2.6 * k, 3, k, 0, ClockManEntity.IDLE, yaw, Occupation.RESIDENT); return 0; });
                shot(ctx, server, "guys_" + (back == 0 ? "front" : "back"), 0, 1.35, -5, 0);
            }
            int[] acts = {ClockManEntity.WAVE, ClockManEntity.WORK, ClockManEntity.SIT, ClockManEntity.CARRY, ClockManEntity.LOOK_UP, ClockManEntity.PANIC, ClockManEntity.SLEEP};
            server.computeOnServer(s -> { for (int i = 0; i < acts.length; i++) put(s, 7.2 - 2.4 * i, 3, i % 3, 40 + i * 7, acts[i], 180, Occupation.RESIDENT); return 0; });
            shot(ctx, server, "guys_poses", 0, 1.6, -9, 3);
            server.computeOnServer(s -> {
                for (int i = 0; i < 14; i++) {
                    ClockManEntity e = put(s, 7.8 - 1.2 * i, 2.2 + (i % 2) * 1.5, (i * 7) % 3, 7919 * (i + 3) * 37 & 0xFFFFFF, ClockManEntity.IDLE, 180, i % 2 == 0 ? Occupation.RESIDENT : Occupation.byId(i * 5));
                    if (i % 5 == 3) e.getAttribute(Attributes.SCALE).setBaseValue(0.6);
                }
                return 0;
            });
            shot(ctx, server, "guys_crowd", 0, 1.6, -9, 3);
            server.computeOnServer(s -> { put(s, 1.4, 3, 0, 0, ClockManEntity.IDLE, 180, Occupation.RESIDENT); put(s, -1.4, 3, 0, -1, ClockManEntity.IDLE, 180, Occupation.RESIDENT); return 0; });
            shot(ctx, server, "guys_hourless", 0, 1.7, -5, 0);
            // walking, for real
            server.computeOnServer(s -> {
                for (int k = 0; k < 3; k++) { ClockManEntity e = put(s, 5, 0.5 + 1.5 * k, k, 5, ClockManEntity.IDLE, 90, Occupation.RESIDENT); e.setNoAi(false); e.removeAllGoals(g -> true); e.getNavigation().moveTo(-12, Y, 0.5 + 1.5 * k, 1.0); }
                return 0;
            });
            server.runCommand("tp @p 0 199.8 -6 0 3");
            for (int i = 0; i < 6; i++) { ctx.waitTicks(i == 0 ? 24 : 3); snap(ctx, "guys_walk_" + i); }
            String kept = server.computeOnServer(s -> {
                ClockManEntity e = put(s, 0, 0, 2, 123456, 0, 0, Occupation.COOK);
                var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, s.registryAccess());
                e.saveWithoutId(out);
                ClockManEntity b = ClockMen.TYPE.create(s.overworld(), EntitySpawnReason.LOAD);
                b.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, s.registryAccess(), out.buildResult()));
                return b.look() + " " + b.kind() + " " + b.job();
            });
            if (!kept.equals("123456 2 COOK")) throw new AssertionError("a clock guy came back from being saved as somebody else: " + kept);
        }
    }

    private static ClockManEntity put(MinecraftServer s, double x, double z, int kind, int look, int act, float yaw, Occupation job) {
        ClockManEntity e = ClockMen.TYPE.create(s.overworld(), EntitySpawnReason.TRIGGERED);
        e.setKind(kind);
        e.setLook(look);
        e.setJob(job);
        e.act = act;
        e.setNoAi(true);
        e.setPos(x, Y, z);
        e.setYRot(yaw);
        e.yBodyRot = e.yHeadRot = e.yBodyRotO = e.yHeadRotO = yaw;
        s.overworld().addFreshEntity(e);
        return e;
    }

    private static void shot(ClientGameTestContext ctx, TestServerContext server, String name, double x, double up, double z, float pitch) {
        server.runCommand("tp @p " + x + " " + (Y + up - 1.62) + " " + z + " 0 " + pitch);
        ctx.waitTicks(15);
        snap(ctx, name);
        server.computeOnServer(s -> { s.overworld().getEntitiesOfClass(ClockManEntity.class, new net.minecraft.world.phys.AABB(-40, 150, -40, 40, 260, 40)).forEach(net.minecraft.world.entity.Entity::discard); return 0; });
        ctx.waitTicks(5);
    }

    private static void snap(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots/clock")));
    }
}
