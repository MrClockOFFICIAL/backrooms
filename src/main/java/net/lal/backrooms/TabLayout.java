package net.lal.backrooms;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * The layout of the Backrooms creative tab: each level's things together, a header before each set (a labelled plate that
 * stands in a row of its own), and the last row of every set filled out with blank slots so the next header starts on a new row.
 * (The plate and the blank are real items that exist only for the menu.)
 */
public final class TabLayout {
    /** The sets, in the order they appear. The label is the header's name. */
    public enum Group {
        LEVEL0("level0", "Level 0 and the poolrooms"),
        OFFICES("offices", "The Office Floors"),
        HOME("liminal_home", "Liminal Home"),
        FUN("level_fun", "Level Fun"),
        PARKING("parking_lot", "The Parking Lot"),
        PIPES("pipe_dreams", "Pipe Dreams"),
        MILL("fisher_mill", "The Fisher Mill"),
        POTHOLES("potholes", "The Potholes"),
        MOTION("motion", "Motion"),
        DREAM("dreamworld", "The Dreamworld"),
        COLLECTIVE("collective", "The Collective"),
        LATTICE("lattice", "The Lattice"),
        RDD("rdd", "The Reality Displacement Device"),
        FACILITY("facility", "Reinforced blocks and doors"),
        CASSETTES("cassettes", "Cassettes and radios"),
        CAMPS("camps", "Camps"),
        SURVIVAL("survival", "Survival items"),
        OTHER("other", "Other");

        public final String id, label;

        Group(String id, String label) {
            this.id = id;
            this.label = label;
        }
    }

    public static final int ROW = 9;
    /** A labelled plate that heads a set (its picture is chosen per set by the stack's item model). */
    public static final Item HEADER = register("tab_header", new Item.Properties().stacksTo(1));
    /** A blank slot. */
    public static final Item GAP = register("tab_gap", new Item.Properties().stacksTo(1));

    private TabLayout() {}

    /** Registers the two menu items (called while the mod starts, before the registries freeze). */
    public static void init() {}

    private static Item register(String name, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(props.setId(key)));
    }

    public static ItemStack header(Group g) {
        ItemStack st = new ItemStack(HEADER);
        st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "header_" + g.id));
        st.set(DataComponents.CUSTOM_NAME, Component.literal(g.label));
        return st;
    }

    public static ItemStack gap(int n) {
        ItemStack st = new ItemStack(GAP);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("n", n);                                                   // the tab refuses two identical stacks, so each gap is numbered
        st.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        st.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        st.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new java.util.LinkedHashSet<>()));
        return st;
    }

    /** The set an unlisted block belongs to, from its name. */
    public static Group byName(String path) {
        if (path.startsWith("office_") || path.startsWith("of_")) return Group.OFFICES;
        if (path.startsWith("lh_")) return Group.HOME;
        if (path.startsWith("lf_")) return Group.FUN;
        if (path.startsWith("col_")) return Group.COLLECTIVE;
        if (path.startsWith("dream_")) return Group.DREAM;
        if (path.startsWith("lattice_")) return Group.LATTICE;
        if (path.startsWith("l94_") || path.startsWith("motion_")) return Group.MOTION;
        if (path.startsWith("fisher_mill_")) return Group.MILL;
        if (path.startsWith("rdd_") || path.startsWith("gate_")) return Group.RDD;
        if (path.startsWith("pool") || path.startsWith("level0") || path.startsWith("l0_")) return Group.LEVEL0;
        return Group.OTHER;
    }

    /** The tab's stacks, set by set: a header row, the set, then blanks to the end of its last row. */
    public static List<ItemStack> arrange(List<ItemStack> stacks, List<Group> groups) {
        Map<Group, List<ItemStack>> by = new EnumMap<>(Group.class);
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack st = stacks.get(i);
            if (st.is(HEADER) || st.is(GAP)) continue;
            by.computeIfAbsent(groups.get(i), k -> new ArrayList<>()).add(st);
        }
        List<ItemStack> out = new ArrayList<>();
        for (Group g : Group.values()) {
            List<ItemStack> set = by.get(g);
            if (set == null || set.isEmpty()) continue;
            while (out.size() % ROW != 0) out.add(gap(out.size()));
            out.add(header(g));
            for (int i = 1; i < ROW; i++) out.add(gap(out.size()));
            out.addAll(set);
        }
        return out;
    }
}
