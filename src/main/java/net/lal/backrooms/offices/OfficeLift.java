package net.lal.backrooms.offices;


import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A lift's car [ANSWER 23 Dec: some of them really move]. No teleport: it is a floor that goes up and down a real shaft at {@link #SPEED}, and whoever stands on it goes with it. Both
 * sides work out where it is from the same three numbers (where it left, where it's going, when), so it's smooth for whoever is inside. The doors are blocks at each stop, open only
 * while the car is there. {@link Panel} is the button plate in it.
 */
public class OfficeLift extends Entity {
    /** Blocks a tick: four blocks a second. */
    public static final double SPEED = 0.2;
    private static final int WAIT = 40;
    private static final EntityDataAccessor<Float> FROM = SynchedEntityData.defineId(OfficeLift.class, EntityDataSerializers.FLOAT), TO = SynchedEntityData.defineId(OfficeLift.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(OfficeLift.class, EntityDataSerializers.LONG);

    public static final EntityType<OfficeLift> TYPE = reg("office_lift", EntityType.Builder.<OfficeLift>of(OfficeLift::new, MobCategory.MISC).sized(2.96f, 0.2f).clientTrackingRange(12).updateInterval(1));
    public static final EntityType<Panel> PANEL = reg("office_lift_panel", EntityType.Builder.<Panel>of(Panel::new, MobCategory.MISC).sized(0.5f, 0.8f).clientTrackingRange(4).updateInterval(1).noSave());

    private static <T extends Entity> EntityType<T> reg(String n, EntityType.Builder<T> b) {
        ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, k, b.noLootTable().fireImmune().build(k));
    }

    public static void init() {}

    /** The floors it stops at: the lowest one's floor block, how far apart they are, and how many. */
    private int base, pitch = 7, count = 1;
    private int chosen = -1, wait, then = -1, open = -1;
    private Panel panel;

    public OfficeLift(EntityType<? extends OfficeLift> t, Level l) {
        super(t, l);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FROM, 0f);
        b.define(TO, 0f);
        b.define(START, 0L);
    }

    /** Puts a car in a shaft whose middle is (x, z), at stop {@code at}. */
    public static OfficeLift put(ServerLevel L, int x, int z, int base, int pitch, int count, int at) {
        OfficeLift e = TYPE.create(L, EntitySpawnReason.EVENT);
        if (e == null) return null;
        e.base = base;
        e.pitch = pitch;
        e.count = count;
        e.setPos(x + .5, e.stopY(at), z + .5);
        e.rest();
        L.addFreshEntity(e);
        return e;
    }

    private double stopY(int k) { return base + k * pitch + .8; }                            // (its floor is level with the landing's)

    private void rest() {
        entityData.set(FROM, (float) getY());
        entityData.set(TO, (float) getY());
    }

    public boolean moving() { return Math.abs(entityData.get(TO) - getY()) > 1e-3; }

    /** The stop it's at, or the nearest. */
    public int stop() { return Math.max(0, Math.min(count - 1, (int) Math.round((getY() - .8 - base) / pitch))); }

    public int stops() { return count; }

    @Override
    public void tick() {
        // (its own last height: on a player's side, where the server last said it was comes in between, and may be behind or ahead)
        double was = level().isClientSide() && !Double.isNaN(last) ? last : getY();
        super.tick();
        if (level() instanceof ServerLevel L) think(L);
        double from = entityData.get(FROM), to = entityData.get(TO), gone = Math.max(0, level().getGameTime() - entityData.get(START)) * SPEED;
        double y = Math.abs(to - from) <= gone ? to : from + Math.signum(to - from) * gone;
        setDeltaMovement(Vec3.ZERO);
        setPos(getX(), y, getZ());
        last = y;
        if (y != was) still = 0;
        if (still < 40) { still++; carry(was, y); }                                       // (and for a while after it stops, for anybody who has slipped)
        if (panel != null && !panel.isRemoved()) panel.setPos(getX() + 1.3, y + 1.1, getZ() + .7);
    }

    /** Where it was a tick ago, and how long it's been standing. */
    private double last = Double.NaN;
    private int still = 40;

    /** Whoever stands on it goes with it. Each player's own game moves them; the server moves the rest. */
    private void carry(double was, double now) {
        AABB in = new AABB(getX() - 1.5, Math.min(was, now) - .4, getZ() - 1.5, getX() + 1.5, Math.max(was, now) + 2.9, getZ() + 1.5);
        for (Entity e : level().getEntities(this, in, q -> !(q instanceof Panel) && !q.isPassenger() && !q.isSpectator())) {
            boolean mine = level().isClientSide() ? e instanceof Player p && p.isLocalPlayer() : !(e instanceof Player);
            e.resetFallDistance();
            if (!mine || e.getY() > was + .2 + .45 || e.getDeltaMovement().y > .1) continue;       // (jumping: let them)
            if (was == now && e.getY() >= now + getBbHeight() - .01) continue;                     // (standing on it, and it's standing still)
            e.setPos(e.getX(), now + getBbHeight(), e.getZ());
            if (e.getDeltaMovement().y < 0) e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1));
            e.setOnGround(true);
        }
    }

    // ------------------------------------------------------------------ the server's part

    private void think(ServerLevel L) {
        if (panel == null || panel.isRemoved()) {
            panel = PANEL.create(L, EntitySpawnReason.EVENT);
            if (panel != null) { panel.lift = this; panel.setPos(getX() + 1.3, getY() + 1.1, getZ() + .7); L.addFreshEntity(panel); }
        }
        if (moving()) return;
        int at = stop();
        if (open != at) {                                                                // just come to rest: the doors
            doors(L, at, true);
            open = at;
            if (tickCount > 5) sound(L, OfficeSounds.LIFT_BELL, .5f);
            if (then >= 0) { chosen = then; then = -1; wait = 90; }                       // (it stopped where nobody asked; it goes on by itself)
        }
        if (chosen < 0 && tickCount % 40 == 0 && at > 0) for (Player p : L.players())                 // somebody in the shaft, under it: down to them
            if (!p.isSpectator() && Math.abs(p.getX() - getX()) < 1.5 && Math.abs(p.getZ() - getZ()) < 1.5 && p.getY() < getY() - 2 && p.getY() > base - 2) { chosen = 0; wait = 20; }
        if (chosen < 0 || --wait > 0) return;
        if (chosen == at) { chosen = -1; return; }
        for (Player p : L.players()) if (Math.abs(p.getX() - getX()) < 1.9 && p.getZ() > getZ() + 1.1 && p.getZ() < getZ() + 2.8 && Math.abs(p.getY() - getY()) < 3) { wait = 10; return; }   // somebody in the doorway
        doors(L, at, false);
        open = -1;
        int to = chosen;
        chosen = -1;
        if (Math.abs(to - at) > 1 && OfficeConfig.get().oddStop > 0 && random.nextInt(OfficeConfig.get().oddStop) == 0) { then = to; to = at + Integer.signum(to - at) * (1 + random.nextInt(Math.abs(to - at) - 1)); }
        entityData.set(FROM, (float) getY());
        entityData.set(TO, (float) stopY(to));
        entityData.set(START, L.getGameTime());
        sound(L, OfficeSounds.LIFT_RUN, .5f);
    }

    private void sound(ServerLevel L, net.minecraft.sounds.SoundEvent s, float v) {
        L.playSound(null, getX(), getY() + 1.5, getZ(), s, SoundSource.BLOCKS, v, 1f);
    }

    private void doors(ServerLevel L, int k, boolean open) {
        int y = base + k * pitch + 1;
        boolean any = false;
        for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy < 2; dy++) {
            BlockPos p = new BlockPos(blockPosition().getX() + dx, y + dy, blockPosition().getZ() + 2);
            BlockState s = L.getBlockState(p);
            if (s.is(OfficeProps.LIFT_DOOR) && s.getValue(OfficeProps.LiftDoor.OPEN) != open) { L.setBlock(p, s.setValue(OfficeProps.LiftDoor.OPEN, open), 3); any = true; }
        }
        if (any) sound(L, OfficeSounds.LIFT_DOOR, .5f);
    }

    /** A button inside: the next floor each time it's pressed; it leaves two seconds after the last press. */
    public void press(ServerPlayer p) {
        if (moving()) return;
        int at = stop(), c = chosen < 0 ? at : chosen;
        do c = (c + 1) % count; while (c == at && count > 1);
        chosen = c;
        then = -1;
        wait = WAIT;
        sound((ServerLevel) level(), net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, .3f);
        p.sendOverlayMessage(Component.literal(count == 2 ? c == 0 ? "\u2193" : "\u2191" : "" + (c + 1)));
    }

    /** The button on a landing. */
    void call(int y) {
        int k = Math.max(0, Math.min(count - 1, Math.round((y - 2 - base) / (float) pitch)));
        if (moving()) { then = k; return; }
        chosen = k;
        wait = 8;
    }

    /** The nearest car whose shaft is by a landing's button, called to it. */
    public static boolean callTo(ServerLevel L, BlockPos button) {
        OfficeLift best = null;
        double d = 1e9;
        for (OfficeLift e : L.getEntitiesOfClass(OfficeLift.class, new AABB(button.getX() - 9, L.getMinY(), button.getZ() - 6, button.getX() + 10, L.getMaxY(), button.getZ() + 3))) {
            double q = Math.abs(e.getY() - button.getY()) + e.distanceToSqr(e.getX(), e.getY(), button.getZ()) * .1 + Math.abs(e.getX() - button.getX()) * 3;
            if (button.getY() - 1 < e.base - 3 || button.getY() - 1 > e.base + (e.count - 1) * e.pitch + 3 || q > d) continue;
            d = q;
            best = e;
        }
        if (best == null) return false;
        best.call(button.getY());
        return true;
    }

    // ------------------------------------------------------------------ an entity that is a floor

    @Override
    public boolean canBeCollidedWith(Entity by) { return !(by instanceof OfficeLift) && !(by instanceof Panel); }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        out.putInt("base", base);
        out.putInt("pitch", pitch);
        out.putInt("count", count);
        out.putInt("going", moving() ? (int) Math.round((entityData.get(TO) - .8 - base) / pitch) : -1);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        base = in.getIntOr("base", 0);
        pitch = Math.max(1, in.getIntOr("pitch", 7));
        count = Math.max(1, in.getIntOr("count", 1));
        int going = in.getIntOr("going", -1);
        rest();
        if (going >= 0) {                                                                 // saved half way: it goes on
            entityData.set(TO, (float) stopY(going));
            entityData.set(START, level().getGameTime());
        }
    }

    /** The plate of buttons on the car's wall: only there to be pressed. */
    public static class Panel extends Entity {
        OfficeLift lift;

        public Panel(EntityType<? extends Panel> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }

        @Override
        public void tick() {
            super.tick();
            if (level() instanceof ServerLevel && (lift == null || lift.isRemoved())) discard();
        }

        @Override
        public InteractionResult interact(Player p, InteractionHand h, Vec3 at) {
            if (p instanceof ServerPlayer sp && lift != null && h == InteractionHand.MAIN_HAND) lift.press(sp);
            return InteractionResult.SUCCESS;
        }

        @Override
        public boolean isPickable() { return true; }

        @Override
        public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder b) {}

        @Override
        protected void addAdditionalSaveData(ValueOutput out) {}

        @Override
        protected void readAdditionalSaveData(ValueInput in) {}
    }
}
