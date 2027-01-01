package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.OutletBlock;
import net.lal.backrooms.OutletHoleBlock;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.lal.backrooms.lights.Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The custom items' 3D models (in the inventory, on the ground, in a frame, held, worn), the
 * {@code /backroomskit} command, and the loose outlets: they shiver when you're near, and burst
 * into a hole with a momoling when punched.
 */
public class ItemsClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    static final List<String> ITEMS = List.of("almond_water", "stillwater_vial", "old_medicine", "crackers", "old_bread", "canned_peaches", "respirator",
            "momos_bell", "wall_chalk", "lost_compass", "wayfinding_shard", "humming_stone", "hollow_feather", "sodium_ember", "flashlight", "battery", "old_lantern");

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");

            // 1. /backroomskit
            server.runCommand("clear @a");
            server.runCommand("execute as @p run backroomskit");
            ctx.waitTicks(3);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.getInventory().countItem(SanityItems.ALMOND_WATER) == 10, "kit almond water: " + p.getInventory().countItem(SanityItems.ALMOND_WATER));
                check(p.getInventory().countItem(SanityItems.CRACKERS) == 10, "kit crackers: " + p.getInventory().countItem(SanityItems.CRACKERS));
                check(p.getInventory().countItem(Lights.FLASHLIGHT) == 0, "the kit has no flashlight any more: " + p.getInventory().countItem(Lights.FLASHLIGHT));
            });
            server.runCommand("clear @a");

            // 1b. the flashlight and the lantern, in a pitch-dark room
            server.runCommand("tp @p 104.5 -60 112.5 -90 4");                      // be there first, so the chunks are loaded for the fill
            ctx.waitTicks(20);
            server.runCommand("fill 100 -61 100 124 -54 124 smooth_stone hollow");
            check(server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(124, -59, 112)).isSolidRender()), "the dark room wasn't built");
            server.runCommand("gamemode survival @a");
            server.runCommand("effect give @p resistance 99999 255 true");
            ctx.waitTicks(10);
            BlockPos lit = new BlockPos(122, -59, 112);
            java.util.function.Function<MinecraftServer, Integer> nearWall = s -> {                 // the brightest block light by the far wall, where the beam lands
                int best = 0;
                for (BlockPos q : BlockPos.betweenClosed(lit.offset(-2, -1, -2), lit.offset(1, 1, 2)))
                    best = Math.max(best, Lights.at(s.overworld(), q));      // (what creatures notice; what you see is FlashlightClientTest's)
                return best;
            };
            int dark = server.computeOnServer(nearWall::apply);
            shot(ctx, "flashlight_off_in_the_dark");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ItemStack f = new ItemStack(Lights.FLASHLIGHT);
                p.setItemInHand(InteractionHand.MAIN_HAND, f);
                f.use(s.overworld(), p, InteractionHand.MAIN_HAND);
                check(Lights.isOn(f), "the flashlight didn't switch on");
            });
            ctx.waitTicks(12);
            int beam = server.computeOnServer(nearWall::apply);
            int lights = server.computeOnServer(s -> Lights.litCount());
            shot(ctx, "flashlight_on_in_the_dark");
            System.out.printf(Locale.ROOT, "[items-test] flashlight: light on the far wall %d -> %d with the beam on (%d unseen lights following it)%n", dark, beam, lights);
            System.out.println("[items-test] beam lights: " + server.computeOnServer(s -> Lights.describe()) + " player eye " + server.computeOnServer(s -> player(s).getEyePosition().toString()));
            check(dark <= 1 && beam >= 5 && lights >= 2, "the beam doesn't light the wall");   // (since Alpha 1.15 the beam fades along its length: 6 or so at 17 blocks)
            // turn and the light goes with you
            server.runCommand("tp @p 104.5 -60 112.5 0 4");
            ctx.waitTicks(15);
            int after = server.computeOnServer(nearWall::apply);
            check(after <= 2, "the old spot stayed lit after turning away: " + after);
            // the battery runs flat; a fresh one brings it back
            server.runOnServer(s -> player(s).getMainHandItem().setDamageValue(Lights.BATTERY_SECONDS - 3));
            ctx.waitTicks(50);
            boolean flat = server.computeOnServer(s -> !Lights.isOn(player(s).getMainHandItem()));
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().add(new ItemStack(Lights.BATTERY));
                p.setShiftKeyDown(true);
                p.getMainHandItem().use(s.overworld(), p, InteractionHand.MAIN_HAND);
                p.setShiftKeyDown(false);
                check(p.getMainHandItem().getDamageValue() == 0 && p.getInventory().countItem(Lights.BATTERY) == 0, "the battery didn't go in");
            });
            check(flat, "the flashlight never ran flat");
            System.out.println("[items-test] flashlight: ran flat and switched off; a battery from the inventory made it good as new");
            // the lantern: light all round you while you hold it
            server.runCommand("tp @p 112.5 -60 112.5 0 20");
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Lights.LANTERN)));
            ctx.waitTicks(12);
            int lantern = server.computeOnServer(s -> Lights.at(s.overworld(), BlockPos.containing(player(s).getEyePosition())));
            shot(ctx, "lantern_held_in_the_dark");
            check(lantern >= 13, "the lantern doesn't light round you: " + lantern);
            System.out.println("[items-test] lantern: light at your eyes " + lantern + " while held");
            // an Animation caught in the beam gives up and fades away
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ItemStack f = new ItemStack(Lights.FLASHLIGHT);
                Lights.setOn(f, true);
                p.setItemInHand(InteractionHand.MAIN_HAND, f);
                var a = net.lal.backrooms.level94.Level94Entities.ANIMATION.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                a.snapTo(120.5, -60, 112.5, 90, 0);
                a.setNoAi(true);
                s.overworld().addFreshEntity(a);
            });
            server.runCommand("tp @p 106.5 -60 112.5 -90 0");
            ctx.waitTicks(20);
            shot(ctx, "flashlight_on_an_animation");
            ctx.waitTicks(80);
            int still = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(net.lal.backrooms.level94.AnimationEntity.class,
                    new net.minecraft.world.phys.AABB(new BlockPos(112, -60, 112)).inflate(20), e -> e.isAlive()).size());
            check(still == 0, "the Animation stood in the beam and stayed");
            System.out.println("[items-test] an Animation in the beam for 2 s gave up and faded away");
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            ctx.waitTicks(15);
            int left = server.computeOnServer(s -> Lights.litCount());
            check(left == 0, "lights left behind: " + left);
            hud(ctx, true);
            server.runCommand("gamemode creative @a");
            server.runCommand("clear @a");

            // the Backrooms creative tab, with every backrooms block in it
            ctx.waitTicks(10);
            ctx.setScreen(() -> {
                var mc = net.minecraft.client.Minecraft.getInstance();
                return new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false);
            });
            ctx.waitTicks(10);
            String tabMsg = ctx.computeOnClient(mc -> {
                var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "backrooms"));
                if (tab == null) return "no Backrooms tab";
                ((net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen) mc.gui.screen()).setSelectedTab(tab);
                java.util.Set<net.minecraft.world.item.Item> in = new java.util.HashSet<>();
                for (ItemStack st : tab.getDisplayItems()) in.add(st.getItem());
                int blocks = 0;
                java.util.List<String> missing = new java.util.ArrayList<>();
                for (var b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
                    var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b);
                    if (!id.getNamespace().equals(BackroomsMod.MOD_ID) || b.asItem() == net.minecraft.world.item.Items.AIR) continue;
                    if (net.lal.backrooms.studio.StudioProps.hidden(b)) continue;                      // (the turning halves of fans and signs, drawn by the renderer: left out of the tab on purpose)
                    if (net.lal.backrooms.rdd.Rdd.retired(b) || id.getPath().equals("gate_far")) {               // the first RDD's blocks, and the far end of a hole: kept for worlds that have them, and never offered
                        if (in.contains(b.asItem())) return "a retired block is still in the Backrooms tab: " + id.getPath();
                        continue;
                    }
                    blocks++;
                    if (!in.contains(b.asItem())) missing.add(id.getPath());
                }
                System.out.println("[items-test] the Backrooms tab holds " + tab.getDisplayItems().size() + " stacks, every one of " + blocks + " backrooms blocks");
                return missing.isEmpty() ? null : "blocks missing from the Backrooms tab: " + missing;
            });
            check(tabMsg == null, String.valueOf(tabMsg));
            ctx.waitTicks(10);
            shot(ctx, "creative_tab_backrooms");
            ctx.setScreen(() -> null);

            // 2. a little white room to look at the items in
            server.runCommand("fill -4 -61 -4 30 -61 14 smooth_quartz");
            server.runCommand("fill -4 -60 -5 30 -50 -5 white_concrete");
            server.runCommand("fill -4 -50 -4 30 -50 14 light");
            for (int i = 0; i < ITEMS.size(); i++) {
                int col = i % 7, row = i / 7;
                double x = 1.5 + col * 3.6, y = -58.2 + row * 2.6 - row * 0.0;
                server.runCommand(String.format(Locale.ROOT, "summon item_display %.2f %.2f -3.5 {item:{id:\"backrooms:%s\"},item_display:\"gui\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.2f,2.2f,2.2f]},Tags:[\"shelf\"]}",
                        x, y + 0.6, ITEMS.get(i)));
            }
            server.runCommand("tp @p 12.3 -60 6.5 180 8");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            shot(ctx, "items_gui_all");

            // on the ground (in their "ground" pose, laid out on the floor) and in frames ("fixed")
            server.runCommand("kill @e[type=item_display]");
            for (int i = 0; i < ITEMS.size(); i++) {
                int col = i % 7, row = i / 7;
                server.runCommand(String.format(Locale.ROOT, "summon item_display %.2f -60.5 %.2f {item:{id:\"backrooms:%s\"},item_display:\"ground\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.5f,2.5f,2.5f]}}",
                        1.5 + col * 3.6, 1.5 + row * 3.0, ITEMS.get(i)));
            }
            server.runCommand("tp @p 12.3 -56 9.5 180 40");
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            shot(ctx, "items_ground_all");

            // held, as others see it: armour stands holding them
            server.runCommand("kill @e[type=item_display]");
            for (int i = 0; i < ITEMS.size(); i++) {
                int col = i % 7, row = i / 7;
                server.runCommand(String.format(Locale.ROOT, "summon armor_stand %.2f -60 %.2f {ShowArms:1b,NoGravity:1b,Rotation:[0f,0f],equipment:{mainhand:{id:\"backrooms:%s\"}}}",
                        1.5 + col * 3.6, 1.5 + row * 3.4, ITEMS.get(i)));
            }
            server.runCommand("summon zombie 27 -60 1.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[0f,0f],equipment:{head:{id:\"backrooms:respirator\"}}}");
            server.runCommand("tp @p 13.5 -57.5 13.5 180 18");
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            shot(ctx, "items_held_all");
            server.runCommand("tp @p 27.6 -58.6 3.4 160 5");
            ctx.waitTicks(20);
            shot(ctx, "items_respirator_worn");
            server.runCommand("kill @e[type=armor_stand]");
            server.runCommand("kill @e[type=zombie]");

            // held in first person, and the hotbar
            server.runCommand("tp @p 12.3 -60 6.5 180 8");
            for (int i = 0; i < 9; i++) server.runCommand("item replace entity @p hotbar." + i + " with backrooms:" + ITEMS.get(i));
            for (String it : new String[]{"almond_water", "momos_bell", "lost_compass", "sodium_ember", "hollow_feather"}) {
                server.runCommand("item replace entity @p weapon.mainhand with backrooms:" + it);
                ctx.waitTicks(10);
                shot(ctx, "items_firstperson_" + it);
            }
            for (int i = 0; i < 9; i++) server.runCommand("item replace entity @p hotbar." + i + " with backrooms:" + ITEMS.get(5 + i < ITEMS.size() ? 5 + i : i));
            ctx.waitTicks(10);
            shot(ctx, "items_hotbar_2");
            server.runCommand("clear @a");

            // 3. a loose outlet: it shivers while you're near; punch it, and it bursts
            BlockPos wall = new BlockPos(5, -60, -4);
            BlockPos at = wall.south();
            server.runOnServer(s -> {
                ServerLevel lv = s.overworld();
                for (int dx = -2; dx <= 2; dx++) {
                    lv.setBlock(wall.offset(dx, 0, 0), BackroomsMod.BASEBOARDS.get(3).defaultBlockState(), 3);
                    for (int dy = 1; dy <= 3; dy++) lv.setBlock(wall.offset(dx, dy, 0), BackroomsMod.WALLPAPERS.get(3).defaultBlockState(), 3);
                }
                lv.setBlock(at, BackroomsMod.WALL_OUTLET.defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH).setValue(OutletBlock.LOOSE, true), 3);
            });
            server.runCommand("tp @p 5.5 -60 1.5 180 25");
            int shakes = 0, looks = 0;
            for (; looks < 240 || shakes < 3 && looks < 600; looks++) {                 // it shivers when it likes: a quiet spell is watched for longer, up to a minute
                ctx.waitTicks(2);
                if (server.computeOnServer(s -> s.overworld().getBlockState(at).getValue(OutletBlock.SHAKE)) != 0) shakes++;
            }
            System.out.println("[items-test] the loose outlet was mid-shiver in " + shakes + " of " + looks + " looks");
            check(shakes >= 3 && shakes < 200, "the loose outlet didn't shiver (or never stopped): " + shakes);
            server.runCommand("tp @p 5.5 -60 -2.2 180 50");
            ctx.waitTicks(10);
            shot(ctx, "outlet_loose");
            server.runOnServer(s -> {
                ServerLevel lv = s.overworld();
                ServerPlayer p = player(s);
                BlockState st = lv.getBlockState(at);
                st.attack(lv, at, p);
                check(lv.getBlockState(at).isAir(), "the outlet's still there: " + lv.getBlockState(at));
                BlockState hole = lv.getBlockState(wall);
                check(hole.is(BackroomsMod.OUTLET_HOLE), "no hole behind it: " + hole);
                check(hole.getValue(OutletHoleBlock.FACING) == Direction.SOUTH && hole.getValue(OutletHoleBlock.PAPER) == 3, "the hole: " + hole);
                List<MomolingEntity> ms = lv.getEntitiesOfClass(MomolingEntity.class, new AABB(at).inflate(3));
                check(ms.size() == 1, ms.size() + " momolings came out");
                System.out.println("[items-test] the outlet burst: hole " + hole + ", momoling " + ms.getFirst().blockPosition() + " angry " + ms.getFirst().isAngry());
            });
            ctx.waitTicks(12);
            shot(ctx, "outlet_burst_momoling");
            server.runCommand("tp @p 5.5 -60 0.5 180 30");
            ctx.waitTicks(30);
            shot(ctx, "outlet_hole");
            // a plain outlet: punching it does nothing
            server.runOnServer(s -> {
                ServerLevel lv = s.overworld();
                BlockPos q = at.east(2);
                lv.setBlock(q, BackroomsMod.WALL_OUTLET.defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH), 3);
                lv.getBlockState(q).attack(lv, q, player(s));
                check(lv.getBlockState(q).is(BackroomsMod.WALL_OUTLET), "a plain outlet broke");
                lv.getEntitiesOfClass(MomolingEntity.class, new AABB(at).inflate(20)).forEach(m -> m.discard());
            });

            // 4. the generator makes them loose now and then (all of them, with the test hook)
            BackroomsGenerator.forceLooseOutlets = true;
            int[] counts;
            try {
                counts = server.computeOnServer(s -> {
                    ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(L0, new BlockPos(5000, 60, 5000), RandomSource.create(3), false);
                    int all = 0, loose = 0;
                    for (BlockPos q : BlockPos.betweenClosed(L.origin.offset(0, 1, 0), L.origin.offset(BackroomsGenerator.TILE - 1, 1, BackroomsGenerator.TILE - 1))) {
                        BlockState st = L0.getBlockState(q);
                        if (!st.is(BackroomsMod.WALL_OUTLET)) continue;
                        all++;
                        if (st.getValue(OutletBlock.LOOSE)) loose++;
                    }
                    return new int[]{all, loose};
                });
            } finally {
                BackroomsGenerator.forceLooseOutlets = false;
            }
            System.out.println("[items-test] outlets in a forced section: " + counts[0] + ", loose " + counts[1]);
            check(counts[0] > 0 && counts[1] == counts[0], "forced loose outlets: " + counts[0] + "/" + counts[1]);
            System.out.println("[items-test] items OK");
        }
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void hud(ClientGameTestContext ctx, boolean on) {
        ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden() == on) mc.gui.hud.toggle(); });
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
