package net.lal.backrooms.level1.halls;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What staying in the Garden does. It's lovely there, and in about an hour you're part of it: vines at the edges of what you see; then you slow, and stop being
 * hungry or thirsty, or altogether yourself; then leaves; then there's no running; and then something your shape is standing where you were. Out of it, it goes
 * again in a few minutes. Nothing says so.
 */
public final class Garden {
    private Garden() {}

    /** How far gone somebody is, 0 to 1; and the same in hundredths, for everyone's games (they see the leaves). */
    public static final AttachmentType<Double> GONE = AttachmentRegistry.create(id("garden"), b -> b.initializer(() -> 0.).persistent(Codec.DOUBLE));
    public static final AttachmentType<Integer> SHOWN = AttachmentRegistry.create(id("garden_shown"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    /** From where on each thing happens. */
    public static final double VINES = .25, SLOW = .5, LEAVES = .7, NO_RUNNING = .85;
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("rooted"));

    /** What's left standing: the one who stayed, in leaves. It comes away in your hands, and there's nothing in it. */
    public static final Block ROOTED = BackroomsMod.register("hall_rooted", Shape::new, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(1).sound(SoundType.GRASS).noOcclusion().noLootTable());
    public static final BlockEntityType<Who> WHO = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("hall_rooted"), FabricBlockEntityTypeBuilder.create(Who::new, ROOTED).build());

    private static final Map<UUID, Integer> FOOD = new HashMap<>();

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    public static void init() {}
    public static void forget() { FOOD.clear(); }

    public static double gone(Player p) { Double d = p.getAttached(GONE); return d == null ? 0 : d; }
    /** On either side. */
    public static float shown(net.minecraft.world.entity.Entity p) { Integer i = p.getAttached(SHOWN); return i == null ? 0 : i / 100f; }

    public static void set(ServerPlayer p, double v) {
        if (gone(p) != v) {                                                              // (all the way back from the leaves)
            var t = net.lal.backrooms.achieve.Tally.of(p);
            if (v >= LEAVES) t.set("life.leaves", 1);
            else if (v <= 0 && t.has("life.leaves")) { t.clear("life.leaves"); if (p.isAlive()) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "green_thumb"); }
        }
        v = Math.clamp(v, 0, 1);
        if (gone(p) != v) p.setAttached(GONE, v);
        int s = (int) Math.round(v * 100);
        if (Math.round(shown(p) * 100) != s) p.setAttached(SHOWN, s);
    }

    /** What a medic does about it. */
    public static void cure(ServerPlayer p) { set(p, 0); }

    public static boolean in(ServerPlayer p) { return p.level().dimension() == Level1.KEY && !Passages.in(p.getY()) && Level1.sector(p.level(), p.getBlockX(), p.getBlockZ()) == 5; }

    /** Once a second, for each player, wherever they are. */
    public static void second(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        HallsConfig c = HallsConfig.get();
        double was = gone(p), now = was;
        if (in(p) && !p.isCreative() && c.gardenMinutes > 0) now += 1 / (c.gardenMinutes * 60);
        else if (was > 0) now -= c.gardenFadeMinutes <= 0 ? 1 : 1 / (c.gardenFadeMinutes * 60);
        if (now == was) { FOOD.remove(p.getUUID()); return; }
        set(p, now);
        if (now >= 1) { root(p); return; }
        if (now < SLOW) { FOOD.remove(p.getUUID()); return; }
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 45, now >= NO_RUNNING ? 1 : 0, true, false, false));
        int food = p.getFoodData().getFoodLevel(), had = Math.max(1, FOOD.getOrDefault(p.getUUID(), food));
        if (food < had) p.getFoodData().setFoodLevel(had);
        FOOD.put(p.getUUID(), Math.max(food, had));
        Sanity.add(p, -.12f);
        if (now >= NO_RUNNING) p.setSprinting(false);
    }

    /** The end of it. */
    public static void root(ServerPlayer p) {
        ServerLevel L = p.level();
        BlockPos at = p.blockPosition();
        if (!L.getBlockState(at).canBeReplaced() && L.getBlockState(at).getCollisionShape(L, at).isEmpty()) L.removeBlock(at, false);
        if (L.getBlockState(at).canBeReplaced()) {
            L.setBlock(at, ROOTED.defaultBlockState().setValue(HallBlocks.FACING, p.getDirection()), Block.UPDATE_ALL);
            if (L.getBlockEntity(at) instanceof Who w) w.is(ResolvableProfile.createResolved(p.getGameProfile()));
        }
        L.playSound(null, at, net.minecraft.sounds.SoundEvents.AZALEA_LEAVES_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, .6f);
        p.hurtServer(L, L.damageSources().source(DAMAGE), Float.MAX_VALUE);
        set(p, 0);
    }

    private static final class Shape extends net.lal.backrooms.pipes.PipeBlocks.Thing implements EntityBlock {
        Shape(Properties p) { super(p, Block.box(4, 0, 4, 12, 16, 12), HallBlocks.FACING); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Who(p, s); }
    }

    /** Whose shape it is. */
    public static final class Who extends BlockEntity {
        private ResolvableProfile of;

        public Who(BlockPos p, BlockState s) { super(WHO, p, s); }

        public ResolvableProfile of() { return of; }
        void is(ResolvableProfile p) { of = p; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

        @Override
        protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); out.storeNullable("of", ResolvableProfile.CODEC, of); }

        @Override
        protected void loadAdditional(ValueInput in) { super.loadAdditional(in); of = in.read("of", ResolvableProfile.CODEC).orElse(null); }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
