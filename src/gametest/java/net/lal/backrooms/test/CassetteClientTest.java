package net.lal.backrooms.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Intercoms;
import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.cassette.CassetteLibrary;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.IntercomInput;
import net.lal.backrooms.cassette.TapeSources;
import net.lal.backrooms.cassette.client.TapeClient;
import net.lal.backrooms.cassette.client.TapeStream;
import net.lal.backrooms.client.IntercomClient;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.RddInstall;
import net.lal.backrooms.rdd.client.DesktopScreen;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Cassettes: burning tapes at a research computer (an Ogg, an MP3 and a WAV from the cassettes folder; links to Spotify and Apple
 * Music, kept as labels; a source it can't take; asking before overwriting), the tape keeping what's on it out of the drive, a
 * Walkman playing it (the audio sent to the player and decoded), a Level 0 PA tape input taking over the speakers nearby, and
 * cassettes turning up in containers at their odds.
 */
public class CassetteClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        TapeSources.offline = true;
        try {
            Path dir = Files.createTempDirectory("cassettes");
            for (String n : new String[]{"Test Artist - Test Tone.ogg", "tone_mp3.mp3", "tone_wav.wav"})
                try (var in = CassetteClientTest.class.getResourceAsStream("/cassettes/" + n)) {
                    Files.copy(in, dir.resolve(n));
                }
            CassetteLibrary.override = dir;
        } catch (Exception e) {
            throw new AssertionError("couldn't set up the test cassettes", e);
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 6000");
            server.runCommand("effect give @p resistance 99999 255 true");

            // ---- 1. the folder: three files, their lengths read without playing them
            var lib = server.computeOnServer(s -> CassetteLibrary.list());
            System.out.println("[cassette-test] folder: " + lib.stream().map(e -> e.name() + "." + e.ext() + " " + e.seconds() + "s").toList());
            check(lib.size() == 3, "the folder's files weren't all found: " + lib);
            for (var e : lib) check(e.seconds() >= 1 && e.seconds() <= 5, "a file's length is off: " + e);

            // ---- 2. a computer tower with a monitor and keyboard; a blank tape into its drive
            BlockPos comp = new BlockPos(40, -60, 40);
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                for (BlockPos q : BlockPos.betweenClosed(comp.offset(-4, 0, -4), comp.offset(4, 4, 4))) O.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                O.setBlock(comp, Rdd.COMPUTER[0].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                O.setBlock(comp.above(), RddInstall.MONITOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                O.setBlock(comp.west(), RddInstall.KEYBOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                player(s).teleportTo(O, comp.getX() + 0.5, comp.getY(), comp.getZ() - 2.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(10);
            server.runOnServer(s -> {
                ItemStack blank = new ItemStack(Cassettes.BLANK, 3);
                check(ctl(s, comp).drive().insert(blank), "the blank tape didn't go in");
                check(blank.getCount() == 2, "the drive took more than one tape");
                check(!ctl(s, comp).drive().insert(new ItemStack(Cassettes.BLANK)), "a second tape went into a full drive");
                check(s.overworld().getBlockState(comp).getValue(net.lal.backrooms.rdd.RddBlocks.Computer.LOADED), "the tower doesn't show the tape in it");
            });
            // the computer: switched on from its monitor, booting, the burner open
            server.runOnServer(s -> ctl(s, comp).openDesktop(player(s)));
            ctx.waitTicks(10);
            ctx.takeScreenshot(TestScreenshotOptions.of("computer_booting").withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/cassette")));
            ctx.waitTicks(40);
            check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), "the desktop didn't open");
            check(server.computeOnServer(s -> s.overworld().getBlockState(comp.above()).getValue(RddInstall.Terminal.ON)), "the monitor didn't switch on");
            ctx.runOnClient(mc -> ((DesktopScreen) mc.gui.screen()).open("burner"));
            ctx.waitTicks(10);
            shot(ctx, "desktop_burner_blank");

            // ---- 3. burning: an Ogg named "Artist - Title"
            burn(ctx, server, comp, "Test Artist - Test Tone.ogg\n", 0);
            Cassettes.Tape t1 = server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette()));
            System.out.println("[cassette-test] burned: " + t1);
            check(t1 != null && t1.kind().equals("file") && t1.title().equals("Test Tone") && t1.artist().equals("Test Artist") && !t1.hash().isEmpty() && t1.seconds() == 3,
                    "the Ogg tape is wrong: " + t1);
            ctx.runOnClient(mc -> ((DesktopScreen) mc.gui.screen()).open("info"));
            ctx.waitTicks(10);
            shot(ctx, "desktop_cassette_info");
            // asked before overwriting; then overwritten with the MP3, titled by hand
            server.runOnServer(s -> ctl(s, comp).drive().command(player(s), "burn", "tone_mp3.mp3\nLow Hum", 0));
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette())).id().equals(t1.id()), "it overwrote a tape without asking");
            check(server.computeOnServer(s -> snapshotMsg(s, comp)).equals("cassette.backrooms.err.overwrite"), "it didn't ask before overwriting");
            burn(ctx, server, comp, "tone_mp3.mp3\nLow Hum", 1);
            Cassettes.Tape t2 = server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette()));
            check(t2.title().equals("Low Hum") && t2.ext().equals("mp3") && t2.seconds() == 4 && !t2.id().equals(t1.id()), "the MP3 tape is wrong: " + t2);
            // links: kept as the tape's source, nothing downloaded; Apple Music's title from its link
            burn(ctx, server, comp, "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC\n", 1);
            Cassettes.Tape t3 = server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette()));
            check(t3.kind().equals("link") && t3.service().equals("spotify") && t3.hash().isEmpty() && t3.source().startsWith("https://open.spotify.com"), "the Spotify tape is wrong: " + t3);
            burn(ctx, server, comp, "https://music.apple.com/us/album/heavenly-windows/123456789\n", 1);
            Cassettes.Tape t4 = server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette()));
            check(t4.service().equals("apple_music") && t4.title().equals("Heavenly Windows"), "the Apple Music tape is wrong: " + t4);
            server.runOnServer(s -> ctl(s, comp).drive().command(player(s), "burn", "just some words\n", 1));
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> snapshotMsg(s, comp)).equals("cassette.backrooms.err.unknown"), "it took a source it can't use");
            // the WAV, to play; ejected, and the tape keeps what's on it
            burn(ctx, server, comp, "tone_wav.wav\nShort Tone", 1);
            shot(ctx, "desktop_burner_done");
            ctx.setScreen(() -> null);
            server.runOnServer(s -> ctl(s, comp).drive().eject(player(s)));
            ctx.waitTicks(5);
            Cassettes.Tape out = server.computeOnServer(s -> {
                for (ItemStack st : player(s).getInventory().getNonEquipmentItems()) if (st.is(Cassettes.CASSETTE)) return Cassettes.tapeOf(st);
                return null;
            });
            check(out != null && out.title().equals("Short Tone") && out.seconds() == 2, "the ejected tape lost what was on it: " + out);
            check(!server.computeOnServer(s -> s.overworld().getBlockState(comp).getValue(net.lal.backrooms.rdd.RddBlocks.Computer.LOADED)), "the tower still shows a tape");

            // ---- 4. a Walkman: the tape in, played; the audio sent once and decoded on this side
            int got0 = TapeClient.received;
                server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ItemStack tape = ItemStack.EMPTY;
                for (ItemStack st : p.getInventory().getNonEquipmentItems()) if (st.is(Cassettes.CASSETTE)) tape = st.copy();
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Cassettes.WALKMAN));
                p.setItemInHand(InteractionHand.OFF_HAND, tape);
                Cassettes.WALKMAN.use(s.overworld(), p, InteractionHand.MAIN_HAND);
                check(p.getOffhandItem().isEmpty(), "the tape didn't go into the Walkman");
                check(Broadcasts.walkmanPlaying(p.getUUID()), "the Walkman isn't playing");
            });
            for (int i = 0; i < 40 && TapeClient.volumeOf("w:") <= 0; i++) ctx.waitTicks(5);
            System.out.printf(Locale.ROOT, "[cassette-test] Walkman: %d files received, playing at %.2f%n", TapeClient.received - got0, TapeClient.volumeOf("w:"));
            check(TapeClient.received > got0, "the audio file never arrived");
            check(TapeClient.volumeOf("w:") > 0.5f, "the Walkman's tape isn't playing here");
            // (this machine has no sound card, so nothing pulls the audio: decode every kind of tape directly instead)
            for (String[] f : new String[][]{{"Test Artist - Test Tone.ogg", "ogg", "3"}, {"tone_mp3.mp3", "mp3", "4"}, {"tone_wav.wav", "wav", "2"}}) {
                long n = decode(open(CassetteLibrary.folder().resolve(f[0])), f[1], 0, false);
                System.out.printf(Locale.ROOT, "[cassette-test] %s decoded with tape static: %d frames%n", f[0], n);
                check(n > Integer.parseInt(f[2]) * 15000L, f[0] + " didn't decode");
            }
            long song = decode(net.minecraft.client.Minecraft.class.getClassLoader().getResourceAsStream("assets/backrooms/sounds/music/intercom_still_life.ogg"), "ogg", 2, true);
            check(song > 100000, "a found tape's song didn't decode through the PA's static: " + song);
            long denim = decode(net.minecraft.client.Minecraft.class.getClassLoader().getResourceAsStream("assets/backrooms/sounds/music/tape_christian_dior_denim_flow.ogg"), "ogg", 0, false);
            check(denim > 44100L * 400, "the tape-only song didn't decode all the way: " + denim);
            long hiss = decode(null, "", 0, false);
            check(hiss > 1000, "a link tape doesn't even hiss");
            shot(ctx, "walkman_playing");
            server.runOnServer(s -> {
                Cassettes.WALKMAN.use(s.overworld(), player(s), InteractionHand.MAIN_HAND);
                check(!Broadcasts.walkmanPlaying(player(s).getUUID()), "the Walkman didn't stop");
                check(!Broadcasts.playingLoud(player(s).getUUID()), "a Walkman isn't meant to be heard by anyone else");
                // the same tape in a boombox, carried: out loud
                ServerPlayer p = player(s);
                ItemStack tape = Walkman_tape(p.getMainHandItem());
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Cassettes.BOOMBOX));
                p.setItemInHand(InteractionHand.OFF_HAND, tape);
                Cassettes.BOOMBOX.use(s.overworld(), p, InteractionHand.MAIN_HAND);
                check(Broadcasts.playingLoud(p.getUUID()), "the boombox isn't playing out loud");
            });
            shot(ctx, "boombox_carried");
            ctx.waitTicks(30);
            check(TapeClient.volumeOf("w:") > 0.5f, "the boombox's tape isn't playing here");
            server.runOnServer(s -> Cassettes.BOOMBOX.use(s.overworld(), player(s), InteractionHand.MAIN_HAND));
            // the installation's parts need rudimentary research
            for (var b : new net.minecraft.world.level.block.Block[]{RddInstall.WIRE[0], RddInstall.WIRE[2], RddInstall.TOWER, RddInstall.RING_FRAME, RddInstall.MONITOR, RddInstall.KEYBOARD})
                check(Rdd.tierOf(b.asItem()) == 1, b + " isn't locked behind rudimentary research");
            check(Rdd.tierOf(Cassettes.WALKMAN) == 0 && Rdd.tierOf(Cassettes.BOOMBOX) == 0, "the tape players are locked");

            // ---- 5. Level 0's PA: a section with a tape input; a found tape (a song, heavy with static) put on air
            BackroomsGenerator.INPUT_RARITY = 1;
            BlockPos[] panel = new BlockPos[1];
            server.runOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                for (int t = 0; t < 6 && panel[0] == null; t++) {
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(L0, new BlockPos(9000 + t * 400, 65, 9000), RandomSource.create(41 + t), false);
                    if (L != null && L.intercomInput != null) panel[0] = L.intercomInput;
                }
            });
            BackroomsGenerator.INPUT_RARITY = 4;
            check(panel[0] != null, "no PA tape input in Level 0, even at 1 in 1");
            BlockPos pan = panel[0];
            Direction face = server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getBlockState(pan).getValue(IntercomInput.Panel.FACING));
            Vec3 eye = Vec3.atBottomCenterOf(pan.relative(face, 3).below());
            look(server, eye, Vec3.atCenterOf(pan));
            ctx.waitTicks(60);
            shot(ctx, "pa_input_panel");
            server.runOnServer(s -> IntercomInput.insert(s.getLevel(BackroomsDims.LEVEL0), pan, Cassettes.songTape(3), player(s)));
            ctx.waitTicks(20);
            check(server.computeOnServer(s -> Broadcasts.paOverridden(player(s))), "the tape didn't take over the PA here");
            for (int i = 0; i < 40 && TapeClient.volumeOf("p:") <= 0.06f; i++) ctx.waitTicks(5);
            ctx.waitTicks(20);
            float paVol = IntercomClient.volume(), tapeVol = TapeClient.volumeOf("p:");
            System.out.printf(Locale.ROOT, "[cassette-test] PA tape on air: tape volume %.2f, broadcast volume %.2f%n", tapeVol, paVol);
            server.runOnServer(s -> {
                var d = net.lal.backrooms.Intercoms.Data.get(s.getLevel(BackroomsDims.LEVEL0));
                System.out.println("[cassette-test] speakers on record " + d.count() + ", panel " + pan + ", player " + player(s).blockPosition()
                        + ", volume there " + net.lal.backrooms.Intercoms.volumeAt(d, player(s).blockPosition()));
            });
            check(tapeVol > 0.05f, "the PA tape can't be heard by the panel");
            check(paVol <= 0.05f, "the usual broadcast still plays over the tape");
            shot(ctx, "pa_input_on_air");
            // far off (beyond a hundred blocks), the tape isn't on the PA
            server.runOnServer(s -> player(s).teleportTo(s.getLevel(BackroomsDims.LEVEL0), pan.getX() + 160, pan.getY(), pan.getZ(), java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(20);
            check(!server.computeOnServer(s -> Broadcasts.paOverridden(player(s))), "the tape took over the PA too far away");
            server.runOnServer(s -> {
                IntercomInput.eject(s.getLevel(BackroomsDims.LEVEL0), pan, player(s));
                check(!Broadcasts.panelPlaying(pan), "the panel kept playing with its tape out");
            });

            // ---- 5b. dying in the backrooms: you wake up somewhere in Level 0, whatever your spawn point
            server.runCommand("gamemode survival @a");
            server.runCommand("effect clear @a");
            int woke = net.lal.backrooms.DeathRespawn.count;
            server.runOnServer(s -> player(s).kill(s.getLevel(BackroomsDims.LEVEL0)));
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> mc.player.respawn());
            ctx.waitTicks(40);
            check(net.lal.backrooms.DeathRespawn.count == woke + 1, "dying in Level 0 didn't wake you in Level 0");
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0), "after dying in the backrooms you came back outside them");
            ctx.setScreen(() -> null);
            server.runCommand("gamemode creative @a");

            // ---- 6. found in containers: one in 25, and one found tape in 8 with a song on it
            Cassettes.CHEST_ODDS = 1;
            Cassettes.foundBlank = Cassettes.foundSong = 0;
            RandomSource r = RandomSource.create(5);
            for (int i = 0; i < 800; i++) net.lal.backrooms.SupplyBoxBlock.roll(r);
            Cassettes.CHEST_ODDS = 25;
            System.out.printf(Locale.ROOT, "[cassette-test] at 1 in 1: %d blank, %d with songs%n", Cassettes.foundBlank, Cassettes.foundSong);
            check(Cassettes.foundBlank + Cassettes.foundSong == 800 && Cassettes.foundSong > 60 && Cassettes.foundSong < 150, "the found tapes' odds are off");
            Cassettes.foundBlank = Cassettes.foundSong = 0;
            for (int i = 0; i < 5000; i++) net.lal.backrooms.SupplyBoxBlock.roll(r);
            int found = Cassettes.foundBlank + Cassettes.foundSong;
            System.out.printf(Locale.ROOT, "[cassette-test] 5000 supply boxes: %d cassettes%n", found);
            check(found > 140 && found < 270, "cassettes aren't 1 container in 25: " + found);
            System.out.println("[cassette-test] all done");
        } finally {
            CassetteLibrary.override = null;
            TapeSources.offline = false;
        }
    }

    static ItemStack Walkman_tape(ItemStack walkman) {
        return net.lal.backrooms.cassette.Walkman.tapeIn(walkman);
    }

    static java.io.InputStream open(Path p) {
        try {
            return Files.newInputStream(p);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    /** A tape decoded all the way through (with its static) as the sound card would pull it: how many frames came out. */
    static long decode(java.io.InputStream in, String ext, int mode, boolean heavy) {
        try (TapeStream t = new TapeStream(in, ext, mode, 0, 1, heavy)) {
            long frames = 0;
            int ch = t.getFormat().getChannels();
            for (int i = 0; i < 40000; i++) {
                var b = t.read(8192);
                if (b.remaining() == 0) break;
                frames += b.remaining() / (2 * ch);
            }
            return frames;
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    static RddController ctl(MinecraftServer s, BlockPos comp) {
        return (RddController) s.overworld().getBlockEntity(comp);
    }

    static String snapshotMsg(MinecraftServer s, BlockPos comp) {
        return RddController.Desk.snapshot(s.overworld(), comp, false).getStringOr("burnMsg", "");
    }

    /** Burns this onto the tape in the drive, and waits for it to finish. */
    static void burn(ClientGameTestContext ctx, TestServerContext server, BlockPos comp, String arg, int flags) {
        server.runOnServer(s -> ctl(s, comp).drive().command(player(s), "burn", arg, flags));
        for (int i = 0; i < 100; i++) {
            ctx.waitTicks(10);
            String msg = server.computeOnServer(s -> snapshotMsg(s, comp));
            if (msg.endsWith("done") || msg.contains(".err.")) break;
        }
        String msg = server.computeOnServer(s -> snapshotMsg(s, comp));
        check(msg.endsWith("done"), "burning " + arg.replace("\n", " / ") + " didn't finish: " + msg);
    }

    private static void look(TestServerContext server, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(5);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/cassette")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
