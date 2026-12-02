package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddDocs;
import net.minecraft.world.item.ItemStack;

/** Plays every song tape for a while and reads every document, for real (sound on, screens drawn): nothing may crash. */
public class ReproClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            System.out.println("[repro] sound engine loaded: " + ctx.computeOnClient(mc -> mc.getSoundManager().getChannelDebugString()));
            // every document, a few pages each
            for (int d = 0; d < RddDocs.ALL.size(); d++) {
                int doc = d;
                ctx.runOnClient(mc -> Rdd.client.openDocument(doc, doc % 2 == 0));
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of("doc_" + doc).withSize(427, 240).disableCounterPrefix().withDestinationDir(Path.of("screenshots/repro")));
                ctx.runOnClient(mc -> mc.gui.setScreen(null));
            }
            System.out.println("[repro] read " + RddDocs.ALL.size() + " documents");
            // the way a player does it: a paper in hand, right-click
            for (int d : new int[]{3, 12, 19}) {
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().getFirst();
                    p.getInventory().setItem(0, Rdd.document(d));
                    p.getInventory().setSelectedSlot(0);
                });
                ctx.waitTicks(5);
                ctx.getInput().pressKey(o -> o.keyUse);
                ctx.waitTicks(10);
                String scr = ctx.computeOnClient(mc -> String.valueOf(mc.gui.screen()));
                System.out.println("[repro] right-clicked document " + d + ": " + scr);
                ctx.takeScreenshot(TestScreenshotOptions.of("used_doc_" + d).withSize(427, 240).disableCounterPrefix().withDestinationDir(Path.of("screenshots/repro")));
                ctx.runOnClient(mc -> mc.gui.setScreen(null));
            }
            // a Walkman with a song in hand, right-click
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                ItemStack w = new ItemStack(Cassettes.WALKMAN);
                net.lal.backrooms.cassette.Walkman.setTape(w, Cassettes.songTape(1));
                p.getInventory().setItem(0, w);
            });
            ctx.waitTicks(5);
            ctx.getInput().pressKey(o -> o.keyUse);
            ctx.waitTicks(100);
            System.out.println("[repro] right-clicked walkman: playing " + ctx.computeOnClient(mc -> net.lal.backrooms.cassette.client.TapeClient.playingCount()));
            ctx.getInput().pressKey(o -> o.keyUse);
            ctx.waitTicks(20);
            // every song tape in a Walkman, played for a few seconds
            int songs = net.lal.backrooms.Intercoms.TRACKS.length;
            for (int t = 0; t < songs + Cassettes.tapeOnlyCount(); t++) {
                int track = t;
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().getFirst();
                    ItemStack tape = track < songs ? Cassettes.songTape(track) : Cassettes.tapeOnly(track - songs);
                    Broadcasts.stopWalkman(p.getUUID());
                    ItemStack w = new ItemStack(Cassettes.WALKMAN);
                    net.lal.backrooms.cassette.Walkman.setTape(w, tape);
                    p.getInventory().setItem(0, w);
                    Broadcasts.startWalkman(p, Cassettes.tapeOf(tape), false);
                });
                ctx.waitTicks(60);
                System.out.println("[repro] played tape " + t + ", playing " + ctx.computeOnClient(mc -> net.lal.backrooms.cassette.client.TapeClient.playingCount())
                        + ", samples " + net.lal.backrooms.cassette.client.TapeStream.samples);
            }
            // the player's own files, decoded the way a burned tape plays them
            for (String[] f : new String[][]{{"like_that.wav", "wav"}, {"armed.mp3", "mp3"}})
                for (int mode = 0; mode <= 2; mode++) {
                    long frames = 0;
                    try (var st = new net.lal.backrooms.cassette.client.TapeStream(ReproClientTest.class.getResourceAsStream("/repro/" + f[0]), f[1], mode, 0, 0, false)) {
                        for (int i = 0; i < 100000; i++) {
                            var b = st.read(8192);
                            if (b.remaining() == 0) break;
                            frames += b.remaining() / 2;
                        }
                        System.out.println("[repro] " + f[0] + " mode " + mode + ": " + frames + " samples, format " + st.getFormat());
                    } catch (Throwable e) {
                        System.out.println("[repro] " + f[0] + " mode " + mode + " FAILED: " + e);
                        e.printStackTrace(System.out);
                    }
                }
            System.out.println("[repro] no crash");
        }
    }
}
