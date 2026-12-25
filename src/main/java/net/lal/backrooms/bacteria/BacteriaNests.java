package net.lal.backrooms.bacteria;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Where it nests: the places players died in Level 0 (saved with the world, at most a dozen, the oldest forgotten
 * first). A nest is only a place the Bacteria returns to, with black mould spread round it; a spawn may come out of
 * one (config {@code nestSpawnChance}).
 */
public class BacteriaNests extends SavedData {
    public static final int MAX = 12;
    private static final Codec<BacteriaNests> CODEC = Codec.INT.listOf().xmap(BacteriaNests::new, n -> n.flat);
    public static final SavedDataType<BacteriaNests> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_nests"), BacteriaNests::new, CODEC, null);

    /** x, y, z triples. */
    private final List<Integer> flat;

    public BacteriaNests() {
        this(new ArrayList<>());
    }

    private BacteriaNests(List<Integer> flat) {
        this.flat = new ArrayList<>(flat);
    }

    public static BacteriaNests get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Players who die in Level 0 leave a nest (with a scatter of mould) where they fell. */
    public static void init() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof net.minecraft.server.level.ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
            BacteriaConfig cfg = BacteriaConfig.get();
            if (!cfg.nests || !net.lal.backrooms.momo.spawn.MomoSpawner.inBackrooms(level, p) || net.lal.backrooms.offices.Offices.in(level, p.getY())) return;
            BlockPos at = p.blockPosition();
            if (get(level).add(at) && cfg.mould) scatter(level, at, 3, 9);
        });
    }

    public List<BlockPos> all() {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i + 2 < flat.size(); i += 3) out.add(new BlockPos(flat.get(i), flat.get(i + 1), flat.get(i + 2)));
        return out;
    }

    /** Records a nest (merged into an existing one within 12 blocks); returns whether it is new. */
    public boolean add(BlockPos pos) {
        for (BlockPos n : all()) if (n.distSqr(pos) < 144) return false;
        flat.add(pos.getX());
        flat.add(pos.getY());
        flat.add(pos.getZ());
        while (flat.size() > MAX * 3) { flat.remove(0); flat.remove(0); flat.remove(0); }
        setDirty();
        return true;
    }

    public void clearAll() {
        flat.clear();
        setDirty();
    }

    /** Spreads black mould over the floor within {@code radius} of the spot. */
    public static int scatter(ServerLevel level, BlockPos centre, int radius, int count) {
        int placed = 0;
        var r = level.getRandom();
        for (int i = 0; i < count * 4 && placed < count; i++) {
            BlockPos p = centre.offset(r.nextIntBetweenInclusive(-radius, radius), 0, r.nextIntBetweenInclusive(-radius, radius));
            if (place(level, p)) placed++;
        }
        return placed;
    }

    /** One patch of mould on the floor at (or just above/below) this spot, if it fits. */
    public static boolean place(ServerLevel level, BlockPos p) {
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos at = p.above(dy);
            BlockState here = level.getBlockState(at);
            if (!here.isAir()) continue;
            BlockState block = BackroomsMod.BLACK_MOULD.defaultBlockState();
            if (!block.canSurvive(level, at)) continue;
            level.setBlock(at, block, 2);
            return true;
        }
        return false;
    }
}
