package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.Level1Sounds;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Halls' crates. They come when nobody's looking, behind you or round a corner, and once nobody's near and nobody's seen one for a minute it's gone again
 * with whatever was left in it. Crouch to look in one safely; reach in without looking and you find the glass with your hand.
 */
public final class Crates {
    private Crates() {}

    /** Which of the six stencils, and how big (0 low, 1 middling, 2 a whole block). */
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 5), SIZE = IntegerProperty.create("size", 0, 2);
    static final int RATIONS = 0, MEDICAL = 1, PARTS = 2;
    private static final VoxelShape[] SHAPE = {Block.box(3, 0, 4, 13, 8, 12), Block.box(1, 0, 2, 15, 11, 14), Block.box(0, 0, 0, 16, 15, 16)}, TURNED = {Block.box(4, 0, 3, 12, 8, 13), Block.box(2, 0, 1, 14, 11, 15), Block.box(0, 0, 0, 16, 15, 16)};

    public static final Block CRATE = BackroomsMod.register("hall_crate", Box::new, HallBlocks.thing(MapColor.WOOD, SoundType.WOOD));
    /** A bay of the warehouse's shelving: four posts and a board, and a crate can be under it as well as on it. */
    public static final Block RACK = BackroomsMod.register("hall_rack", p -> new net.lal.backrooms.pipes.PipeBlocks.Thing(p, Shapes.or(Block.box(0, 13.6, 0, 16, 16, 16), Block.box(0, 0, 0, 1.2, 14, 1.2), Block.box(14.8, 0, 0, 16, 14, 1.2), Block.box(0, 0, 14.8, 1.2, 14, 16), Block.box(14.8, 0, 14.8, 16, 14, 16)), HallBlocks.AXIS), HallBlocks.thing(MapColor.COLOR_BLUE, SoundType.METAL));
    public static final BlockEntityType<Inside> INSIDE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "hall_crate"), FabricBlockEntityTypeBuilder.create(Inside::new, CRATE).build());

    /** The crates that are loaded, and when the next try is for each player. */
    private static final Set<Inside> LOADED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    /** Those there are, where anybody is. */
    public static List<BlockPos> all(ServerLevel L) { return LOADED.stream().filter(c -> c.getLevel() == L && !c.isRemoved()).map(BlockEntity::getBlockPos).toList(); }
    /** Test hooks: none come or go by themselves; how many have. */
    public static volatile boolean paused;
    public static int came, went;

    public static void init() {
        HallItems.init();
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, l) -> { if (be instanceof Inside c) LOADED.add(c); });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, l) -> { if (be instanceof Inside c) LOADED.remove(c); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { ServerLevel L = Level1.level(s); if (L != null) Flickers.end(L); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { LOADED.clear(); NEXT.clear(); });
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {                                               // (before the item in hand: you can crouch with a crowbar)
            if (p.isSpectator() || !l.getBlockState(hit.getBlockPos()).is(CRATE)) return InteractionResult.PASS;
            if (p.isShiftKeyDown() && p.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BlockItem) return InteractionResult.PASS;
            if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && l instanceof ServerLevel L && p instanceof ServerPlayer sp && L.getBlockEntity(hit.getBlockPos()) instanceof Inside c) c.used(L, sp);
            return InteractionResult.SUCCESS;
        });
    }

    // ------------------------------------------------------------------ the crate

    static final class Box extends net.lal.backrooms.pipes.PipeBlocks.Thing implements EntityBlock {
        Box(Properties p) { super(p, SHAPE[2], HallBlocks.FACING, LOOK, HallBlocks.OPEN, SIZE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return (s.getValue(HallBlocks.FACING).getAxis() == Direction.Axis.Z ? SHAPE : TURNED)[s.getValue(SIZE)]; }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(HallBlocks.FACING, c.getHorizontalDirection().getOpposite()).setValue(SIZE, 1); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Inside(p, s); }
    }

    public static final class Inside extends RandomizableContainerBlockEntity {
        public static final int ROOM = 9, BY_HAND = 14, WITH_CROWBAR = 2;
        private NonNullList<ItemStack> items = NonNullList.withSize(ROOM, ItemStack.EMPTY);
        /** Put there by the Halls (only those go again); already filled; how long nobody's seen it, in ticks. */
        public boolean placed, filled;
        public int unseen;
        private final Set<UUID> looked = new HashSet<>();
        /** Who has had it open; when it came; and whether anybody has seen it since. */
        private final Set<UUID> opened = new HashSet<>();
        private long since = Long.MIN_VALUE;
        private boolean met;
        private int pried;
        private long lastPried;

        public Inside(BlockPos p, BlockState s) { super(INSIDE, p, s); }

        /** Shut: another pull at the lid (held down, one every few ticks; the crowbar makes short work of it). Open: a look, or a hand in it. */
        public void used(ServerLevel L, ServerPlayer p) {
            boolean careful = p.isShiftKeyDown();
            if (getBlockState().getValue(HallBlocks.OPEN)) {
                if (careful) look(p); else reach(L, p);
                return;
            }
            boolean bar = p.getMainHandItem().is(Level1Items.CROWBAR) || p.getOffhandItem().is(Level1Items.CROWBAR);
            long now = L.getGameTime();
            if (now - lastPried > 12) pried = 0;
            lastPried = now;
            pried++;
            if (pried % 4 == 1) L.playSound(null, worldPosition, Level1Sounds.CRATE_PRY, SoundSource.BLOCKS, .7f, .9f + L.getRandom().nextFloat() * .2f);
            if (pried < (bar ? WITH_CROWBAR : BY_HAND)) return;
            pried = 0;
            if (bar) { ItemStack c = p.getMainHandItem().is(Level1Items.CROWBAR) ? p.getMainHandItem() : p.getOffhandItem(); c.hurtAndBreak(1, p, c == p.getMainHandItem() ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND); }
            open(L, p, careful);
        }

        public void open(ServerLevel L, ServerPlayer p, boolean careful) {
            fill(L);
            L.playSound(null, worldPosition, Level1Sounds.CRATE_OPEN, SoundSource.BLOCKS, .9f, 1);
            if (!careful && has(HallItems.CHARGE)) { blow(L); return; }
            L.setBlock(worldPosition, getBlockState().setValue(HallBlocks.OPEN, true), Block.UPDATE_ALL);
            shown();
            opened.add(p.getUUID());
            if (careful) look(p);
        }

        /** What's in it, by where it is, the first time that matters. */
        public void fill(ServerLevel L) {
            if (filled) return;
            filled = true;
            boolean back = false;
            for (Direction d : Direction.Plane.HORIZONTAL) back |= L.getBlockState(worldPosition.relative(d)).is(RACK);
            List<ItemStack> l = contents(L.getRandom(), Level1.sector(L, worldPosition.getX(), worldPosition.getZ()), getBlockState().getValue(LOOK), back);
            for (int i = 0; i < ROOM && i < l.size(); i++) items.set(i, l.get(i));
            setChanged();
        }

        private boolean has(Item i) { for (ItemStack s : items) if (s.is(i)) return true; return false; }

        /** Crouching: what's in it, and nothing touched. */
        private void look(ServerPlayer p) {
            looked.add(p.getUUID());
            if (has(HallItems.SHARDS) || has(HallItems.NITROGEN) || has(HallItems.JAR) || has(HallItems.CHARGE)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "crate_looked");
            List<String> in = new ArrayList<>();
            for (ItemStack s : items) if (!s.isEmpty()) in.add((s.getCount() > 1 ? s.getCount() + " " : "") + s.getHoverName().getString());
            p.sendOverlayMessage(Component.literal(in.isEmpty() ? "Empty." : String.join(", ", in)));
        }

        /** A hand in it. If you haven't looked, whatever's sharp, loose or cold finds it first. */
        private void reach(ServerLevel L, ServerPlayer p) {
            Settlements.took(p, worldPosition);
            L.playSound(null, worldPosition, Level1Sounds.CRATE_STRAW, SoundSource.BLOCKS, .6f, .9f + L.getRandom().nextFloat() * .2f);
            if (has(HallItems.ROBOT)) L.playSound(null, worldPosition, Level1Sounds.CRATE_ROBOT, SoundSource.BLOCKS, .5f, 1);
            if (looked.add(p.getUUID()) && !p.isCreative()) harm(L, p);
            p.openMenu(this);
        }

        public void harm(ServerLevel L, ServerPlayer p) {
            if (has(HallItems.SHARDS)) {
                p.hurtServer(L, L.damageSources().generic(), 2);
                p.addEffect(new MobEffectInstance(HallItems.BLEEDING, 300));
                L.playSound(null, worldPosition, Level1Sounds.CRATE_GLASS, SoundSource.BLOCKS, .8f, 1);
            }
            if (has(HallItems.NITROGEN)) {
                p.hurtServer(L, L.damageSources().freeze(), 3);
                p.setTicksFrozen(Math.max(p.getTicksFrozen(), 260));
                L.playSound(null, worldPosition, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.BLOCKS, .6f, 1f);
            }
            if (has(HallItems.JAR)) {
                AreaEffectCloud c = new AreaEffectCloud(L, worldPosition.getX() + .5, worldPosition.getY() + .8, worldPosition.getZ() + .5);
                c.setRadius(2.5f); c.setDuration(160); c.setWaitTime(0); c.setRadiusPerTick(-2f / 160);
                c.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); c.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200));
                c.setCustomParticle(ParticleTypes.SNEEZE);
                L.addFreshEntity(c);
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200));
                L.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f, .7f);
            }
        }

        private void blow(ServerLevel L) {
            items.clear();
            L.removeBlock(worldPosition, false);
            L.explode(null, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, 3, Level.ExplosionInteraction.NONE);
        }

        private void shown() { if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

        @Override
        public void setChanged() { super.setChanged(); if (level != null && !level.isClientSide() && getBlockState().getValue(HallBlocks.OPEN)) shown(); }

        /** What's drawn in it. */
        public List<ItemStack> seen() { return items; }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            ContainerHelper.saveAllItems(out, items);
            out.putBoolean("placed", placed); out.putBoolean("filled", filled); out.putInt("unseen", unseen);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            items = NonNullList.withSize(ROOM, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(in, items);
            placed = in.getBooleanOr("placed", false); filled = in.getBooleanOr("filled", false); unseen = in.getIntOr("unseen", 0);
        }

        /** (Shut, nobody's told what's in it.) */
        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider r) { return getBlockState().getValue(HallBlocks.OPEN) ? saveCustomOnly(r) : new CompoundTag(); }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override
        public int getContainerSize() { return ROOM; }

        @Override
        protected NonNullList<ItemStack> getItems() { return items; }

        @Override
        protected void setItems(NonNullList<ItemStack> l) { items = l; }

        @Override
        protected Component getDefaultName() { return Component.translatable("block.backrooms.hall_crate"); }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new ChestMenu(MenuType.GENERIC_9x1, id, inv, this, 1); }
    }

    // ------------------------------------------------------------------ what's in them

    /** Useful, junk or harmful, by the sector (0 to 4), leaning to what's stencilled on it; one hidden at the back of a shelf is always useful, and there's more in it. */
    static List<ItemStack> contents(RandomSource r, int sector, int look, boolean hidden) {
        HallsConfig cfg = HallsConfig.get();
        int[] odds = switch (sector) { case 0 -> cfg.aquilaCrates; case 1 -> cfg.gildCrates; case 2 -> cfg.gothicCrates; default -> cfg.otherCrates; };
        List<ItemStack> out = new ArrayList<>();
        if (!hidden && cfg.explosives > 0 && r.nextInt(cfg.explosives) == 0) { out.add(new ItemStack(HallItems.CHARGE)); out.add(new ItemStack(HallItems.STRAW, 2)); return out; }
        int roll = r.nextInt(100);
        if (hidden || roll < odds[0]) for (int n = hidden ? 5 : 2 + r.nextInt(2); n > 0; n--) add(out, useful(r, look, hidden));
        else if (roll < 100 - odds[1]) for (int n = 1 + r.nextInt(3); n > 0; n--) add(out, junk(r));
        else {
            add(out, new ItemStack(switch (r.nextInt(3)) { case 0 -> HallItems.SHARDS; case 1 -> HallItems.JAR; default -> HallItems.NITROGEN; }, 1 + r.nextInt(3)));
            if (r.nextBoolean()) add(out, useful(r, look, false));
            add(out, junk(r));
        }
        if (r.nextInt(3) > 0) add(out, new ItemStack(HallItems.STRAW, 1 + r.nextInt(3)));
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.LEVEL1, r, out);
        return out;
    }

    /** Test hook: of so many crates in a sector, how many are {useful or junk, harmful, explosive}. */
    public static int[] odds(RandomSource r, int sector, int of) {
        int[] n = new int[3];
        for (int i = 0; i < of; i++) {
            List<ItemStack> l = contents(r, sector, 3 + r.nextInt(3), false);
            n[l.stream().anyMatch(s -> s.is(HallItems.CHARGE)) ? 2 : l.stream().anyMatch(s -> s.is(HallItems.SHARDS) || s.is(HallItems.JAR) || s.is(HallItems.NITROGEN)) ? 1 : 0]++;
        }
        return n;
    }

    private static void add(List<ItemStack> to, ItemStack s) {
        for (ItemStack q : to) if (ItemStack.isSameItemSameComponents(q, s) && q.getCount() + s.getCount() <= q.getMaxStackSize()) { q.grow(s.getCount()); return; }
        to.add(s);
    }

    private static ItemStack useful(RandomSource r, int look, boolean good) {
        if (r.nextInt(5) < 3) switch (look) {
            case RATIONS -> { return r.nextBoolean() ? new ItemStack(HallItems.FLASK, 2 + r.nextInt(3)) : new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(4)); }
            case MEDICAL -> { return r.nextInt(3) > 0 ? new ItemStack(HallItems.BANDAGE, 1 + r.nextInt(3)) : new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.HERBAL_SALVE); }
            case PARTS -> { return switch (r.nextInt(4)) { case 0 -> new ItemStack(Lights.BATTERY, 1 + r.nextInt(3)); case 1 -> new ItemStack(CampItems.DUCT_TAPE); case 2 -> new ItemStack(Level1Items.SCRAP_ALLOY, 1 + r.nextInt(3)); default -> new ItemStack(CampItems.ROPE, 1 + r.nextInt(2)); }; }
            default -> {}
        }
        int t = r.nextInt(100);
        if (good) t = 60 + r.nextInt(40);
        return t < 22 ? new ItemStack(HallItems.FLASK, 2 + r.nextInt(3)) : t < 40 ? new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(3)) : t < 52 ? new ItemStack(Lights.BATTERY, 1 + r.nextInt(3))
                : t < 62 ? new ItemStack(Level1Items.GLOW_STICK, 1 + r.nextInt(3)) : t < 71 ? new ItemStack(HallItems.BANDAGE, 1 + r.nextInt(2)) : t < 79 ? new ItemStack(CampItems.ROPE, 1 + r.nextInt(3))
                : t < 85 ? new ItemStack(Level1Items.YARN_BALL) : t < 91 ? new ItemStack(Lights.FLASHLIGHT) : t < 96 ? new ItemStack(Level1Items.CROWBAR) : new ItemStack(HallItems.BACKPACK);
    }

    private static ItemStack junk(RandomSource r) {
        return switch (r.nextInt(8)) {
            case 0, 1 -> new ItemStack(HallItems.STRAW, 2 + r.nextInt(6));
            case 2 -> new ItemStack(Items.GLASS_PANE, 1 + r.nextInt(6));
            case 3 -> new ItemStack(HallItems.ROBOT, 1 + r.nextInt(3));
            case 4 -> new ItemStack(HallItems.TOY, 1 + r.nextInt(2));
            case 5 -> new ItemStack(HallItems.NAILS, 1 + r.nextInt(3));
            case 6 -> new ItemStack(HallItems.MOUSE, r.nextInt(4) == 0 ? 16 : 1 + r.nextInt(5));
            default -> new ItemStack(Items.GLASS_BOTTLE, 1 + r.nextInt(5));
        };
    }

    // ------------------------------------------------------------------ coming and going

    /** Every second. */
    public static void tick(ServerLevel L) {
        if (paused || L.getGameTime() % 20 != 0) return;
        HallsConfig cfg = HallsConfig.get();
        long now = L.getGameTime();
        for (Inside c : List.copyOf(LOADED)) {
            if (c.getLevel() != L || !c.placed) continue;
            boolean near = false;
            for (ServerPlayer p : L.players()) near |= !p.isSpectator() && p.position().distanceToSqr(Vec3.atCenterOf(c.getBlockPos())) < cfg.crateKeep * cfg.crateKeep;
            if (!c.met && now - c.since < 1200) for (ServerPlayer p : L.players()) if (seen(L, c.getBlockPos(), p)) { c.met = true; net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "crate_came"); }
            if (near || seen(L, c.getBlockPos())) { c.unseen = 0; continue; }
            if ((c.unseen += 20) < cfg.crateUnseen * 20) continue;
            if (L.getBlockState(c.getBlockPos().above()).is(CRATE)) continue;                                  // (the one on top first)
            for (UUID u : c.opened) if (L.getServer().getPlayerList().getPlayer(u) instanceof ServerPlayer p) net.lal.backrooms.achieve.Tally.of(p).put("visit.crates_gone", Long.toString(c.getBlockPos().asLong()));
            c.items.clear();                                                                                   // (with whatever was in it)
            L.removeBlock(c.getBlockPos(), false);
            went++;
        }
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || Level1.inCorridors(p)) continue;
            int s = Level1.sector(L, p.getBlockX(), p.getBlockZ()) == 1 ? cfg.crateSecondsGild : cfg.crateSeconds;
            if (s <= 0) continue;
            long next = NEXT.computeIfAbsent(p.getUUID(), q -> now + s * 20L);
            if (next - now > s * 20L) NEXT.put(p.getUUID(), next = now + s * 20L);
            if (now < next) continue;
            NEXT.put(p.getUUID(), now + s * 20L);
            come(L, p);
        }
    }

    /** Tries to have a crate, or now and then a small stack, where nobody can see it come. Where it came, or null. */
    public static BlockPos come(ServerLevel L, ServerPlayer p) {
        HallsConfig cfg = HallsConfig.get();
        int near = 0;
        for (Inside c : LOADED) if (c.getLevel() == L && c.placed && c.getBlockPos().closerToCenterThan(p.position(), 32)) near++;
        if (near >= cfg.crateMost) return null;
        RandomSource r = L.getRandom();
        int y = Halls.floorY(Halls.floorOf(p.getY() + .5));
        for (int t = 0; t < 60; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = cfg.crateNearest + r.nextDouble() * (cfg.crateFarthest - cfg.crateNearest);
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * d, y, p.getZ() + Math.sin(a) * d);
            if (!L.isLoaded(at)) continue;
            if (L.getBlockState(at).is(RACK) && !L.getBlockState(at.above()).is(CRATE)) at = at.above();          // (on a shelf)
            if (!Level1.hall(L, at) || !fits(L, at) || seen(L, at) || seen(L, at.above())) continue;
            boolean shelf = L.getBlockState(at.below()).is(RACK);
            int size = r.nextInt(3), more = shelf || r.nextInt(4) != 0 ? 0 : 1 + r.nextInt(2);
            put(L, at, r, more > 0 ? 2 : size);
            near++;
            if (more > 0 && near < cfg.crateMost) { put(L, at.above(), r, r.nextInt(2)); near++; }
            if (more > 1 && near < cfg.crateMost) { BlockPos b = at.relative(Direction.from2DDataValue(r.nextInt(4))); if (fits(L, b) && !seen(L, b)) put(L, b, r, r.nextInt(3)); }
            return at;
        }
        return null;
    }

    static void put(ServerLevel L, BlockPos at, RandomSource r, int size) {
        L.setBlock(at, state(r.nextInt(6), size, Direction.from2DDataValue(r.nextInt(4))), Block.UPDATE_ALL);
        if (L.getBlockEntity(at) instanceof Inside c) { c.placed = true; c.since = L.getGameTime(); c.setChanged(); }
        came++;
    }

    static BlockState state(int look, int size, Direction d) { return CRATE.defaultBlockState().setValue(LOOK, look).setValue(SIZE, size).setValue(HallBlocks.FACING, d); }

    /** Room for one: a whole floor or a shelf under it, air above, and never where it'd be in the way of a door, a stair or a narrow place. */
    private static boolean fits(ServerLevel L, BlockPos at) {
        if (!L.getBlockState(at).isAir() || !L.getBlockState(at.above()).isAir() || !L.getBlockState(at.above(2)).isAir()) return false;
        BlockState under = L.getBlockState(at.below());
        if (under.is(RACK)) return true;
        if (!under.isCollisionShapeFullBlock(L, at.below())) return false;
        int open = 0;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos q = at.offset(x, 0, z);
            BlockState s = L.getBlockState(q);
            if (s.is(HallBlocks.STAIRS) || s.is(HallBlocks.RAMP) || s.is(HallBlocks.PUSH_DOOR) || s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) return false;
            if (Math.abs(x) < 2 && Math.abs(z) < 2 && s.getCollisionShape(L, q).isEmpty() && !L.getBlockState(q.below()).getCollisionShape(L, q.below()).isEmpty()) open++;
        }
        return open >= 6;
    }

    /** Whether anybody could see something there: near enough, more or less in front of them, and with nothing in between. */
    public static boolean seen(ServerLevel L, BlockPos at) {
        for (ServerPlayer p : L.players()) if (seen(L, at, p)) return true;
        return false;
    }

    private static boolean seen(ServerLevel L, BlockPos at, ServerPlayer p) {
        Vec3 mid = Vec3.atCenterOf(at);
        {
            Vec3 eye = p.getEyePosition(), to = mid.subtract(eye);
            double d = to.length();
            if (d > 96 || d > 3 && to.scale(1 / d).dot(p.getViewVector(1)) < .15) return false;                      // (wider than any screen)
            for (int q = 0; q < 9; q++) {
                Vec3 end = q == 8 ? mid : mid.add((q & 1) == 0 ? -.45 : .45, (q & 2) == 0 ? -.45 : .45, (q & 4) == 0 ? -.45 : .45);
                var hit = L.clip(new ClipContext(eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(at)) return true;
            }
        }
        return false;
    }
}
