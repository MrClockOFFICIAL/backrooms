package net.lal.backrooms.momo;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registers Momo, her apparition and her spawn egg. */
public final class MomoEntities {
    public static final EntityType<MomoEntity> MOMO = register("momo",
            EntityType.Builder.of(MomoEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.5f).eyeHeight(1.35f)
                    .clientTrackingRange(8)
                    .noSave());                         // never written to disk

    public static final EntityType<MomoApparition> MOMO_APPARITION = register("momo_apparition",
            EntityType.Builder.of(MomoApparition::new, MobCategory.MISC)
                    .sized(0.6f, 1.5f).eyeHeight(1.35f)
                    .clientTrackingRange(8)
                    .noSave().noSummon());

    /** Her young, in her den in the Fisher Mill's basement (saved with the world, unlike her). */
    public static final EntityType<net.lal.backrooms.fisher_mill.MomolingEntity> MOMOLING = register("momoling",
            EntityType.Builder.of(net.lal.backrooms.fisher_mill.MomolingEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.5f).eyeHeight(1.35f)
                    .clientTrackingRange(8));

    /** The pulsing blob in the Fisher Mill's muddy basement, and the three-legged thing inside it. */
    public static final EntityType<net.lal.backrooms.fisher_mill.SlimeBlobEntity> SLIME_BLOB = register("slime_blob",
            EntityType.Builder.of(net.lal.backrooms.fisher_mill.SlimeBlobEntity::new, MobCategory.MONSTER)
                    .sized(2.4f, 0.6f).eyeHeight(0.4f)
                    .clientTrackingRange(8));

    public static final EntityType<net.lal.backrooms.fisher_mill.SlimeWalkerEntity> SLIME_WALKER = register("slime_walker",
            EntityType.Builder.of(net.lal.backrooms.fisher_mill.SlimeWalkerEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 2.9f).eyeHeight(2.6f)              // drawn 4 blocks tall; it stoops through doorways
                    .clientTrackingRange(10));

    public static final Item MOMO_SPAWN_EGG = registerEgg();

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    private static Item registerEgg() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_spawn_egg"));
        return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(MOMO)));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(MOMO, AbstractMomo.createAttributes());
        FabricDefaultAttributeRegistry.register(MOMO_APPARITION, AbstractMomo.createAttributes());
        FabricDefaultAttributeRegistry.register(MOMOLING, net.lal.backrooms.fisher_mill.MomolingEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SLIME_BLOB, net.lal.backrooms.fisher_mill.SlimeBlobEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SLIME_WALKER, net.lal.backrooms.fisher_mill.SlimeWalkerEntity.createAttributes());
        net.lal.backrooms.fisher_mill.BlobSounds.init();
    }

    private MomoEntities() {}
}
