package net.lal.backrooms.nirvana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hemp and the things made from it: seeds, cloth, buds, joints, pipes, a bong, a salve, brownies and a deerstalker; and the vape set: a
 * 510 battery, empty and filled 510 carts, the pen they screw into, a dispo cart and fourteen flavours of Geek Bar disposable (3D, with a live puff and battery screen).
 *
 * <p>Everything stateful (hits left, battery charge, what is in the bong) lives in the item's custom data. All numbers [DEFAULT].
 */
public final class NirvanaItems {
    public static final List<Item> ALL = new ArrayList<>();
    public static final int CART_HITS = 12, DISPO_HITS = 8, BAR_HITS = 20, HIT_COST = 5;

    public record Flavor(String id, String name, int color) {}

    public static final Flavor[] FLAVORS = {new Flavor("pulse_x_watermelon_ice", "Pulse X (Watermelon Ice)", 0xff5a6e), new Flavor("pulse_blue_razz_ice", "Pulse (Blue Razz Ice)", 0x4678ff),
            new Flavor("pulse_juicy_peach_ice", "Pulse (Juicy Peach Ice)", 0xffaa6e), new Flavor("pulse_white_gummy_ice", "Pulse (White Gummy Ice)", 0xebebf5),
            new Flavor("pulse_miami_mint", "Pulse (Miami Mint)", 0x6ee6c8), new Flavor("pulse_strawberry_banana", "Pulse (Strawberry Banana)", 0xff7896),
            new Flavor("pulse_tropical_rainbow_blast", "Pulse (Tropical Rainbow Blast)", 0xffbe3c), new Flavor("pulse_fcuking_fab", "Pulse (Fcuking Fab)", 0xff3cc8),
            new Flavor("pulse_sour_apple_ice", "Pulse (Sour Apple Ice)", 0x8cdc3c), new Flavor("pulse_pink_lemonade", "Pulse (Pink Lemonade)", 0xffa0c8),
            new Flavor("pulse_meta_moon", "Pulse (Meta Moon)", 0x966eff), new Flavor("lemon_hubba", "Lemon Hubba", 0xffe646),
            new Flavor("blue_razz_hubba", "Blue Razz Hubba", 0x3c64f0), new Flavor("strawberry_watermelon_hubba", "Strawberry Watermelon Hubba", 0xff5064)};

    public static final Item HEMP = reg("hemp", new Item.Properties(), Item::new);
    public static final Item HEMP_SEEDS = reg("hemp_seeds", new Item.Properties().useItemDescriptionPrefix(), p -> new net.minecraft.world.item.BlockItem(NirvanaBlocks.HEMP_CROP, p));
    public static final Item HEMP_CLOTH = reg("hemp_cloth", new Item.Properties(), Item::new);
    public static final Item WEED = reg("weed", new Item.Properties(), Item::new);
    public static final Item JOINT = reg("joint", new Item.Properties().stacksTo(16), p -> new Smokable(p, Kind.JOINT));
    public static final Item OLD_PIPE = reg("old_pipe", new Item.Properties().stacksTo(1), Item::new);
    public static final Item STUFFED_PIPE = reg("stuffed_pipe", new Item.Properties().stacksTo(1), p -> new Smokable(p, Kind.PIPE));
    public static final Item SUSPICIOUS_PIPE = reg("suspicious_pipe", new Item.Properties().stacksTo(1), p -> new Smokable(p, Kind.SUSPICIOUS));
    public static final Item BONG = reg("bong", new Item.Properties().stacksTo(1), p -> new Smokable(p, Kind.BONG));
    public static final Item HERBAL_SALVE = reg("herbal_salve", new Item.Properties().stacksTo(16), Salve::new);
    public static final Item WEED_BROWNIE = reg("weed_brownie", new Item.Properties().food(new FoodProperties(5, 0.6f, true))
            .component(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumable.builder().consumeSeconds(1.2f)
                    .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                            List.of(new MobEffectInstance(NirvanaEffects.PEACE, 20 * 90, 0), new MobEffectInstance(MobEffects.HUNGER, 20 * 10, 0)))).build()), Item::new);
    public static final Item DEERSTALKER = reg("deerstalker", new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE,
            net.minecraft.world.item.equipment.Equippable.builder(EquipmentSlot.HEAD).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "deerstalker"))).build()).durability(110), Item::new);

    public static final Item DISTILLATE = reg("distillate", new Item.Properties().stacksTo(16), Item::new);
    public static final Item EMPTY_CART = reg("empty_510_cart", new Item.Properties().stacksTo(16), Vape::new);
    public static final Item CART = reg("510_cart", new Item.Properties().stacksTo(1), Vape::new);
    public static final Item BATTERY = reg("510_battery", new Item.Properties().stacksTo(1), Vape::new);
    public static final Item PEN = reg("510_pen", new Item.Properties().stacksTo(1), Vape::new);
    public static final Item DISPO_CART = reg("dispo_cart", new Item.Properties().stacksTo(1), Vape::new);
    public static final Item[] BARS = new Item[FLAVORS.length];

    static {
        for (int i = 0; i < FLAVORS.length; i++) BARS[i] = reg("geek_bar_" + FLAVORS[i].id(), new Item.Properties().stacksTo(1).component(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(List.of(10f, 4f), List.of(), List.of(), List.of())), Vape::new);
    }

    public enum Kind { JOINT, PIPE, SUSPICIOUS, BONG }

    private static <T extends Item> T reg(String name, Item.Properties props, Function<Item.Properties, T> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        T it = Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
        ALL.add(it);
        return it;
    }

    // ------------------------------------------------------------------ custom data helpers
    static int geti(ItemStack s, String k, int d) {
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        return cd == null ? d : cd.copyTag().getIntOr(k, d);
    }

    static void puti(ItemStack s, String k, int v) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt(k, v));
    }

    static ItemStack held(Player p, InteractionHand hand, boolean other) {
        return p.getItemInHand(other ? (hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND) : hand);
    }

    // ------------------------------------------------------------------ smoking
    /** Joint, pipe, suspicious pipe and bong. Drawing takes a couple of seconds; the Peace you get lasts a minute or two. */
    public static class Smokable extends Item {
        final Kind kind;

        public Smokable(Item.Properties p, Kind k) {
            super(p);
            kind = k;
        }

        /** Sneak-use on a block: set the bong down on it. */
        @Override
        public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {
            Player p = c.getPlayer();
            if (kind != Kind.BONG || p == null || !p.isShiftKeyDown()) return InteractionResult.PASS;
            Level level = c.getLevel();
            net.minecraft.core.BlockPos at = c.getClickedPos().relative(c.getClickedFace());
            net.minecraft.world.level.block.state.BlockState st = NirvanaBlocks.PLACED_BONG.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, p.getDirection().getOpposite());
            if (!level.getBlockState(at).canBeReplaced() || !st.canSurvive(level, at)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlock(at, st, 3);
                level.playSound(null, at, net.minecraft.sounds.SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1f, 1f);
                if (!p.isCreative()) c.getItemInHand().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack s = player.getItemInHand(hand);
            if (kind == Kind.BONG) {
                ItemStack other = held(player, hand, true);
                if (player.isShiftKeyDown() && other.is(Items.POTION)) {          // sneak: pour the potion in
                    if (!level.isClientSide()) {
                        PotionContents pc = other.get(DataComponents.POTION_CONTENTS);
                        if (pc == null) return InteractionResult.PASS;
                        List<MobEffectInstance> fx = new ArrayList<>();
                        pc.forEachEffect(fx::add, 1f);
                        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
                        for (MobEffectInstance e : fx) {
                            net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
                            e.getEffect().unwrapKey().ifPresent(k -> t.putString("id", k.identifier().toString()));
                            t.putInt("d", Math.max(100, e.getDuration() / 3));
                            t.putInt("a", e.getAmplifier());
                            list.add(t);
                        }
                        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.put("potion", list));
                        if (!player.isCreative()) player.setItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
                        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1f, 1f);
                    }
                    return InteractionResult.SUCCESS;
                }
                if (findWeed(player) == null) {
                    if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.backrooms.bong_empty"));
                    return InteractionResult.FAIL;
                }
            }
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }

        static ItemStack findWeed(Player p) {
            if (p.isCreative()) return new ItemStack(WEED);
            for (ItemStack s : p.getInventory().getNonEquipmentItems()) if (s.is(WEED)) return s;
            return null;
        }

        @Override
        public ItemUseAnimation getUseAnimation(ItemStack s) {
            return ItemUseAnimation.TOOT_HORN;
        }

        @Override
        public int getUseDuration(ItemStack s, LivingEntity e) {
            return kind == Kind.BONG ? 50 : 36;
        }

        @Override
        public void onUseTick(Level level, LivingEntity e, ItemStack s, int remaining) {
            if (level.isClientSide() && remaining % 6 == 0) {
                Vec3 look = e.getLookAngle();
                level.addParticle(ParticleTypes.SMOKE, e.getX() + look.x * 0.5, e.getEyeY() - 0.2 + look.y * 0.4, e.getZ() + look.z * 0.5, 0, 0.01, 0);
            }
            if (!level.isClientSide() && remaining % 12 == 0) level.playSound(null, e.blockPosition(), kind == Kind.BONG ? NirvanaSounds.BONG : NirvanaSounds.SMOKING, SoundSource.PLAYERS, 0.8f, 1f);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
            if (!(level instanceof ServerLevel L) || !(e instanceof Player p)) return stack;
            int peace = switch (kind) { case JOINT -> 20 * 75; case PIPE, SUSPICIOUS -> 20 * 100; case BONG -> 20 * 150; };
            ItemStack out = stack;
            if (kind == Kind.BONG) {
                ItemStack w = findWeed(p);
                if (w == null) return stack;
                if (!p.isCreative()) w.shrink(1);
                CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
                if (cd != null) {
                    net.minecraft.nbt.ListTag list = cd.copyTag().getListOrEmpty("potion");
                    for (int i = 0; i < list.size(); i++) {
                        net.minecraft.nbt.CompoundTag t = list.getCompoundOrEmpty(i);
                        Identifier id = Identifier.tryParse(t.getStringOr("id", ""));
                        if (id == null) continue;
                        BuiltInRegistries.MOB_EFFECT.get(id).ifPresent(h -> p.addEffect(new MobEffectInstance(h, t.getIntOr("d", 200), t.getIntOr("a", 0))));
                    }
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.remove("potion"));
                }
            } else if (kind == Kind.JOINT) {
                if (!p.isCreative()) stack.shrink(1);
            } else {
                if (kind == Kind.SUSPICIOUS) {
                    Holder<net.minecraft.world.effect.MobEffect>[] pool = new Holder[]{MobEffects.NIGHT_VISION, MobEffects.JUMP_BOOST, MobEffects.SPEED, MobEffects.BLINDNESS, MobEffects.NAUSEA, MobEffects.SLOW_FALLING, MobEffects.SATURATION};
                    p.addEffect(new MobEffectInstance(pool[p.getRandom().nextInt(pool.length)], 20 * 8, 0));
                }
                if (!p.isCreative()) out = new ItemStack(OLD_PIPE);
            }
            peace = Math.round(peace * Tolerance.hit(p, kind == Kind.BONG ? 2.2f : kind == Kind.JOINT ? 1f : 1.5f));        // more tolerance, shorter Peace
            p.addEffect(new MobEffectInstance(NirvanaEffects.PEACE, peace, 0));
            Vapor.exhale(L, p, 0xdfe6df, p.isShiftKeyDown());
            return out;
        }
    }

    /** The salve: rubs on, heals, and cools a burn. */
    public static class Salve extends Item {
        public Salve(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (!level.isClientSide()) {
                p.heal(6f);
                p.clearFire();
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 6, 0));
                level.playSound(null, p.blockPosition(), NirvanaSounds.SALVE, SoundSource.PLAYERS, 1f, 1f);
                if (!p.isCreative()) p.getItemInHand(hand).shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ vapes
    public static final class Vapor {
        private static final Map<UUID, long[]> HITS = new HashMap<>();

        /** A cloud from the mouth, and (sneaking) a ring of smoke. */
        public static void exhale(ServerLevel L, Player p, int color, boolean rings) {
            Vec3 look = p.getLookAngle();
            Vec3 at = p.getEyePosition().add(look.scale(0.5)).add(0, -0.15, 0);
            DustParticleOptions dust = new DustParticleOptions(color, 1.6f);
            if (!rings) {
                L.sendParticles(dust, at.x, at.y, at.z, 24, 0.1, 0.05, 0.1, 0.02);
                L.sendParticles(ParticleTypes.CLOUD, at.x + look.x * 0.4, at.y, at.z + look.z * 0.4, 6, 0.1, 0.05, 0.1, 0.01);
            } else {
                Vec3 up = Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                Vec3 a = look.cross(up).normalize(), b = look.cross(a).normalize();
                Vec3 c = at.add(look.scale(0.5));
                for (int i = 0; i < 20; i++) {
                    double t = i / 20.0 * Math.PI * 2;
                    Vec3 q = c.add(a.scale(Math.cos(t) * 0.28)).add(b.scale(Math.sin(t) * 0.28));
                    L.sendParticles(dust, q.x, q.y, q.z, 0, look.x * 0.06, look.y * 0.06, look.z * 0.06, 1);
                }
            }
            L.playSound(null, p.blockPosition(), NirvanaSounds.VAPE_EXHALE, SoundSource.PLAYERS, 0.8f, 1f);
        }

        /** A hit of a vape: Buzz, and a head rush if you chain them. */
        public static void hit(ServerLevel L, Player p, int color) {
            p.addEffect(new MobEffectInstance(NirvanaEffects.BUZZ, 20 * 45, 0));
            long now = L.getGameTime();
            long[] h = HITS.computeIfAbsent(p.getUUID(), k -> new long[]{0, now});
            if (now - h[1] > 20 * 60) { h[0] = 0; h[1] = now; }
            if (++h[0] >= 6) {
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 20 * 8, 0));
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 8, 0));
                p.sendOverlayMessage(Component.translatable("message.backrooms.head_rush"));
                h[0] = 0; h[1] = now;
            }
            L.playSound(null, p.blockPosition(), NirvanaSounds.VAPE_PULL, SoundSource.PLAYERS, 0.8f, 1f);
        }
    }

    /** All the vape pieces: the behaviour depends on which item it is. */
    public static class Vape extends Item {
        public Vape(Item.Properties p) {
            super(p);
        }

        boolean isBar() {
            for (Item b : BARS) if (b == this) return true;
            return false;
        }

        int flavorColor() {
            for (int i = 0; i < BARS.length; i++) if (BARS[i] == this) return FLAVORS[i].color();
            return 0xe8eef2;
        }

        /** Keeps the screen on a Geek Bar in step with what is in it: puffs left (0..10 segments) and battery (0..4 bars). */
        public static void syncScreen(ItemStack s) {
            int hits = geti(s, "hits", BAR_HITS), charge = geti(s, "charge", 100);
            s.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(
                    List.of((float) Math.ceil(10f * hits / BAR_HITS), (float) Math.ceil(4f * charge / 100f)), List.of(), List.of(), List.of()));
        }

        @Override
        public boolean isBarVisible(ItemStack s) {
            return s.is(BATTERY) || s.is(PEN) || s.is(CART) || s.is(DISPO_CART) || isBar();
        }

        @Override
        public int getBarWidth(ItemStack s) {
            if (s.is(BATTERY)) return Math.round(13f * geti(s, "charge", 100) / 100f);
            if (s.is(PEN) || s.is(DISPO_CART) || s.is(CART) || isBar()) {
                int max = s.is(DISPO_CART) ? DISPO_HITS : isBar() ? BAR_HITS : CART_HITS;
                return Math.round(13f * geti(s, "hits", max) / max);
            }
            return 0;
        }

        @Override
        public int getBarColor(ItemStack s) {
            return s.is(BATTERY) ? 0x66e08a : 0xdce6ee;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) {
            if (s.is(BATTERY)) { out.accept(Component.translatable("tooltip.backrooms.battery", geti(s, "charge", 100))); out.accept(Component.translatable("tooltip.backrooms.recharge")); }
            else if (s.is(EMPTY_CART)) out.accept(Component.translatable("tooltip.backrooms.refill"));
            else if (s.is(CART)) { out.accept(Component.translatable("tooltip.backrooms.hits", geti(s, "hits", CART_HITS), CART_HITS)); out.accept(Component.translatable("tooltip.backrooms.screw_cart")); }
            else if (s.is(PEN)) { out.accept(Component.translatable("tooltip.backrooms.hits", geti(s, "hits", CART_HITS), CART_HITS)); out.accept(Component.translatable("tooltip.backrooms.battery", geti(s, "charge", 100))); out.accept(Component.translatable("tooltip.backrooms.pen_unscrew")); }
            else if (s.is(DISPO_CART)) { out.accept(Component.translatable("tooltip.backrooms.hits", geti(s, "hits", DISPO_HITS), DISPO_HITS)); out.accept(Component.translatable("tooltip.backrooms.disposable")); }
            else if (isBar()) { out.accept(Component.translatable("tooltip.backrooms.hits", geti(s, "hits", BAR_HITS), BAR_HITS)); out.accept(Component.translatable("tooltip.backrooms.battery", geti(s, "charge", 100))); out.accept(Component.translatable("tooltip.backrooms.recharge")); }
            if (s.is(PEN) || s.is(DISPO_CART) || isBar()) out.accept(Component.translatable("tooltip.backrooms.rings"));
        }

        @Override
        public InteractionResult use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand), other = held(p, hand, true);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ServerLevel L = (ServerLevel) level;
            // refill an empty cart with distillate
            if (s.is(EMPTY_CART) && other.is(DISTILLATE)) {
                if (!p.isCreative()) other.shrink(1);
                ItemStack c = new ItemStack(CART);
                puti(c, "hits", CART_HITS);
                p.setItemInHand(hand, c);
                return InteractionResult.SUCCESS;
            }
            // recharge with redstone dust in the other hand
            if ((s.is(BATTERY) || s.is(PEN) || isBar()) && other.is(Items.REDSTONE)) {
                if (!p.isCreative()) other.shrink(1);
                puti(s, "charge", 100);
                if (isBar()) syncScreen(s);
                p.sendOverlayMessage(Component.translatable("message.backrooms.charged"));
                return InteractionResult.SUCCESS;
            }
            // screw a cart onto a battery (either in the other hand)
            if ((s.is(BATTERY) && other.is(CART)) || (s.is(CART) && other.is(BATTERY))) {
                ItemStack cart = s.is(CART) ? s : other, bat = s.is(BATTERY) ? s : other;
                ItemStack pen = new ItemStack(PEN);
                puti(pen, "hits", geti(cart, "hits", CART_HITS));
                puti(pen, "charge", geti(bat, "charge", 100));
                cart.shrink(1); bat.shrink(1);
                if (!p.getInventory().add(pen)) p.drop(pen, false, null);
                p.sendOverlayMessage(Component.translatable("message.backrooms.screwed"));
                return InteractionResult.SUCCESS;
            }
            if (s.is(CART) && !other.is(BATTERY)) { p.sendOverlayMessage(Component.translatable("message.backrooms.screw_on")); return InteractionResult.FAIL; }
            // unscrew a pen
            if (s.is(PEN) && p.isShiftKeyDown()) {
                ItemStack cart = new ItemStack(geti(s, "hits", CART_HITS) > 0 ? CART : EMPTY_CART), bat = new ItemStack(BATTERY);
                puti(cart, "hits", geti(s, "hits", CART_HITS));
                puti(bat, "charge", geti(s, "charge", 100));
                s.shrink(1);
                if (!p.getInventory().add(cart)) p.drop(cart, false, null);
                if (!p.getInventory().add(bat)) p.drop(bat, false, null);
                return InteractionResult.SUCCESS;
            }
            if (s.is(PEN) || s.is(DISPO_CART) || isBar()) {
                int max = s.is(DISPO_CART) ? DISPO_HITS : isBar() ? BAR_HITS : CART_HITS;
                int hits = geti(s, "hits", max), charge = s.is(DISPO_CART) ? 100 : geti(s, "charge", 100);
                if (hits <= 0) { p.sendOverlayMessage(Component.translatable("message.backrooms.vape_empty")); return InteractionResult.FAIL; }
                if (charge <= 0) { p.sendOverlayMessage(Component.translatable(isBar() ? "message.backrooms.bar_dead" : "message.backrooms.pen_dead")); return InteractionResult.FAIL; }
                puti(s, "hits", hits - 1);
                if (!s.is(DISPO_CART)) puti(s, "charge", Math.max(0, charge - HIT_COST));
                if (isBar()) syncScreen(s);
                Vapor.hit(L, p, flavorColor());
                Vapor.exhale(L, p, flavorColor(), p.isShiftKeyDown());
                if (s.is(DISPO_CART) && hits - 1 <= 0 && !p.isCreative()) { /* spent, but kept: it is empty */ }
                p.getCooldowns().addCooldown(s, 30);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
    }

    public static void init() {}

    private NirvanaItems() {}
}
