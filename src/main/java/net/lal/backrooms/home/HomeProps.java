package net.lal.backrooms.home;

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

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioProps.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** What stands and hangs in Liminal Home (tools/make_home.py; data/backrooms/home_props.json), made as the Studio's and the offices' objects are. */
public final class HomeProps {
    private HomeProps() {}

    private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, StudioProps.Spec> SPECS = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(HomeProps.class.getResourceAsStream("/data/backrooms/home_props.json"), StandardCharsets.UTF_8)) {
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
                boolean metal = g.equals("washer") || g.equals("heater") || g.equals("stove") || g.equals("fridge") || n.contains("lamp"), soft = g.equals("sofa") || g.equals("bed") || g.equals("plant") || g.equals("box") || g.equals("tree");
                var props = indestructible(MapColor.WOOD, metal ? SoundType.METAL : soft ? SoundType.WOOL : SoundType.WOOD).noOcclusion().lightLevel(st -> s.light());
                if (!s.solid()) props = props.noCollision();
                Block b = register(s.name(), p -> n.startsWith("fan_hub") || n.equals("poster") || n.equals("name_plate") ? new Alive(p, s) : s.parts().size() > 1 ? new Big(p, s) : new Prop(p, s), props);
                BY_NAME.put(n, b);
                SPECS.put(n, s);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("home_props.json", e);
        }
    }

    /** What the client draws for itself: a fan's blades, and the poster in Your Room. */
    public static final BlockEntityType<Drawn> DRAWN = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "home_drawn"),
            FabricBlockEntityTypeBuilder.create(Drawn::new, get("fan_hub"), get("fan_hub_off"), get("fan_hub_big"), get("poster"), get("name_plate")).build());

    public static void init() {}

    public static Block get(String name) {
        Block b = BY_NAME.get(name);
        if (b == null) throw new IllegalArgumentException("no house object called " + name);
        return b;
    }

    public static boolean has(String name) { return BY_NAME.containsKey(name); }

    public static StudioProps.Spec spec(String name) { return SPECS.get(name); }

    public static java.util.Set<String> names() { return BY_NAME.keySet(); }

    /** An object's name if a block is one of them, or null. */
    public static String name(BlockState s) { return s.getBlock() instanceof StudioProps.Prop p && p.spec.name().startsWith("lh_") ? p.spec.name().substring(3) : null; }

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
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) { return HomeThings.use(spec, s, l, pos, p, hit.getLocation()); }
    }

    public static class Big extends StudioProps.Big {
        public Big(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) { return HomeThings.use(spec, s, l, root(s, pos), p, hit.getLocation()); }
    }

    /** One that has something drawn for it. (The poster's two blocks: only the lower one is placed as a block entity's.) */
    public static class Alive extends Big implements EntityBlock {
        public Alive(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) { return s.getValue(PART) == 0 ? new Drawn(pos, s) : null; }
    }

    public static class Drawn extends BlockEntity {
        public Drawn(BlockPos pos, BlockState s) { super(DRAWN, pos, s); }
    }
}
