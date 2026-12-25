package net.lal.backrooms.fun;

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

import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioProps.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** What stands and hangs in Level Fun (tools/make_fun.py; data/backrooms/fun_props.json), made as the Studio's and the offices' objects are. */
public final class FunProps {
    private FunProps() {}

    private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, StudioProps.Spec> SPECS = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(FunProps.class.getResourceAsStream("/data/backrooms/fun_props.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                List<Part> parts = new ArrayList<>();
                for (var q : o.getAsJsonArray("parts")) {
                    JsonArray a = q.getAsJsonArray();
                    double[] b = new double[6];
                    for (int k = 0; k < 6; k++) b[k] = a.get(3 + k).getAsDouble();
                    parts.add(new Part(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), b));
                }
                StudioProps.Spec s = new StudioProps.Spec(o.get("name").getAsString(), o.get("group").getAsString(), o.get("solid").getAsBoolean(), o.get("light").getAsInt(), List.copyOf(parts));
                String n = s.name().substring(3), g = s.group();
boolean metal = g.equals("kitchen") || n.startsWith("ticket"), soft = g.equals("balloons") || g.equals("arch") || g.equals("up") || g.equals("floor") || g.equals("present") || n.equals("sleeping_bag") || n.equals("beanbag");
                var props = indestructible(MapColor.COLOR_ORANGE, metal ? SoundType.METAL : soft ? SoundType.WOOL : SoundType.WOOD).noOcclusion().lightLevel(st -> s.light());
                if (!s.solid()) props = props.noCollision();
                Block b = register(s.name(), p -> s.parts().size() > 1 ? new Big(p, s) : new Prop(p, s), props);
                BY_NAME.put(n, b);
                SPECS.put(n, s);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("fun_props.json", e);
        }
    }

    public static void init() {}

    public static Block get(String name) {
        Block b = BY_NAME.get(name);
        if (b == null) throw new IllegalArgumentException("no party object called " + name);
        return b;
    }

    public static boolean has(String name) { return BY_NAME.containsKey(name); }

    public static StudioProps.Spec spec(String name) { return SPECS.get(name); }

    public static java.util.Set<String> names() { return BY_NAME.keySet(); }

    /** An object's name if a block is one of them, or null. */
    public static String name(BlockState s) { return s.getBlock() instanceof StudioProps.Prop p && p.spec.name().startsWith("lf_") ? p.spec.name().substring(3) : null; }

    public static BlockState state(String name, Direction f, int part) {
        BlockState s = get(name).defaultBlockState().setValue(StudioProps.Prop.FACING, f);
        return s.getBlock() instanceof StudioProps.Big ? s.setValue(StudioProps.Big.PART, part) : s;
    }

    /** The first block of the object a block is part of. */
    public static BlockPos root(BlockState s, BlockPos pos) {
        if (!(s.getBlock() instanceof StudioProps.Big b)) return pos;
        return pos.subtract(StudioProps.offset(b.spec.parts().get(Math.min(s.getValue(StudioProps.Big.PART), b.spec.parts().size() - 1)), s.getValue(StudioProps.Prop.FACING)));
    }

    /** Puts another object of the same size where one is: a lamp that's been turned off, a TV that's on. */
    public static void swap(Level l, BlockPos root, String from, String to, Direction f) {
        var a = spec(from).parts();
        var b = spec(to).parts();
        for (int k = 0; k < Math.min(a.size(), b.size()); k++) l.setBlock(root.offset(StudioProps.offset(b.get(k), f)), state(to, f, k), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    public static class Prop extends StudioProps.Prop {
        public Prop(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) { return FunThings.use(spec, s, l, pos, p, hit.getLocation()); }
    }

    public static class Big extends StudioProps.Big {
        public Big(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) { return FunThings.use(spec, s, l, root(s, pos), p, hit.getLocation()); }
    }
}
