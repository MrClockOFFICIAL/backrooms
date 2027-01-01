package net.lal.backrooms.level1;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/**
 * What Level 1 gives you, besides a headache:
 * <ul>
 * <li><b>Scrap Alloy</b>: panels pried off the dead cars, of some odd grey metal, light and very hard;</li>
 * <li><b>Alloy Pipe</b>: a length of it, to hit things with;</li>
 * <li><b>Crowbar</b>: pries the padlocks off the maintenance lockers (and more scrap off a car);</li>
 * <li><b>Puddle Water</b>: a bottle of what's on the garage floor. Quenches your thirst, and gives you Hydrolitis.</li>
 * </ul>
 */
public final class Level1Items {
    private Level1Items() {}

    /** Hydrolitis, from the puddles: queasy, poisoned, and your thoughts slip (sanity drains while you have it). */
    public static class Hydrolitis extends MobEffect {
        public Hydrolitis() {
            super(MobEffectCategory.HARMFUL, 0x7A8C6E);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 100 == 0;
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amplifier) {
            if (e instanceof Player p) Sanity.add(p, -2);
            return true;
        }
    }

    public static final Holder<MobEffect> HYDROLITIS = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "hydrolitis"), new Hydrolitis());

    public static final Item SCRAP_ALLOY = register("scrap_alloy", new Item.Properties().stacksTo(64), Item::new);
    public static final Item ALLOY_PIPE = register("alloy_pipe", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 3f, -2.6f), Item::new);
    public static final Item CROWBAR = register("crowbar", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 2f, -2.8f).durability(40), Item::new);
    public static final Item PUDDLE_WATER = register("puddle_water", new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.4f).animation(ItemUseAnimation.DRINK)
                    .sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), PuddleWater::new);
    /** Thermometer: reads the temperature where you're standing, in both scales. */
    public static final Item THERMOMETER = register("thermometer", new Item.Properties().stacksTo(1), Thermometer::new);
    /** Key Fob: chirps, and the nearest dead car's lights flash and its horn sounds; anything in the dark goes to see. Its battery's good for 30 presses. */
    public static final Item KEY_FOB = register("key_fob", new Item.Properties().stacksTo(1).durability(30), KeyFob::new);
    /** Glow Stick: crack it and it glows green, for two minutes, in your hand. */
    public static final Item GLOW_STICK = register("glow_stick", new Item.Properties().stacksTo(16), GlowStick::new);
    public static final Item GLOW_STICK_LIT = register("glow_stick_lit", new Item.Properties().stacksTo(1).durability(120), Item::new);
    /** Pocket Fan: switch it on and, held, it halves how fast the heat dries you out; ten minutes of battery (a Battery reloads it, sneaking). */
    public static final Item POCKET_FAN = register("pocket_fan", new Item.Properties().stacksTo(1).durability(600), PocketFan::new);
    /** Ball of Yarn: use it and it unrolls behind you as you walk, a thread along the floor; 300 blocks of it. */
    public static final Item YARN_BALL = register("yarn_ball", new Item.Properties().stacksTo(1).durability(net.lal.backrooms.level1.halls.YarnBall.LONG), net.lal.backrooms.level1.halls.YarnBall::new);
    public static final List<Item> ALL = List.of(YARN_BALL, SCRAP_ALLOY, ALLOY_PIPE, CROWBAR, PUDDLE_WATER, THERMOMETER, KEY_FOB, GLOW_STICK, GLOW_STICK_LIT, POCKET_FAN);

    public static class Thermometer extends Item {
        public Thermometer(Item.Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.InteractionResult use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                float c = Level1.temperatureAt(server, player.blockPosition());
                server.playSound(null, player.blockPosition(), Level1Sounds.THERMOMETER, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.0f);
                player.sendOverlayMessage(Component.literal(String.format(java.util.Locale.ROOT, "The thermometer beeps: %.1f\u00b0C (%.1f\u00b0F).", c, c * 9 / 5 + 32)));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    public static class KeyFob extends Item {
        public KeyFob(Item.Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.InteractionResult use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                ItemStack st = player.getItemInHand(hand);
                server.playSound(null, player.blockPosition(), Level1Sounds.FOB, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.0f);
                net.minecraft.core.BlockPos car = Level1.nearestCar(server, player.blockPosition(), 24);
                if (car == null) player.sendOverlayMessage(Component.literal("Chirp. No car answers."));
                else {
                    server.playSound(null, car, Level1Sounds.HORN, net.minecraft.sounds.SoundSource.BLOCKS, 3.0f, 1.0f);
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, car.getX() + 0.5, car.getY() + 0.7, car.getZ() + 0.5, 20, 0.8, 0.3, 0.8, 0.01);
                    int lured = 0;
                    for (SmilerEntity sm : server.getEntitiesOfClass(SmilerEntity.class, new net.minecraft.world.phys.AABB(car).inflate(40))) {
                        sm.lureTo(car, 200);
                        lured++;
                    }
                    player.sendOverlayMessage(Component.literal("A dead car's lights flash, and its horn honks, loud, once." + (lured > 0 ? " Something in the dark turns towards it." : "")));
                    if (lured > 0) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, player, "smiler_lured");
                }
                st.hurtAndBreak(1, player, hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                player.getCooldowns().addCooldown(st, 40);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    public static class GlowStick extends Item {
        public GlowStick(Item.Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.InteractionResult use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                ItemStack st = player.getItemInHand(hand);
                server.playSound(null, player.blockPosition(), Level1Sounds.GLOW_CRACK, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
                ItemStack lit = new ItemStack(GLOW_STICK_LIT);
                if (level.dimension() == Level1.KEY && Level1.blackout() && !Level1.inCorridors(player)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, player, "glow_in_blackout");
                st.shrink(1);
                if (st.isEmpty()) player.setItemInHand(hand, lit);
                else if (!player.getInventory().add(lit)) player.spawnAtLocation(server, lit);
                player.sendOverlayMessage(Component.literal("Snap. A shake, and it glows a sickly green."));
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    public static class PocketFan extends Item {
        public PocketFan(Item.Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.InteractionResult use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                ItemStack st = player.getItemInHand(hand);
                if (player.isShiftKeyDown()) {
                    int slot = player.getInventory().findSlotMatchingItem(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY));
                    if (slot >= 0 && st.getDamageValue() > 0) {
                        player.getInventory().getItem(slot).shrink(1);
                        st.setDamageValue(0);
                        player.sendOverlayMessage(Component.literal("A fresh battery. It whirs like new."));
                        return net.minecraft.world.InteractionResult.SUCCESS;
                    }
                }
                if (!net.lal.backrooms.lights.Lights.isOn(st) && st.getDamageValue() >= st.getMaxDamage() - 1) {
                    player.sendOverlayMessage(Component.literal("Flat. It needs a battery."));
                    return net.minecraft.world.InteractionResult.SUCCESS;
                }
                net.lal.backrooms.lights.Lights.setOn(st, !net.lal.backrooms.lights.Lights.isOn(st));
                server.playSound(null, player.blockPosition(), Level1Sounds.FAN_CLICK, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.0f);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** A fan running in either hand (it runs its battery down, a point a second). */
    public static boolean fanning(Player p) {
        for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem()))
            if (s.is(POCKET_FAN) && net.lal.backrooms.lights.Lights.isOn(s) && s.getDamageValue() < s.getMaxDamage() - 1) return true;
        return false;
    }

    static void fanSecond(ServerLevel L, Player p) {
        for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem()))
            if (s.is(POCKET_FAN) && net.lal.backrooms.lights.Lights.isOn(s)) {
                if (!p.isCreative()) s.setDamageValue(s.getDamageValue() + 1);
                if (s.getDamageValue() >= s.getMaxDamage() - 1) {
                    net.lal.backrooms.lights.Lights.setOn(s, false);
                    p.sendOverlayMessage(Component.literal("The fan slows, and stops. Flat."));
                } else if (L.getGameTime() % 40 == 0) L.playSound(null, p.blockPosition(), Level1Sounds.FAN, net.minecraft.sounds.SoundSource.PLAYERS, 0.35f, 1.0f);
                return;
            }
    }

    public static class PuddleWater extends Item {
        public PuddleWater(Item.Properties p) {
            super(p);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                Thirst.add(p, Thirst.PUDDLE);
                Sanity.add(p, -10);
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 240, 0));
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                p.addEffect(new MobEffectInstance(HYDROLITIS, 1200, 0));
                if (p instanceof net.minecraft.server.level.ServerPlayer sp) net.lal.backrooms.momo.mind.Bonds.event(sp, "drank_puddle");
                p.sendOverlayMessage(Component.literal("Warm, gritty, tastes of rust and something worse. Your stomach turns. Hydrolitis."));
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
