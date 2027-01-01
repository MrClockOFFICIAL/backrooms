package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/** What blocks drop. The game skips a loot table's conditions without a word if they're written the old way, and then a slab gives two and a seedling a harvest. */
public class LootClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            List<String> bad = sp.getServer().computeOnServer(s -> {
                List<String> out = new ArrayList<>();
                ServerLevel l = s.overworld();
                int tables = 0, slabs = 0, tall = 0, beds = 0;
                // none of ours is written the old way
                for (var e : s.getResourceManager().listResources("loot_table", i -> i.getNamespace().equals(BackroomsMod.MOD_ID) && i.getPath().endsWith(".json")).entrySet()) {
                    tables++;
                    try (var r = e.getValue().openAsReader()) {
                        String t = JsonParser.parseReader(r).toString();
                        if (t.contains("\"conditions\":") || t.contains("\"functions\":")) out.add("old form: " + e.getKey());
                    } catch (java.io.IOException x) { throw new java.io.UncheckedIOException(x); }
                }
                for (Block b : BuiltInRegistries.BLOCK) {
                    var id = BuiltInRegistries.BLOCK.getKey(b);
                    if (!id.getNamespace().equals(BackroomsMod.MOD_ID)) continue;
                    BlockState d = b.defaultBlockState();
                    if (d.hasProperty(BlockStateProperties.SLAB_TYPE)) {
                        slabs++;
                        for (SlabType t : SlabType.values()) if (most(l, d.setValue(BlockStateProperties.SLAB_TYPE, t)) > (t == SlabType.DOUBLE ? 2 : 1)) out.add(id + " " + t + " drops too many");
                    } else if (d.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                        tall++;
                        if (most(l, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)) + most(l, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)) > 1) out.add(id + ": both halves drop it");
                    } else if (d.hasProperty(BlockStateProperties.BED_PART)) {
                        beds++;
                        if (most(l, d.setValue(BlockStateProperties.BED_PART, BedPart.HEAD)) + most(l, d.setValue(BlockStateProperties.BED_PART, BedPart.FOOT)) > 1) out.add(id + ": both ends drop it");
                    }
                }
                // a hemp plant gives a harvest only when it's grown
                Block hemp = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "hemp"));
                Item leaf = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "hemp"));
                for (BlockState st : hemp.getStateDefinition().getPossibleStates()) {
                    int age = st.getValue(BlockStateProperties.AGE_7);
                    boolean any = false;
                    for (int i = 0; i < 20; i++) any |= drops(l, st).getOrDefault(leaf, 0) > 0;
                    if (any != (age == 7)) out.add("hemp at age " + age + (any ? " gives" : " doesn't give") + " a harvest");
                }
                System.out.println("[loot] " + tables + " tables, " + slabs + " slabs, " + tall + " two high, " + beds + " two long");
                if (tables < 200 || slabs < 5) out.add("looked at hardly anything");
                return out;
            });
            if (!bad.isEmpty()) throw new AssertionError(bad.size() + ": " + bad.stream().limit(25).toList());
        }
    }

    /** The most of its own item a block in this state gives, over a few tries. */
    private static int most(ServerLevel l, BlockState s) {
        int n = 0;
        for (int i = 0; i < 4; i++) n = Math.max(n, drops(l, s).getOrDefault(s.getBlock().asItem(), 0));
        return s.getBlock().asItem() == Items.AIR ? 0 : n;
    }

    private static Map<Item, Integer> drops(ServerLevel l, BlockState s) {
        Map<Item, Integer> m = new LinkedHashMap<>();
        for (ItemStack i : Block.getDrops(s, l, new BlockPos(0, 100, 0), null, null, new ItemStack(Items.NETHERITE_PICKAXE))) m.merge(i.getItem(), i.getCount(), Integer::sum);
        return m;
    }
}
