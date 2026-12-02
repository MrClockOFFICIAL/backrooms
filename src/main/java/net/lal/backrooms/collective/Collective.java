package net.lal.backrooms.collective;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Collective: an endless brutalist megastructure under (or over) the yellow rooms, that seems to build itself. Built a cell
 * at a time round whoever's there ({@link CollectiveBuilder}). In: a rudimentary or intermediate device's rift now and then
 * misfires here (landing anywhere), or the concrete stair-shafts in the Potholes. Out: the stairwells up to a steel door into
 * Level 0, only.
 */
public final class Collective {
    private Collective() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "collective"));
    /** The survey notes are documents NOTE_BASE.. in RddDocs. */
    public static final int NOTE_BASE = 12, NOTES = 8;
    public static volatile boolean pauseBuilding;

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** Which cells are built: "cx,cz". */
    public static class Data extends SavedData {
        static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> new ArrayList<>(d.cells));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "collective"), Data::new, CODEC, null);
        final java.util.Set<String> cells;

        public Data() {
            this(List.of());
        }

        Data(List<String> l) {
            cells = new java.util.HashSet<>(l);
        }

        public boolean has(int cx, int cz) {
            return cells.contains(cx + "," + cz);
        }

        public void add(int cx, int cz) {
            if (cells.add(cx + "," + cz)) setDirty();
        }

        public int count() {
            return cells.size();
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }
    }

    private static CollectiveBuilder builder;
    private static ServerLevel builderLevel;

    static CollectiveBuilder builder(ServerLevel L) {
        if (builder == null || builderLevel != L) {
            builder = new CollectiveBuilder(L);
            builderLevel = L;
        }
        return builder;
    }

    /** Builds a cell now (if it isn't already), all at once. */
    public static void ensure(ServerLevel L, int cx, int cz) {
        Data d = Data.get(L);
        if (d.has(cx, cz)) return;
        CollectiveBuilder b = new CollectiveBuilder(L);
        b.buildNow(cx, cz);
        if (b.campStash != null) fillStash(L, b.campStash);
        d.add(cx, cz);
    }

    /** When each player next hears her cry, far off (game time). */
    static final java.util.Map<java.util.UUID, Long> NEXT_CRY = new java.util.HashMap<>();
    /** Between cries: 5 to 15 minutes. Test hooks: how many, and force the next one now. */
    public static int CRY_MIN = 6000, CRY_MAX = 18000, cries;
    public static boolean cryNow;

    /** Now and then, somewhere far off in the dark: a cry. Only you hear it, from 30 to 60 blocks away. */
    static void cries(ServerLevel L) {
        long now = L.getGameTime();
        NEXT_CRY.keySet().removeIf(u -> L.getPlayerByUUID(u) == null);
        for (ServerPlayer p : L.players()) {
            long due = NEXT_CRY.computeIfAbsent(p.getUUID(), u -> now + CRY_MIN + L.getRandom().nextInt(CRY_MAX - CRY_MIN));
            if (now < due && !cryNow) continue;
            NEXT_CRY.put(p.getUUID(), now + CRY_MIN + L.getRandom().nextInt(CRY_MAX - CRY_MIN));
            double a = L.getRandom().nextDouble() * Math.PI * 2, d = 30 + L.getRandom().nextDouble() * 30;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(net.lal.backrooms.momo.sound.MomoSounds.CRY), net.minecraft.sounds.SoundSource.AMBIENT,
                    p.getX() + Math.cos(a) * d, p.getY() + L.getRandom().nextInt(9) - 4, p.getZ() + Math.sin(a) * d, 3.5f, 0.75f + L.getRandom().nextFloat() * 0.2f, L.getRandom().nextLong()));
            cries++;
        }
        cryNow = false;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L != null && !L.players().isEmpty()) cries(L);
        if (L == null || L.players().isEmpty() || pauseBuilding) return;
        Data d = Data.get(L);
        CollectiveBuilder b = builder(L);
        if (!b.busy()) {
            int[] next = nextCell(L, d);
            if (next != null) b.start(next[0], next[1]);
        }
        if (b.busy()) {
            int[] c = b.current();
            if (b.run(8_000_000L)) {
                if (b.campStash != null) { fillStash(L, b.campStash); b.campStash = null; }
                d.add(c[0], c[1]);
            }
        }
    }

    static int[] nextCell(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        int R = CollectiveConfig.get().buildRadius;
        for (ServerPlayer p : L.players()) {
            int ci = Math.floorDiv(p.getBlockX(), CollectiveBuilder.CELL), cj = Math.floorDiv(p.getBlockZ(), CollectiveBuilder.CELL);
            for (int i = ci - R; i <= ci + R; i++)
                for (int j = cj - R; j <= cj + R; j++) {
                    if (d.has(i, j)) continue;
                    double dx = (i + 0.5) * CollectiveBuilder.CELL - p.getX(), dz = (j + 0.5) * CollectiveBuilder.CELL - p.getZ();
                    double dist = dx * dx + dz * dz;
                    if (dist < bd) { bd = dist; best = new int[]{i, j}; }
                }
        }
        return best;
    }

    static void fillStash(ServerLevel L, BlockPos at) {
        if (!(L.getBlockEntity(at) instanceof net.minecraft.world.Container c)) return;
        for (int k = 0; k < 4; k++) c.setItem(k * 2, net.lal.backrooms.rdd.Rdd.document(NOTE_BASE + (k * 3 + Math.floorMod(at.getX(), 3)) % NOTES));
        c.setItem(9, new net.minecraft.world.item.ItemStack(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER, 2));
        c.setItem(12, new net.minecraft.world.item.ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.WALL_CHALK));
        java.util.List<net.minecraft.world.item.ItemStack> extra = new java.util.ArrayList<>();
        net.lal.backrooms.cassette.Cassettes.maybe(L.getRandom(), extra);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.COLLECTIVE, L.getRandom(), extra);
        if (!extra.isEmpty()) c.setItem(14, extra.get(0));
    }

    /** Somewhere to stand on the main level near (x, z), building the cells round it first. */
    public static BlockPos spotNear(ServerLevel L, int x, int z) {
        int cx = Math.floorDiv(x, CollectiveBuilder.CELL), cz = Math.floorDiv(z, CollectiveBuilder.CELL);
        for (int i = cx - 1; i <= cx + 1; i++) for (int j = cz - 1; j <= cz + 1; j++) ensure(L, i, j);
        int mid = CollectiveBuilder.CELL / 2;
        for (int r = 0; r < 40; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos q = new BlockPos(cx * CollectiveBuilder.CELL + mid + dx, CollectiveBuilder.MAIN + 1, cz * CollectiveBuilder.CELL + mid + dz);
                    if (L.getBlockState(q).isAir() && L.getBlockState(q.above()).isAir() && L.getBlockState(q.below()).isFaceSturdy(L, q.below(), Direction.UP)) return q;
                }
        return new BlockPos(cx * CollectiveBuilder.CELL + mid, CollectiveBuilder.MAIN + 1, cz * CollectiveBuilder.CELL + mid);
    }

    /** A misfired rift: anywhere at all. */
    public static BlockPos misfireArrival(ServerLevel L, RandomSource r) {
        int x = r.nextInt(40000) - 20000, z = r.nextInt(40000) - 20000;
        return spotNear(L, x, z);
    }

    /** Down the Potholes' stair-shaft: arrives where the shaft is, in The Collective's own coordinates. */
    public static void enterFromShaft(ServerPlayer p, BlockPos shaft) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) {
            p.sendOverlayMessage(Component.literal("The stairs go down a long way, and stop at a wall."));
            return;
        }
        BlockPos at = spotNear(L, shaft.getX(), shaft.getZ());
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        L.playSound(null, at, SoundEvents.STONE_STEP, SoundSource.PLAYERS, 1f, 0.6f);
        p.sendOverlayMessage(Component.translatable("collective.backrooms.arrive_shaft"));
    }

    /** Through the steel door at the top of a stairwell: out into Level 0. */
    public static void leave(ServerPlayer p) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null) return;
        BlockPos at = BlockPos.containing(p.getX() / 8, 65, p.getZ() / 8);
        Level0Dimension.enter(p, at, p.getRandom());
        p.sendOverlayMessage(Component.translatable("collective.backrooms.leave"));
    }

    /** The endless stair: from its top landing, back to the identical landing below (a flight down, a flight back), seamlessly. */
    public static void loopStair(ServerLevel L, BlockPos loop, ServerPlayer p) {
        p.teleportTo(L, p.getX(), p.getY() - 8, p.getZ() - 8, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
    }

    /** Sends a player in at a chosen spot (commands, tests). */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        BlockPos at = spotNear(L, p.getRandom().nextInt(4000) - 2000, p.getRandom().nextInt(4000) - 2000);
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
        return true;
    }

    public static void clear() {
        builder = null;
        builderLevel = null;
    }

    public static void init() {
        CollectiveBlocks.init();
    }
}
