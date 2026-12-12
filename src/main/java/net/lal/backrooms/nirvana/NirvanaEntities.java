package net.lal.backrooms.nirvana;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The THC minecart: a TNT minecart that, instead of exploding, lets out a cloud of Peace. */
public final class NirvanaEntities {
    public static final EntityType<ThcMinecart> THC_MINECART;
    public static final Item THC_MINECART_ITEM;

    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "thc_minecart"));
        THC_MINECART = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<ThcMinecart>of(ThcMinecart::new, MobCategory.MISC).noLootTable().sized(0.98f, 0.7f).passengerAttachments(0.1875f).clientTrackingRange(8).build(key));
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "thc_minecart"));
        THC_MINECART_ITEM = Registry.register(BuiltInRegistries.ITEM, ik, new MinecartItem(new Item.Properties().setId(ik).stacksTo(1).spawns(THC_MINECART)));
        NirvanaItems.ALL.add(THC_MINECART_ITEM);
    }

    public static class ThcMinecart extends MinecartTNT {
        public ThcMinecart(EntityType<? extends MinecartTNT> type, Level level) {
            super(type, level);
        }

        @Override
        public BlockState getDefaultDisplayBlockState() {
            return NirvanaBlocks.THC.defaultBlockState();
        }

        @Override
        protected void explode(DamageSource source, double speed) {
            if (level() instanceof ServerLevel L) {
                NirvanaBlocks.Thc.cloud(L, getX(), getY() + 0.3, getZ());
                discard();
            }
        }

        @Override
        protected Item getDropItem() {
            return THC_MINECART_ITEM;
        }

        @Override
        public ItemStack getPickResult() {
            return new ItemStack(THC_MINECART_ITEM);
        }
    }

    public static void init() {}

    private NirvanaEntities() {}
}
