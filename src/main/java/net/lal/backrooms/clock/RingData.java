package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The open Clock RDD rings, saved with the world so a crash or a hard stop does not leave cracks that never close. */
public class RingData extends SavedData {
    private static final Codec<RingData> CODEC = Codec.STRING.listOf().xmap(RingData::new, d -> d.lines);
    public static final SavedDataType<RingData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_rings"), RingData::new, CODEC, null);
    private List<String> lines = new ArrayList<>();

    public RingData() {}

    private RingData(List<String> l) {
        lines = new ArrayList<>(l);
    }

    static RingData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Replaces what is saved with the rings now open. */
    void save(List<ClockRdd.Active> rings) {
        List<String> out = new ArrayList<>();
        for (ClockRdd.Active a : rings)
            out.add(String.join("|", "" + a.origin().getX(), "" + a.origin().getY(), "" + a.origin().getZ(), a.axis().getName(), "" + a.closes(),
                    "" + a.far().getX(), "" + a.far().getY(), "" + a.far().getZ(), "" + a.front().getX(), "" + a.front().getY(), "" + a.front().getZ()));
        if (!out.equals(lines)) { lines = out; setDirty(); }
    }

    List<ClockRdd.Active> load() {
        List<ClockRdd.Active> out = new ArrayList<>();
        for (String s : lines) {
            try {
                String[] a = s.split("\\|");
                out.add(new ClockRdd.Active(new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])), Direction.Axis.byName(a[3]), Long.parseLong(a[4]),
                        new BlockPos(Integer.parseInt(a[5]), Integer.parseInt(a[6]), Integer.parseInt(a[7])), new BlockPos(Integer.parseInt(a[8]), Integer.parseInt(a[9]), Integer.parseInt(a[10]))));
            } catch (RuntimeException e) { /* a damaged line: skip it */ }
        }
        return out;
    }
}
