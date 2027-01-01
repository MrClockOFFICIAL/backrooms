package net.lal.backrooms.collective;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.lal.backrooms.collective.plan.Things;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/** Furniture and machines from other levels, cast in concrete (data/backrooms/collective_props.json, from tools/make_collective_copies.py). */
public final class CollectiveThings {
    /** By the name of what each is a copy of. */
    private static final Map<String, Block> CAST = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(CollectiveThings.class.getResourceAsStream("/data/backrooms/collective_props.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                List<StudioProps.Part> parts = new ArrayList<>();
                for (var q : o.getAsJsonArray("parts")) {
                    JsonArray a = q.getAsJsonArray();
                    double[] b = new double[6];
                    for (int k = 0; k < 6; k++) b[k] = a.get(3 + k).getAsDouble();
                    parts.add(new StudioProps.Part(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), b));
                }
                StudioProps.Spec s = new StudioProps.Spec(o.get("name").getAsString(), "cast", o.get("solid").getAsBoolean(), 0, List.copyOf(parts));
                var p = indestructible(MapColor.STONE, SoundType.STONE).noOcclusion();
                if (!s.solid()) p = p.noCollision();
                CAST.put(o.get("of").getAsString(), register(s.name(), q -> s.parts().size() > 1 ? new StudioProps.Big(q, s) : new StudioProps.Prop(q, s), p));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("collective_props.json", e);
        }
    }

    private CollectiveThings() {}

    public static void init() {}

    public static Iterable<Block> all() { return CAST.values(); }

    /** The concrete copy of a thing, looking a way. */
    static BlockState cast(String of, Direction to) { return CAST.get(of).defaultBlockState().setValue(StudioProps.Prop.FACING, to); }

    /** A code of the plan's (see {@link Things}) as a block. */
    static BlockState state(int code) {
        int c = code - Things.FIRST, part = c & 15;
        String n = Things.NAMES[c >> 7];
        Block b = (c & 64) != 0 ? BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("backrooms", n)) : CAST.get(n);
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(StudioProps.Prop.FACING)) s = s.setValue(StudioProps.Prop.FACING, new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[c >> 4 & 3]);
        for (var p : s.getProperties()) if (p.getName().equals("part") && p instanceof net.minecraft.world.level.block.state.properties.IntegerProperty i) s = s.setValue(i, part);
        return s;
    }
}
