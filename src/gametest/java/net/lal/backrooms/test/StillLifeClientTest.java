package net.lal.backrooms.test;

import java.nio.file.Files;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.stilllife.StillLifeConfig;
import net.lal.backrooms.stilllife.StillLifeDirector;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillLives;
import net.lal.backrooms.stilllife.StillNet;
import net.lal.backrooms.stilllife.StillSkins;
import net.lal.backrooms.stilllife.client.StillTextures;
import net.lal.backrooms.studio.StudioMaze;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What Still Lifes do: the four kinds, what they know, doors, scars, death, clothes, impostors, the local folder and where they come. */
public class StillLifeClientTest implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestServerContext server;
    private StillLifeEntity e;

    /** The other half of this test: {@link StillLifeSpawnClientTest}. */
    protected boolean spawns() { return false; }

    private static void ok(boolean b, String what) { if (!b) throw new AssertionError(what); }

    private <T> T on(Function<ServerPlayer, T> f) { return server.computeOnServer(s -> f.apply(s.getPlayerList().getPlayers().get(0))); }

    private void at(double x, double z, float yaw) { on(p -> { p.teleportTo(p.level(), x, 150, z, java.util.Set.of(), yaw, 0, true); p.setHealth(20); p.getFoodData().setFoodLevel(20); return 0; }); }

    private void put(int kind, double x, double z, float yaw, String skin) {
        clear();
        e = on(p -> { StillLifeEntity q = StillLifeDirector.make(p.level(), new StillLifeDirector.Spot(new Vec3(x, 150, z), yaw, -1, StillSkins.Place.OFFICE), kind, skin, 4242); p.level().addFreshEntity(q); return q; });
    }

    private void clear() { on(p -> { for (StillLifeEntity q : p.level().getEntitiesOfClass(StillLifeEntity.class, new AABB(p.blockPosition()).inflate(200))) q.discard(); for (ItemEntity q : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(200))) q.discard(); return 0; }); }

    private boolean until(int ticks, Predicate<ServerPlayer> f) {
        for (int i = 0; i < ticks; i++) { if (on(p -> f.test(p))) return true; ctx.waitTick(); }
        return false;
    }

    private String how() { return on(p -> "kind " + e.kind() + " act " + e.act() + " at " + e.position() + " player " + p.position() + " far " + e.distanceTo(p) + " why " + e.why + " noticed " + e.noticed() + " removed " + e.isRemoved()); }

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        StillLifeConfig cfg = new StillLifeConfig();
        cfg.enabled = false;
        StillLifeConfig.set(cfg);
        sounds();
        odds();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            server = sp.getServer();
            server.runCommand("forceload add 56 56 104 164");
            ctx.waitTicks(100);
            for (String q : List.of("gamerule doMobSpawning false", "gamerule naturalRegeneration false", "difficulty normal", "time set 6000", "effect give @p night_vision 99999 0 true",
                    "fill 60 149 60 100 149 160 minecraft:yellow_terracotta", "fill 60 150 60 100 155 60 minecraft:smooth_sandstone", "fill 60 150 160 100 155 160 minecraft:smooth_sandstone",
                    "fill 60 150 60 60 155 160 minecraft:smooth_sandstone", "fill 100 150 60 100 155 160 minecraft:smooth_sandstone", "gamemode survival @p")) server.runCommand(q);
            ok(on(p -> !p.level().getBlockState(new BlockPos(80, 149, 80)).isAir() && !p.level().getBlockState(new BlockPos(80, 149, 158)).isAir()), "there is no floor to test on");
            at(80.5, 80.5, 0);
            ctx.waitTicks(40);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            List<String> bad = new java.util.ArrayList<>();
            Runnable[] parts = spawns() ? new Runnable[]{() -> spawning(cfg), () -> studio(cfg)} : new Runnable[]{() -> poser(cfg), () -> follower(cfg), () -> mimic(cfg), () -> rusher(cfg), () -> hurt(cfg), () -> { folder(); StillLifeConfig.set(cfg); }, () -> impostor(cfg), this::outfit};
            for (Runnable r : parts) try { r.run(); } catch (AssertionError x) { System.out.println("[stilllife] BAD " + x.getMessage()); bad.add(x.getMessage()); ctx.getInput().releaseKey(o -> o.keyShift); }
            ok(bad.isEmpty(), bad.size() + " things are wrong: " + String.join(" | ", bad));
        } finally {
            Level0Dimension.paused = false;
            Sanity.paused = false;
            StillLifeConfig.set(null);
        }
    }

    private void poser(StillLifeConfig cfg) {
        cfg.poserUnwatched = 1;
        put(StillLifeEntity.POSER, 80.5, 92.5, 180, StillSkins.SHIP + "office_grey_suit");
        at(80.5, 80.5, 0);
        Vec3 was = on(p -> e.position());
        ctx.waitTicks(160);
        ok(on(p -> e.position().distanceTo(was) < 0.01 && e.moved == 0), "a Poser moved while it was watched: " + how());
        float body = on(p -> e.yBodyRot);
        at(74.5, 80.5, 0);                                                              // to one side, but still in view: only the head goes
        ctx.waitTicks(60);
        ok(on(p -> e.yBodyRot == body && Math.abs(net.minecraft.util.Mth.wrapDegrees(e.getYHeadRot() - body)) > 8), "a Poser's head did not follow, or its body did");
        at(80.5, 80.5, 180);
        ok(until(900, p -> e.moved > 0), "a Poser never moved while nobody looked: " + how());
        ok(on(p -> e.distanceTo(p) > 2.5), "a Poser came too close");
        cfg.poserUnwatched = 6;
        System.out.println("[stilllife] poser ok");
    }

    private void follower(StillLifeConfig cfg) {
        put(StillLifeEntity.FOLLOWER, 80.5, 95.5, 180, StillSkins.SHIP + "office_blazer");
        at(80.5, 84.5, 180);
        ctx.waitTicks(80);
        at(80.5, 78.5, 180);                                                            // turned away: it comes after you all the same
        ok(until(400, p -> e.distanceTo(p) < 10), "a Follower did not follow: " + how());
        double[] fast = {0};
        at(80.5, 66.5, 180);
        Vec3[] last = {on(p -> e.position())};
        for (int i = 0; i < 100; i++) { ctx.waitTick(); Vec3 n = on(p -> e.position()); fast[0] = Math.max(fast[0], n.subtract(last[0]).horizontalDistance()); last[0] = n; }
        ok(fast[0] > 0.05 && fast[0] < 0.2, "a Follower goes " + fast[0] * 20 + " blocks a second (you walk at 4.3)");
        ok(until(400, p -> e.act() == StillLifeEntity.STILL && e.distanceTo(p) >= 3.5 && e.distanceTo(p) <= 10.5), "a Follower did not stop at its distance: " + how());
        float hp = on(p -> p.getHealth());
        // walk up to it: it steps back, and never does anything else
        double z = on(p -> e.getZ());
        for (double d = 5; d > 2.2; d -= 0.15) { double to = z - d; at(on(p -> e.getX()), to, 0); ctx.waitTick(); }
        ok(until(60, p -> e.getZ() > z + 0.4), "a Follower did not step back: " + how());
        on(p -> { e.hurtServer(p.level(), p.damageSources().playerAttack(p), 2); return 0; });
        at(on(p -> e.getX()), on(p -> e.getZ()) - 1.2, 0);
        ctx.waitTicks(120);
        ok(on(p -> p.getHealth() == hp || p.getHealth() == 20) && on(p -> e.hits + e.grabs + e.rushes) == 0, "a Follower attacked");
        ok(on(p -> e.scars().split(";").length == 1 && !e.scars().isEmpty()), "the hit left no scar");
        at(80.5, 158.5, 0);
        ctx.waitTicks(10);
        double far = on(p -> (double) e.distanceTo(p));
        ok(far < 48 || on(p -> e.noticed() == null), "a Follower did not give up at " + far);
        System.out.println("[stilllife] follower ok");
    }

    private void mimic(StillLifeConfig cfg) {
        put(StillLifeEntity.MIMIC, 80.5, 90.5, 180, StillSkins.SHIP + "cleaner");
        on(p -> { e.task(StillLifeEntity.TYPE); return 0; });
        at(80.5, 82.5, 0);
        ok(until(200, p -> e.stance() == StillLifeEntity.PLAIN), "a Mimic took no notice: " + how());
        ctx.getInput().holdKey(o -> o.keyShift);
        ok(until(140, p -> e.isCrouching()), "a Mimic did not crouch after you: " + how());
        ctx.getInput().releaseKey(o -> o.keyShift);
        ok(until(140, p -> !e.isCrouching()), "a Mimic did not stand up after you");
        ok(on(p -> e.grabs) == 0, "a Mimic attacked somebody eight blocks away");
        at(on(p -> e.getX()), on(p -> e.getZ()) - 1.4, 0);
        ok(until(160, p -> e.grabs > 0), "a Mimic let you stand beside it: " + how());
        ok(until(60, p -> p.getHealth() < 20), "a Mimic's grab did nothing: " + how());
        at(80.5, 130.5, 0);
        ctx.waitTicks(20);
        ok(on(p -> e.noticed()) == null, "a Mimic did not give up at 24 blocks: " + how());
        System.out.println("[stilllife] mimic ok");
    }

    private void rusher(StillLifeConfig cfg) {
        put(StillLifeEntity.RUSHER, 80.5, 92.5, 180, StillSkins.SHIP + "security_guard");
        // shut in: it knows, and can't
        for (String q : List.of("fill 76 149 88 85 155 97 minecraft:smooth_sandstone hollow", "setblock 80 150 88 minecraft:iron_door[half=lower,facing=north]", "setblock 80 151 88 minecraft:iron_door[half=upper,facing=north]")) server.runCommand(q);
        at(80.5, 82.5, 0);
        ctx.waitTicks(200);
        ok(on(p -> e.rushes) == 0 && on(p -> e.noticed() != null), "a Rusher went through a shut door, or didn't know there was anybody: " + how());
        server.runCommand("setblock 80 150 88 minecraft:iron_door[half=lower,facing=north,open=true]");
        server.runCommand("setblock 80 151 88 minecraft:iron_door[half=upper,facing=north,open=true]");
        on(p -> { Sanity.set(p, 80); return 0; });
        ok(until(300, p -> e.act() == StillLifeEntity.RUSH), "a Rusher did not rush through an open door: " + how());
        ok(on(p -> Sanity.get(p)) < 78, "a rush cost no sanity");
        server.runCommand("fill 76 150 88 85 155 97 minecraft:air");
        ctx.waitTicks(100);
        put(StillLifeEntity.RUSHER, 80.5, 94.5, 180, StillSkins.SHIP + "security_guard");
        at(80.5, 84.5, 0);
        ok(until(300, p -> e.act() == StillLifeEntity.RUSH), "a Rusher did not rush: " + how());
        ctx.waitTicks(4);
        StillLifeLookClientTestShot("stilllife_rush");
        ok(until(100, p -> e.hits > 0), "a rush did not land: " + how());
        float left = on(p -> p.getHealth());
        ok(left > 12 && left < 14, "a Rusher's hit left you at " + left + " of 20 (three should kill)");
        ctx.waitTicks(3);
        Vec3 was = on(p -> e.position());
        ctx.waitTicks(60);
        ok(on(p -> e.position().distanceTo(was)) < 0.05 && on(p -> e.act()) == StillLifeEntity.STILL, "a Rusher did not stop dead: " + how());
        System.out.println("[stilllife] rusher ok");
    }

    private void StillLifeLookClientTestShot(String n) {
        ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of(n).withSize(1920, 1080));
    }

    private void hurt(StillLifeConfig cfg) {
        cfg.statueSeconds = 2;
        put(StillLifeEntity.POSER, 80.5, 84.5, 180, StillSkins.SHIP + "red_blazer");
        at(80.5, 81.5, 0);
        ctx.waitTicks(20);
        for (int i = 0; i < 3; i++) { on(p -> { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 1.2, 0)); e.hurtServer(p.level(), p.damageSources().playerAttack(p), 1); return 0; }); ctx.waitTicks(14); }
        ctx.waitTicks(20);
        ok(on(p -> Math.abs(net.minecraft.util.Mth.wrapDegrees(e.yBodyRot - (float) Math.toDegrees(Math.atan2(-(p.getX() - e.getX()), p.getZ() - e.getZ())))) < 60), "it turned its back when it stepped away: " + how());
        float seen = ctx.computeOnClient(mc -> mc.level.getEntity(e.getId()) instanceof StillLifeEntity q ? q.yBodyRot : 999f);
        ok(Math.abs(net.minecraft.util.Mth.wrapDegrees(seen - on(p -> e.yBodyRot))) < 5, "its body is turned another way on the player's screen: " + seen);
        String scars = on(p -> e.scars());
        ok(scars.split(";").length == 3, "three hits, and the scars are " + scars);
        ok(on(p -> e.kind()) == StillLifeEntity.FOLLOWER, "a Poser that is hit does not become a Follower");
        // saved, and read back
        String again = on(p -> {
            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, p.level().registryAccess());
            e.saveWithoutId(out);
            StillLifeEntity q = StillLives.TYPE.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
            q.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, p.level().registryAccess(), out.buildResult()));
            return q.scars() + q.seed() + q.skin() + q.kind();
        });
        ok(again.equals(on(p -> e.scars() + e.seed() + e.skin() + e.kind())), "it was not the same after saving: " + again);
        on(p -> { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 1.2, 0)); return 0; });
        ctx.waitTicks(10);
        StillLifeLookClientTestShot("stilllife_scars");
        on(p -> { e.hurtServer(p.level(), p.damageSources().playerAttack(p), 50); return 0; });
        ok(on(p -> e.dead() && !e.isRemoved() && e.isAlive()), "it did not freeze where it stood");
        ItemEntity it = on(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(12)).stream().filter(i -> i.getItem().is(StillLives.CLOTHES)).findFirst().orElse(null));
        ok(it != null && (StillSkins.SHIP + "red_blazer").equals(it.getItem().get(StillLives.WORN_SKIN)), "its clothes did not drop");
        on(p -> { p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 1.2, 0)); return 0; });
        ctx.waitTicks(100);
        ok(on(p -> !e.isRemoved()), "the body went while it was being looked at");
        StillLifeLookClientTestShot("stilllife_dead");
        at(80.5, 78.5, 180);
        ok(until(60, p -> e.isRemoved()), "the body was still there when nobody looked");
        cfg.statueSeconds = 20;
        System.out.println("[stilllife] scars and death ok");
    }

    private void folder() {
        try {
            Files.createDirectories(StillSkins.folder());
            var one = StillSkins.folder().resolve("slim_test_friend.png");
            try (var in = StillLifeClientTest.class.getResourceAsStream("/assets/backrooms/still_life/skins/white_top.png")) { Files.write(one, in.readAllBytes()); }
            var bad = StillSkins.folder().resolve("not_a_skin.png");
            Files.write(bad, new byte[]{1, 2, 3});
            int before = StillNet.sent;
            server.runCommand("stilllife reload");
            ok(StillSkins.local().contains("slim_test_friend") && !StillSkins.local().contains("not_a_skin"), "the folder has " + StillSkins.local());
            ctx.waitTicks(5);
            at(80.5, 80.5, 0);
            server.runCommand("execute as @p at @p run stilllife spawn poser slim_test_friend");
            ctx.waitTicks(30);
            ok(StillNet.sent > before, "the client did not ask the server for the skin");
            ok(ctx.computeOnClient(mc -> { var s = StillTextures.skin(StillSkins.LOCAL + "slim_test_friend"); return s != null && s.slim; }), "the skin did not arrive, or its arms are wrong");
            clear();
            Files.delete(one);
            Files.delete(bad);
            StillSkins.reload();
        } catch (java.io.IOException x) { throw new AssertionError(x); }
        ok(StillTextures.class.getResource("/config/backrooms_still_life_skins") == null, "the folder is in the jar");
        System.out.println("[stilllife] folder ok");
    }

    private void impostor(StillLifeConfig cfg) {
        server.runCommand("item replace entity @p armor.chest with minecraft:iron_chestplate");
        server.runCommand("item replace entity @p armor.head with minecraft:leather_helmet");
        server.runCommand("item replace entity @p weapon.mainhand with minecraft:iron_sword");
        String name = on(p -> p.getGameProfile().name());
        at(80.5, 80.5, 0);
        server.runCommand("execute as @p at @p run stilllife spawn mimic " + name);
        ctx.waitTicks(20);
        e = on(p -> p.level().getEntitiesOfClass(StillLifeEntity.class, new AABB(p.blockPosition()).inflate(20)).getFirst());
        ok(on(p -> e.impostor() && p.getUUID().equals(e.copied()) && ItemEquals(p, EquipmentSlot.CHEST) && ItemEquals(p, EquipmentSlot.HEAD) && ItemEquals(p, EquipmentSlot.MAINHAND)), "it does not wear what you wear");
        ok(ctx.computeOnClient(mc -> mc.getConnection().getOnlinePlayers().size()) == 1, "it is in the tab list");
        clear();
        e = on(p -> { StillLifeEntity q = net.lal.backrooms.stilllife.StillLifeCommands.put(p, new Vec3(82, 150, 80.5), StillSkins.PLAYER + p.getUUID() + "/" + p.getGameProfile().name(), 4242, 0); StillLifeDirector.dress(q, p); return q; });
        ctx.runOnClient(mc -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.gui.toastManager().clear(); });
        ctx.waitTicks(20);
        StillLifeLookClientTestShot("stilllife_impostor");
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        at(80.5, 80.5, 0);
        put(StillLifeEntity.MIMIC, 80.5, 84.5, 180, on(p -> StillSkins.PLAYER + p.getUUID() + "/" + p.getGameProfile().name()));
        on(p -> { StillLifeDirector.dress(e, p); e.hurtServer(p.level(), p.damageSources().playerAttack(p), 90); return 0; });
        ok(on(p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(12)).stream().allMatch(i -> i.getItem().is(StillLives.CLOTHES))), "it dropped something real");
        clear();
        on(p -> {
            RandomSource r = RandomSource.create(5);
            cfg.selfChance = 1;
            ok(StillLifeDirector.impostor(p.level(), p.position(), p, r) == p, "alone, it could not be you");
            cfg.impostors = false;
            ok(StillLifeDirector.impostor(p.level(), p.position(), p, r) == null, "switched off, there was one");
            cfg.impostors = true;
            cfg.selfChance = 0.01;
            int n = 0;
            for (int i = 0; i < 20000; i++) if (StillLifeDirector.impostor(p.level(), p.position(), p, r) != null) n++;
            ok(n > 120 && n < 290, n + " in 20,000 copied you when alone (should be 200)");
            return 0;
        });
        server.runCommand("clear @p");
        System.out.println("[stilllife] impostor ok");
    }

    private boolean ItemEquals(ServerPlayer p, EquipmentSlot s) { return net.minecraft.world.item.ItemStack.isSameItemSameComponents(p.getItemBySlot(s), e.getItemBySlot(s)); }

    private void outfit() {
        server.runCommand("clear @p");
        on(p -> { p.setItemSlot(EquipmentSlot.CHEST, StillLives.clothes(StillSkins.SHIP + "pirate")); p.getInventory().add(StillLives.clothes(StillSkins.SHIP + "dancer")); p.getInventory().add(StillLives.clothes(StillSkins.SHIP + "red_blazer")); return 0; });
        ctx.waitTicks(5);
        ok(on(p -> p.getArmorValue()) == 0, "the clothes protect you");
        at(80.5, 80.5, 0);
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        ctx.waitTicks(15);
        StillLifeLookClientTestShot("stilllife_outfit");
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        server.runCommand("clear @p");
    }

    /** Level 0 with one in every section: they come, but never where you can see, never when you are in Creative, and never too many. */
    private void spawning(StillLifeConfig cfg) {
        cfg.enabled = true;
        net.lal.backrooms.lodger.LodgerConfig.get().enabled = false;
        Level0Dimension.paused = false;
        cfg.spawn.level0 = 1;
        cfg.firstMinutes = 0;
        cfg.types.rusher = cfg.types.mimic = cfg.types.follower = 0;
        cfg.selfChance = 0;                                                                            // a copy of you (1 in 100 when alone) wears your skin and may come anywhere: impostor() has its own test
        server.runCommand("gamemode creative @p");
        on(p -> { ServerLevel L = Level0Dimension.level(p.level().getServer()); BlockPos b = Level0Dimension.randomSpot(L, p.getRandom(), 1); net.lal.backrooms.BackroomsDims.send(p, L, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0); return 0; });
        ctx.waitTicks(140);
        Function<ServerPlayer, List<StillLifeEntity>> all = p -> p.level().getEntitiesOfClass(StillLifeEntity.class, new AABB(p.blockPosition()).inflate(200, 60, 200));
        ok(on(p -> all.apply(p).isEmpty()), "one came to somebody in Creative");
        server.runCommand("gamemode survival @p");
        boolean[] seen = {false};
        ok(until(600, p -> { var l = all.apply(p); if (l.isEmpty()) return false; for (StillLifeEntity q : l) if (q.tickCount < 5 && q.seenFrom(p)) seen[0] = true; return true; }), "none came to a section that should have one: " + on(p -> {
            int T = net.lal.backrooms.BackroomsGenerator.TILE, tx = Math.floorDiv(p.getBlockX(), T), tz = Math.floorDiv(p.getBlockZ(), T);
            Integer f = net.lal.backrooms.BackroomsTiles.get(p.level()).floorY(tx, tz);
            return "at " + p.position() + " " + p.gameMode.getGameModeForPlayer() + " layer " + net.lal.backrooms.Strata.of(p.level(), p.getY()) + " time " + p.level().getGameTime() + " floor " + f + " section " + StillLifeDirector.section(p.level().getSeed(), tx, tz) + " enabled "
                    + StillLifeConfig.get().enabled + " " + StillLifeConfig.get().spawn.level0 + " spot " + (f == null ? null : StillLifeDirector.level0Spot(p.level(), tx, tz, f, p.getRandom()));
        }));
        ok(!seen[0], "one came where it could be seen");
        ctx.waitTicks(400);
        ok(on(p -> StillLifeDirector.around(p.level(), p.position(), 48)[0]) <= 2, "more than two within 48 blocks");
        ok(on(p -> all.apply(p).stream().allMatch(q -> StillSkins.SHIPPED.stream().anyMatch(s -> q.skin().equals(StillSkins.SHIP + s.name()) && (s.places().contains(StillSkins.Place.OFFICE) || s.places().contains(StillSkins.Place.HALL))))), "somebody is in the wrong place: " + on(p -> all.apply(p).stream().map(q -> q.kind() + " " + q.skin().replaceAll("[0-9a-f-]{36}", "id") + " at " + q.blockPosition()).toList()));
        // a picture, from where you would come upon it
        if (on(p -> all.apply(p).isEmpty()))                                                          // (they leave again by themselves, and a section only ever has the one: on to ground nobody has been to)
            on(p -> { ServerLevel L = p.level(); BlockPos b = Level0Dimension.randomSpot(L, p.getRandom(), 12); net.lal.backrooms.BackroomsDims.send(p, L, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0); return null; });
        ok(until(1200, p -> !all.apply(p).isEmpty()), "the first one went, and there was none in the next section");
        e = on(p -> all.apply(p).getFirst());
        on(p -> {
            for (double r : new double[]{5, 4, 3, 2.4}) for (int a = 0; a < 24; a++) {
                double y = Math.toRadians(e.yBodyRot + (a % 2 == 0 ? a : -a) * 7.5);
                Vec3 v = e.position().add(-Math.sin(y) * r, 0, Math.cos(y) * r);
                if (!p.level().getBlockState(BlockPos.containing(v)).isAir() || !p.level().getBlockState(BlockPos.containing(v).above()).isAir()) continue;
                p.teleportTo(p.level(), v.x, v.y, v.z, java.util.Set.of(), 0, 0, true);
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 1.3, 0));
                if (e.seenFrom(p)) return 0;
            }
            return 0;
        });
        ctx.waitTicks(30);
        StillLifeLookClientTestShot("stilllife_level0");
        System.out.println("[stilllife] spawning ok");
    }

    /** The Studio, the same way; one at a desk; and what a tape room gets now and then. */
    private void studio(StillLifeConfig cfg) {
        cfg.spawn.level0 = 0;
        cfg.spawn.studio = cfg.spawn.studioCarpet = 1;
        cfg.spawn.studioVhs = 1;
        cfg.types.poser = 1;
        clear();
        BlockPos[] vhs = {null}, desk = {null};
        on(p -> {
            ServerLevel L = net.lal.backrooms.studio.Studio.level(p.level().getServer());
            for (int t = 0; t < 36; t++) {
                var R = net.lal.backrooms.studio.StudioRegions.region(L, 40 + t % 6, 40 + t / 6);
                for (var q : R.rooms) {
                    BlockPos at = net.lal.backrooms.studio.StudioRegions.world(R, R.stand(q));
                    if (q.s.kind == StudioMaze.Kind.VHS && vhs[0] == null) vhs[0] = at;
                    if (q.s.kind == StudioMaze.Kind.CONTROL && desk[0] == null) desk[0] = at;
                }
            }
            return 0;
        });
        ok(vhs[0] != null && desk[0] != null, "no tape room or no control room in 36 regions");
        for (BlockPos to : new BlockPos[]{desk[0], vhs[0]}) {
            boolean tape = to == vhs[0];
            server.runCommand("gamemode creative @p");
            on(p -> { net.lal.backrooms.studio.Studio.ensureAround(net.lal.backrooms.studio.Studio.level(p.level().getServer()), to.getX(), to.getZ(), 2); net.lal.backrooms.BackroomsDims.send(p, net.lal.backrooms.studio.Studio.level(p.level().getServer()), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0); return 0; });
            ctx.waitTicks(160);
            server.runCommand("gamemode survival @p");
            Function<ServerPlayer, List<StillLifeEntity>> all = p -> p.level().getEntitiesOfClass(StillLifeEntity.class, new AABB(p.blockPosition()).inflate(90, 30, 90));
            boolean[] seen = {false};
            if (!tape) {
                ok(until(500, p -> { var l = all.apply(p); for (var q : l) if (q.tickCount < 5 && q.seenFrom(p)) seen[0] = true; return !l.isEmpty(); }), "none came in the Studio, where every room should have one: at " + on(p -> p.position()));
                ok(!seen[0], "one came in the Studio where it could be seen");
            }
            // one put in that very room, as it would have come if you had been elsewhere
            clear();
            String what = on(p -> {
                ServerLevel L = p.level();
                var R = net.lal.backrooms.studio.StudioRegions.at(L, to.getX(), to.getZ());
                var q = net.lal.backrooms.studio.StudioRegions.room(L, to);
                p.teleportTo(L, to.getX() + 0.5, to.getY() + 60, to.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                var s = StillLifeDirector.studioSpot(L, R, q, p.getRandom());
                if (s == null) return "no spot in the " + q.s.kind;
                e = StillLifeDirector.make(L, s, tape ? StillLifeEntity.RUSHER : StillLifeEntity.MIMIC, StillSkins.SHIP + (tape ? "figure_in_black" : "sound_engineer"), 77);
                L.addFreshEntity(e);
                return s.place() == (tape ? StillSkins.Place.TAPE : StillSkins.Place.DESK) ? "" : "it stands for " + s.place();
            });
            ok(what.isEmpty(), what);
            ctx.waitTicks(20);
            on(p -> {
                for (double r : new double[]{4, 3.2, 2.5, 2}) for (int a = 0; a < 24; a++) {
                    double y = Math.toRadians(e.yBodyRot + 30 + (a % 2 == 0 ? a : -a) * 7.5);
                    Vec3 v = e.position().add(-Math.sin(y) * r, 0, Math.cos(y) * r);
                    if (!p.level().getBlockState(BlockPos.containing(v)).isAir() || !p.level().getBlockState(BlockPos.containing(v).above()).isAir()) continue;
                    p.teleportTo(p.level(), v.x, v.y, v.z, java.util.Set.of(), 0, 0, true);
                    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 1.2, 0));
                    if (e.seenFrom(p)) return 0;
                }
                return 0;
            });
            ctx.waitTicks(40);
            StillLifeLookClientTestShot(tape ? "stilllife_tape_room" : "stilllife_desk");
            clear();
        }
        System.out.println("[stilllife] studio ok");
    }

    private static void odds() {
        int n = 0;
        for (int i = 0; i < 700; i++) for (int j = 0; j < 700; j++) if (StillLifeDirector.section(12345, i - 350, j - 350)) n++;
        ok(n > 2900 && n < 3650, n + " of 490,000 Level 0 sections (should be 3,267)");
        for (var q : List.of(StudioMaze.Kind.SPEAKER, StudioMaze.Kind.CARPET, StudioMaze.Kind.VHS)) {
            int m = 0;
            for (int i = 0; i < 200000; i++) if (StillLifeDirector.room(99, i / 300, i % 300, i % 37, q)) m++;
            double want = 200000.0 / StillLifeDirector.odds(q);
            ok(Math.abs(m - want) < want * 0.12, q + ": " + m + " rooms, should be about " + want);
        }
        int[] k = new int[4];
        RandomSource r = RandomSource.create(1);
        for (int i = 0; i < 20000; i++) k[StillLifeEntity.roll(r)]++;
        ok(Math.abs(k[0] - 6000) < 350 && Math.abs(k[1] - 7000) < 350 && Math.abs(k[2] - 4000) < 300 && Math.abs(k[3] - 3000) < 300, "the shares are " + java.util.Arrays.toString(k));
    }

    /** Clothes, shoes and clay: no voice, no breath. */
    private static void sounds() {
        var ids = BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(i -> i.getPath().startsWith("ambient.backrooms.still_life")).map(i -> i.getPath()).toList();
        ok(ids.size() == 9, "its sounds are " + ids);
        for (String s : ids) for (String no : List.of("breath", "voice", "groan", "scream", "gasp", "whisper", "moan")) ok(!s.contains(no), s);
    }
}
