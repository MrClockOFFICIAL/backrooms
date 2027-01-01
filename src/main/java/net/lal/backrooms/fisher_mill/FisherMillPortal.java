package net.lal.backrooms.fisher_mill;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Fisher Mill is a dimension of its own: each mill stands in its own square of it, far apart,
 * and the way in is a wall that has been torn open ({@link TornWay}), or in older ground a crawl hole knocked through one (or wherever the
 * Fisher Mill Generator was used). Crawl through it and you come out of the hole at the bottom of
 * the mill's wall; crawl back through that one and you're back where you were.
 *
 * <p>The pairs of holes are saved with the world (in the overworld's data), one entry per mill:
 * the outer hole's dimension, position and facing, and the inner hole's position in the mill's
 * dimension. Worlds without the mill dimension build the mill where it always was, above the
 * hole, in the same world.
 */
public final class FisherMillPortal {
    public static final net.lal.backrooms.LevelLinks.Link HOLE = net.lal.backrooms.LevelLinks.way("crawl_hole", "level0", "fisher_mill", "A crawl hole from before Beta 1.3", "only in old parts", true);
    public static final net.lal.backrooms.LevelLinks.Link PIPE_HOLE = net.lal.backrooms.LevelLinks.way("pipes_crawl_hole", "pipe_dreams", "fisher_mill", "A crawl hole", "very rare", false);

    /** Each mill has its own square of the mill dimension, this far apart along x. */
    public static final int SPACING = 1024;
    /** The ground the mill is built against (as if the hole were at this height). */
    public static final int GROUND = 40;

    /** The height of a mill's ground floor in the mills' own dimension: the same for them all. */
    public static int ground() { return GROUND + FisherMillGenerator.RISE_ABOVE; }

    /** Test hook: build mills in place, above the hole, as before they had a dimension of their own. */
    public static volatile boolean inPlace;

    private FisherMillPortal() {}

    public static ServerLevel millLevel(MinecraftServer server) {
        return server.getLevel(BackroomsDims.FISHER_MILL);
    }

    /**
     * Opens a crawl hole at {@code wall} (facing {@code toward}, the side it opens onto) into a new
     * Fisher Mill. Returns the mill, or null if there's no room for it.
     */
    public static FisherMillGenerator.Mill open(ServerLevel level, BlockPos wall, Direction toward, RandomSource r) {
        int paper = CrawlHoleBlock.paperOf(level, wall, toward);
        FisherMillGenerator.Mill m = build(level, wall, toward, r);
        if (m == null) return null;
        level.setBlock(wall, BackroomsMod.CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, toward).setValue(CrawlHoleBlock.PAPER, paper), Block.UPDATE_ALL);
        return m;
    }

    /** Builds a new Fisher Mill for the crawl hole at {@code wall} and links the two; null if there's no room. */
    public static FisherMillGenerator.Mill build(ServerLevel level, BlockPos wall, Direction toward, RandomSource r) {
        ServerLevel mills = millLevel(level.getServer());
        FisherMillGenerator.Mill m;
        if (inPlace || mills == null || level == mills) {
            m = FisherMillGenerator.generate(level, wall, toward, r);              // the old way: right above the hole, in this world
            if (m == null) return null;
        } else {
            Links links = Links.get(level.getServer());
            int index = links.count();
            m = FisherMillGenerator.generate(mills, new BlockPos(index * SPACING, GROUND, 0), Direction.EAST, r);
            if (m == null) return null;
            links.add(level.dimension(), wall, toward, m.innerHole(), m.sewerGrate());
        }
        return m;
    }

    /** Builds a new Fisher Mill for the torn wall that starts at {@code at} ({@link TornWay}) and links the two. */
    static boolean torn(ServerLevel level, BlockPos at, RandomSource r) {
        ServerLevel mills = millLevel(level.getServer());
        Links links = Links.get(level.getServer());
        long t0 = System.nanoTime();
        FisherMillGenerator.Mill m = mills == null ? null : FisherMillGenerator.generate(mills, new BlockPos(links.count() * SPACING, GROUND, 0), Direction.EAST, r, true);
        BackroomsMod.LOGGER.info("[torn] a mill built in {} ms", (System.nanoTime() - t0) / 1_000_000);
        if (m == null) return false;
        links.add(level.dimension(), at, Direction.NORTH, m.innerHole(), m.sewerGrate());
        links.entries.set(links.count() - 1, links.entries.getLast() + "|torn");
        return true;
    }

    /** Crawls through a hole linked across dimensions; false if this hole isn't one. */
    public static boolean crawl(ServerLevel level, ServerPlayer player, BlockPos hole) {
        if (net.lal.backrooms.pipes.PipeDreams.in(level)) return net.lal.backrooms.pipes.PipeLife.crawl(level, player, hole);
        Links links = Links.get(level.getServer());
        MinecraftServer server = level.getServer();
        int i = links.outer(level.dimension(), hole);
        if (i < 0 && !inPlace && level.dimension() != BackroomsDims.FISHER_MILL && level.getBlockState(hole).is(BackroomsMod.CRAWL_HOLE)) {
            if (net.lal.backrooms.fun.FunWays.crawled(level, player, hole)) return true;
            // a crawl hole Level 0 was built with: its mill is only built the first time someone crawls in
            if (build(level, hole, level.getBlockState(hole).getValue(CrawlHoleBlock.FACING), level.getRandom()) == null) return false;
            i = links.outer(level.dimension(), hole);
        }
        ServerLevel to;
        BlockPos at;
        Direction face;
        if (i >= 0) {                                             // into the mill
            to = millLevel(server);
            at = links.inner(i).relative(Direction.EAST);
            face = Direction.EAST;
        } else if (level.dimension() == BackroomsDims.FISHER_MILL && (i = links.byInner(hole)) >= 0) {   // back out
            if (links.outerDim(i).equals(net.lal.backrooms.pipes.PipeDreams.KEY)) return false;                // (from Pipe Dreams it's one way)
            to = server.getLevel(links.outerDim(i));
            at = links.outerPos(i).relative(links.outerFacing(i));
            face = links.outerFacing(i);
        } else return false;
        if (to == null) return false;
        net.lal.backrooms.LevelLinks.by(player, HOLE);
        through(level, player, hole, to, at, face);
        return true;
    }

    /** Through a hole, to a spot in front of another one. */
    public static void through(ServerLevel level, ServerPlayer player, BlockPos hole, ServerLevel to, BlockPos at, Direction face) {
        level.playSound(null, hole, MillSounds.CRAWL, SoundSource.PLAYERS, 1.0f, 1.05f);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false));
        BackroomsDims.send(player, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, face.toYRot());
        to.playSound(null, at, MillSounds.CRAWL, SoundSource.PLAYERS, 1.0f, 0.95f);
        player.sendOverlayMessage(Component.literal("You crawl through the hole in the wall..."));
    }

    /** The linked pairs of holes. */
    public static class Links extends SavedData {
        private static final Codec<Links> CODEC = Codec.STRING.listOf().xmap(Links::new, l -> l.entries);
        public static final SavedDataType<Links> TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "fisher_mill_links"), Links::new, CODEC, null);
        /** The same, as saved before Beta 1.0 (read once, then carried over). */
        private static final SavedDataType<Links> OLD_TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_links"), Links::new, CODEC, null);

        /** "outer dimension|x|y|z|facing|inner x|y|z", then "|sewer grate x|y|z" if the mill has one, then "|torn" if its way in is a torn wall. */
        private final List<String> entries;

        public Links() {
            this(new ArrayList<>());
        }

        private Links(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Links get(MinecraftServer server) {
            var storage = server.overworld().getDataStorage();
            Links links = storage.computeIfAbsent(TYPE);
            if (links.entries.isEmpty()) {
                Links old = storage.get(OLD_TYPE);
                if (old != null && !old.entries.isEmpty()) {
                    links.entries.addAll(old.entries);
                    old.entries.clear();
                    old.setDirty();
                    links.setDirty();
                }
            }
            return links;
        }

        public int count() {
            return entries.size();
        }

        void add(ResourceKey<Level> dim, BlockPos hole, Direction facing, BlockPos inner, BlockPos grate) {
            entries.add(dim.identifier() + "|" + hole.getX() + "|" + hole.getY() + "|" + hole.getZ() + "|" + facing.getName()
                    + "|" + inner.getX() + "|" + inner.getY() + "|" + inner.getZ()
                    + (grate == null ? "" : "|" + grate.getX() + "|" + grate.getY() + "|" + grate.getZ()));
            setDirty();
        }

        public boolean isTorn(int i) { return entries.get(i).endsWith("|torn"); }

        /** Every mill whose way in is a torn wall. */
        public List<Integer> torn() {
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) if (isTorn(i)) out.add(i);
            return out;
        }

        private String[] e(int i) {
            return entries.get(i).split("\\|");
        }

        public int outer(ResourceKey<Level> dim, BlockPos hole) {
            String key = dim.identifier() + "|" + hole.getX() + "|" + hole.getY() + "|" + hole.getZ() + "|";
            for (int i = 0; i < entries.size(); i++) if (entries.get(i).startsWith(key)) return i;
            return -1;
        }

        public int byInner(BlockPos inner) {
            for (int i = 0; i < entries.size(); i++) if (inner(i).equals(inner)) return i;
            return -1;
        }

        public ResourceKey<Level> outerDim(int i) {
            return ResourceKey.create(Registries.DIMENSION, Identifier.parse(e(i)[0]));
        }

        public BlockPos outerPos(int i) {
            String[] p = e(i);
            return new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        }

        public Direction outerFacing(int i) {
            return Direction.byName(e(i)[4]);
        }

        public BlockPos inner(int i) {
            String[] p = e(i);
            return new BlockPos(Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7]));
        }

        /** The sewer grate in this mill's flooded basement, or null (none, or a mill from before they were recorded). */
        public BlockPos grate(int i) {
            String[] p = e(i);
            return p.length < 11 ? null : new BlockPos(Integer.parseInt(p[8]), Integer.parseInt(p[9]), Integer.parseInt(p[10]));
        }
    }
}
