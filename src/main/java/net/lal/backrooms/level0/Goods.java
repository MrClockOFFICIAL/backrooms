package net.lal.backrooms.level0;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/**
 * What stands on Level 0's {@link SupplyShelfBlock supply shelves}: cans, bottles and boxes (tools/make_level0_supplies.py draws them). Some have gone off
 * [ANSWER 28 Dec: "Some, and you can tell"]: a swollen can, a cloudy bottle, a damp box. Those are things of their own, and make you sick.
 * On a shelf, 0 is nothing, 1 to 13 are these in order, and {@link #BAD} more is the same gone bad.
 */
public enum Goods {
    BEANS("can_beans", Kind.CAN, 12, 6, 0), SOUP("can_soup", Kind.CAN, 12, 5, 10), CORN("can_corn", Kind.CAN, 11, 5, 0), MEAT("can_meat", Kind.CAN, 9, 7, 0),
    PEACHES("shelf_peaches", Kind.CAN, 6, () -> FisherMillItems.CANNED_PEACHES),
    FIZZ("bottle_fizz", Kind.BOTTLE, 7, 1, 22), WATER("bottle_water", Kind.BOTTLE, 11, 0, 35), ORANGE("bottle_orange", Kind.BOTTLE, 7, 2, 28),
    ALMOND("shelf_almond_water", Kind.BOTTLE, 4, () -> SanityItems.ALMOND_WATER),
    RINGS("box_rings", Kind.BOX, 9, 4, 0), MACARONI("box_macaroni", Kind.BOX, 9, 4, 0), RAISINS("box_raisins", Kind.BOX, 8, 3, 0),
    CRACKERS("shelf_crackers", Kind.BOX, 7, () -> SanityItems.CRACKERS);

    public enum Kind { CAN, BOTTLE, BOX }

    /** Added to a good's number once it has gone off. */
    public static final int BAD = 32;
    /** One in this many of what can go off has [DEFAULT]. */
    public static final int GONE_OFF = 7;

    public final String id;
    public final Kind kind;
    /** How often it turns up, beside the others. */
    public final int often;
    /** Whether it is one of these' own items, and can go bad. */
    public final boolean own;
    private final Supplier<Item> item, bad;

    Goods(String id, Kind kind, int often, int filling, int thirst) {
        this.id = id; this.kind = kind; this.often = often; own = true;
        Item good = register(id, kind, filling, thirst, false), off = register("bad_" + id, kind, Math.max(filling / 2, 0), thirst / 2, true);
        item = () -> good; bad = () -> off;
    }

    Goods(String id, Kind kind, int often, Supplier<Item> item) { this.id = id; this.kind = kind; this.often = often; own = false; this.item = item; bad = item; }

    public Item item(boolean off) { return (off ? bad : item).get(); }

    /** The number it has on a shelf. */
    public byte code(boolean off) { return (byte) (ordinal() + 1 + (off && own ? BAD : 0)); }

    /** What a number on a shelf is, or null for nothing (or something from a newer version). */
    public static Goods of(int code) { int k = (code & (BAD - 1)) - 1; return k >= 0 && k < values().length ? values()[k] : null; }

    public static boolean bad(int code) { return (code & BAD) != 0; }

    public static ItemStack stack(int code) { Goods g = of(code); return g == null ? ItemStack.EMPTY : new ItemStack(g.item(bad(code))); }

    /** An item's number on a shelf, 0 if it isn't something that stands on one. */
    public static byte codeOf(ItemStack s) {
        if (CODES.isEmpty()) for (Goods g : values()) { CODES.put(g.item(false), g.code(false)); if (g.own) CODES.put(g.item(true), g.code(true)); }
        return s.isEmpty() ? 0 : CODES.getOrDefault(s.getItem(), (byte) 0);
    }

    private static final Map<Item, Byte> CODES = new HashMap<>();

    public static Goods any(Random r) {
        int all = 0; for (Goods g : values()) all += g.often;
        int k = r.nextInt(all); for (Goods g : values()) if ((k -= g.often) < 0) return g;
        return BEANS;
    }

    /** One of these, sound or gone off. */
    public byte roll(Random r) { return code(own && r.nextInt(GONE_OFF) == 0); }

    public SoundEvent sound() { return switch (kind) { case CAN -> LevelSounds.TAKE_CAN; case BOTTLE -> LevelSounds.TAKE_BOTTLE; case BOX -> LevelSounds.TAKE_BOX; }; }

    private static Item register(String name, Kind kind, int filling, int thirst, boolean off) {
        boolean drink = kind == Kind.BOTTLE;
        Item.Properties p = new Item.Properties().stacksTo(16).food(new FoodProperties(filling, drink ? .1f : off ? .1f : .5f, drink))
                .component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.6f).animation(drink ? ItemUseAnimation.DRINK : ItemUseAnimation.EAT)
                        .sound(drink ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT).hasConsumeParticles(false).build());
        if (kind == Kind.BOTTLE) p = p.usingConvertsTo(net.minecraft.world.item.Items.GLASS_BOTTLE); else if (kind == Kind.CAN) p = p.usingConvertsTo(CampItems.EMPTY_CAN);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Food(p.setId(key), thirst, off));
    }

    public static final class Food extends Item {
        private final int thirst;
        private final boolean off;

        Food(Properties p, int thirst, boolean off) { super(p); this.thirst = thirst; this.off = off; }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            if (e instanceof ServerPlayer p) {
                if (thirst > 0) net.lal.backrooms.level1.Thirst.add(p, thirst);
                if (off) { net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "gone_off"); p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 1)); p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 260)); }
            }
            return super.finishUsingItem(s, l, e);
        }
    }

    public static void init() {}
}
