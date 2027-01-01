package net.lal.backrooms;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.potholes.ObeliskItems;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/** Things given together: the two that come with the mod, and any an admin has put together, kept in config/backrooms_kits.json. */
public final class Kits {
    private Kits() {}

    public static final String SURVIVAL = "survival", GENERATORS = "generators";
    private static final Map<String, List<ItemStack>> OWN = new LinkedHashMap<>();
    private static HolderLookup.Provider from;

    public static List<ItemStack> survival() {
        return List.of(new ItemStack(SanityItems.ALMOND_WATER, 6), new ItemStack(SanityItems.CRACKERS, 6), new ItemStack(FisherMillItems.WALL_CHALK),
                new ItemStack(BackroomsMod.WARD_CANDLE, 2), new ItemStack(ObeliskItems.SODIUM_EMBER, 6), new ItemStack(ObeliskItems.STILLWATER_VIAL, 2),
                new ItemStack(ObeliskItems.HOLLOW_FEATHER), new ItemStack(ObeliskItems.HUMMING_STONE));
    }

    public static List<ItemStack> generators() {
        return Stream.of(BackroomsMod.BACKROOMS_GENERATOR, BackroomsMod.FULL_BACKROOMS_GENERATOR, BackroomsMod.POOLROOMS_GENERATOR, BackroomsMod.FISHER_MILL_GENERATOR,
                BackroomsMod.POTHOLES_GENERATOR, net.lal.backrooms.level94.Level94Blocks.DOOR, net.lal.backrooms.level1.Level1Blocks.GENERATOR).map(ItemStack::new).toList();
    }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_kits.json"); }

    /** Every kit by name, the mod's own first. */
    public static synchronized Map<String, List<ItemStack>> all() {
        Map<String, List<ItemStack>> m = new LinkedHashMap<>();
        m.put(SURVIVAL, survival());
        m.put(GENERATORS, generators());
        m.putAll(OWN);
        return m;
    }

    public static boolean own(String name) { return OWN.containsKey(name); }

    /** Reads what's been kept; things from mods that aren't here any more are left out. */
    public static synchronized void open(HolderLookup.Provider r) {
        from = r;
        OWN.clear();
        if (!Files.exists(path())) return;
        try {
            var ops = RegistryOps.create(JsonOps.INSTANCE, r);
            for (var e : JsonParser.parseString(Files.readString(path())).getAsJsonObject().entrySet()) {
                List<ItemStack> l = new ArrayList<>();
                for (JsonElement q : e.getValue().getAsJsonArray()) ItemStack.CODEC.parse(ops, q).result().ifPresent(l::add);
                if (!l.isEmpty()) OWN.put(e.getKey(), l);
            }
        } catch (Exception e) { BackroomsMod.LOGGER.warn("Couldn't read {}: {}", path(), e.toString()); }
    }

    /** Keeps a kit (null: forgets it). Returns what was there under that name before, or null. */
    public static synchronized List<ItemStack> keep(String name, List<ItemStack> l) {
        List<ItemStack> was = l == null ? OWN.remove(name) : OWN.put(name, l.stream().map(ItemStack::copy).toList());
        JsonObject o = new JsonObject();
        var ops = RegistryOps.create(JsonOps.INSTANCE, from);
        OWN.forEach((k, v) -> {
            JsonArray a = new JsonArray();
            for (ItemStack s : v) ItemStack.CODEC.encodeStart(ops, s).result().ifPresent(a::add);
            o.add(k, a);
        });
        try { Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(o)); } catch (Exception e) { BackroomsMod.LOGGER.warn("Couldn't write {}: {}", path(), e.toString()); }
        return was;
    }
}
