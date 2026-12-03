package net.lal.backrooms.test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.cassette.client.TapeStream;
import net.minecraft.resources.Identifier;

/**
 * Every song the mod ships (the PA's and the tape-only ones) goes all the way through the game's own Ogg decoder, and comes out as
 * about as long as it's meant to be. A file the decoder can't read plays as hiss (the tape never says so), which is how a tape-only
 * song once played as nothing but static.
 */
public class TapeFilesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        List<String> songs = ctx.computeOnClient(mc -> {
            List<String> out = new ArrayList<>();
            mc.getResourceManager().listResources("sounds/music", id -> id.getNamespace().equals("backrooms") && id.getPath().endsWith(".ogg"))
                    .keySet().forEach(id -> out.add(id.getPath()));
            return out;
        });
        System.out.println("[tapefiles] " + songs.size() + " songs: " + songs);
        check(songs.size() >= 14, "expected the ten PA songs and four tape-only songs, found " + songs.size());
        // a tape-only song must be well over a minute (the shortest is Armed & Dangerous, a couple of minutes)
        for (String path : songs) {
            double secs = ctx.computeOnClient(mc -> {
                try (InputStream in = mc.getResourceManager().open(Identifier.fromNamespaceAndPath("backrooms", path))) {
                    return TapeStream.decodeAll(in, "ogg");
                } catch (Throwable e) {
                    System.out.println("[tapefiles] " + path + " FAILED: " + e);
                    return -1.0;
                }
            });
            System.out.printf("[tapefiles] %s: %.1f s%n", path, secs);
            check(secs > 30, path + " didn't decode (got " + secs + " s); it would play as hiss");
        }
        // the one that was broken: Too Hood is 3:36
        double hood = ctx.computeOnClient(mc -> {
            try (InputStream in = mc.getResourceManager().open(Identifier.fromNamespaceAndPath("backrooms", "sounds/music/tape_gucci_mane_too_hood.ogg"))) {
                return TapeStream.decodeAll(in, "ogg");
            } catch (Throwable e) {
                return -1.0;
            }
        });
        check(hood > 210 && hood < 222, "Too Hood should run about 216 s, decoded " + hood);
        System.out.println("[tapefiles] all good");
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
