package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The secret ways: the military bunker under every base (reached from the utility tunnel through a locked iron door that only the Base Locker
 * Key opens, or by a locked hatch and ladder from the barracks), and the hidden entrance in every estate (a garden shed whose floor hatch is
 * covered by a carpet, with a ladder down to a passage into the utility tunnel). Built in world coordinates after the cell's tunnels.
 */
final class Secret {
    private Secret() {}

    private static final int FL = Tunnels.FL, G = Suburb.GROUND;

    private static void set(ServerLevel L, int x, int y, int z, Block b) {
        L.setBlock(new BlockPos(x, y, z), b.defaultBlockState(), 2);
    }

    private static void set(ServerLevel L, int x, int y, int z, BlockState s) {
        L.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private static void fill(ServerLevel L, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) set(L, x, y, z, b);
    }

    /** A 1 x 2 passage along x at (z) from x1 to x2, walled and floored, lit now and then. */
    private static void passage(ServerLevel L, int x1, int x2, int z) {
        fill(L, x1, FL, z - 1, x2, FL + 3, z + 1, ClockBlocks.TUNNEL_WALL);
        fill(L, x1, FL + 1, z, x2, FL + 2, z, Blocks.AIR);
        fill(L, x1, FL, z, x2, FL, z, ClockBlocks.TUNNEL_FLOOR);
        for (int x = x1 + 2; x <= x2; x += 4) set(L, x, FL + 3, z, ClockBlocks.TUNNEL_LIGHT);
    }

    static void base(ServerLevel L, int x0, int z0) {
        int zc = z0 + 21;
        // the bunker: 9 x 9 inside, 3 high
        fill(L, x0 + 11, FL, z0 + 16, x0 + 21, FL + 4, z0 + 26, ClockBlocks.TUNNEL_WALL);
        fill(L, x0 + 12, FL + 1, z0 + 17, x0 + 20, FL + 3, z0 + 25, Blocks.AIR);
        fill(L, x0 + 12, FL, z0 + 17, x0 + 20, FL, z0 + 25, ClockBlocks.TUNNEL_FLOOR);
        for (int x = x0 + 13; x <= x0 + 19; x += 3) for (int z = z0 + 18; z <= z0 + 24; z += 3) set(L, x, FL + 3, z, ClockBlocks.TUNNEL_LIGHT);
        for (int x = x0 + 12; x <= x0 + 20; x++) { set(L, x, FL + 1, z0 + 25, Blocks.IRON_BLOCK); set(L, x, FL + 2, z0 + 25, Blocks.BARREL); }          // an armoury wall
        set(L, x0 + 12, FL + 1, z0 + 24, Blocks.CHEST); set(L, x0 + 13, FL + 1, z0 + 24, Blocks.CHEST); set(L, x0 + 20, FL + 1, z0 + 24, Blocks.ANVIL);
        fill(L, x0 + 15, FL + 1, z0 + 20, x0 + 17, FL + 1, z0 + 21, Blocks.SMOOTH_STONE_SLAB);                                                            // a briefing table
        set(L, x0 + 16, FL + 2, z0 + 20, Blocks.LECTERN);
        // the way in from the utility tunnel: its wall opened, a passage, and a locked iron door
        set(L, x0 + 2, FL + 1, zc, Blocks.AIR); set(L, x0 + 2, FL + 2, zc, Blocks.AIR);
        passage(L, x0 + 3, x0 + 10, zc);
        set(L, x0 + 11, FL + 1, zc, Blocks.AIR); set(L, x0 + 11, FL + 2, zc, Blocks.AIR);
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        set(L, x0 + 4, FL + 1, zc, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(L, x0 + 4, FL + 2, zc, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(L, x0 + 3, FL + 2, zc - 1, ClockBlocks.tunnel("wall_warning"));
        SuburbData.get(L).addPoint("milock", new BlockPos(x0 + 4, FL + 1, zc));
        // the hatch and ladder up to the barracks floor
        int hx = x0 + 17, hz = z0 + 17;
        for (int y = FL + 1; y < G; y++) { set(L, hx, y, hz, Blocks.AIR); set(L, hx, y, hz - 1, ClockBlocks.TUNNEL_WALL); }
        for (int y = FL + 1; y < G; y++) set(L, hx, y, hz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        set(L, hx, G, hz, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        SuburbData.get(L).addPoint("milock", new BlockPos(hx, G, hz));
    }

    static void estate(ServerLevel L, int x0, int z0) {
        int sx = x0 + 10, sz = z0 + 38;
        // the shed
        fill(L, sx - 2, G + 1, sz - 2, sx + 2, G + 4, sz + 2, Blocks.SPRUCE_PLANKS);
        fill(L, sx - 1, G + 1, sz - 1, sx + 1, G + 3, sz + 1, Blocks.AIR);
        fill(L, sx - 2, G, sz - 2, sx + 2, G, sz + 2, Blocks.SPRUCE_PLANKS);
        set(L, sx, G + 1, sz - 2, Blocks.AIR); set(L, sx, G + 2, sz - 2, Blocks.AIR);
        BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(L, sx, G + 1, sz - 2, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(L, sx, G + 2, sz - 2, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(L, sx - 1, G + 2, sz + 2, Blocks.GLASS);
        set(L, sx + 1, G + 1, sz, Blocks.BARREL); set(L, sx - 1, G + 1, sz + 1, Blocks.CHEST);                                                           // garden things
        // the hidden hatch under a carpet, with a ladder down
        set(L, sx, G, sz, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        set(L, sx, G + 1, sz, Blocks.CARPET.pick(DyeColor.RED));
        for (int y = FL + 1; y < G; y++) { set(L, sx, y, sz, Blocks.AIR); set(L, sx, y, sz + 1, ClockBlocks.TUNNEL_WALL); }
        for (int y = FL + 1; y < G; y++) set(L, sx, y, sz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        // the passage west into the utility tunnel
        set(L, x0 + 2, FL + 1, sz, Blocks.AIR); set(L, x0 + 2, FL + 2, sz, Blocks.AIR);
        passage(L, x0 + 3, sx - 1, sz);
        set(L, sx, FL + 1, sz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        SuburbData.get(L).addPoint("hidden", new BlockPos(sx, G + 1, sz));
    }
}
