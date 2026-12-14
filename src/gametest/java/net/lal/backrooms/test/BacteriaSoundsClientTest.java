package net.lal.backrooms.test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaSounds;
import net.lal.backrooms.bacteria.BacteriaVoice;
import net.minecraft.resources.Identifier;

/**
 * The Bacteria's sounds: every cue has six or more takes; every take's file is there, is an Ogg, and its event is
 * in sounds.json; a Bacteria has one voice at a time (a lower cue never cuts a higher one), never more than two
 * howl at once, and a cue never plays the same take twice running. (That the audio itself decodes is checked by
 * tools/check_bacteria_sounds.py with ffmpeg; nobody can listen here.)
 */
public class BacteriaSoundsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");

            // takes and files
            List<String> bad = new ArrayList<>();
            int[] total = {0};
            ctx.runOnClient(mc -> {
                var sm = mc.getSoundManager();
                for (BacteriaVoice.Cue cue : BacteriaVoice.Cue.values()) {
                    var takes = BacteriaSounds.takes(cue);
                    if (takes.size() < 6) bad.add(cue + " has only " + takes.size() + " takes");
                    for (var t : takes) {
                        total[0]++;
                        Identifier id = t.event().location();
                        if (sm.getSoundEvent(id) == null) { bad.add("no sounds.json entry for " + id); continue; }
                        String file = id.getPath().replace("entity.bacteria.voice.", "");
                        file = file.substring(0, file.lastIndexOf('_')) + file.substring(file.lastIndexOf('_') + 1);
                        Identifier res = Identifier.fromNamespaceAndPath(id.getNamespace(), "sounds/bacteria/" + file + ".ogg");
                        var r = mc.getResourceManager().getResource(res);
                        if (r.isEmpty()) { bad.add("missing " + res); continue; }
                        try (InputStream in = r.get().open()) {
                            byte[] head = in.readNBytes(4);
                            if (head.length < 4 || head[0] != 'O' || head[1] != 'g' || head[2] != 'g' || head[3] != 'S') bad.add("not an Ogg: " + res);
                        } catch (Exception e) { bad.add("unreadable " + res + ": " + e); }
                    }
                }
            });
            if (!bad.isEmpty()) throw new AssertionError("sound problems: " + bad);
            System.out.println("BACTERIA_SOUNDS: " + total[0] + " takes, all present");

            // one voice, two howls at most, no repeated take
            BacteriaEntity[] b = new BacteriaEntity[3];
            for (int i = 0; i < 3; i++) {
                final int k = i;
                b[i] = server.computeOnServer(s -> {
                    BacteriaEntity e = BacteriaBrainClientTest.put(s, 0.5 + k * 3, 80, 0.5, 0);
                    e.setNoAi(true);
                    return e;
                });
            }
            boolean[] r = new boolean[8];
            server.runOnServer(s -> {
                BacteriaVoice.clear();
                r[0] = BacteriaVoice.cue(b[0], BacteriaVoice.Cue.HUNT_HOWL_2, 1f);   // a howl: plays
                r[1] = BacteriaVoice.cue(b[0], BacteriaVoice.Cue.GROWL, 1f);         // lower cue while it is still sounding: refused
                r[2] = BacteriaVoice.cue(b[1], BacteriaVoice.Cue.HUNT_HOWL_1, 1f);   // second howl: plays
                r[3] = BacteriaVoice.cue(b[2], BacteriaVoice.Cue.FAR_HOWL, 1f);      // third howl at once: refused
                r[4] = BacteriaVoice.cue(b[0], BacteriaVoice.Cue.CRAWL, 1f);         // body sounds are not the voice: plays
                r[5] = BacteriaVoice.cue(b[2], BacteriaVoice.Cue.GROWL, 1f);         // a growl is not a howl: plays
            });
            if (!r[0] || r[1] || !r[2] || r[3] || !r[4] || !r[5])
                throw new AssertionError("voice limits wrong: " + java.util.Arrays.toString(r));
            System.out.println("BACTERIA_VOICE: one voice, two howls at most: ok");

            var rnd = net.minecraft.util.RandomSource.create(7);
            int last = -1;
            for (int i = 0; i < 200; i++) {
                var t = BacteriaSounds.pick(BacteriaVoice.Cue.FAR_HOWL, rnd, last);
                if (t.index() == last) throw new AssertionError("the same take twice running");
                last = t.index();
            }
            System.out.println("BACTERIA_VOICE: no take twice running (200 picks)");
            server.runOnServer(s -> { for (BacteriaEntity e : b) e.discard(); BacteriaVoice.clear(); });
        }
    }
}
