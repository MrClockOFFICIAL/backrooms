package net.lal.backrooms.lattice;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The black block's entity type, and where it floats: one Dreamworld section in {@link Lattice#CORE_ODDS}. */
public final class LatticeCore {
    private LatticeCore() {}

    public static final EntityType<LatticeCoreEntity> TYPE;

    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lattice_core"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(LatticeCoreEntity::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).build(key));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(TYPE, LatticeCoreEntity.createAttributes());
    }

    /** Whether section (ci, cj) of the Dreamworld holds the black block. */
    public static boolean has(ServerLevel L, int ci, int cj) {
        return Math.floorMod(CollectiveBuilder.hash(L.getSeed(), ci, cj, 7777), (long) Lattice.CORE_ODDS) == 0;
    }

    /** Called once when a Dreamworld section is first built. */
    public static void rollFor(ServerLevel L, int ci, int cj, int cell) {
        if (!has(L, ci, cj)) return;
        int x = ci * cell + cell / 2, z = cj * cell + cell / 2;
        int y = 319;
        while (y > 1 && L.getBlockState(new BlockPos(x, y, z)).isAir()) y--;
        place(L, x + 0.5, y + 2, z + 0.5);
    }

    /** One block up in the air: its middle is a block and a half above the ground. */
    public static LatticeCoreEntity place(ServerLevel L, double x, double y, double z) {
        LatticeCoreEntity e = TYPE.create(L, EntitySpawnReason.TRIGGERED);
        e.setPos(x, y - 0.5, z);
        L.addFreshEntity(e);
        return e;
    }

    public static void init2() {}
}
