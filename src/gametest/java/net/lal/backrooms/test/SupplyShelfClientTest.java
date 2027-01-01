package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Random;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level0.Goods;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.level0.Stockroom;
import net.lal.backrooms.level0.SupplyShelfBlock;
import net.lal.backrooms.level0.SupplyShelfBlock.Stock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Level 0's supply shelves: every place can be taken from and put back to, from both sides; half are stocked, some of it has gone off; they fill up slowly and unseen; and the big stockroom. */
public class SupplyShelfClientTest implements FabricClientGameTest {
    private static final int Y = Level0LookClientTest.Y;

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        plans();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("time set 6000");
            server.runCommand("gamemode survival @a");
            server.runCommand("difficulty peaceful");
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                Level0LookClientTest.room(L, 0, 0, 15, 11, 0);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                taking(L, p);
                eating(L, p);
                filling(L, p);
            });
            show(ctx, sp);
            built(ctx, sp);
            System.out.println("[shelf] done");
        } finally {
            net.lal.backrooms.sanity.Sanity.paused = false;
            Stockroom.force = false;
        }
    }

    // ------------------------------------------------------------------ on paper

    private static void plans() {
        int with = 0, all = 0, off = 0, can = 0, most = 0;
        for (int i = 0; i < 6000; i++) {
            Stock b = new Stock(BlockPos.ZERO, SupplyShelfBlock.SHELF.defaultBlockState());
            b.stock(new Random(i * 77L).nextInt(), true);
            check(b.count() >= 2 && b.count() <= 6 && b.first == b.count(), "a stocked shelf has " + b.count());
            for (byte g : b.goods) if (g != 0) { all++; if (Goods.of(g).own) can++; if (Goods.bad(g)) off++; }
            most = Math.max(most, b.count());
        }
        System.out.printf("[shelf] %.2f things on a stocked shelf; 1 in %.1f of what can go off has%n", all / 6000., (double) can / off);
        check(Math.abs((double) can / off - Goods.GONE_OFF) < .6, "too much or too little has gone off");
        int shelves = 0, stocked = 0, small = 0, big = 0, sections = 0;
        for (long seed = 1; seed <= 20; seed++) for (int tx = 0; tx < 20; tx++) {
            var L = plan(seed * 7919, tx, (int) seed);
            sections++;
            for (String v : L.zoneVariants) { if (v.equals("storage")) small++; if (v.equals(Stockroom.NAME)) big++; }
            for (int[] e : L.extras) if (e[3] == BackroomsGenerator.K_SUPPLY && e[6] < 2) { shelves++; if (e[6] == 1) stocked++; }
        }
        System.out.printf("[shelf] %d sections: %d with small stockrooms, %d big ones; %d shelf blocks, %.0f%% with food%n", sections, small, big, shelves, 100. * stocked / shelves);
        check(Math.abs((double) stocked / shelves - .5) < .06, "not half of the shelves have food");
        check(big < small / 6, "the big stockroom isn't rare: " + big + " beside " + small);
        // forced: every one of them can be walked all the way through
        Stockroom.force = true;
        int rooms = 0;
        for (long seed = 1; seed <= 80; seed++) {                                // (fewer zones have room for one since the new Level 0: twice the sections, the same bar)
            var L = plan(seed * 104729, 3, (int) seed);
            int n = BackroomsGenerator.SIZE;
            boolean[][] shut = new boolean[n][n];
            for (int[] e : L.extras) if (e[1] <= 2) shut[e[0]][e[2]] |= e[3] != BackroomsGenerator.K_AIR && e[3] != BackroomsGenerator.K_CARPET && e[3] != BackroomsGenerator.K_SLAB && e[3] != BackroomsGenerator.K_STAIRS;
            for (int i = 0; i < L.zones.size(); i++) {
                if (!L.zoneVariants.get(i).equals(Stockroom.NAME)) continue;
                rooms++;
                int[] z = L.zones.get(i);
                int x0 = n, z0 = n, x1 = 0, z1 = 0;
                for (int x = z[0]; x <= z[2]; x++) for (int q = z[1]; q <= z[3]; q++) if (L.airTop[x][q] > 0 && L.floorMat[x][q] == 1) { x0 = Math.min(x0, x); z0 = Math.min(z0, q); x1 = Math.max(x1, x); z1 = Math.max(z1, q); }
                boolean[][] seen = new boolean[n][n];
                var todo = new ArrayDeque<int[]>();
                for (int x = z[0] + 1; x < z[2]; x++) for (int q = z[1] + 1; q < z[3]; q++) if ((x < x0 - 1 || x > x1 + 1 || q < z0 - 1 || q > z1 + 1) && L.airTop[x][q] >= 2 && !shut[x][q] && todo.isEmpty()) { todo.add(new int[]{x, q}); seen[x][q] = true; }
                while (!todo.isEmpty()) {
                    int[] a = todo.poll();
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int x = a[0] + d.getStepX(), q = a[1] + d.getStepZ();
                        if (x < 1 || q < 1 || x >= n - 1 || q >= n - 1 || seen[x][q] || shut[x][q] || L.airTop[x][q] < 2) continue;
                        seen[x][q] = true; todo.add(new int[]{x, q});
                    }
                }
                int cells = 0, lost = 0, kept = 0;
                for (int x = x0; x <= x1; x++) for (int q = z0; q <= z1; q++) if (L.airTop[x][q] >= 2 && L.floorMat[x][q] == 1) { if (shut[x][q]) kept++; else { cells++; if (!seen[x][q]) lost++; } }
                check(cells > 100 && lost == 0, "a stockroom has " + lost + " of " + cells + " places nobody can get to (seed " + seed + ")");
                check(kept > 25, "a stockroom has only " + kept + " things in it");
            }
        }
        Stockroom.force = false;
        System.out.println("[shelf] " + rooms + " big stockrooms walked through");
        check(rooms > 10, "too few big stockrooms to go by: " + rooms);
    }

    private static BackroomsGenerator.Layout plan(long seed, int tx, int tz) {
        return L0PlanClientTest.make(seed, net.lal.backrooms.level0.L0Style.ROOMS, tx, tz, 0, new int[]{1, 1, 1, 1});
    }

    // ------------------------------------------------------------------ in the hand

    private static BlockHitResult aim(BlockPos p, Direction f, int board, int row, int column) {
        Direction side = row == 0 ? f : f.getOpposite();
        double u = SupplyShelfBlock.COLUMN[column] / 16 - .5, y = (SupplyShelfBlock.BOARD[board] + 3) / 16;
        Direction right = f.getClockWise();                                                              // east, as it faces north
        Vec3 at = new Vec3(p.getX() + .5 + right.getStepX() * u + side.getStepX() * .4375, p.getY() + y, p.getZ() + .5 + right.getStepZ() * u + side.getStepZ() * .4375);
        return new BlockHitResult(at, side, p, false);
    }

    private static Stock shelf(ServerLevel L, BlockPos p, Direction f) {
        L.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        L.setBlock(p, SupplyShelfBlock.SHELF.defaultBlockState().setValue(SupplyShelfBlock.FACING, f), 3);
        return (Stock) L.getBlockEntity(p);
    }

    private static void taking(ServerLevel L, ServerPlayer p) {
        BlockPos at = new BlockPos(7, Y, 5);
        for (Direction f : Direction.Plane.HORIZONTAL) for (int i = 0; i < SupplyShelfBlock.PLACES; i++) {
            Stock b = shelf(L, at, f);
            BlockState s = L.getBlockState(at);
            int column = i % 4, row = i / 4 % 2, board = i / 8;
            check(SupplyShelfBlock.place(board, row, column) == i, "the places are numbered wrong");
            Goods g = Goods.values()[i % Goods.values().length];
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(g.item(false)));
            var aim = aim(at, f, board, row, column);
            // put it there, see that it is there and gone from the hand, then take it again
            s.useItemOn(p.getMainHandItem(), L, p, InteractionHand.MAIN_HAND, aim);
            check(b.goods[i] == g.code(false) && b.count() == 1 && p.getMainHandItem().isEmpty(), f + ": putting " + g + " in place " + i + " went wrong");
            s.useWithoutItem(L, p, aim);
            check(b.count() == 0 && p.getMainHandItem().is(g.item(false)) && p.getMainHandItem().getCount() == 1, f + ": taking " + g + " from place " + i + " went wrong");
            check(!s.useWithoutItem(L, p, aim).consumesAction(), "an empty shelf gave something");
        }
        Stock b = shelf(L, at, Direction.NORTH);                                                          // the one behind is reached once the front one is gone, and saved and loaded it's the same shelf
        b.goods[0] = Goods.SOUP.code(true); b.goods[4] = Goods.WATER.code(false); b.goods[13] = Goods.RAISINS.code(true); b.first = 3; b.since = 12345; b.junk = 2;
        var tag = b.saveCustomOnly(L.registryAccess());
        Stock c = new Stock(at, L.getBlockState(at));
        c.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, L.registryAccess(), tag));
        check(java.util.Arrays.equals(b.goods, c.goods) && c.first == 3 && c.since == 12345 && c.junk == 2, "a shelf isn't the same after saving");
        p.getInventory().clearContent();
        BlockState s = L.getBlockState(at);
        for (int k = 0; k < 2; k++) s.useWithoutItem(L, p, aim(at, Direction.NORTH, 0, 0, 0));
        check(p.getInventory().contains(new ItemStack(Goods.SOUP.item(true))) && p.getInventory().contains(new ItemStack(Goods.WATER.item(false))) && b.count() == 1, "the thing behind couldn't be reached");
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(net.minecraft.world.item.Items.STICK, 64));       // no room: it falls at their feet
        s.useWithoutItem(L, p, aim(at, Direction.NORTH, 1, 1, 1));
        check(b.count() == 0 && !L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(4)).isEmpty(), "with no room for it, it went nowhere");
        p.getInventory().clearContent();
        for (var e : L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(9))) e.discard();
    }

    private static void eating(ServerLevel L, ServerPlayer p) {
        for (Goods g : Goods.values()) if (g.own) for (boolean off : new boolean[]{false, true}) {
            p.removeAllEffects();
            p.getFoodData().setFoodLevel(5);
            ItemStack left = new ItemStack(g.item(off)).finishUsingItem(L, p);
            check(p.hasEffect(MobEffects.NAUSEA) == off && p.hasEffect(MobEffects.HUNGER) == off, g + (off ? " gone off does nothing" : " makes you sick"));
            check(g == Goods.WATER || g == Goods.FIZZ && off || p.getFoodData().getFoodLevel() > 5, g + " fills nobody");
            check(g.kind != Goods.Kind.CAN || left.is(net.lal.backrooms.camp.CampItems.EMPTY_CAN), g + " leaves " + left);
            check(Goods.codeOf(new ItemStack(g.item(off))) == g.code(off) && Goods.bad(g.code(off)) == off && Goods.of(g.code(off)) == g, g + "'s number is wrong");
        }
        p.removeAllEffects();
        p.getInventory().clearContent();
    }

    private static void filling(ServerLevel L, ServerPlayer p) {
        BlockPos at = new BlockPos(7, Y, 5);
        Stock b = shelf(L, at, Direction.NORTH);
        b.stock(99, true);
        int first = b.first, was = SupplyShelfBlock.PERIOD;
        BlockState s = L.getBlockState(at);
        for (int i = 0; i < SupplyShelfBlock.PLACES; i++) s.useWithoutItem(L, p, aim(at, Direction.NORTH, i / 8, i / 4 % 2, i % 4));
        for (int i = 0; i < SupplyShelfBlock.PLACES; i++) s.useWithoutItem(L, p, aim(at, Direction.NORTH, i / 8, i / 4 % 2, i % 4));
        check(b.count() == 0, "couldn't clear the shelf");
        long now = L.getGameTime();
        check(b.since == now, "it doesn't know when it was emptied");
        p.teleportTo(L, 500, Y, 500, Set.of(), 0, 0, false);
        b.since = now - was + 50;
        check(!b.refill(L) && b.count() == 0, "it filled up too soon");
        b.since = now - was * 2L - 10;
        p.teleportTo(L, 7.5, Y, 25, Set.of(), 0, 0, false);
        check(!b.refill(L) && b.count() == 0, "it filled up with somebody near");
        p.teleportTo(L, 500, Y, 500, Set.of(), 0, 0, false);
        check(b.refill(L) && b.count() == 2, "after six days with nobody near, " + b.count() + " things have turned up");
        check(!b.refill(L), "and more at once");
        b.since -= was * 100L;
        b.refill(L);
        check(b.count() == first, "it filled up to " + b.count() + ", and was built with " + first);
        p.teleportTo(L, 7.5, Y, 8, Set.of(), 0, 0, false);
        p.getInventory().clearContent();
        L.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        for (var e : L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(20))) e.discard();
    }

    // ------------------------------------------------------------------ to look at

    private static void show(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        var server = sp.getServer();
        server.runCommand("gamemode creative @a");
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            var d = net.lal.backrooms.level94.DecorBlock.FACING;
            Block[] t = {SupplyShelfBlock.PALLET, SupplyShelfBlock.BOXES, SupplyShelfBlock.FALLEN, SupplyShelfBlock.LADDER};
            for (int i = 0; i < 4; i++) L.setBlock(new BlockPos(2 + i * 2, Y, 8), t[i].defaultBlockState().setValue(d, Direction.NORTH), 2);
            for (int i = 0; i < 2; i++) L.setBlock(new BlockPos(10 + i * 2, Y, 8), BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(net.lal.backrooms.SupplyBoxBlock.FACING, Direction.NORTH).setValue(net.lal.backrooms.SupplyBoxBlock.OPEN, i == 1), 2);
            // everything sound on one pair of blocks, everything gone off on the next; then six as they're found
            for (int i = 0; i < 4; i++) {
                Stock b = shelf(L, new BlockPos(3 + i, Y, 1), Direction.SOUTH);
                int k = 0;
                for (Goods g : Goods.values()) { int n = k++; if (i > 1 && !g.own) continue; int at = i % 2 == 0 ? n : n - 7; if (at >= 0 && at < 8 && (i % 2 == 1 || n < 7)) b.goods[SupplyShelfBlock.place(at / 4 ^ 1, 0, 3 - at % 4)] = g.code(i > 1); }
                b.changedForTest();
            }
            for (int x = 8; x < 13; x++) for (int dy = 0; dy < 3; dy++) {
                BlockPos p = new BlockPos(x, Y + dy, 1);
                shelf(L, p, Direction.SOUTH).stock(x * 1234567 + dy * 7654321, (x + dy) % 2 == 0);
                if ((x + dy) % 4 == 1) L.setBlock(p, L.getBlockState(p).setValue(SupplyShelfBlock.BENT, true), 2);
                ((Stock) L.getBlockEntity(p)).changedForTest();
            }
        });
        ctx.waitTicks(20);
        sp.getConnection().waitForChunksRender();
        if (!ctx.computeOnClient(mc -> mc.gui.hud.isHidden())) ctx.getInput().pressKey(o -> o.keyToggleGui);
        double[][] cam = {{4.0, Y, 2.7, 180, 40}, {6.0, Y, 2.7, 180, 40}, {10.5, Y, 4.6, 180, 6}, {9.0, Y, 2.6, 160, 24}, {4.0, Y, 5.2, -20, 26}, {8.4, Y, 5.6, -20, 26}, {12.3, Y, 5.9, 10, 34}};
        for (int i = 0; i < cam.length; i++) shot(ctx, sp, false, cam[i], "supplies_" + i);
        // in the inventory
        ctx.getInput().pressKey(o -> o.keyToggleGui);
        server.runOnServer(s -> {
            var inv = s.getPlayerList().getPlayers().getFirst().getInventory();
            inv.clearContent();
            int k = 0;
            for (Goods g : Goods.values()) if (g.own) { inv.setItem(k, new ItemStack(g.item(false))); inv.setItem(10 + k++, new ItemStack(g.item(true))); }
            int j = 22;
            for (Block b : SupplyShelfBlock.ALL) inv.setItem(j++, new ItemStack(b));
            inv.setItem(j, new ItemStack(BackroomsMod.SUPPLY_BOX));
        });
        server.runCommand("gamemode survival @a");
        ctx.waitTicks(120);
        ctx.getInput().pressKey(o -> o.keyInventory);
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of("supplies_items").withSize(1400, 860).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
        ctx.setScreen(() -> null);
        server.runCommand("gamemode creative @a");
        ctx.waitTicks(10);
        shot(ctx, sp, false, new double[]{10.5, Y, 3.4, 180, 10}, "supplies_held");
        ctx.getInput().pressKey(o -> o.keyToggleGui);
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, boolean level0, double[] c, String name) {
        sp.getServer().runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(level0 ? s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0) : s.overworld(), c[0], c[1], c[2], Set.of(), (float) c[3], (float) c[4], false);
        });
        ctx.waitTicks(level0 ? 30 : 8);
        sp.getConnection().waitForChunksRender();
        ctx.waitTicks(4);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1400, 860).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
    }

    /** One of each, as Level 0 builds them. */
    private static void built(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        for (int go = 0; go < 2; go++) {
            boolean big = go == 0;
            int tile = BackroomsGenerator.TILE, tx = 40 + go * 8, tz = 40;
            Stockroom.force = big;
            double[][] cams = sp.getServer().computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (int k = 0; k < 24; k++) {
                    var out = BackroomsGenerator.generateFloor(L, tx, tz + k * 3, 0, 64, null, RandomSource.create(5 + k));
                    if (out == null) continue;
                    int food = 0, n = 0;
                    BlockPos first = null;
                    for (int[] e : out.extras) if (e[3] == BackroomsGenerator.K_SUPPLY && e[6] < 2 && e[1] == (big ? 3 : 1)) {
                        BlockPos p = out.origin.offset(e[0], out.fy(e[0], e[2]) + e[1], e[2]);
                        check(L.getBlockEntity(p) instanceof Stock, "no shelf where one was planned");
                        n++;
                        food += ((Stock) L.getBlockEntity(p)).count();
                        if (first == null) first = p.below(e[1] - 1);
                    }
                    if (n < (big ? 40 : 4)) continue;
                    System.out.println("[shelf] " + (big ? "big" : "small") + " stockroom at " + first + ": " + n + " bays, " + food + " things on one board pair of each");
                    check(food > 0, "nothing on any of them");
                    int y = first.getY();
                    if (big) return new double[][]{{first.getX() - .8, y, first.getZ() + 2.0, -90, 4}, {first.getX() + 4, y, first.getZ() + 2.4, -120, 6}, {first.getX() - 1.2, y, first.getZ() + 2.5, -62, 0}, {first.getX() + 6, y, first.getZ() + 5.4, -70, 12}, {first.getX() + 8, y, first.getZ() + 2.0, 90, 4}, {first.getX() + 3, y, first.getZ() - .8, -100, 14}};
                    return new double[][]{{first.getX() + 1.5, y, first.getZ() + 2.3, 160, 18}, {first.getX() + 3.0, y, first.getZ() + 1.9, 120, 14}};
                }
                return null;
            });
            check(cams != null, "no " + (big ? "big" : "small") + " stockroom built");
            for (int i = 0; i < cams.length; i++) shot(ctx, sp, true, cams[i], (big ? "stockroom_" : "storage_") + i);
        }
        Stockroom.force = false;
    }
}
