package net.lal.backrooms.studio;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Somebody seen in the Studio. Not a creature: it has no mind, cannot be touched or hurt, makes no sound and is never saved. {@link StudioVisitors} puts it there and takes it
 * away. KIND 0 stands and reads a sheet of paper; 1 goes about on hands and knees; 2, black and skinny, stands
 * in a room under the Rigging and looks up.
 */
public final class StudioFigure extends Entity {
    public static final int STILL = 0, CROUCHING = 1, LOOKING = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(StudioFigure.class, EntityDataSerializers.INT);
    private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_figure"));
    public static final EntityType<StudioFigure> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
            EntityType.Builder.of(StudioFigure::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(6).updateInterval(1).noSave().noLootTable().fireImmune().build(KEY));

    /** The last tick it was kept for: with nobody keeping it, it goes. */
    long kept;

    public StudioFigure(EntityType<? extends StudioFigure> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    void kind(int k) {
        entityData.set(KIND, k);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, STILL);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel L && L.getGameTime() - kept > 40) discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {}

    static void init() {}
}
