package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.scare.DeathJumpscares;
import net.lal.backrooms.scare.client.Scares;
import net.lal.backrooms.scare.client.Scene;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/**
 * The jumpscares in the world: each creature's scenes, start to end. Killed in a room, from behind: the death screen waits, the camera is taken and handed back,
 * things drop once, you die once, the copy is in neither world, and the death screen and the way back work. Every scene is filmed (screenshots/scares).
 */
public class ScaresClientTest implements FabricClientGameTest {
    /** Only this creature (a system property), while a scene is being made. */
    private static final String ONLY = System.getenv("SCARE_ONLY");

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.momo.config.MomoConfig.get().look = "real";
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        apart();
        ClientGameTestContext left = null;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            // a stretch of Level 0: 7 wide, 21 long, 3 high, two lights
            server.runCommand("fill -4 -61 -11 4 -57 11 backrooms:level0_wallpaper");
            server.runCommand("fill -3 -61 -10 3 -61 10 backrooms:level0_carpet");
            server.runCommand("fill -3 -57 -10 3 -57 10 backrooms:level0_ceiling_tile");
            server.runCommand("fill -3 -60 -10 3 -58 10 air");
            server.runCommand("setblock 0 -57 4 backrooms:level0_light");
            server.runCommand("setblock 0 -57 -5 backrooms:level0_light");
            server.runCommand("spawnpoint @p 0 -60 0");
            for (Map.Entry<String, List<Scene>> its : Scares.all().entrySet()) for (int i = 0; i < its.getValue().size(); i++) {
                Scene scene = its.getValue().get(i);
                if (ONLY != null && java.util.Arrays.stream(ONLY.toLowerCase(Locale.ROOT).split(",")).noneMatch(scene.name.toLowerCase(Locale.ROOT)::contains)) continue;
                Scares.only = i;
                play(ctx, server, its.getKey(), scene, true);
                play(ctx, server, its.getKey(), scene, false);
                tight(ctx, server, its.getKey(), scene);
            }
            if (ONLY == null) alone(ctx, server);
            left = ctx;
        } finally {
            if (left != null) check(left.computeOnClient(mc -> !Scares.active()), "it's still playing after leaving the game");
            Scares.only = -1;
            Scares.frozenAt = -1;
        }
    }

    private static void die(TestServerContext server, String type, double x, double z) {
        server.runOnServer(s -> kill(s, make(s, type, x, z)));
    }

    /** One of these ("partygoer.2": that kind of it); null for the dust storm, which is nobody. */
    private static Entity make(MinecraftServer s, String type, double x, double z) {
        if (type.equals("dust_storm")) return null;
        String[] kind = type.split("\\.");
        Entity e = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, kind[0])).create(lvl(s), EntitySpawnReason.COMMAND);
        if (e instanceof Mob m) m.setNoAi(true);
        if (e instanceof net.lal.backrooms.fun.PartygoerEntity g) g.be(Integer.parseInt(kind[1]), 7);
        if (e instanceof net.lal.backrooms.clock.ClockManEntity c) c.setLook(-1);                 // the Hourless, the only one of them that kills
        if (e instanceof net.lal.backrooms.stilllife.StillLifeEntity l) l.be(0, net.lal.backrooms.stilllife.StillSkins.SHIP + "office_shirt_tie", 4242);
        e.snapTo(x, -60, z, 0, 0);
        lvl(s).addFreshEntity(e);
        return e;
    }

    private static void kill(MinecraftServer s, Entity by) {
        player(s).hurtServer(lvl(s), by != null ? lvl(s).damageSources().mobAttack((LivingEntity) by)
                : new net.minecraft.world.damagesource.DamageSource(s.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(net.lal.backrooms.potholes.DustStorm.DAMAGE)), 1000f);
    }

    /** In a closet one block wide and two long, there's still a picture, and the lens is never in a wall. */
    private static void tight(ClientGameTestContext ctx, TestServerContext server, String type, Scene scene) {
        server.runCommand("gamemode survival @a");
        server.runCommand("fill 28 -61 -2 32 -57 3 backrooms:level0_wallpaper");
        server.runCommand("fill 30 -60 0 30 -58 1 air");
        server.runCommand("setblock 30 -57 1 backrooms:level0_light");
        empty(server);
        server.runCommand("tp @p 30.5 -60 0.5 180 0");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> Scares.frozenAt = 0);
        die(server, type, 30.5, 1.5);
        ctx.waitTicks(3);
        if (ctx.computeOnClient(mc -> !scene.suits(Scares.shot()))) {            // (no room for this one: another of its own has to play)
            check(ctx.computeOnClient(mc -> Scares.all().get(type).contains(Scares.playing()) && Scares.playing().suits(Scares.shot())), scene.name + ": no room, and nothing instead");
            ctx.runOnClient(mc -> Scares.frozenAt = 60_000);
            ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen, 100);
            ctx.runOnClient(mc -> { Scares.frozenAt = -1; mc.player.respawn(); mc.gui.setScreen(null); });
            ctx.waitFor(mc -> mc.player != null && mc.player.isAlive() && mc.gui.screen() == null, 100);
            System.out.println("[scares] " + scene.name + ": no room in a closet, another of its own played");
            return;
        }
        check(ctx.computeOnClient(mc -> Scares.playing() == scene), scene.name + ": not playing in the closet");
        String dir = scene.name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        for (int f = 0; f <= 20; f++) {
            float ms = scene.length() * f / 20.2f;
            ctx.runOnClient(mc -> Scares.frozenAt = ms);
            ctx.waitTick();
            check(ctx.computeOnClient(mc -> !mc.level.getBlockState(net.minecraft.core.BlockPos.containing(Scares.shot().lens)).isSolidRender()), scene.name + ": the lens is in a wall at " + (int) ms + " ms");
            if (f % 4 == 3) ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "tight_%s_%04d", dir, (int) ms)).disableCounterPrefix().withDestinationDir(Path.of("screenshots/scares_tight")));
        }
        ctx.runOnClient(mc -> Scares.frozenAt = scene.length() + Scares.SILENCE + 1);
        ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen, 100);
        ctx.runOnClient(mc -> { Scares.frozenAt = -1; mc.player.respawn(); mc.gui.setScreen(null); });
        ctx.waitFor(mc -> mc.player != null && mc.player.isAlive() && mc.gui.screen() == null, 100);
        System.out.println("[scares] " + scene.name + ", in a closet: all right");
    }

    /** Where you come back by yourself, that waits for it too; and leaving the game in the middle leaves you dead, and nothing broken. */
    private static void alone(ClientGameTestContext ctx, TestServerContext server) {
        String type = Scares.all().keySet().iterator().next();
        Scares.only = 0;
        server.runCommand("gamemode survival @a");
        server.runCommand("gamerule immediate_respawn true");
        server.runCommand("tp @p 0.5 -60 0.5 0 0");
        ctx.waitTicks(10);
        die(server, type, 0.5, 3.5);
        ctx.waitTicks(8);
        check(ctx.computeOnClient(mc -> Scares.active() && mc.player.isDeadOrDying()), "coming back by yourself didn't wait");
        ctx.waitFor(mc -> !Scares.active() && mc.player != null && mc.player.isAlive() && mc.gui.screen() == null, 200);
        server.runCommand("gamerule immediate_respawn false");
        server.runCommand("tp @p 0.5 -60 0.5 0 0");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> Scares.frozenAt = 500);
        die(server, type, 0.5, 3.5);
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> Scares.active()), "the last one isn't playing");
        check(server.computeOnServer(s -> player(s).isDeadOrDying()), "alive on the server while it plays");
        System.out.println("[scares] coming back by yourself waits; now leaving in the middle of one");
    }

    /** No two scenes are alike: at least four of the nine things differ, and no two creatures share a camera path or a sound at the hit. */
    private static void apart() {
        List<Scene> all = new ArrayList<>();
        Scares.all().values().forEach(all::addAll);
        for (Scene a : all) for (Scene b : all) if (a != b) {
            int n = 0;
            for (int i = 0; i < Scene.BOARD.length; i++) if (!a.board()[i].equals(b.board()[i])) n++;
            check(n >= Scene.APART, a.name + " and " + b.name + " differ in only " + n);
            check(!a.path().equals(b.path()), a.name + " and " + b.name + " have the same camera");
        }
        for (Scene s : all) {
            check(s.contact() <= s.length(), s.name + ": it's over before it gets there");
            long hits = s.cues().stream().filter(Scene.Cue::hit).count();
            check(hits <= 1 && s.cues().stream().filter(Scene.Cue::hit).allMatch(c -> Math.abs(c.ms() - s.contact()) <= 17), s.name + ": the sound isn't on the frame it reaches the lens");
        }
    }

    private static void play(ClientGameTestContext ctx, TestServerContext server, String type, Scene scene, boolean film) {
        server.runCommand("gamemode survival @a");
        empty(server);
        server.runCommand("clear @a");                                          // (in this order: you may just have picked up what lay there)
        server.runCommand("tp @p 0.5 -60 0.5 0 0");
        ctx.waitTicks(5);
        int before = server.computeOnServer(s -> {
            player(s).getInventory().setItem(3, new ItemStack(Items.EMERALD, 5));
            return player(s).getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
        });
        int far = film ? -3 : 3;                                                 // from behind, then from the front
        Entity killer = server.computeOnServer(s -> make(s, type, 0.5, 0.5 + far));
        ctx.waitTicks(3);
        ctx.runOnClient(mc -> Scares.frozenAt = film ? 0 : -1);
        String carried = server.computeOnServer(s -> {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < player(s).getInventory().getContainerSize(); i++) if (!player(s).getInventory().getItem(i).isEmpty()) b.append(i).append(": ").append(player(s).getInventory().getItem(i)).append(' ');
            return b.toString();
        });
        var stood = server.computeOnServer(s -> { kill(s, killer); return killer == null ? null : killer.position(); });       // (some go on creeping meanwhile)
        ctx.waitTicks(3);
        check(DeathJumpscares.lastSent != null && ctx.computeOnClient(mc -> Scares.active()), scene.name + ": nothing's playing");
        boolean fits = ctx.computeOnClient(mc -> scene.suits(Scares.shot()));
        check(fits || !film, scene.name + ": doesn't suit being caught from behind");
        check(ctx.computeOnClient(mc -> fits ? Scares.playing() == scene : Scares.all().get(type).contains(Scares.playing())), scene.name + ": it isn't playing");
        check(ctx.computeOnClient(mc -> mc.gui.screen() == null && mc.player.isDeadOrDying()), scene.name + ": the death screen didn't wait");
        check(ctx.computeOnClient(mc -> mc.level.getEntity(-947_000) == null), scene.name + ": the copy is in the world");
        // (only what this death dropped: the last one's may have been out of reach of the clearing up, saved with its chunk and loaded again just now, which starts tickCount over but not its age)
        int items = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(ItemEntity.class, new AABB(-9, -64, -14, 9, -50, 14), e -> e.getItem().is(Items.EMERALD) && e.getAge() < 20).stream().mapToInt(e -> e.getItem().getCount()).sum());
        String what = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(ItemEntity.class, new AABB(-9, -64, -14, 9, -50, 14)).stream().map(e -> e.getItem() + " aged " + e.getAge() + " (here for " + e.tickCount + ") at " + e.position()).toList().toString());
        if (what.contains("), ")) System.out.println("[scares] more than one lying there: " + what);
        int had = java.util.regex.Pattern.compile(": (\\d+) minecraft:emerald").matcher(carried).results().mapToInt(m -> Integer.parseInt(m.group(1))).sum();       // (a pile left from the last one may have been picked up first)
        check(had >= 5 && items == had, scene.name + ": " + items + " emeralds dropped, not " + had + ": " + what + "; carried before: " + carried);
        // it doesn't turn up somewhere: the first picture has it where it stood
        if (film && killer != null) {
            var at = ctx.computeOnClient(mc -> Scares.shot().at);
            check(Math.hypot(at.x - stood.x, at.z - stood.z) < .1 && Math.abs(stood.z - 0.5 - far) < 1 && at.y > stood.y - .1 && at.y < stood.y + killer.getBbHeight() + .1, scene.name + ": it isn't where it was: " + at + ", not " + stood);
        }
        if (film) {
            String dir = scene.name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
            int n = 40;
            for (int f = 0; f < n; f++) {
                float ms = (scene.length() + 60) * f / (n - 1);
                ctx.runOnClient(mc -> Scares.frozenAt = ms);
                ctx.waitTick();
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%s_%02d_%04d", dir, f, (int) ms)).disableCounterPrefix().withDestinationDir(Path.of("screenshots/scares")));
            }
            ctx.runOnClient(mc -> Scares.frozenAt = scene.length() + Scares.SILENCE + 1);
        }
        ctx.waitFor(mc -> !Scares.active(), 200);
        ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen, 40);
        ctx.runOnClient(mc -> { Scares.frozenAt = -1; mc.player.respawn(); mc.gui.setScreen(null); });
        ctx.waitFor(mc -> mc.player != null && mc.player.isAlive() && mc.gui.screen() == null, 100);
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> Math.abs(mc.gameRenderer.mainCamera().yRot() - mc.player.getYRot()) < 1 && mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition()) < .3), scene.name + ": the camera wasn't handed back");
        int deaths = server.computeOnServer(s -> player(s).getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS))) - before;
        check(deaths == 1, scene.name + ": died " + deaths + " times");
        System.out.println("[scares] " + scene.name + (film ? ", from behind" : ", from the front, at its own speed") + ": all right");
    }

    /** Nobody and nothing left lying about. (Some of them /kill can't kill.) */
    private static void empty(TestServerContext server) {
        server.runOnServer(s -> {
            List<Entity> all = new ArrayList<>();
            lvl(s).getAllEntities().forEach(all::add);
            for (Entity e : all) if (!(e instanceof ServerPlayer)) e.discard();
        });
    }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static ServerLevel lvl(MinecraftServer s) { return s.overworld(); }
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
}
