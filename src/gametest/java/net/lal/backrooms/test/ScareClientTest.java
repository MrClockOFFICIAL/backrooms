package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.scare.JumpscarePayload;
import net.lal.backrooms.scare.ScareConfig;
import net.lal.backrooms.scare.client.Scares;
import net.lal.backrooms.scare.client.Unreal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * What a failing mind sees (none at full sanity; under 25 they come on their own, sooner the lower it is; never the whole thing twice running; it doesn't hurt, and
 * hands you back exactly as you were), each kind filmed; every setting in its file; a kill somebody else sees; and Momo chasing down a Level 0 hallway, filmed, to see
 * her head only wobbles a little.
 */
public class ScareClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;          // the window's own size, so the overlay covers the whole picture

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Unreal.paused = false;

        // the waits: shorter the lower sanity is
        RandomSource r = RandomSource.create(1);
        int lo25 = Integer.MAX_VALUE, hi25 = 0, lo0 = Integer.MAX_VALUE, hi0 = 0;
        for (int i = 0; i < 2000; i++) {
            int a = callWait(24.9f, r), b = callWait(0, r);
            lo25 = Math.min(lo25, a); hi25 = Math.max(hi25, a); lo0 = Math.min(lo0, b); hi0 = Math.max(hi0, b);
        }
        System.out.printf(Locale.ROOT, "[scare-test] waits at sanity 25: %d..%d ticks; at 0: %d..%d ticks%n", lo25, hi25, lo0, hi0);
        check(lo25 >= 580 && hi25 <= 2400 && lo0 >= 300 && hi0 <= 1200, "waits off");

        kinds();
        files();
        ScareConfig.set(new ScareConfig());
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 18000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 9999 255 true");
            server.runCommand("effect give @p regeneration 9999 5 true");
            buildHall(server);
            server.runCommand("tp @p 3.5 -60 2.5 180 0");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();

            // 1. steady: no scares
            server.runOnServer(s -> Sanity.set(player(s), 80));
            int before = Unreal.shown;
            Unreal.hurry = 20;
            ctx.waitTicks(200);
            check(Unreal.shown == before, "a scare at sanity 80");

            // 2. under 25: they come by themselves (hurried along for the test)
            server.runOnServer(s -> Sanity.set(player(s), 12));
            ctx.waitTicks(10);
            int t = 0;
            while (Unreal.shown == before && t < 200) { ctx.waitTick(); t++; }
            System.out.println("[scare-test] first scare after " + t + " ticks under 25");
            check(Unreal.shown > before, "no scare under 25");
            Unreal.paused = true;
            Unreal.hurry = 1;
            ctx.waitFor(mc -> !Scares.active() && !Unreal.there(), 6000);

            // 3. nobody making things sees any
            Unreal.paused = false;
            Unreal.hurry = 100;
            for (String mode : new String[]{"creative", "spectator"}) {
                server.runCommand("gamemode " + mode + " @p");
                ctx.waitTicks(10);
                int was = Unreal.shown;
                ctx.waitTicks(80);
                check(Unreal.shown == was, "a scare in " + mode);
            }
            server.runCommand("gamemode survival @p");
            ScareConfig off = new ScareConfig();
            off.lowSanityScares = "off";
            ScareConfig.set(off);
            ctx.waitTicks(10);
            int none = Unreal.shown;
            ctx.waitTicks(80);
            check(Unreal.shown == none, "a scare with them off");
            ScareConfig.set(new ScareConfig());
            Unreal.paused = true;
            Unreal.hurry = 1;
            server.runCommand("tp @p 3.5 -60 2.5 180 0");
            ctx.waitTicks(20);
            float health = server.computeOnServer(s -> player(s).getHealth());

            // 4. a glimpse: there, down the hall, and gone in under a second
            int there = 0;
            for (int k = 0; k < 12 && there < 3; k++) {
                ctx.runOnClient(mc -> Unreal.show(Unreal.Kind.GLIMPSE, ""));
                if (Unreal.last != Unreal.Kind.GLIMPSE) continue;                 // (no place for it this time)
                var at = ctx.computeOnClient(mc -> Unreal.at());
                check(at != null && at.z < -8 && at.x > 1.5 && at.x < 5.5, "it stands at " + at);
                check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(MomoEntity.class, player(s).getBoundingBox().inflate(60)).isEmpty()), "she's really there");
                shot(ctx, "unreal_glimpse_" + there++);
                ctx.waitFor(mc -> !Unreal.there(), 6000);
            }
            check(there > 0, "never a glimpse in an empty hall");
            System.out.println("[scare-test] glimpses: " + there);

            // 5. behind you: nothing if you don't turn; her face if you do
            ctx.runOnClient(mc -> Unreal.show(Unreal.Kind.BEHIND, ""));
            long till = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < till) { ctx.waitTick(); check(ctx.computeOnClient(mc -> !Unreal.there()), "there though nobody turned"); }
            boolean face = false;
            for (int k = 0; k < 6 && !face; k++) {
                ctx.runOnClient(mc -> Unreal.show(Unreal.Kind.BEHIND, ""));
                ctx.waitFor(mc -> Unreal.breathed(), 6000);
                ctx.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 180));
                for (int t2 = 0; t2 < 6 && !face; t2++) { ctx.waitTick(); face = ctx.computeOnClient(mc -> Unreal.there()); }
                if (face) shot(ctx, "unreal_behind");
                ctx.waitTicks(20);
                ctx.runOnClient(mc -> mc.player.setYRot(180));
                ctx.waitTicks(4);
            }
            check(face, "turned round, and nothing's there");

            // 6. the whole thing: she has you, you can't move, and then you're exactly where you were
            var before2 = ctx.computeOnClient(mc -> new float[]{(float) mc.player.getX(), (float) mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot()});
            ctx.runOnClient(mc -> { Scares.frozenAt = 0; Unreal.show(Unreal.Kind.TURN, ""); });
            check(Unreal.last == Unreal.Kind.TURN && ctx.computeOnClient(mc -> Scares.unreal()), "she didn't take you");
            float end = ctx.computeOnClient(mc -> Scares.playing().length());
            ctx.getInput().holdKey(o -> o.keyUp);
            for (int f = 0; f < 24; f++) {
                float ms = end * f / 24;
                ctx.runOnClient(mc -> Scares.frozenAt = ms);
                shot(ctx, String.format(Locale.ROOT, "unreal_turn_%02d", f));
            }
            ctx.getInput().releaseKey(o -> o.keyUp);
            check(ctx.computeOnClient(mc -> !Scares.black()), "it cut to black: it should cut to the empty room");
            ctx.runOnClient(mc -> Scares.frozenAt = -1);
            ctx.waitFor(mc -> !Scares.active(), 6000);
            shot(ctx, "unreal_turn_after");
            var after = ctx.computeOnClient(mc -> new float[]{(float) mc.player.getX(), (float) mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot()});
            for (int k = 0; k < 4; k++) check(Math.abs(before2[k] - after[k]) < .05, "not handed back as you were: " + java.util.Arrays.toString(before2) + " " + java.util.Arrays.toString(after));
            check(ctx.computeOnClient(mc -> mc.player.isAlive() && mc.gui.screen() == null) && server.computeOnServer(s -> player(s).getHealth()) >= health, "it hurt");
            // a real blow ends it at once
            ctx.runOnClient(mc -> { Scares.frozenAt = 300; Unreal.show(Unreal.Kind.TURN, ""); });
            check(ctx.computeOnClient(mc -> Scares.unreal()), "she didn't take you again");
            server.runCommand("effect clear @p");
            server.runCommand("damage @p 1");
            ctx.waitFor(mc -> !Scares.active(), 6000);
            ctx.runOnClient(mc -> Scares.frozenAt = -1);
            server.runCommand("effect give @p resistance 9999 255 true");
            // nor with something real close by
            server.runCommand("summon minecraft:zombie 3.5 -60 -8 {NoAI:1b}");
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> Unreal.show(Unreal.Kind.TURN, ""));
            check(ctx.computeOnClient(mc -> !Scares.active()), "she took you with a zombie there");
            server.runCommand("kill @e[type=minecraft:zombie]");
            ctx.waitTicks(60);

            // 7. the settings: how hard, how long, no flashes, off
            settings(ctx);

            // 8. somebody else's: you see it done, your own view stays yours
            ctx.runOnClient(mc -> {
                Scares.frozenAt = 900;
                Scares.watch(new JumpscarePayload("backrooms:momo", 0), new net.minecraft.world.phys.Vec3(3.5, -58.38, -8), 0, 0, 1.8f);
            });
            ctx.waitTicks(2);
            check(ctx.computeOnClient(mc -> Scares.watching() == 1 && !Scares.active()), "watching a kill took your own view");
            for (int f = 0; f < 6; f++) {
                float ms = 400 + f * 420;
                ctx.runOnClient(mc -> Scares.frozenAt = ms);
                shot(ctx, "watched_" + f);
            }
            ctx.runOnClient(mc -> Scares.frozenAt = 60_000);
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc -> Scares.watching() == 0), "it's still there for the others");
            ctx.runOnClient(mc -> Scares.frozenAt = -1);
            server.runOnServer(s -> Sanity.set(player(s), 100));

            // 9. Momo chasing down the hall: her head wobbles only a little now
            server.runCommand("effect give @p night_vision 9999 0 true");
            server.runCommand("tp @p 3.5 -60 2.5 180 4");
            ctx.waitTicks(10);
            server.runOnServer(s -> {
                MomoEntity m = MomoEntities.MOMO.create(s.overworld(), EntitySpawnReason.COMMAND);
                m.snapTo(3.5, -60, -26.5, 0, 0);
                s.overworld().addFreshEntity(m);
                m.begin(player(s), MomoState.HUNTING);
            });
            for (int f = 0; f < 60; f++) {
                ctx.waitTicks(2);
                shot(ctx, String.format(Locale.ROOT, "chase_%02d", f));
                server.runCommand("tp @p 3.5 -60 2.5 180 4");
            }
            System.out.println("[scare-test] scares OK");
        }
    }

    /** Which kinds, how often, and never the whole thing twice running. */
    private static void kinds() {
        RandomSource r = RandomSource.create(7);
        ScareConfig c = new ScareConfig();
        int[] n = new int[3];
        boolean turned = false;
        for (int i = 0; i < 30_000; i++) {
            Unreal.Kind k = Unreal.pick(r, c, turned);
            check(!(turned && k == Unreal.Kind.TURN), "two whole ones running");
            turned = k == Unreal.Kind.TURN;
            n[k.ordinal()]++;
        }
        System.out.printf(Locale.ROOT, "[scare-test] of 30000: %d glimpses, %d behind, %d whole%n", n[0], n[1], n[2]);
        check(n[2] > 2300 && n[2] < 3200 && n[0] > n[1] * 1.8 && n[0] < n[1] * 2.2, "the shares are off");
        c.lowSanityScares = "glimpses";
        for (int i = 0; i < 2000; i++) check(Unreal.pick(r, c, false) != Unreal.Kind.TURN, "a whole one with only glimpses on");
        c.lowSanityScares = "on";
        c.fullLungeChance = 0;
        for (int i = 0; i < 2000; i++) check(Unreal.pick(r, c, false) != Unreal.Kind.TURN, "a whole one with a chance of 0");
    }

    /** The settings file: written with its defaults, read back, held to what makes sense, and a broken one is no harm. */
    private static void files() {
        try {
            Path d = java.nio.file.Files.createTempDirectory("scares"), f = d.resolve("a.json");
            ScareConfig c = ScareConfig.load(f);
            check(java.nio.file.Files.exists(f) && c.enabled && c.intensity == 1 && !c.reduceFlashes && c.maxVolume == 1 && c.unreal() && c.lunges() && c.length == 1, "the defaults aren't full strength");
            java.nio.file.Files.writeString(f, "{\"enabled\": false, \"intensity\": 7, \"maxVolume\": -1, \"length\": 90}");
            c = ScareConfig.load(f);
            check(!c.enabled && !c.unreal() && c.strength() == 1 && c.loudest() == 0 && c.longer() == 2 && c.fullLungeChance == .10, "not read as written");
            java.nio.file.Files.writeString(f, "{ this isn't one");
            check(ScareConfig.load(f).enabled, "a broken file");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    private static final JumpscarePayload HERS = new JumpscarePayload("backrooms:momo", 0);

    /** How far the picture leans and shakes over the whole of her first scene. */
    private static float wild(ClientGameTestContext ctx, ScareConfig c) {
        ScareConfig.set(c);
        float sum = 0, was = 0;
        ctx.runOnClient(mc -> { Scares.only = 0; Scares.frozenAt = 0; Scares.pretend(HERS); });
        for (int ms = 0; ms < 2400; ms += 80) {
            float at = ms;
            ctx.runOnClient(mc -> Scares.frozenAt = at);
            ctx.waitTick();
            float roll = ctx.computeOnClient(mc -> Scares.shot().roll);
            sum += Math.abs(roll - was);
            was = roll;
        }
        ctx.runOnClient(mc -> { Scares.stop(); Scares.frozenAt = -1; Scares.only = -1; });
        ctx.waitTicks(2);
        return sum;
    }

    private static void settings(ClientGameTestContext ctx) {
        ScareConfig calm = new ScareConfig(), off = new ScareConfig(), dim = new ScareConfig(), longer = new ScareConfig();
        calm.intensity = 0;
        float full = wild(ctx, new ScareConfig()), least = wild(ctx, calm);
        System.out.printf(Locale.ROOT, "[scare-test] rolled %.1f degrees in all; %.1f at intensity 0%n", full, least);
        check(full > 5 && least < full * .3f, "intensity 0 is as wild as 1");
        off.enabled = false;
        ScareConfig.set(off);
        check(!ctx.computeOnClient(mc -> Scares.start(HERS)) && ctx.computeOnClient(mc -> !Scares.active()), "it plays though they're off");
        dim.reduceFlashes = true;
        ScareConfig.set(dim);
        for (String type : new String[]{"smiler", "partygoer", "animated_king"}) {
            ctx.runOnClient(mc -> { Scares.only = -1; Scares.frozenAt = 0; Scares.pretend(new JumpscarePayload("backrooms:" + type, 2)); });
            float end = ctx.computeOnClient(mc -> Scares.playing().length()), light = 1;
            int turns = 0, dir = 0;
            for (float ms = 0; ms < end; ms += 40) {
                float at = ms;
                ctx.runOnClient(mc -> Scares.frozenAt = at);
                ctx.waitTick();
                float[] v = ctx.computeOnClient(mc -> new float[]{Scares.shot().lights, Scares.shot().fringe, Scares.shot().burn});
                check(v[1] == 0 && v[2] == 0, type + ": colours or white with flashes off, at " + ms);
                int now = Math.abs(v[0] - light) < .15f ? 0 : v[0] > light ? 1 : -1;
                if (now != 0) { if (now != dir && dir != 0) turns++; dir = now; light = v[0]; }
            }
            ctx.runOnClient(mc -> { Scares.stop(); Scares.frozenAt = -1; });
            ctx.waitTicks(2);
            System.out.println("[scare-test] " + type + " with flashes off: the lights turn round " + turns + " times");
            check(turns <= 3, type + ": still flashes, " + turns);
        }
        longer.length = 2;
        ScareConfig.set(longer);
        long began = System.currentTimeMillis();
        ctx.runOnClient(mc -> { Scares.only = 0; Scares.pretend(HERS); });
        float len = ctx.computeOnClient(mc -> Scares.playing().length());
        ctx.waitTicks(2);
        ctx.waitFor(mc -> !Scares.active(), 6000);
        long took = System.currentTimeMillis() - began;
        System.out.println("[scare-test] twice as long: " + took + " ms, of " + len);
        check(took > len * 1.9f, "not twice as long");
        Scares.only = -1;
        ScareConfig.set(new ScareConfig());
    }

    private static int callWait(float sanity, RandomSource r) {
        try {
            var m = Unreal.class.getDeclaredMethod("nextWait", float.class, RandomSource.class);
            m.setAccessible(true);
            return (int) m.invoke(null, sanity, r);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** A Level 0 hallway, 3 wide and 32 long, lit, running north from the player. */
    private static void buildHall(TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel lv = s.overworld();
            for (int z = -30; z <= 4; z++)
                for (int x = 0; x <= 6; x++) {
                    lv.setBlock(new BlockPos(x, -61, z), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 2);
                    boolean wall = x <= 1 || x >= 5 || z == -30 || z == 4;
                    for (int y = -60; y <= -56; y++)
                        lv.setBlock(new BlockPos(x, y, z), wall ? (y == -60 ? BackroomsMod.BASEBOARDS.get(0) : BackroomsMod.WALLPAPERS.get(0)).defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    lv.setBlock(new BlockPos(x, -55, z), (x == 3 && Math.floorMod(z, 5) == 0 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState(), 2);
                }
        });
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/scare")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
