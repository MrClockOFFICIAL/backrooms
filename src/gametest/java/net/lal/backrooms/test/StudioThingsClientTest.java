package net.lal.backrooms.test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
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
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.client.TapeClient;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioConfig;
import net.lal.backrooms.studio.StudioFigure;
import net.lal.backrooms.studio.StudioLights;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioNet;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.lal.backrooms.studio.StudioTapes;
import net.lal.backrooms.studio.StudioVisitors;
import net.lal.backrooms.studio.client.StudioClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What the Studio's rooms do: the light switches, the cassettes (and the player's own files), the tape look, the two figures, and whoever is behind you in the mirror. */
public class StudioThingsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void say(String s) {
        System.out.println("[studio-things] " + s);
    }

    private static ServerPlayer me(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private record At(StudioRender R, StudioRender.Room q) {
        BlockPos w(int x, int y, int z) {
            return StudioRegions.world(R, new BlockPos(x, y, z));
        }

        BlockPos stand() {
            return StudioRegions.world(R, R.stand(q));
        }
    }

    /** The {@code n}th room of a kind (with a feature, if one is given), with its ground built. */
    private static At room(ServerLevel L, Kind k, String feature, int n) {
        for (int t = 0; t < 40; t++) {
            StudioRender R = StudioRegions.region(L, 30 + t % 6, 30 + t / 6);
            for (StudioRender.Room q : R.rooms) {
                if (q.s.kind != k || feature != null && !q.features.contains(feature) || n-- > 0) continue;
                At a = new At(R, q);
                BlockPos w = a.stand();
                Studio.ensureAround(L, w.getX(), w.getZ(), 2);
                return a;
            }
        }
        throw new AssertionError("no " + k + " with " + feature);
    }

    private static void put(MinecraftServer s, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - y - 1.62, dz = at.z - z;
        me(s).setNoGravity(false);
        me(s).teleportTo(Studio.level(s), x, y, z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1200, 675).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }

    private static void use(ServerLevel L, BlockPos p, ServerPlayer who) {
        L.getBlockState(p).useWithoutItem(L, who, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        StudioConfig cfg = new StudioConfig();
        cfg.oddSwitch = 0;
        cfg.stillFigure = cfg.crouchingFigure = false;                              // nobody but the ones that are asked for
        cfg.mirrorFigure = 0;
        StudioConfig.set(cfg);
        Studio.paused = true;
        Path dir;
        try {
            dir = Files.createTempDirectory("studio_tapes");
            files(dir);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        StudioTapes.override = dir;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.fov().set(75); });
            switches(ctx, sp, server);
            tapes(ctx, sp, server);
            if (System.getenv("STUDIO_TAPES") != null) own(ctx, server, Path.of(System.getenv("STUDIO_TAPES")));
            look(ctx, sp, server, cfg);
            figures(ctx, sp, server, cfg);
            mirror(ctx, sp, server);
        } finally {
            StudioTapes.override = null;
            Studio.paused = false;
        }
    }

    // ------------------------------------------------------------------ the switches

    private static int[] lamps(ServerLevel L, At a) {                               // {lit, dead} of what should be lit
        int on = 0, off = 0;
        StudioRender.Room q = a.q;
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) for (int y = 1 + q.base; y <= q.base + q.h + 1; y++) {
            BlockState s = a.R.get(x, y, z);
            if (!s.is(StudioBlocks.LIGHT) && !s.is(StudioBlocks.LIGHT_DIM) && !s.is(net.minecraft.world.level.block.Blocks.LIGHT)) continue;
            if (L.getBlockState(a.w(x, y, z)).equals(s)) on++; else off++;
        }
        return new int[]{on, off};
    }

    private static BlockPos switchOf(At a) {
        for (StudioRender.Put p : a.R.puts) if (p.name().equals("switch") && p.room() == a.q.s.id) return a.w(p.x(), p.y(), p.z());
        throw new AssertionError("a room with no switch");
    }

    /** All the light on a room's floor: a single place may be lit from a corridor through its door. */
    private static int floor(ServerLevel L, At a) {
        int sum = 0;
        for (int x = a.q.x0; x < a.q.x0 + a.q.w; x++) for (int z = a.q.z0; z < a.q.z0 + a.q.d; z++) sum += L.getBrightness(LightLayer.BLOCK, a.w(x, a.q.base + 1, z));
        return sum;
    }

    private void switches(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        for (Kind k : new Kind[]{Kind.SPEAKER, Kind.CARPET, Kind.LONG}) {
            At a = server.computeOnServer(s -> {
                At r = room(Studio.level(s), k, null, 1);
                BlockPos w = r.stand();
                put(s, w.getX() + 0.5, w.getY(), w.getZ() + 0.5, Vec3.atCenterOf(r.w(r.q.x0, r.q.base + 3, r.q.z0)));
                return r;
            });
            ctx.waitTicks(40);
            if (k != Kind.LONG) shot(ctx, "things_lights_on_" + k.name().toLowerCase(Locale.ROOT));
            int[] was = server.computeOnServer(s -> new int[]{lamps(Studio.level(s), a)[0], lamps(Studio.level(s), a)[1], floor(Studio.level(s), a)});
            server.runOnServer(s -> use(Studio.level(s), switchOf(a), me(s)));
            ctx.waitTicks(40);
            int[] dark = server.computeOnServer(s -> new int[]{lamps(Studio.level(s), a)[0], lamps(Studio.level(s), a)[1], floor(Studio.level(s), a)});
            boolean told = ctx.computeOnClient(mc -> (StudioClient.here().flags() & StudioNet.DARK) != 0 && StudioClient.here().is(k));
            if (k != Kind.LONG) shot(ctx, "things_lights_off_" + k.name().toLowerCase(Locale.ROOT));
            long wrong = server.computeOnServer(s -> a.R.puts.stream().filter(p -> p.name().equals("switch") && p.room() == a.q.s.id && Studio.level(s).getBlockState(a.w(p.x(), p.y(), p.z())).getValue(StudioProps.Switch.ON)).count());
            server.runOnServer(s -> use(Studio.level(s), switchOf(a), me(s)));
            ctx.waitTicks(30);
            int[] back = server.computeOnServer(s -> new int[]{lamps(Studio.level(s), a)[0], lamps(Studio.level(s), a)[1], floor(Studio.level(s), a)});
            say(k + ": lamps on/off, light on the floor: " + java.util.Arrays.toString(was) + " -> " + java.util.Arrays.toString(dark) + " -> " + java.util.Arrays.toString(back));
            check(was[0] > 0 && was[1] == 0 && dark[0] == 0 && dark[1] == was[0] && back[0] == was[0] && back[2] == was[2] && dark[2] < was[2], "a switch doesn't work in a " + k);
            check(told, "the client wasn't told the lights are off");
            check(wrong == 0, wrong + " other switches of the room still say on");
        }
        // the odd ones, in a carpet room
        String odd = server.computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            At a = room(L, Kind.CARPET, null, 2);
            BlockPos w = switchOf(a);
            StudioLights.odd = 0;
            use(L, w, me(s));
            check(lamps(L, a)[1] == 0 && !L.getBlockState(w).getValue(StudioProps.Switch.ON), "a switch that should do nothing did something");
            use(L, w, me(s));
            StudioLights.odd = 1;
            use(L, w, me(s));
            check(lamps(L, a)[1] == 0, "the next room's switch put this room's lights off");
            int others = 0;
            for (StudioRender.Room q : a.R.rooms) { At o = new At(a.R, q); if (q != a.q && !StudioLights.lit(L, a.R, q) && Studio.Data.get(L).has(Math.floorDiv(o.stand().getX(), 32), Math.floorDiv(o.stand().getZ(), 32))) others++; }
            check(others >= 1, "no other room went dark");
            use(L, w, me(s));
            StudioLights.odd = 2;
            use(L, w, me(s));
            return "next room dark: " + others + ", lights off here: " + (lamps(L, a)[1] > 0) + " @" + w.asLong();
        });
        say(odd);
    }

    // ------------------------------------------------------------------ the tapes

    private static byte[] frame(String id, String text) {
        byte[] t = text.getBytes(StandardCharsets.UTF_16);
        byte[] f = new byte[11 + t.length];
        System.arraycopy(id.getBytes(StandardCharsets.ISO_8859_1), 0, f, 0, 4);
        int n = t.length + 1;
        f[4] = (byte) (n >> 24); f[5] = (byte) (n >> 16); f[6] = (byte) (n >> 8); f[7] = (byte) n;
        f[10] = 1;
        System.arraycopy(t, 0, f, 11, t.length);
        return f;
    }

    /** Four files: one that says what it is in its tags, two only in their names, and one the game can't play. */
    private static void files(Path dir) throws Exception {
        byte[] mp3, ogg, wav;
        try (var in = StudioThingsClientTest.class.getResourceAsStream("/cassettes/tone_mp3.mp3")) { mp3 = in.readAllBytes(); }
        try (var in = StudioThingsClientTest.class.getResourceAsStream("/cassettes/Test Artist - Test Tone.ogg")) { ogg = in.readAllBytes(); }
        try (var in = StudioThingsClientTest.class.getResourceAsStream("/cassettes/tone_wav.wav")) { wav = in.readAllBytes(); }
        int skip = mp3[0] == 'I' ? 10 + ((mp3[6] & 127) << 21 | (mp3[7] & 127) << 14 | (mp3[8] & 127) << 7 | mp3[9] & 127) : 0;
        ByteArrayOutputStream tags = new ByteArrayOutputStream();
        tags.write(frame("TIT2", "Ünder the Desk"));
        tags.write(frame("TPE1", "Some Band"));
        tags.write(frame("TXXX", "made " + System.nanoTime()));                     // (never the same file twice, so it has to be sent)
        int n = tags.size();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[]{'I', 'D', '3', 3, 0, 0, (byte) (n >> 21 & 127), (byte) (n >> 14 & 127), (byte) (n >> 7 & 127), (byte) (n & 127)});
        out.write(tags.toByteArray());
        out.write(mp3, skip, mp3.length - skip);
        Files.write(dir.resolve("whatever it was called.mp3"), out.toByteArray());
        Files.write(dir.resolve("An Artist - A Song (V4).wav"), wav);
        Files.write(dir.resolve("just_a_name.ogg"), ogg);
        Files.write(dir.resolve("phone.m4a"), new byte[]{1, 2, 3});
    }

    private void tapes(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        server.runCommand("backrooms tapes reload");
        for (int t = 0; t < 40 && server.computeOnServer(s -> StudioTapes.found().tapes().size()) < 3; t++) ctx.waitTicks(5);
        var f = server.computeOnServer(s -> StudioTapes.found());
        for (var t : f.tapes()) say("own tape: \"" + t.title() + "\" by \"" + t.artist() + "\", " + t.file().seconds() + " s, " + t.file().ext());
        say("not used: " + f.skipped());
        check(f.tapes().size() == 3 && f.skipped().size() == 1 && f.skipped().getFirst().contains("m4a"), "the folder was read wrong");
        check(f.tapes().stream().anyMatch(t -> t.title().equals("Ünder the Desk") && t.artist().equals("Some Band") && t.file().seconds() == 4), "the mp3's tags weren't read");
        check(f.tapes().stream().anyMatch(t -> t.title().equals("A Song (V4)") && t.artist().equals("An Artist")), "the name wasn't read");
        server.runCommand("backrooms tapes list");
        String pool = server.computeOnServer(s -> {
            RandomSource r = RandomSource.create(4);
            int mine = 0;
            for (int n = 0; n < 2000; n++) if ("found".equals(Cassettes.tapeOf(StudioTapes.roll(r)).service())) mine++;
            StudioConfig.get().localTapeWeight = 0;
            for (int n = 0; n < 500; n++) check(!"found".equals(Cassettes.tapeOf(StudioTapes.roll(r)).service()), "own tapes with their weight at 0");
            StudioConfig.get().localTapeWeight = 1;
            check(mine > 900 && mine < 1100, "own tapes should be half of them: " + mine + " in 2000");
            // lying about: taken by hand, off the floor and off a desk
            ServerLevel L = Studio.level(s);
            int lying = 0, holders = 0, had = 0;
            BlockPos floor = null, desk = null;
            for (int n = 0; n < 36; n++) {
                StudioRender R = StudioRegions.region(L, 30 + n % 6, 30 + n / 6);
                for (StudioRender.Put p : R.puts) if (p.name().equals("tape") || p.name().equals("tape_desk")) {
                    lying++;
                    if (p.name().equals("tape")) floor = StudioRegions.world(R, new BlockPos(p.x(), p.y(), p.z())); else desk = StudioRegions.world(R, new BlockPos(p.x(), p.y() - 1, p.z()));
                }
            }
            check(floor != null && desk != null, "no tapes lie about in 36 regions");
            me(s).getInventory().clearContent();
            for (BlockPos at : new BlockPos[]{floor, desk}) {
                Studio.ensureAround(L, at.getX(), at.getZ(), 0);
                check(at == floor ? L.getBlockState(at).is(StudioProps.get("tape")) : L.getBlockState(at.above()).is(StudioProps.get("tape_desk")), "the tape isn't there: " + L.getBlockState(at));
                use(L, at, me(s));
                check(at == floor ? L.getBlockState(at).isAir() : L.getBlockState(at.above()).isAir(), "the tape is still there");
            }
            check(count(me(s)) == 2, "two tapes picked up, " + count(me(s)) + " in the bag");
            // and in things: once each
            StudioRender R = StudioRegions.region(L, 30, 30);
            for (int i = 120; i < 124; i++) for (int j = 120; j < 124; j++) Studio.ensure(L, i, j);
            int before = count(me(s));
            for (StudioRender.Put p : R.puts) {
                if (!List.of("rack_full", "flight_case", "flight_cases", "box", "cabinet").contains(p.name())) continue;
                holders++;
                BlockPos at = StudioRegions.world(R, new BlockPos(p.x(), p.y(), p.z()));
                me(s).getInventory().clearContent();
                use(L, at, me(s));
                if (count(me(s)) > 0) {
                    had++;
                    me(s).getInventory().clearContent();
                    use(L, at, me(s));
                    check(count(me(s)) == 0, "a " + p.name() + " had two tapes in it");
                }
            }
            return lying + " lie about in 36 regions; " + had + " of " + holders + " things in one region had one in them";
        });
        say(pool);
        // played: through a desk (and out of its speakers), a Walkman, a boombox; the client hasn't got the file, so it is sent
        At control = server.computeOnServer(s -> {
            At a = room(Studio.level(s), Kind.CONTROL, "window", 0);
            BlockPos w = a.stand();
            put(s, w.getX() + 0.5, w.getY(), w.getZ() + 0.5, Vec3.atCenterOf(w.north()));
            return a;
        });
        BlockPos desk = server.computeOnServer(s -> control.R.puts.stream().filter(p -> p.name().equals("desk") && p.room() == control.q.s.id).map(p -> control.w(p.x(), p.y(), p.z())).findFirst().orElseThrow());
        ctx.waitTicks(30);
        int got = TapeClient.received;
        server.runOnServer(s -> {
            ItemStack t = StudioTapes.tape(StudioTapes.found().tapes().stream().filter(x -> x.artist().equals("Some Band")).findFirst().orElseThrow());
            me(s).setItemInHand(InteractionHand.MAIN_HAND, t);
            ServerLevel L = Studio.level(s);
            L.getBlockState(desk).useItemOn(t, L, me(s), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(desk), Direction.UP, desk, false));
            check(Broadcasts.panelPlaying(desk), "the desk didn't take the tape");
        });
        ctx.waitTicks(30);
        check(TapeClient.received == got + 1, "the file wasn't sent to a player without it");
        check(ctx.computeOnClient(mc -> TapeClient.volumeOf("p:")) > 0.1f, "the desk's tape can't be heard");
        server.runOnServer(s -> Broadcasts.stopPanel(desk));
        for (boolean loud : new boolean[]{false, true}) {
            server.runOnServer(s -> {
                ItemStack player = new ItemStack(loud ? Cassettes.BOOMBOX : Cassettes.WALKMAN);
                ItemStack tape = StudioTapes.tape(StudioTapes.found().tapes().getFirst());
                me(s).getInventory().clearContent();
                me(s).setItemInHand(InteractionHand.MAIN_HAND, player);
                me(s).setItemInHand(InteractionHand.OFF_HAND, tape);
                player.use(me(s).level(), me(s), InteractionHand.MAIN_HAND);
            });
            ctx.waitTicks(20);
            boolean plays = server.computeOnServer(s -> Broadcasts.walkmanPlaying(me(s).getUUID()) && Broadcasts.playingLoud(me(s).getUUID()) == loud);
            say((loud ? "boombox" : "walkman") + " plays it: " + plays + ", volume here " + ctx.computeOnClient(mc -> TapeClient.volumeOf("w:")));
            check(plays, "a " + (loud ? "boombox" : "Walkman") + " doesn't play an own tape");
            server.runOnServer(s -> { Broadcasts.stopWalkman(me(s).getUUID()); me(s).getInventory().clearContent(); });
            ctx.waitTicks(15);
        }
        // and nothing of it is in the mod
        try {
            int n = 0;
            for (Path root : FabricLoader.getInstance().getModContainer("backrooms").orElseThrow().getRootPaths())
                try (var all = Files.walk(root)) {
                    for (Path p : all.filter(Files::isRegularFile).toList()) {
                        String at = root.relativize(p).toString().replace('\\', '/'), name = at.toLowerCase(Locale.ROOT);
                        check(!name.contains("backrooms_studio_tapes"), "the player's own folder is in the mod: " + at);
                        if (!name.matches(".*\\.(ogg|mp3|wav|m4a|flac|aac|opus)")) continue;
                        n++;
                        check(at.startsWith("assets/backrooms/sounds/") && at.endsWith(".ogg"), "a stray audio file in the mod: " + at);
                    }
                }
            say(n + " sounds in the mod, none of them from the player's folder");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    /** Only when STUDIO_TAPES names a folder on this machine: every tape in it is found, turns up, and plays through a desk. Nothing of it is kept or copied into the project. */
    private void own(ClientGameTestContext ctx, TestServerContext server, Path dir) {
        Path was = StudioTapes.override;
        StudioTapes.override = dir;
        server.runCommand("backrooms tapes reload");
        ctx.waitTicks(100);
        var f = server.computeOnServer(s -> StudioTapes.found());
        say("the author's own: " + f.tapes().size() + ", not used " + f.skipped());
        check(!f.tapes().isEmpty(), "nothing usable in " + dir);
        for (var t : f.tapes()) {
            int[] turned = server.computeOnServer(s -> {
                RandomSource r = RandomSource.create(9);
                int n = 0;
                for (int k = 0; k < 4000; k++) if (Cassettes.tapeOf(StudioTapes.roll(r)).title().equals(t.title())) n++;
                return new int[]{n};
            });
            BlockPos desk = server.computeOnServer(s -> {
                At a = room(Studio.level(s), Kind.CONTROL, "window", 0);
                BlockPos w = a.stand();
                put(s, w.getX() + 0.5, w.getY(), w.getZ() + 0.5, Vec3.atCenterOf(w.north()));
                return a.R.puts.stream().filter(p -> p.name().equals("desk") && p.room() == a.q.s.id).map(p -> a.w(p.x(), p.y(), p.z())).findFirst().orElseThrow();
            });
            int got = TapeClient.received;
            server.runOnServer(s -> {
                ItemStack i = StudioTapes.tape(t);
                me(s).setItemInHand(InteractionHand.MAIN_HAND, i);
                Studio.level(s).getBlockState(desk).useItemOn(i, Studio.level(s), me(s), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(desk), Direction.UP, desk, false));
                check(Broadcasts.panelPlaying(desk), "the desk didn't take it");
            });
            for (int k = 0; k < 60 && TapeClient.received == got; k++) ctx.waitTicks(5);
            ctx.waitTicks(100);
            float v = ctx.computeOnClient(mc -> TapeClient.volumeOf("p:"));
            say("\"" + t.title() + "\" by \"" + t.artist() + "\", " + t.file().seconds() + " s: " + turned[0] + " of 4000 found tapes; sent " + (TapeClient.received - got) + ", volume at the desk " + v);
            check(turned[0] > 0 && TapeClient.received == got + 1 && v > 0.1f && server.computeOnServer(s -> Broadcasts.panelPlaying(desk)), "it doesn't play");
            server.runOnServer(s -> Broadcasts.stopPanel(desk));
        }
        StudioTapes.override = was;
    }

    private static int count(ServerPlayer p) {
        int n = 0;
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) if (p.getInventory().getItem(k).is(Cassettes.CASSETTE)) n++;
        return n;
    }

    // ------------------------------------------------------------------ the tape look

    private static boolean drawn(ClientGameTestContext ctx, boolean tear) {
        return ctx.computeOnClient(mc -> {
            Identifier want = StudioClient.look();
            return want != null && want.getPath().endsWith("tear") == tear && mc.gameRenderer.getRequestedPostEffects().contains(want) && mc.gameRenderer.getAppliedPostEffects().contains(want);
        });
    }

    private static final double[] EYE = new double[3];

    /** Out at the edge of a tape room, looking over the ring. */
    private static At tapeRoom(ClientGameTestContext ctx, TestServerContext server, int n, boolean away) {
        return server.computeOnServer(s -> {
            At a = room(Studio.level(s), Kind.VHS, null, n);
            BlockPos mid = a.w(a.q.x0 + a.q.w / 2, a.q.base + 1, a.q.z0 + a.q.d / 2), best = null;
            double far = 0;
            for (int x = a.q.x0; x < a.q.x0 + a.q.w; x++) for (int z = a.q.z0; z < a.q.z0 + a.q.d; z++) {
                BlockPos w = a.w(x, a.q.base + 1, z);
                if (Studio.level(s).getBlockState(w).isAir() && Studio.level(s).getBlockState(w.above()).isAir() && w.distSqr(mid) > far) { far = w.distSqr(mid); best = w; }
            }
            Vec3 at = Vec3.atBottomCenterOf(best), to = Vec3.atCenterOf(mid);
            if (away) to = at.add(at.subtract(to)).add(0, 1.5, 0);
            EYE[0] = at.x; EYE[1] = at.y; EYE[2] = at.z;
            put(s, at.x, at.y, at.z, to);
            return a;
        });
    }

    private void look(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, StudioConfig cfg) {
        At a = tapeRoom(ctx, server, 0, false);
        ctx.waitTicks(12);
        float half = ctx.computeOnClient(mc -> StudioClient.level());
        ctx.waitTicks(40);
        sp.getConnection().waitForChunksRender();
        check(drawn(ctx, false), "the tape look isn't drawn: " + ctx.computeOnClient(mc -> StudioClient.look() + " asked " + mc.gameRenderer.getRequestedPostEffects() + " drawn " + mc.gameRenderer.getAppliedPostEffects()));
        check(ctx.computeOnClient(mc -> StudioClient.level()) == 1, "the tape look didn't come all the way in");
        shot(ctx, "things_vhs_on");
        cfg.vhsEffect = false;
        ctx.waitTicks(45);
        check(ctx.computeOnClient(mc -> StudioClient.look()) == null, "the tape look is there with vhs_effect off");
        shot(ctx, "things_vhs_off");
        cfg.vhsEffect = true;
        ctx.waitTicks(45);
        check(drawn(ctx, false), "it didn't come back on");
        server.runOnServer(s -> { BlockPos w = room(Studio.level(s), Kind.CARPET, null, 0).stand(); put(s, w.getX() + 0.5, w.getY(), w.getZ() + 0.5, Vec3.atCenterOf(w.north())); });
        ctx.waitTicks(14);
        float going = ctx.computeOnClient(mc -> StudioClient.level());
        ctx.waitTicks(40);
        say(String.format(Locale.ROOT, "tape look: %.2f after 12 ticks in the room, %.2f 14 ticks after leaving", half, going));
        check(half > 0 && half < 1 && going > 0 && going < 1, "it doesn't fade");
        check(ctx.computeOnClient(mc -> StudioClient.look()) == null, "the tape look stayed on outside the room");
    }

    // ------------------------------------------------------------------ the two of them

    private static StudioFigure who(MinecraftServer s) {
        return StudioVisitors.figure(me(s));
    }

    private void away(ClientGameTestContext ctx, TestServerContext server) {
        server.runOnServer(s -> { me(s).setNoGravity(true); me(s).teleportTo(Studio.level(s), 8, 400, 8, Set.of(), 0, 0, false); });
        ctx.waitTicks(10);
    }

    private void figures(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, StudioConfig cfg) {
        // how often, by the dice alone; and never in the wrong kind of room
        String rate = server.computeOnServer(s -> {
            cfg.stillFigure = cfg.crouchingFigure = true;
            RandomSource r = RandomSource.create(77);
            int still = 0, crouch = 0;
            for (int n = 0; n < 60_000; n++) {
                if (StudioVisitors.roll(Kind.CARPET, true, r) == StudioFigure.STILL) still++;
                if (StudioVisitors.roll(Kind.VHS, true, r) == StudioFigure.CROUCHING) crouch++;
                check(StudioVisitors.roll(Kind.CARPET, false, r) == -1, "seen twice in an hour");
                for (Kind k : Kind.values()) if (k != Kind.CARPET && k != Kind.VHS) check(StudioVisitors.roll(k, true, r) == -1, "somebody in a " + k);
            }
            cfg.stillFigure = false;
            for (int n = 0; n < 3000; n++) check(StudioVisitors.roll(Kind.CARPET, true, r) == -1, "still_figure is off");
            cfg.crouchingFigure = false;
            check(still > 150 && still < 255 && crouch > 7100 && crouch < 7900, "rates: " + still + ", " + crouch);
            return String.format(Locale.ROOT, "one carpet room visit in %.0f, one tape room visit in %.1f", 60_000.0 / still, 60_000.0 / crouch);
        });
        say(rate);
        server.runCommand("gamemode survival @p");
        float hp = server.computeOnServer(s -> me(s).getHealth());
        away(ctx, server);
        // with the paper: three times, gone three ways
        for (int way = 0; way < 3; way++) {
            int w = way;
            server.runOnServer(s -> {
                me(s).removeAttached(StudioVisitors.STILL_SEEN);
                Sanity.set(me(s), 80);
                StudioVisitors.force = StudioFigure.STILL;
                At a = null;
                int skip = w;
                for (int n = 0; n < 40; n++) { At t = room(Studio.level(s), Kind.CARPET, null, n); if (Math.max(t.q.w, t.q.d) >= 11 && skip-- <= 0) { a = t; break; } }
                check(a != null, "no big carpet room");
                BlockPos at = null;                                          // at one end of it
                for (int k = 0; k < 4 && at == null; k++) for (int m = 1; m < Math.min(a.q.w, a.q.d) - 1 && at == null; m++) {
                    BlockPos b = a.q.w > a.q.d ? a.w(a.q.x0 + k, a.q.base + 1, a.q.z0 + m) : a.w(a.q.x0 + m, a.q.base + 1, a.q.z0 + k);
                    if (Studio.level(s).getBlockState(b).isAir() && Studio.level(s).getBlockState(b.below()).is(StudioBlocks.CARPET)) at = b;
                }
                put(s, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Vec3.atCenterOf(at.west(3).above()));
            });
            StudioFigure e = null;
            for (int t = 0; t < 30 && e == null; t++) { ctx.waitTicks(5); e = server.computeOnServer(s -> who(s)); if (e == null && t % 4 == 3) server.runOnServer(s -> me(s).teleportTo(Studio.level(s), me(s).getX(), me(s).getY(), me(s).getZ(), Set.of(), me(s).getYRot() + 90, 0, false)); }
            check(e != null, "nobody came: " + StudioVisitors.why + "; " + server.computeOnServer(s -> StudioRegions.room(Studio.level(s), me(s).blockPosition())) + " force " + StudioVisitors.force);
            StudioFigure f = e;
            float[] saw = server.computeOnServer(s -> {
                check(f.kind() == StudioFigure.STILL && StudioRegions.room(Studio.level(s), f.blockPosition()).s.kind == Kind.CARPET, "in the wrong room");
                check(f.distanceTo(me(s)) >= 7, "too near to begin with");
                put(s, me(s).getX(), me(s).getY(), me(s).getZ(), f.position().add(0, 1.2, 0));
                return new float[]{Sanity.get(me(s)), (float) f.distanceTo(me(s))};
            });
            ctx.waitTicks(20);
            double[] yaw = server.computeOnServer(s -> {
                check(who(s) == f, "gone while it was looked at: " + StudioVisitors.went);
                Vec3 to = me(s).position().subtract(f.position()).normalize(), face = Vec3.directionFromRotation(0, f.getYRot());
                return new double[]{Math.abs(to.dot(face)), Sanity.get(me(s))};
            });
            if (way == 0) { ctx.waitTicks(10); shot(ctx, "things_figure_paper"); ctx.runOnClient(mc -> mc.options.fov().set(30)); ctx.waitTicks(5); shot(ctx, "things_figure_paper_near"); ctx.runOnClient(mc -> mc.options.fov().set(75)); }
            server.runOnServer(s -> {
                if (w == 0) me(s).teleportTo(Studio.level(s), me(s).getX(), me(s).getY(), me(s).getZ(), Set.of(), me(s).getYRot() + 180, 0, false);
                else if (w == 1) { Vec3 to = f.position().add(me(s).position().subtract(f.position()).normalize().scale(4)); put(s, to.x, to.y, to.z, f.position().add(0, 1.2, 0)); }
                else { me(s).setNoGravity(true); me(s).teleportTo(Studio.level(s), 8, 400, 8, Set.of(), 0, 0, false); }
            });
            ctx.waitTicks(15);
            String went = server.computeOnServer(s -> { check(f.isRemoved() && who(s) == null, "still there"); return StudioVisitors.went; });
            say(String.format(Locale.ROOT, "the paper: %.1f blocks off, %.2f from side-on, sanity %.0f -> %.0f, went: %s", saw[1], yaw[0], saw[0], yaw[1], went));
            check(went.equals(new String[]{"looked away", "near", "left"}[way]), "went the wrong way: " + went);
            check(yaw[1] < saw[0] && yaw[1] > saw[0] - 6, "a small bump, not " + (saw[0] - yaw[1]));
            check(server.computeOnServer(s -> me(s).getAttached(StudioVisitors.STILL_SEEN) != null), "the hour wasn't started");
            away(ctx, server);
        }
        // in black: gone by a straight look, and by stepping in; the hiss stops, and the picture tears
        for (int way = 0; way < 2; way++) {
            int w = way;
            server.runOnServer(s -> StudioVisitors.force = StudioFigure.CROUCHING);
            At a = tapeRoom(ctx, server, way + 1, true);
            StudioFigure e = null;
            for (int t = 0; t < 30 && e == null; t++) { ctx.waitTicks(5); e = server.computeOnServer(s -> who(s)); }
            check(e != null, "nobody in the ring");
            StudioFigure f = e;
            ctx.waitTicks(30);
            check(ctx.computeOnClient(mc -> StudioClient.here().is(Kind.VHS) && (StudioClient.here().flags() & StudioNet.HUSH) != 0), "the hiss goes on");
            check(ctx.computeOnClient(mc -> StudioClient.level()) == 1, "the figure without the tape look");
            Vec3 was = server.computeOnServer(s -> f.position());
            server.runOnServer(s -> put(s, EYE[0], EYE[1], EYE[2], f.position().add(side(f, me(s)).scale(0.45 * f.distanceTo(me(s)))).add(0, 1, 0)));                    // out of the corner of the eye
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> who(s) == f), "gone from the corner of the eye: " + StudioVisitors.went);
            if (way == 0) shot(ctx, "things_figure_black");
            double crept = server.computeOnServer(s -> f.position().distanceTo(was));
            server.runOnServer(s -> {
                if (w == 0) put(s, me(s).getX(), me(s).getY(), me(s).getZ(), f.position().add(0, 0.5, 0));
                else { BlockPos m = a.w(a.q.x0 + a.q.w / 2, a.q.base + 1, a.q.z0 + a.q.d / 2); put(s, m.getX() + 0.5, m.getY(), m.getZ() + 0.5, f.position().add(0, 0.5, 0)); }
            });
            boolean tore = false;
            for (int t = 0; t < (way == 0 ? 400 : 40) && !(tore && t >= 40); t++) {
                ctx.waitTick();
                if (way == 0 && t % 5 == 4) server.runOnServer(s -> { if (!f.isRemoved()) put(s, me(s).getX(), me(s).getY(), me(s).getZ(), f.position().add(0, 0.5, 0)); });     // (a speaker may be in the way until they have crept past it)
                if (way == 0 && t == 6) { ctx.runOnClient(mc -> mc.options.fov().set(40)); shot(ctx, "things_figure_black_near"); ctx.runOnClient(mc -> mc.options.fov().set(75)); }
                if (!tore && ctx.computeOnClient(mc -> StudioClient.torn())) { ctx.waitTick(); tore = drawn(ctx, true); if (way == 0) shot(ctx, "things_vhs_tear"); }
            }
            String went = server.computeOnServer(s -> { check(f.isRemoved(), "still in the ring"); return StudioVisitors.went; });
            say(String.format(Locale.ROOT, "in black: crept %.2f blocks in 2 s, went: %s, the picture tore: %b", crept, went, tore));
            check(went.equals(w == 0 ? "looked at" : "into the ring") && tore && crept > 0.05 && crept < 1.5, "the one in black went wrong");
            check(ctx.computeOnClient(mc -> (StudioClient.here().flags() & StudioNet.HUSH) == 0), "the hiss didn't come back");
            away(ctx, server);
        }
        check(server.computeOnServer(s -> me(s).getHealth()) == hp, "somebody was hurt");
        server.runCommand("gamemode creative @p");
    }

    private static Vec3 side(StudioFigure f, ServerPlayer p) {
        Vec3 d = f.position().subtract(p.position()).normalize();
        return new Vec3(-d.z, 0, d.x);
    }

    // ------------------------------------------------------------------ behind you

    private void mirror(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        BlockPos pane = server.computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            for (int n = 0; n < 20; n++) {
                At a = room(L, Kind.SPEAKER, "mirror", n);
                for (int x = a.q.x0 + 5; x < a.q.x0 + a.q.w - 5; x++) for (Direction f : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
                    BlockPos p = a.w(x, a.q.base + 2, f == Direction.SOUTH ? a.q.z0 - 1 : a.q.z0 + a.q.d), eye = p.relative(f, 7).below();
                    if (!L.getBlockState(p).is(StudioProps.MIRROR) || !L.getBlockState(p.relative(f)).isAir() || !L.getBlockState(eye).isAir() || !L.getBlockState(eye.above()).isAir()) continue;
                    put(s, eye.getX() + 0.5, eye.getY(), eye.getZ() + 0.5, Vec3.atCenterOf(p));
                    if (me(s).pick(20, 1, false) instanceof BlockHitResult h && L.getBlockState(h.getBlockPos()).is(StudioProps.MIRROR)) return p;
                }
            }
            return null;
        });
        check(pane != null, "no mirror to look into");
        ctx.waitTicks(30);
        int n = StudioVisitors.mirrorShown;
        server.runOnServer(s -> StudioVisitors.forceMirror = true);
        ctx.waitTicks(25);
        int[] seen = {ctx.computeOnClient(mc -> panes(mc.level, pane)), server.computeOnServer(s -> panes(Studio.level(s), pane))};
        shot(ctx, "things_mirror");
        check(StudioVisitors.mirrorShown == n + 1 && seen[0] == 8 && seen[1] == 0, "the mirror shows " + seen[0] + " panes of somebody, the world has " + seen[1]);
        server.runOnServer(s -> me(s).teleportTo(Studio.level(s), me(s).getX(), me(s).getY(), me(s).getZ(), Set.of(), me(s).getYRot() + 180, 0, false));
        ctx.waitTicks(10);
        int left = ctx.computeOnClient(mc -> panes(mc.level, pane));
        say("the mirror: " + seen[0] + " panes changed for the one who looked, " + seen[1] + " in the world, " + left + " after turning round");
        check(left == 0, "still in the mirror");
    }

    private static int panes(net.minecraft.world.level.Level L, BlockPos round) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(round.offset(-3, -4, -3), round.offset(3, 4, 3))) if (L.getBlockState(p).is(StudioProps.MIRROR) && L.getBlockState(p).getValue(StudioProps.Mirror.FIGURE)) n++;
        return n;
    }
}
