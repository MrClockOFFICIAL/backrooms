package net.lal.backrooms.clock;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The clock guy's entity type and its one sound, a small tick. */
public final class ClockMen {
    private ClockMen() {}

    public static final EntityType<ClockManEntity> TYPE;
    public static final EntityType<CarEntity> CAR;
    public static final SoundEvent TICK;

    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_man"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(ClockManEntity::new, MobCategory.MISC).sized(0.9f, 2.3f).clientTrackingRange(10).build(key));
        ResourceKey<EntityType<?>> carKey = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "suburb_car"));
        CAR = Registry.register(BuiltInRegistries.ENTITY_TYPE, carKey,
                EntityType.Builder.of(CarEntity::new, MobCategory.MISC).sized(2.0f, 1.6f).clientTrackingRange(10).updateInterval(1).build(carKey));
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "entity.backrooms.clock_man.tick");
        TICK = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(TYPE, ClockManEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CAR, CarEntity.createAttributes());
    }
}
