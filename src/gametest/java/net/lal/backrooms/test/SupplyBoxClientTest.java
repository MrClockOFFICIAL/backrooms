package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.SupplyBoxBlock;
import net.lal.backrooms.SupplyBoxBlock.Size;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The supply boxes in every size: each fills the blocks it should, opens as one from any of them, goes as one, and only takes the place of an ordinary box where it fits. */
public class SupplyBoxClientTest implements FabricClientGameTest {
    private static final int Y = Level0LookClientTest.Y;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("time set 18000");
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> { ServerLevel L = s.overworld(); works(L, s.getPlayerList().getPlayers().getFirst()); fits(L); real(L); show(L); });
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            ctx.waitTicks(80);
            Level0LookClientTest.shot(ctx, sp, 6.5, 5.6, 180, 14, "boxes_0");
            Level0LookClientTest.shot(ctx, sp, 13.0, 5.6, 180, 14, "boxes_1");
            Level0LookClientTest.shot(ctx, sp, 9.5, 5.8, 0, 14, "boxes_2");
            Level0LookClientTest.shot(ctx, sp, 4.2, 3.6, 215, 26, "boxes_3");
            Level0LookClientTest.shot(ctx, sp, 15.6, 7.6, -35, 24, "boxes_4");
            System.out.println("[box] done");
        } finally {
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** One of each, shut along the north wall and open along the south. */
    private static void show(ServerLevel L) {
        Level0LookClientTest.room(L, 0, 0, 20, 12, 0);
        int x = 2;
        for (Size s : Size.values()) {
            SupplyBoxBlock.of(s).put(L, new BlockPos(x + s.wide - 1, Y, 1), Direction.SOUTH, 2);
            BlockPos b = new BlockPos(x, Y, 10);
            SupplyBoxBlock.of(s).put(L, b, Direction.NORTH, 2);
            for (BlockPos p : BlockPos.betweenClosed(b, b.offset(1, 1, 0))) if (L.getBlockState(p).is(SupplyBoxBlock.of(s))) L.setBlock(p, L.getBlockState(p).setValue(SupplyBoxBlock.OPEN, true), 2 | Block.UPDATE_KNOWN_SHAPE);
            x += s.wide + 1;
        }
    }

    private static int count(ServerLevel L, BlockPos c, Block b, boolean open) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-3, 0, -3), c.offset(3, 3, 3))) { var s = L.getBlockState(p); if (s.is(b) && s.getValue(SupplyBoxBlock.OPEN) == open) n++; }
        return n;
    }

    private static void works(ServerLevel L, net.minecraft.server.level.ServerPlayer who) {
        BlockPos c = new BlockPos(60, Y, 60);
        for (Size s : Size.values()) for (Direction f : Direction.Plane.HORIZONTAL) {
            SupplyBoxBlock b = SupplyBoxBlock.of(s);
            check(b.size == s, s + " is mixed up with " + b.size);
            int cells = s.wide * s.high;
            var places = new ArrayList<BlockPos>();
            for (int j = 0; j < s.high; j++) for (int i = 0; i < s.wide; i++) places.add(c.relative(f.getClockWise(), i).above(j));
            for (BlockPos p : places) {                                                                  // from each of its blocks
                b.put(L, c, f, 3);
                check(count(L, c, b, false) == cells, s + " fills " + count(L, c, b, false) + " blocks, not " + cells);
                AABB whole = null;
                for (BlockPos q : places) {
                    AABB a = L.getBlockState(q).getShape(L, q).bounds().move(q);
                    check(whole == null || Math.abs(whole.minX - a.minX) + Math.abs(whole.maxY - a.maxY) + Math.abs(whole.maxZ - a.maxZ) < 1e-6, s + " isn't in one place as seen from its blocks");
                    whole = a;
                    check(a.intersects(new AABB(q).deflate(.05)), s + " facing " + f + " doesn't reach the block it fills");
                }
                var hit = new BlockHitResult(Vec3.atCenterOf(p), f, p, false);
                L.getBlockState(p).useWithoutItem(L, who, hit);
                check(count(L, c, b, true) == cells, s + " didn't open as one");
                var things = L.getEntitiesOfClass(ItemEntity.class, new AABB(c).inflate(4));
                check(!things.isEmpty(), s + " had nothing in it");
                things.forEach(ItemEntity::discard);
                L.getBlockState(p).useWithoutItem(L, who, hit);
                check(L.getEntitiesOfClass(ItemEntity.class, new AABB(c).inflate(4)).isEmpty(), s + " could be opened twice");
                L.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                check(count(L, c, b, true) == 0, "part of " + s + " was left behind");
            }
        }
        RandomSource r = RandomSource.create(5);
        for (Size s : Size.values()) {
            int n = 0;
            for (int i = 0; i < 4000; i++) n += SupplyBoxBlock.roll(r, false, s).size();
            System.out.printf("[box] %s: %.2f kinds of thing in it%n", s, n / 4000.);
        }
    }

    /** Against a wall with room beside it, in a corner, under a low ceiling and in a doorway. */
    private static void fits(ServerLevel L) {
        var seen = new EnumMap<Size, Integer>(Size.class);
        for (int i = 0; i < 400; i++) {
            Level0LookClientTest.room(L, 40, 80, 9, 7, 0);
            BlockPos p = new BlockPos(41 + i % 7, Y, i % 2 == 0 ? 81 : 85);
            boolean low = i % 5 == 0;
            if (low) for (int x = 41; x < 48; x++) for (int z = 81; z < 86; z++) L.setBlock(new BlockPos(x, Y + 1, z), BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState(), 2);
            L.setBlock(p, BackroomsMod.SUPPLY_BOX.defaultBlockState(), 2);
            SupplyBoxBlock.vary(L, p, i * 31L, b -> true, 2);
            Size s = ((SupplyBoxBlock) L.getBlockState(p).getBlock()).size;
            seen.merge(s, 1, Integer::sum);
            check(!low || s.high == 1, s + " went through a low ceiling");
            int cells = 0, walls = 0;
            for (BlockPos q : BlockPos.betweenClosed(40, Y, 80, 48, Y + 3, 86)) { if (SupplyBoxBlock.is(L.getBlockState(q))) cells++; }
            for (int x = 40; x < 49; x++) for (int z = 80; z < 87; z++) if (L.getBlockState(new BlockPos(x, Y, z)).isSolidRender()) walls++;
            check(cells == s.wide * s.high && walls == 28, s + " broke the room it is in: " + cells + ", " + walls);
        }
        System.out.println("[box] four hundred in a room: " + seen);
        for (Size s : Size.values()) check(seen.getOrDefault(s, 0) > 8, "hardly any " + s + ": " + seen);
    }

    /** Real sections of Level 0: no box is broken, and all sizes turn up. */
    private static void real(ServerLevel over) {
        ServerLevel L = over.getServer().getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
        var seen = new EnumMap<Size, Integer>(Size.class);
        int tile = net.lal.backrooms.BackroomsGenerator.TILE;
        net.lal.backrooms.level0.Stockroom.force = true;
        try {
            for (int k = 0; k < 14; k++) {
                int tx = 300 + k * 3, tz = 70;
                net.lal.backrooms.BackroomsGenerator.generateFloor(L, tx, tz, 0, 64, null, RandomSource.create(7000 + k));
                for (BlockPos p : BlockPos.betweenClosed(tx * tile, 63, tz * tile, tx * tile + tile, 72, tz * tile + tile)) {
                    var s = L.getBlockState(p);
                    if (!(s.getBlock() instanceof SupplyBoxBlock b)) continue;
                    if (s.hasProperty(SupplyBoxBlock.Big.PART)) {
                        if (s.getValue(SupplyBoxBlock.Big.PART) != 0) continue;
                        for (int j = 0; j < b.size.high; j++) for (int i = 0; i < b.size.wide; i++)
                            check(L.getBlockState(p.relative(s.getValue(SupplyBoxBlock.FACING).getClockWise(), i).above(j)).is(b), "a " + b.size + " box at " + p + " has lost a block");
                    }
                    seen.merge(b.size, 1, Integer::sum);
                }
            }
        } finally { net.lal.backrooms.level0.Stockroom.force = false; }
        System.out.println("[box] in 14 real sections: " + seen);
        check(seen.size() >= 5, "too few sizes in Level 0: " + seen);
    }

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
}
