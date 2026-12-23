package net.lal.backrooms.pools;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * What you find in the poolrooms (in the first-aid boxes, by the pools, and in the old pools' supply corners):
 * <ul>
 * <li><b>Swim Goggles</b>: wear them; underwater, you see as if it were bright;</li>
 * <li><b>Inflatable Ring</b>: hold it, and in the water you float and swim fast;</li>
 * <li><b>Pool Noodle</b>: a foam noodle, to whack things with: no damage to speak of, but they go flying;</li>
 * <li><b>Lifeguard Whistle</b>: one blast, echoing off the tile: any Bacteria near you lose track of you;</li>
 * <li><b>Chlorine Tablets</b>: use one on a pool with a glass bottle in your bag and you get Chlorinated Water:
 *     safe to drink (it cures Hydrolitis and quenches thirst), if it tastes like a swimming pool.</li>
 * </ul>
 */
public final class PoolItems {
    private PoolItems() {}

    public static final Item GOGGLES = register("swim_goggles", new Item.Properties().stacksTo(1)
            .component(net.minecraft.core.component.DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build()), Item::new);
    public static final Item RING = register("inflatable_ring", new Item.Properties().stacksTo(1), Ring::new);
    public static final Item NOODLE = register("pool_noodle", new Item.Properties().stacksTo(1).sword(ToolMaterial.WOOD, -2.5f, 0f).durability(200), Noodle::new);
    public static final Item WHISTLE = register("lifeguard_whistle", new Item.Properties().stacksTo(1), Whistle::new);
    public static final Item CHLORINE_TABLETS = register("chlorine_tablets", new Item.Properties().stacksTo(16), Chlorine::new);
    public static final Item CHLORINATED_WATER = register("chlorinated_water", new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.4f).animation(ItemUseAnimation.DRINK)
                    .sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), ChlorinatedWater::new);
    public static final List<Item> ALL = List.of(GOGGLES, RING, NOODLE, WHISTLE, CHLORINE_TABLETS, CHLORINATED_WATER);

    /** The ring and the goggles, while you're in the water: called every second for each player. */
    public static void second(Player p) {
        if (!p.isInWater()) return;
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(GOGGLES) && p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60, 0, false, false));
        if (p.getMainHandItem().is(RING) || p.getOffhandItem().is(RING)) {
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
        }
    }

    /** Holding the ring, you bob up to the surface. */
    public static void tickFloat(Player p) {
        if (p.isInWater() && (p.getMainHandItem().is(RING) || p.getOffhandItem().is(RING)) && !p.isShiftKeyDown())
            p.setDeltaMovement(p.getDeltaMovement().x, Math.max(p.getDeltaMovement().y, 0.06), p.getDeltaMovement().z);
    }

    public static class Ring extends Item {
        public Ring(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel L) {
                L.playSound(null, player.blockPosition(), PoolSounds.SQUEAK, SoundSource.PLAYERS, 0.8f, 0.9f + L.getRandom().nextFloat() * 0.2f);
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Noodle extends Item {
        public Noodle(Item.Properties p) {
            super(p);
        }

        @Override
        public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.knockback(1.6, attacker.getX() - target.getX(), attacker.getZ() - target.getZ(), target.damageSources().generic(), 0);
            target.level().playSound(null, target.blockPosition(), PoolSounds.NOODLE, SoundSource.PLAYERS, 1.0f, 0.9f + target.getRandom().nextFloat() * 0.2f);
            super.hurtEnemy(stack, target, attacker);
        }
    }

    public static class Whistle extends Item {
        public Whistle(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel L) {
                L.playSound(null, player.blockPosition(), PoolSounds.WHISTLE, SoundSource.PLAYERS, 3.0f, 1.0f);
                int n = 0;
                for (var b : L.getEntitiesOfClass(net.lal.backrooms.bacteria.BacteriaEntity.class, new AABB(player.blockPosition()).inflate(24))) {
                    b.loseTrack();
                    n++;
                }
                player.sendOverlayMessage(Component.literal(n > 0 ? "The blast echoes round the tile, on and on. Whatever was after you has lost you." : "The blast echoes round the tile, on and on."));
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) net.lal.backrooms.momo.mind.Bonds.event(sp, "blew_whistle");
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 600);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Chlorine extends Item {
        public Chlorine(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(5)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
            boolean water = hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER) || player.isInWater();
            if (!water) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.literal("Use it on a pool (with a glass bottle to fill)."));
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel L) {
                int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Items.GLASS_BOTTLE));
                if (slot < 0) {
                    player.sendOverlayMessage(Component.literal("You'd need a bottle to fill."));
                    return InteractionResult.SUCCESS;
                }
                player.getInventory().getItem(slot).shrink(1);
                player.getItemInHand(hand).shrink(1);
                ItemStack out = new ItemStack(CHLORINATED_WATER);
                if (!player.getInventory().add(out)) player.spawnAtLocation(L, out);
                L.playSound(null, player.blockPosition(), PoolSounds.FIZZ, SoundSource.PLAYERS, 1.0f, 1.0f);
                player.sendOverlayMessage(Component.literal("You fill a bottle and drop a tablet in. It fizzes. Chlorinated Water: safe, if not nice."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class ChlorinatedWater extends Item {
        public ChlorinatedWater(Item.Properties p) {
            super(p);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                net.lal.backrooms.level1.Thirst.add(p, 30);
                Sanity.add(p, 5);
                p.removeEffect(net.lal.backrooms.level1.Level1Items.HYDROLITIS);
                p.sendOverlayMessage(Component.literal("It tastes exactly like a swimming pool. It's safe, though."));
            }
            return super.finishUsingItem(stack, level, entity);
        }
    }

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}
}
