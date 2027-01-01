package net.lal.backrooms.potholes;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * What the hollow obelisks keep in their reliquaries. Each is strange, and each earns its place:
 * <ul>
 * <li><b>Wayfinding Shard</b>: in the Potholes, tells you which way the manhole out is, and how far;</li>
 * <li><b>Humming Stone</b>: hums, and everything living within 32 blocks shows through the dark for 10 seconds (every 30 s);</li>
 * <li><b>Stillwater Vial</b>: drink it: +25 sanity, sight in the dark for 45 seconds, and the darkness and nausea gone;</li>
 * <li><b>Hollow Feather</b>: you fall like a feather for 20 seconds (every minute): for the potholes, and the obelisks' heights;</li>
 * <li><b>Sodium Ember</b>: set it on any surface and it stays lit, a small orange glow, forever;</li>
 * <li><b>Storm Glass</b>: how long until the next dust storm, and which side it's coming from;</li>
 * <li><b>Folded Road Cone</b>: set it down in the Potholes, and the road within {@link Collapses#CONE} blocks of it won't give way.</li>
 * </ul>
 */
public final class ObeliskItems {
    public static final int HUM_RANGE = 32, HUM_TICKS = 200, HUM_COOLDOWN = 600;
    public static final int FEATHER_TICKS = 400, FEATHER_COOLDOWN = 1200;
    public static final float STILLWATER_SANITY = 25;

    public static final Item WAYFINDING_SHARD = register("wayfinding_shard", new Item.Properties().stacksTo(1), Shard::new);
    public static final Item HUMMING_STONE = register("humming_stone", new Item.Properties().stacksTo(1), Hum::new);
    public static final Item STILLWATER_VIAL = register("stillwater_vial", new Item.Properties().stacksTo(8).food(new FoodProperties(0, 0, true))
            .usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.2f).animation(ItemUseAnimation.DRINK)
                    .sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), Stillwater::new);
    public static final Item HOLLOW_FEATHER = register("hollow_feather", new Item.Properties().stacksTo(1), Feather::new);
    public static final Item SODIUM_EMBER = register("sodium_ember", new Item.Properties().stacksTo(16), Ember::new);

    public static final Item STORM_GLASS = register("storm_glass", new Item.Properties().stacksTo(1), Glass::new);
    public static final Item FOLDED_CONE = register("folded_road_cone", new Item.Properties().stacksTo(4), Cone::new);

    public static final List<Item> ALL = List.of(WAYFINDING_SHARD, HUMMING_STONE, STILLWATER_VIAL, HOLLOW_FEATHER, SODIUM_EMBER, STORM_GLASS, FOLDED_CONE);

    /** Sand in a sealed glass, that knows where the wind will come from. */
    public static class Glass extends Item {
        public Glass(Item.Properties p) { super(p); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                player.sendOverlayMessage(Component.literal(level.dimension() != PotholesData.DIMENSION ? "The sand lies flat." : DustStorm.reading(server)));
                server.playSound(null, player.blockPosition(), SoundEvents.SAND_FALL, SoundSource.PLAYERS, .5f, 1.4f);
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Unfolds where it's set. */
    public static class Cone extends Item {
        public Cone(Item.Properties p) { super(p); }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (!level.getBlockState(at).canBeReplaced() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) return InteractionResult.FAIL;
            if (level instanceof ServerLevel server) {
                level.setBlockAndUpdate(at, LotBlocks.SET_CONE.defaultBlockState());
                level.playSound(null, at, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 1.2f);
                if (level.dimension() == PotholesData.DIMENSION) PotholesData.get(server).cone(at);
                if (ctx.getPlayer() == null || !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Points the way out of the Potholes. */
    public static class Shard extends Item {
        public Shard(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                if (level.dimension() != PotholesData.DIMENSION) player.sendOverlayMessage(Component.literal("The shard lies still and cold. It only knows the Potholes."));
                else {
                    player.sendOverlayMessage(Component.literal("The shard tugs toward the way out: " + describe(player.blockPosition(), Potholes.wayOut(server, player.blockPosition())) + "."));
                    server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.7f);
                }
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** "54 blocks north-east, 3 below", say. */
    public static String describe(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), dy = to.getY() - from.getY();
        int dist = (int) Math.round(Math.hypot(dx, dz));
        if (dist < 2) return "right here" + (dy < -1 ? ", " + (-dy) + " below" : dy > 1 ? ", " + dy + " above" : "");
        double ang = Math.toDegrees(Math.atan2(dx, -dz));                   // 0 is north, 90 east
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        String dir = names[(int) Math.floorMod(Math.round(ang / 45.0), 8L)];
        return dist + " blocks " + dir + (dy < -1 ? ", " + (-dy) + " below" : dy > 1 ? ", " + dy + " above" : "");
    }

    /** Makes everything living nearby glow through the dark. */
    public static class Hum extends Item {
        public Hum(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                int n = 0;
                for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(HUM_RANGE), e -> e != player && e.isAlive())) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, HUM_TICKS, 0, false, false));
                    n++;
                }
                server.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.2f, 0.5f);
                player.sendOverlayMessage(Component.literal(n == 0 ? "The stone hums. Nothing answers." : "The stone hums, and " + n + (n == 1 ? " thing shows" : " things show") + " through the dark."));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), HUM_COOLDOWN);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Clears the head. */
    public static class Stillwater extends Item {
        public Stillwater(Item.Properties p) {
            super(p);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                Sanity.add(p, STILLWATER_SANITY);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0, false, true));
                p.removeEffect(MobEffects.DARKNESS);
                p.removeEffect(MobEffects.NAUSEA);
                p.sendOverlayMessage(Component.literal("It tastes of nothing at all. Everything goes very still, and clear."));
            }
            return super.finishUsingItem(stack, level, entity);
        }
    }

    /** Slow falling, on a long cooldown. */
    public static class Feather extends Item {
        public Feather(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide()) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FEATHER_TICKS, 0, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.6f, 1.6f);
                player.sendOverlayMessage(Component.literal("You feel hollow, and light as the feather."));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), FEATHER_COOLDOWN);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Sets a glowing ember against whatever you use it on. */
    public static class Ember extends Item {
        public Ember(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (!level.getBlockState(at).canBeReplaced()) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(at, BackroomsMod.OBELISK_EMBER.defaultBlockState());
                level.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.8f);
                if (ctx.getPlayer() == null || !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** What's in a reliquary: one or two of these. */
    public static List<ItemStack> relics(net.minecraft.util.RandomSource r) {
        List<ItemStack> out = new java.util.ArrayList<>();
        int n = 1 + (r.nextFloat() < 0.4f ? 1 : 0);
        for (int i = 0; i < n; i++) {
            int t = r.nextInt(100);
            if (t < 18) out.add(new ItemStack(WAYFINDING_SHARD));
            else if (t < 32) out.add(new ItemStack(HUMMING_STONE));
            else if (t < 53) out.add(new ItemStack(STILLWATER_VIAL, 1 + r.nextInt(2)));
            else if (t < 65) out.add(new ItemStack(HOLLOW_FEATHER));
            else if (t < 74) out.add(new ItemStack(STORM_GLASS));
            else if (t < 84) out.add(new ItemStack(FOLDED_CONE));
            else out.add(new ItemStack(SODIUM_EMBER, 2 + r.nextInt(3)));
        }
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.POTHOLES, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}

    private ObeliskItems() {}
}
