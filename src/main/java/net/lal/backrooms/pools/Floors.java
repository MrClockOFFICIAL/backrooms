package net.lal.backrooms.pools;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Poolrooms' six floors [BRIEF 23 Dec; ANSWER 23 Dec: 32 blocks apart]: which there are, where, and what each is like. Each floor is a {@link PoolBuilder} of its own, with its own
 * seed: the same generator as the main floor's maze, moved up or down by whole multiples of 32 blocks. Everything a floor builds is written as if its deck were at the main floor's height.
 *
 * <p>A floor owns the 32 blocks from 16 under its deck to 15 over it, and nothing else ever builds there. Its pools' bottoms are never lower than {@link #DEEPEST}, and its ceilings
 * never higher than {@link #HIGHEST}: so there are always at least three solid blocks between any pool and the room under it, wherever either of them is. Only what is planned for the
 * whole stack at once ({@link Stack}) goes from one floor's band into the next.
 */
public final class Floors {
    private Floors() {}

    public static final int GAP = 32;
    /** Over the deck's walking height: the lowest a pool's bottom block may be, and the highest a ceiling block. The top floor may go higher, the bottom one deeper. */
    static final int DEEPEST = -13, HIGHEST = 15;

    public enum Kind {
        ROOF("the Roof Pools", 0f), UPPER("the Upper Pools", 0f), MAIN("the Main Pools", 0f), LOWER("the Lower Pools", 0.15f), UNDERCROFT("the Undercroft", 0.45f), DEEP("the Deep", 0.55f);

        public final String title;
        /** How dark it is there, past what the lamps do (see PoolClient.dark). */
        public final float dark;

        Kind(String title, float dark) {
            this.title = title;
            this.dark = dark;
        }
    }

    private static final Kind[][] STACKS = {
            {Kind.ROOF, Kind.MAIN, Kind.LOWER, Kind.DEEP},
            {Kind.ROOF, Kind.UPPER, Kind.MAIN, Kind.LOWER, Kind.DEEP},
            Kind.values(),
            {Kind.ROOF, Kind.UPPER, Kind.MAIN, Kind.LOWER, Kind.LOWER, Kind.UNDERCROFT, Kind.DEEP},
            {Kind.ROOF, Kind.UPPER, Kind.MAIN, Kind.LOWER, Kind.LOWER, Kind.UNDERCROFT, Kind.UNDERCROFT, Kind.DEEP}};

    /** The floors of a world with this many (4 to 8), from the top down. */
    public static Kind[] stack(int count) {
        return STACKS[Math.clamp(count, 4, 8) - 4];
    }

    static int main(int count) {
        return List.of(stack(count)).indexOf(Kind.MAIN);
    }

    /** How far floor {@code f} is over the main one, in blocks. */
    static int rise(int count, int f) {
        return (main(count) - f) * GAP;
    }

    /** The walking height of a floor. */
    public static int walk(int count, int f) {
        return PoolBuilder.WALK[PoolBuilder.MAIN] + rise(count, f);
    }

    /** Which floor a height is on. */
    public static int at(int count, double y) {
        return Math.clamp(main(count) - Math.floorDiv((int) Math.floor(y) - PoolBuilder.WALK[PoolBuilder.MAIN] + 16, GAP), 0, stack(count).length - 1);
    }

    // ------------------------------------------------------------------ what a floor is like

    /** How much likelier each zone kind is on each floor than on the old main floor, in the order of the zone numbers: hall, flood, court, tunnel, vault, terrace, mint, light, narrow, channels,
     *  dark, infinity, corridor, basins, forest, lap, drained, lane, children, wave, bath [DEFAULT]. */
    private static final double[][] ZONES = {
            {1.2, .4, .8, .2, .4, 1, 1, 2.5, .3, .2, 1, 12, .3, .6, 1.5, 1, .2, 0, .6, 1, .6},
            {1.2, .6, 1.2, .5, .8, 1.8, 1.6, 1.5, .6, .4, 1, 2, .6, .8, 1, 2.2, .3, .6, 1, 1.6, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {.6, 1, .8, 1.4, 1.6, .5, .4, 0, 2, 1, 1, 0, 2.2, 1, .8, .3, 3, 1.4, 0, 0, 1},
            {.3, 2.4, .3, 1.8, .9, 0, 0, 0, 2, 2.6, 1, 0, 1, 1, 1.2, 0, 0, 1, 0, 0, .3},
            {.4, 1.6, .2, 2, .8, 0, 0, 0, 1.2, 1.4, 1, 0, .4, 1.6, 2, 0, 0, .8, 0, 0, .3}};

    static double zone(Kind k, int zone) {
        return k == null ? 1 : ZONES[k.ordinal()][zone];
    }

    /** How often a floor has great pool halls and open regions, next to the main floor [ANSWER 23 Dec: "More up, fewer down"], and how much of its ground may be passages [DEFAULT]. */
    static final double[] LARGE = {1, 1, 1, 0.5, 0.25, 0.25}, HALLS = {0.26, 0.28, 0.30, 0.40, 0.36, 0.34};

    /** Which floor a one-of-a-kind area of the maze belongs to [DEFAULT, see the plan]; null: any of the top four. */
    static Kind home(PoolMaze.Kind k) {
        return switch (k) {
            case CISTERN, MIRROR_POOL, TUBE_MAZE, DIVING_BELL, DRAIN_CHAPEL -> Kind.DEEP;
            case PUMP_HEART, OVERFLOW, FLOODED_STAIR -> Kind.UNDERCROFT;
            case LOCKER_LABYRINTH, SHOWER_HALL, STEAM, TILE_STORE, ENDLESS_BENCH -> Kind.LOWER;
            case NURSERY, LOST_PROPERTY, GUARD_OFFICE, ROPE_ROOM -> Kind.MAIN;
            case VIEWING_GALLERY, CLOCK_ROOM, QUIET_ROOM -> Kind.UPPER;
            default -> null;
        };
    }

    /** How many of a floor's lamps still work: by patches of 8 x 8 blocks. */
    static final double[] LAMPS = {1, 1, 1, 0.75, 0.40, 0.18};

    // ------------------------------------------------------------------ what a floor is made of

    private static final Map<Kind, Map<Block, Block>> SKINS = new HashMap<>();

    private static void swap(Map<Block, Block> m, Block from, Block to) {
        m.put(from, to);
        for (Block[] p : new Block[][]{{PoolStyle.stairs(from), FloorBlocks.stairs(to)}, {PoolStyle.slab(from), FloorBlocks.slab(to)}}) if (p[0] != null) m.put(p[0], p[1]);
        for (ArchBlock.Shape s : ArchBlock.Shape.values()) {
            Block a = BackroomsMod.arch(from, s), b = BackroomsMod.arch(to, s);
            if (a != null && b != null) m.put(a, b);
        }
    }

    private static Map<Block, Block> skin(Kind k) {
        return SKINS.computeIfAbsent(k, q -> {
            Map<Block, Block> m = new HashMap<>();
            Block to = switch (q) {
                case LOWER -> FloorBlocks.PLASTER;
                case UNDERCROFT -> FloorBlocks.TEAL;
                case DEEP -> FloorBlocks.DEEP;
                default -> null;
            };
            if (to == null) return m;
            swap(m, PoolStyle.TILE, to);
            swap(m, PoolStyle.POOL_FLOOR, q == Kind.LOWER ? FloorBlocks.MOSAIC : to);
            swap(m, PoolStyle.COPING, q == Kind.LOWER ? FloorBlocks.MOSAIC : q == Kind.DEEP ? FloorBlocks.TEAL : PoolStyle.GREY);
            m.put(PoolStyle.LIPPED_STAIRS, FloorBlocks.stairs(q == Kind.LOWER ? FloorBlocks.MOSAIC : to));
            if (q == Kind.LOWER) return m;
            for (Block b : new Block[]{PoolStyle.CREAM, PoolStyle.MINT, PoolStyle.GREY, PoolStyle.LARGE, PoolStyle.STAINED, PoolStyle.CRACKED}) if (q == Kind.DEEP || b != PoolStyle.GREY) swap(m, b, to);
            for (Block b : new Block[]{BackroomsMod.POOL_TILE, BackroomsMod.DARK_POOL_TILE}) if (q == Kind.DEEP || b == BackroomsMod.POOL_TILE) {
                m.put(b, to);
                for (ArchBlock.Shape s : ArchBlock.Shape.values()) m.put(BackroomsMod.arch(b, s), BackroomsMod.arch(to, s));
            }
            m.put(BackroomsMod.POOL_TILE_STAIRS, FloorBlocks.stairs(to));
            return m;
        });
    }

    /** What a block of the main floor's palette is on this floor. */
    static BlockState skin(Kind k, BlockState s) {
        Block to = skin(k).get(s.getBlock());
        return to == null ? s : to.withPropertiesOf(s);
    }

    /** What a floor's ceiling is where a lamp there no longer works, or null if this is not a lamp. */
    static boolean lamp(BlockState s) {
        return s.getBlock() instanceof PoolStyle.Sky || s.is(BackroomsMod.POOL_LIGHT) || s.is(BackroomsMod.POOL_GLOW) || s.is(PoolBlocks.TILE_GLOW);
    }
}
