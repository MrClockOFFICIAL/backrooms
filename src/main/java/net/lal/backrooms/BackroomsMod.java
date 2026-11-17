package net.lal.backrooms;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class BackroomsMod implements ModInitializer {
    public static final String MOD_ID = "backrooms";

    private static final Identifier WALLPAPER_ID = Identifier.fromNamespaceAndPath(MOD_ID, "level0_wallpaper");

    /**
     * Backrooms Level 0 Wallpaper.
     *
     * Indestructible the same way bedrock is: a destroy time of -1 means survival
     * players can never mine it (creative players still can), the huge explosion
     * resistance stops TNT/creepers/crystals, pistons can't push or pull it, it is
     * tagged wither_immune / dragon_immune, and it drops nothing.
     */
    public static final Block LEVEL0_WALLPAPER = registerBlock(WALLPAPER_ID,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .sound(SoundType.WOOL)
                    .strength(-1.0F, 3_600_000.0F)
                    .noLootTable()
                    .pushReaction(PushReaction.IMMOVEABLE)
                    .isValidSpawn((state, level, pos, type) -> false));

    public static final Item LEVEL0_WALLPAPER_ITEM = registerBlockItem(WALLPAPER_ID, LEVEL0_WALLPAPER);

    private static Block registerBlock(Identifier id, BlockBehaviour.Properties props) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        return Registry.register(BuiltInRegistries.BLOCK, key, new Block(props.setId(key)));
    }

    private static Item registerBlockItem(Identifier id, Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item.Properties props = new Item.Properties().setId(key).useBlockDescriptionPrefix();
        return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, props));
    }

    @Override
    public void onInitialize() {
        ResourceKey<CreativeModeTab> buildingBlocks =
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("building_blocks"));
        CreativeModeTabEvents.modifyOutputEvent(buildingBlocks).register(output -> output.accept(LEVEL0_WALLPAPER_ITEM));
    }
}
