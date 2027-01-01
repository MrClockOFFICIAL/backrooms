package net.lal.backrooms.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.client.StudioSongClient;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBuilder;
import net.lal.backrooms.studio.StudioConfig;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioSong;
import net.lal.backrooms.studio.StudioTapes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.phys.AABB;

/**
 * The song the Studio's speakers very rarely play: that it is rare, that it is heard, that twelve come out of other rooms, through shut doors, and reach you, and that when it stops they do
 * and are gone once nobody looks. And that the player's own tapes are in the creative tab.
 */
public class StudioSongClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static List<StillLifeEntity> all(ServerLevel L) {
        return L.getEntitiesOfClass(StillLifeEntity.class, new AABB(-400, -200, -400, 400, 300, 400).move(L.players().getFirst().position().multiply(1, 0, 1)), StillLifeEntity::hunter);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.stilllife.StillLifeConfig.get().enabled = false;
        StudioConfig cfg = new StudioConfig();
        cfg.songHours = 0;
        StudioConfig.set(cfg);
        Path mine = StudioTapes.folder().resolve("Somebody - Test Tone.wav");
        try {
            Files.createDirectories(mine.getParent());
            Files.write(mine, wav());
        } catch (java.io.IOException e) { throw new AssertionError(e); }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            tab(ctx);
            double[] at = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                Studio.ensureAround(L, 2100, 2100, 3);
                BlockPos b = Studio.builder(L).arrival(Math.floorDiv(2100, 32), Math.floorDiv(2100, 32));
                return new double[]{b.getX() + 0.5, b.getY(), b.getZ() + 0.5};
            });
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(Studio.level(s), at[0], at[1], at[2], Set.of(), 0, 0, false));
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            song(ctx, server);
        } finally {
            try { Files.deleteIfExists(mine); } catch (java.io.IOException e) { throw new AssertionError(e); }
        }
    }

    private static byte[] wav() {
        int n = 22050;
        var b = java.nio.ByteBuffer.allocate(44 + n * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(22050).putInt(44100).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2);
        for (int i = 0; i < n; i++) b.putShort((short) (8000 * Math.sin(i * 0.125)));
        return b.array();
    }

    private static void tab(ClientGameTestContext ctx) {
        for (int t = 0; t < 60 && StudioTapes.found().tapes().isEmpty(); t++) ctx.waitTicks(5);
        check(!StudioTapes.found().tapes().isEmpty(), "the tape in the folder wasn't found: " + StudioTapes.found());
        ctx.waitTicks(5);
        for (int go = 0; go < 2; go++) {
            ctx.setScreen(() -> new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(net.minecraft.client.Minecraft.getInstance().player, net.minecraft.client.Minecraft.getInstance().player.connection.enabledFeatures(), false));
            ctx.waitTicks(5);
            int want = go == 0 ? 1 : 0, n = ctx.computeOnClient(mc -> {
                int k = 0;
                for (var tab : CreativeModeTabs.allTabs()) if (tab.getType() == net.minecraft.world.item.CreativeModeTab.Type.CATEGORY) for (var st : tab.getDisplayItems()) {
                    var tape = Cassettes.tapeOf(st);
                    if (tape != null && tape.title().equals("Test Tone")) k++;
                }
                return k;
            });
            check(n == want, n + " of the player's own tape in the creative tabs, not " + want);
            ctx.setScreen(() -> null);
            if (go == 0) {                                                                  // the folder is looked through again without it: gone from the tab too
                try { Files.delete(StudioTapes.folder().resolve("Somebody - Test Tone.wav")); } catch (java.io.IOException e) { throw new AssertionError(e); }
                StudioTapes.reload().join();
                ctx.waitTicks(5);
            }
        }
        System.out.println("[studio-song] the player's own tape is in the creative tab, and gone from it when its file is");
    }

    private static void song(ClientGameTestContext ctx, TestServerContext server) {
        // how often: a thousand hours of seconds, rolled the way the game does
        double hours = new StudioConfig().songHours;
        var r = new java.util.Random(5);
        int times = 0;
        for (int s = 0; s < 3_600_000; s++) if (r.nextDouble() < 1 / (hours * 3600)) times++;
        check(times > 150 && times < 250, "in 1000 hours it plays " + times + " times");
        ctx.waitTicks(100);
        check(!server.computeOnServer(s -> StudioSong.playing()), "it plays though it is turned off");

        server.runCommand("execute as @p at @s run backrooms studio_song");
        ctx.waitTicks(60);
        check(ctx.computeOnClient(mc -> StudioSongClient.playing()), "nothing is heard");
        System.out.println("[studio-song] on, at " + ctx.computeOnClient(mc -> StudioSongClient.volume()));
        ctx.waitTicks(80);
        check(server.computeOnServer(s -> all(Studio.level(s)).size()) == 0, "it hunts somebody in Creative");

        // not in Creative any more, but able to take it, so that what they do can be counted
        server.runCommand("gamemode survival @p");
        server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
        });
        server.runCommand("effect give @p minecraft:saturation infinite 0 true");
        int near = 0, most = 0, first = -1;
        double worst = 0;
        for (int t = 0; t < 90; t++) {
            ctx.waitTicks(10);
            double[] v = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                ServerPlayer p = L.players().getFirst();
                int hits = 0, close = 0;
                for (StillLifeEntity e : all(L)) { hits += e.hits; if (e.distanceTo(p) < 5) close++; }
                return new double[]{hits, close, all(L).size(), s.getAverageTickTimeNanos() / 1e6};
            });
            if (v[0] > 0 && first < 0) first = t * 10;
            near = Math.max(near, (int) v[1]);
            most = Math.max(most, (int) v[2]);
            worst = Math.max(worst, v[3]);
            if (t == 30 || t == 60) ctx.takeScreenshot(TestScreenshotOptions.of("song_horde_" + t).withSize(1200, 675).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
        }
        int[] n = server.computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            int hit = 0, doors = 0, hits = 0;
            for (StillLifeEntity e : all(L)) { hits += e.hits; if (e.hits > 0) hit++; }
            BlockPos c = L.players().getFirst().blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-56, -3, -56), c.offset(56, 6, 56))) { var st = L.getBlockState(b); if (st.is(StudioProps.DOOR) && st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) doors++; }
            return new int[]{StudioSong.came, hit, doors / 2, StudioSong.moved, hits};
        });
        String out = String.format(Locale.ROOT, "%d came, %d at once, %d of them hit (%d times), first after %d ticks, %d near at once, %d doors opened, %d came round another way, slowest average tick %.1f ms", n[0], most, n[1], n[4], first, near, n[2], n[3], worst);
        System.out.println("[studio-song] " + out);
        check(n[0] == cfg12() && most == n[0], "not twelve: " + out);
        // (how many different ones hit goes by how many can stand next to somebody: three at a wall, so it is how many get there, and how often they hit)
        check(near >= 8 && n[1] >= 2 && n[4] >= 15 && first >= 0, "they don't get to you: " + out);
        check(n[2] >= 1, "no door was opened: " + out);

        // it stops: they stand where they are for as long as they are looked at
        server.runOnServer(s -> {
            ServerLevel L = Studio.level(s);
            ServerPlayer p = L.players().getFirst();
            // (they may all have crowded in on one side: turn to where the fewest of them are in view, but somebody is)
            double yaw = 0;
            int fewest = 99;
            for (int d = 0; d < 360; d += 5) {
                p.teleportTo(L, p.getX(), p.getY(), p.getZ(), Set.of(), d, 0, false);
                int n1 = (int) all(L).stream().filter(StillLifeEntity::watched).count();
                if (n1 >= 1 && n1 < fewest) { fewest = n1; yaw = d; }
            }
            check(fewest < 12, "nowhere to look without seeing all of them");
            p.teleportTo(L, p.getX(), p.getY(), p.getZ(), Set.of(), (float) yaw, 0, false);
            // (at once: they are running, and a moment later others would be in view, or none)
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "execute as @p at @s run backrooms studio_song");
        });
        ctx.waitTicks(40);
        int left = server.computeOnServer(s -> {
            for (StillLifeEntity e : all(Studio.level(s))) check(e.act() == StillLifeEntity.STILL && e.getDeltaMovement().horizontalDistance() < 0.01, "one is still going");
            return all(Studio.level(s)).size();
        });
        check(left >= 1 && left < 12, left + " left while one is looked at");
        ctx.takeScreenshot(TestScreenshotOptions.of("song_over").withSize(1200, 675).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
        for (int k = 0; k < 4; k++) {
            float yaw = k * 90;
            server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); p.teleportTo(Studio.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, 0, false); });
            ctx.waitTicks(12);
        }
        check(server.computeOnServer(s -> all(Studio.level(s)).size()) == 0, "some are still there after nobody looked");
        ctx.waitTicks(100);
        check(ctx.computeOnClient(mc -> !StudioSongClient.playing()), "it is still heard");
        System.out.println("[studio-song] over: " + left + " stood while watched, and none are left");
    }

    private static int cfg12() { return new StudioConfig().songStillLifes; }
}
