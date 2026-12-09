package net.lal.backrooms.lattice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Lattice: a bright white-and-gray void with no ground, filled with a cubic lattice of square beams (12 x 12 blocks across,
 * every 48 blocks along each axis) in black, white and gray, huge open cells between them, here and there a panel of slats.
 * You walk on the beams. There is no way out for an ordinary survival player; creative players and operators can leave.
 * Built a chunk at a time round whoever is in it ({@link #build}). Falling off the bottom lands you back near the top.
 * See docs/plans/the-lattice.md.
 */
public final class Lattice {
    private Lattice() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lattice"));
    public static final int PERIOD = 48, THICK = 12, VIEW = 5;
    /** The Lattice runs from the void at the bottom of the world to the build limit ([ANSWER 9 Dec: "Tall: -64 to 1024"]); it used to be 0 to 192 (chunks built before 1.1.1 are extended when next visited). */
    public static final int MIN_Y = -64, MAX_Y = 1024, OLD_MAX_Y = 192;
    /** Odds, per Dreamworld section (32 x 32), that the black block floats in it ([ANSWER 8 Dec]: 1 in 20000). */
    public static final int CORE_ODDS = 20000;
    public static volatile boolean pauseBuilding;
    /** Test hook: how many chunks have been built since the world started. */
    public static int chunksBuilt;
    private static final Map<UUID, Long> NEXT_WRAP = new HashMap<>();

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Lattice::tick);
        LatticeRoute.init();
        LatticeCore.init();
    }

    public static void clear() {
        NEXT_WRAP.clear();
        LatticeRoute.clear();
    }

    /** Operators and creative players can leave; everyone else is held. */
    public static boolean trapped(net.minecraft.world.entity.player.Player p) {
        if (p.isCreative() || p.isSpectator()) return false;
        MinecraftServer s = p.level().getServer();
        return !(p instanceof ServerPlayer sp) || s == null || !s.getPlayerList().isOp(sp.nameAndId());
    }

    // ------------------------------------------------------------------ the shape

    /** What fills the block (x, y, z): null is air. */
    public static Block blockAt(int x, int y, int z) {
        int lx = Math.floorMod(x, PERIOD), ly = Math.floorMod(y, PERIOD), lz = Math.floorMod(z, PERIOD);
        boolean ax = lx < THICK, ay = ly < THICK, az = lz < THICK;
        int n = (ax ? 1 : 0) + (ay ? 1 : 0) + (az ? 1 : 0);
        int cx = Math.floorDiv(x, PERIOD), cy = Math.floorDiv(y, PERIOD), cz = Math.floorDiv(z, PERIOD);
        if (n >= 2) {
            int axis = n == 3 ? 3 : !ax ? 0 : !ay ? 1 : 2;                  // along which axis this stretch of beam runs
            int h = (int) Math.floorMod((cx * 73856093L) ^ (cy * 19349663L) ^ (cz * 83492791L) ^ (axis * 2654435761L), 3L);
            if (n == 3) return LatticeBlocks.GRAY;                          // the joints
            return h == 0 ? LatticeBlocks.BLACK : h == 1 ? LatticeBlocks.WHITE : LatticeBlocks.GRAY;
        }
        // a slatted panel across some cells' faces: one block thick, a gap between every pair of slats
        int ph = (int) Math.floorMod((cx * 31L) ^ (cy * 17L) ^ (cz * 47L) ^ 0x5bd1e995L, 11L);
        if (ph == 0 && lx == 24 && !ay && !az && (lz % 3) != 2) return LatticeBlocks.SLAT;
        if (ph == 1 && lz == 24 && !ay && !ax && (ly % 3) != 2) return LatticeBlocks.SLAT;
        if (ph == 2 && ly == 24 && !ax && !az && (lx % 3) != 2) return LatticeBlocks.SLAT;
        // a numbered plate on the end of the odd beam
        return null;
    }

    private static boolean built(ServerLevel L, int cx, int cz) {
        return L.getBlockState(new BlockPos(cx * 16, 0, cz * 16)).getBlock() != net.minecraft.world.level.block.Blocks.AIR;     // the marker set when a chunk is built
    }

    /** Whether the column has its full height (a marker at the very top, set when it was built or extended). */
    private static boolean extended(ServerLevel L, int cx, int cz) {
        return L.getBlockState(new BlockPos(cx * 16, MAX_Y - 1, cz * 16)).getBlock() == LatticeBlocks.GRAY;
    }

    /** A column built before 1.1.1 only reached 0 to 192: fills in the rest, below and above, without touching what is there (the den). */
    private static void extend(ServerLevel L, int cx, int cz) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx * 16; x < cx * 16 + 16; x++)
            for (int z = cz * 16; z < cz * 16 + 16; z++)
                for (int y = MIN_Y; y < MAX_Y; y++) {
                    if (y >= 0 && y < OLD_MAX_Y) { y = OLD_MAX_Y - 1; continue; }
                    Block b = blockAt(x, y, z);
                    if (b == null) continue;
                    p.set(x, y, z);
                    if (L.getBlockState(p).isAir()) L.setBlock(p, b.defaultBlockState(), 2 | 16);
                }
        L.setBlock(new BlockPos(cx * 16, MAX_Y - 1, cz * 16), LatticeBlocks.GRAY.defaultBlockState(), 2 | 16);
    }

    /** Builds one 16 x 16 column of chunk (cx, cz), the full height. */
    public static void build(ServerLevel L, int cx, int cz) {
        L.getChunk(cx, cz);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx * 16; x < cx * 16 + 16; x++)
            for (int z = cz * 16; z < cz * 16 + 16; z++)
                for (int y = MIN_Y; y < MAX_Y; y++) {
                    Block b = blockAt(x, y, z);
                    if (b == null) continue;
                    p.set(x, y, z);
                    L.setBlock(p, b.defaultBlockState(), 2 | 16);
                }
        OosnaDen.decorate(L, cx, cz);
        L.setBlock(new BlockPos(cx * 16, 0, cz * 16), LatticeBlocks.GRAY.defaultBlockState(), 2 | 16);      // the marker
        L.setBlock(new BlockPos(cx * 16, MAX_Y - 1, cz * 16), LatticeBlocks.GRAY.defaultBlockState(), 2 | 16);      // and the full-height marker
        // a numbered plate on the top of a beam, now and then
        long h = net.lal.backrooms.collective.CollectiveBuilder.hash(L.getSeed(), cx, cz, 9090);
        if (Math.floorMod(h, 6L) == 0) {
            int px = cx * 16 + 4 + (int) Math.floorMod(h >> 8, 8L), py = PERIOD * (1 + (int) Math.floorMod(h >> 16, 3L)) + THICK, pz = PERIOD * Math.floorDiv(cz * 16 + 8, PERIOD) + 6;
            if (blockAt(px, py - 1, pz) != null && blockAt(px, py, pz) == null) {
                L.setBlock(new BlockPos(px, py, pz), LatticeBlocks.PLATE.defaultBlockState().setValue(LatticeBlocks.PlateBlock.NUMBER, (int) Math.floorMod(h >> 24, 10L)), 2 | 16);
            }
        }
        // and, a little more rarely, a loose sheet: one of the Lattice's papers
        long hp = net.lal.backrooms.collective.CollectiveBuilder.hash(L.getSeed(), cx, cz, 9191);
        if (Math.floorMod(hp, 9L) == 0) {
            int px = cx * 16 + 3 + (int) Math.floorMod(hp >> 8, 10L), py = PERIOD * (1 + (int) Math.floorMod(hp >> 16, 3L)) + THICK, pz = PERIOD * Math.floorDiv(cz * 16 + 8, PERIOD) + 3 + (int) Math.floorMod(hp >> 24, 6L);
            if (blockAt(px, py - 1, pz) != null && blockAt(px, py, pz) == null && L.getBlockState(new BlockPos(px, py, pz)).isAir())
                L.setBlock(new BlockPos(px, py, pz), LatticeBlocks.PAPER.defaultBlockState(), 2 | 16);
        }
        chunksBuilt++;
    }

    public static void ensureAround(ServerLevel L, double x, double z, int r) {
        int cx = Math.floorDiv((int) Math.floor(x), 16), cz = Math.floorDiv((int) Math.floor(z), 16);
        for (int i = cx - r; i <= cx + r; i++) for (int j = cz - r; j <= cz + r; j++) if (!built(L, i, j)) build(L, i, j); else if (!extended(L, i, j)) extend(L, i, j);
    }

    // ------------------------------------------------------------------ in and out

    /** Puts a player on a beam in the Lattice (building round it first). */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        double x = 24.5, z = 6.5, y = PERIOD * 2 + THICK;
        ensureAround(L, x, z, 2);
        BackroomsDims.noteEntry(p);
        BackroomsDims.send(p, L, x, y, z, 0);
        LatticeRoute.entered(p);
        return true;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        int built = 0;
        for (ServerPlayer p : new java.util.ArrayList<>(L.players())) {
            if (p.getY() < MIN_Y + 2 && now >= NEXT_WRAP.getOrDefault(p.getUUID(), 0L)) {     // off the bottom: back in at the top
                NEXT_WRAP.put(p.getUUID(), now + 20);
                p.teleportTo(L, p.getX(), MAX_Y - 4, p.getZ(), java.util.Set.of(), p.getYRot(), p.getXRot(), true);
                p.fallDistance = 0;
            }
            if (pauseBuilding || now % 2 != 0) continue;
            int cx = Math.floorDiv((int) Math.floor(p.getX()), 16), cz = Math.floorDiv((int) Math.floor(p.getZ()), 16);
            outer:
            for (int r = 0; r <= VIEW && built < 1; r++)
                for (int i = cx - r; i <= cx + r; i++)
                    for (int j = cz - r; j <= cz + r; j++)
                        if ((Math.abs(i - cx) == r || Math.abs(j - cz) == r) && (!built(L, i, j) || !extended(L, i, j))) {
                            if (!built(L, i, j)) build(L, i, j); else extend(L, i, j);
                            built++;
                            break outer;
                        }
        }
    }
}
