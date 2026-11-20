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
import net.lal.backrooms.mill.MomolingEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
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
            "momos_bell", "wall_chalk", "lost_compass", "wayfinding_shard", "humming_stone", "hollow_feather", "sodium_ember");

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
                check(p.getInventory().countItem(Items.COOKED_BEEF) == 10, "kit steak: " + p.getInventory().countItem(Items.COOKED_BEEF));
            });
            server.runCommand("clear @a");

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
            int shakes = 0;
            for (int t = 0; t < 120; t++) {
                ctx.waitTicks(2);
                if (server.computeOnServer(s -> s.overworld().getBlockState(at).getValue(OutletBlock.SHAKE)) != 0) shakes++;
            }
            System.out.println("[items-test] the loose outlet was mid-shiver in " + shakes + " of 120 looks");
            check(shakes >= 3 && shakes < 100, "the loose outlet didn't shiver (or never stopped): " + shakes);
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

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
