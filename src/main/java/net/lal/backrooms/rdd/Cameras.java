package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.mind.Director;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The facility's security cameras and the handheld radio. A camera is mounted on a wall and sweeps the hall in front of it; the
 * research computer's CAMERAS program shows what each camera near it sees, live (a coarse black-and-white picture, worked out from
 * the world on the viewer's own client). Now and then a camera does what it shouldn't: turns to stare down an empty hall, or follows
 * someone. The radio hisses, louder near her, and picks up things: a carrier tone, numbers that are coordinates, the PA, far off.
 */
public final class Cameras {
    private Cameras() {}

    /** How far a computer sees cameras, and how far a camera sees. */
    public static final int LINK_RANGE = 48, SIGHT = 40;

    // ---------------------------------------------------------------- the camera

    public static class Camera extends HorizontalDirectionalBlock implements EntityBlock {
        static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(java.util.Map.of(
                Direction.NORTH, Block.box(4, 4, 8, 12, 14, 16), Direction.SOUTH, Block.box(4, 4, 0, 12, 14, 8),
                Direction.EAST, Block.box(0, 4, 4, 8, 14, 12), Direction.WEST, Block.box(8, 4, 4, 16, 14, 12)));

        public Camera(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        /** It goes on a wall, looking out of it (or, on a floor or ceiling, the way you're looking). */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Direction d = ctx.getClickedFace();
            if (d.getAxis().isVertical()) d = ctx.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING, d);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new CameraEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() || type != CAMERA_ENTITY ? null : (l, p, s, be) -> ((CameraEntity) be).serverTick((ServerLevel) l);
        }
    }

    /** Sweeping (the default), following someone, or staring at a spot. */
    public static final int SWEEP = 0, TRACK = 1, STARE = 2;

    public static class CameraEntity extends BlockEntity {
        public int mode, trackId;
        public float stareYaw, starePitch;
        public long until;
        /** On the client: where it's actually pointing (it turns smoothly to where it wants to). */
        public float shownYaw = Float.NaN, shownPitch;
        public long shownAt;

        public CameraEntity(BlockPos pos, BlockState state) {
            super(CAMERA_ENTITY, pos, state);
        }

        public Direction facing() {
            return getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        }

        /** The lens: just out from the wall, below the mount. */
        public Vec3 eye() {
            Direction f = facing();
            return Vec3.atCenterOf(worldPosition).add(f.getStepX() * 0.15, 0.05, f.getStepZ() * 0.15);
        }

        /** Where it wants to point, now (yaw as Minecraft's: 0 south, 90 west). */
        public float[] aim(long time, java.util.function.IntFunction<Entity> entity) {
            float base = facing().toYRot();
            if (mode == TRACK && time < until) {
                Entity e = entity.apply(trackId);
                if (e != null) {
                    Vec3 d = e.getEyePosition().subtract(eye());
                    float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                    float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                    float off = Mth.wrapDegrees(yaw - base);
                    return new float[]{base + Math.clamp(off, -80, 80), Math.clamp(pitch, -30, 60)};
                }
            }
            if (mode == STARE && time < until) return new float[]{stareYaw, starePitch};
            long phase = worldPosition.asLong() * 7919L;
            float sweep = 50 * Mth.sin((float) ((time + Math.floorMod(phase, 400)) * Math.PI * 2 / 400));
            return new float[]{base + sweep, 18};
        }

        void set(int mode, int trackId, float yaw, float pitch, long until) {
            this.mode = mode;
            this.trackId = trackId;
            this.stareYaw = yaw;
            this.starePitch = pitch;
            this.until = until;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        public void track(Entity e, int ticks) {
            set(TRACK, e.getId(), 0, 0, level.getGameTime() + ticks);
        }

        void serverTick(ServerLevel L) {
            LOADED.put(this, Boolean.TRUE);
            long now = L.getGameTime();
            if (mode != SWEEP && now >= until) set(SWEEP, 0, 0, 0, 0);
            if (mode != SWEEP || (now + worldPosition.hashCode()) % 20 != 0) return;
            RandomSource r = L.getRandom();
            // now and then it turns, and stares down the emptiest hall it can see, for a while (a minute every couple of hours)
            if (r.nextInt(360) == 0) {
                float best = 0, by = 0;
                Vec3 eye = eye();
                for (int k = -4; k <= 4; k++) {
                    float yaw = facing().toYRot() + k * 18;
                    Vec3 dir = Vec3.directionFromRotation(10, yaw);
                    var hit = L.clip(new ClipContext(eye, eye.add(dir.scale(SIGHT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                    float dist = (float) hit.getLocation().distanceTo(eye);
                    if (dist > best) { best = dist; by = yaw; }
                }
                set(STARE, 0, by, 8, now + 400 + r.nextInt(800));
                return;
            }
            // and rarer still, it follows someone it can see
            if (r.nextInt(900) == 0) {
                for (ServerPlayer p : L.players())
                    if (sees(L, p)) { track(p, 200 + r.nextInt(400)); return; }
            }
        }

        /** Whether someone's in its sight (in range, in front of the wall it's on, nothing in the way). */
        public boolean sees(Level L, Entity e) {
            Vec3 eye = eye(), to = e.getEyePosition();
            if (to.distanceTo(eye) > SIGHT) return false;
            Direction f = facing();
            if ((to.x - eye.x) * f.getStepX() + (to.z - eye.z) * f.getStepZ() < 0) return false;
            return L.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
        }

        @Override
        public void setRemoved() {
            LOADED.remove(this);
            super.setRemoved();
        }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putInt("mode", mode);
            out.putInt("track", trackId);
            out.putFloat("yaw", stareYaw);
            out.putFloat("pitch", starePitch);
            out.putLong("until", until);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            mode = in.getIntOr("mode", 0);
            trackId = in.getIntOr("track", 0);
            stareYaw = in.getFloatOr("yaw", 0);
            starePitch = in.getFloatOr("pitch", 0);
            until = in.getLongOr("until", 0);
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
            return saveCustomOnly(registries);
        }
    }

    /** The cameras running on the server (each ticks itself in). */
    static final java.util.Map<CameraEntity, Boolean> LOADED = Collections.synchronizedMap(new WeakHashMap<>());

    static List<CameraEntity> loaded(Level L) {
        List<CameraEntity> out = new ArrayList<>();
        synchronized (LOADED) {
            for (CameraEntity c : LOADED.keySet()) if (c.getLevel() == L && !c.isRemoved()) out.add(c);
        }
        return out;
    }

    /** The cameras a computer at this spot is linked to: the nearest few, in range, in order of distance. */
    public static List<BlockPos> near(Level L, BlockPos at) {
        List<CameraEntity> cs = loaded(L);
        cs.removeIf(c -> c.getBlockPos().distSqr(at) > LINK_RANGE * LINK_RANGE);
        cs.sort(java.util.Comparator.comparingDouble(c -> c.getBlockPos().distSqr(at)));
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < Math.min(8, cs.size()); i++) out.add(cs.get(i).getBlockPos());
        return out;
    }

    /** Every camera that can see this player turns and follows them, for a while. Returns how many did. */
    public static int trackPlayer(ServerPlayer p, int ticks) {
        int n = 0;
        for (CameraEntity c : loaded(p.level()))
            if (c.sees(p.level(), p)) { c.track(p, ticks); n++; }
        return n;
    }

    /**
     * The surveillance encounter: a player at a research computer, a camera that can see them; on its feed (and only on that feed,
     * and only on their screen) she stands right behind them, and the computer opens the program by itself. The camera follows
     * them; the computer reports someone there. Turn round: nobody.
     */
    public static boolean surveillance(ServerPlayer p) {
        ServerLevel L = (ServerLevel) p.level();
        BlockPos computer = null;
        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-6, -2, -6), p.blockPosition().offset(6, 2, 6)))
            if (L.getBlockState(q).getBlock() instanceof RddBlocks.Computer) { computer = q.immutable(); break; }
        if (computer == null) return false;
        CameraEntity cam = null;
        for (BlockPos c : near(L, computer))
            if (L.getBlockEntity(c) instanceof CameraEntity ce && ce.sees(L, p)) { cam = ce; break; }
        if (cam == null) return false;
        // right behind them, as the camera sees it: on the far side of them from the lens
        Vec3 away = p.position().subtract(cam.eye()).multiply(1, 0, 1).normalize();
        Vec3 spot = p.position().add(away.scale(1.6));
        CompoundTag t = new CompoundTag();
        t.putString("type", "surveil");
        t.putLong("camera", cam.getBlockPos().asLong());
        t.putDouble("x", spot.x);
        t.putDouble("y", p.getY());
        t.putDouble("z", spot.z);
        t.putInt("ticks", 400);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new net.lal.backrooms.momo.mind.Perception.Payload(t));
        cam.track(p, 400);
        Director.rddAnomaly(p, 2, 400);
        surveillances++;
        return true;
    }

    /** Test hook. */
    public static int surveillances;

    // ---------------------------------------------------------------- the radio

    /** A handheld radio: on or off (use it). While it's on and in your hand or hotbar, it hisses; she makes it worse. */
    public static class Radio extends Item {
        public Radio(Item.Properties p) {
            super(p);
        }

        public static boolean on(ItemStack s) {
            return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("radio_on", false);
        }

        public static void setOn(ItemStack s, boolean on) {
            CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putBoolean("radio_on", on));
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack s = player.getItemInHand(hand);
            boolean on = !on(s);
            if (!level.isClientSide()) {
                setOn(s, on);
                level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, on ? 1.6f : 1.2f);
                if (player instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.translatable(on ? "item.backrooms.radio.on" : "item.backrooms.radio.off"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Whether this player is carrying a radio that's on (hand or hotbar). */
    public static boolean radioOn(Player p) {
        for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).is(RADIO) && Radio.on(p.getInventory().getItem(i))) return true;
        return p.getOffhandItem().is(RADIO) && Radio.on(p.getOffhandItem());
    }

    /** Something comes through a player's radio: 0 a carrier tone, 1 numbers (these, read out in pips), 2 the PA, far off. */
    public static boolean radio(ServerPlayer p, int kind, String numbers) {
        if (!radioOn(p)) return false;
        CompoundTag t = new CompoundTag();
        t.putString("type", "radio");
        t.putInt("kind", kind);
        t.putString("numbers", numbers == null ? "" : numbers);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new net.lal.backrooms.momo.mind.Perception.Payload(t));
        radioEvents++;
        return true;
    }

    /** Test hook. */
    public static int radioEvents;

    // ---------------------------------------------------------------- registration

    static <T extends Block> T block(String id, java.util.function.Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties props) {
        Identifier rid = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id);
        ResourceKey<Block> bkey = ResourceKey.create(Registries.BLOCK, rid);
        T b = Registry.register(BuiltInRegistries.BLOCK, bkey, make.apply(props.setId(bkey)));
        ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, rid);
        Registry.register(BuiltInRegistries.ITEM, ikey, new BlockItem(b, Rdd.lore(new Item.Properties(), id).rarity(Rarity.UNCOMMON).setId(ikey).useBlockDescriptionPrefix()));
        return b;
    }

    public static final Camera CAMERA = block("security_camera", Camera::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL)
            .strength(2f, 6f).noOcclusion());

    public static final BlockEntityType<CameraEntity> CAMERA_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "security_camera"), new BlockEntityType<>(CameraEntity::new, Set.of(CAMERA)));

    public static final Item RADIO;

    static {
        Identifier rid = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "radio");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, rid);
        RADIO = Registry.register(BuiltInRegistries.ITEM, key, new Radio(Rdd.lore(new Item.Properties(), "radio").stacksTo(1).setId(key)));
    }

    public static void init() {}

    public static void clear() {
        LOADED.clear();
    }
}
