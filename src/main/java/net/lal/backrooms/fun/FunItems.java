package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** What can be carried off from Level Fun. */
public final class FunItems {
    private FunItems() {}

    public static final List<Item> ALL = new ArrayList<>();

    public static final Item INVITATION = register("invitation", Item::new, new Item.Properties().stacksTo(1)), TICKET = register("ticket", Item::new, new Item.Properties().stacksTo(16));
    /** Everything here to eat or drink has Rave Fuel in it: how much of a whole can, how filling, how much thirst it takes, and what it smells of. */
    public static final Item RAVE_FUEL = food("rave_fuel", 16, 1, 5, 30, true, "It smells like a coin."), PUNCH = food("punch", 16, .5f, 2, 22, true, "Bright. It smells of metal, faintly."),
            CAKE = food("cake_slice", 64, .5f, 6, 0, false, "The icing is a green that isn't a flavour."), CUPCAKE = food("cupcake", 64, .35f, 4, 0, false, "Purple. Still soft."), SWEETS = food("sweets", 64, .2f, 2, 0, false, "They hum a little against your teeth."),
            COOKIE = food("cookie", 64, .25f, 3, 0, false, "One bite is missing. It wasn't you."), CRISPS = food("crisps", 64, .3f, 4, 0, false, "Party flavour."),
            PIZZA = food("pizza_slice", 64, .4f, 7, 0, false, "Cold in the middle, warm at the edges."), STAINED = food("cake_stained", 64, .3f, 6, 0, false, "Red filling. It isn't jam.");
    /** Blown, it's heard by all of them for a long way. */
    public static final Item KAZOO = register("kazoo", Horn::new, new Item.Properties().stacksTo(1));
    /** Ten minutes of smoke. */
    public static final Item MASK = register("smoke_mask", Item::new, new Item.Properties().durability(600).component(DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.HEAD)
            .setEquipSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER).build()));
    /** The Partypooper's drawing of round here: an arrow, and a note. */
    public static final Item MAP = register("map_scrap", Scrap::new, new Item.Properties().stacksTo(8));
    /** What the Party leaves you. */
    public static final Item PRESENT = register("present", Present::new, new Item.Properties().stacksTo(1));

    private static Item food(String n, int stack, float strength, int filling, int thirst, boolean drink, String smell) {
        return register(n, p -> new Food(p, strength, thirst, n.equals("cake_stained")), new Item.Properties().stacksTo(stack).food(new net.minecraft.world.food.FoodProperties(filling, .6f, true))
                .component(DataComponents.LORE, new ItemLore(List.of(line(smell))))
                .component(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumable.builder().consumeSeconds(drink ? 1.3f : 1.5f).animation(drink ? net.minecraft.world.item.ItemUseAnimation.DRINK : net.minecraft.world.item.ItemUseAnimation.EAT)
                        .sound(drink ? net.minecraft.sounds.SoundEvents.GENERIC_DRINK : net.minecraft.sounds.SoundEvents.GENERIC_EAT).hasConsumeParticles(false).build()));
    }

    static final class Food extends Item {
        private final float strength;
        private final int thirst;
        private final boolean stained;

        Food(Properties p, float strength, int thirst, boolean stained) { super(p); this.strength = strength; this.thirst = thirst; this.stained = stained; }

        @Override
        public ItemStack finishUsingItem(ItemStack s, net.minecraft.world.level.Level l, net.minecraft.world.entity.LivingEntity e) {
            if (e instanceof net.minecraft.server.level.ServerPlayer p) {
                FunBody.take(p, strength);
                if (thirst > 0) net.lal.backrooms.level1.Thirst.add(p, thirst);
                if (stained) FunBody.stained(p);
            }
            return super.finishUsingItem(s, l, e);
        }
    }

    static final class Horn extends Item {
        Horn(Properties p) { super(p); }

        @Override
        public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level l, Player p, net.minecraft.world.InteractionHand h) {
            if (l instanceof net.minecraft.server.level.ServerLevel L) {
                L.playSound(null, p.blockPosition(), FunSounds.KAZOO, net.minecraft.sounds.SoundSource.PLAYERS, 2f, .95f + L.getRandom().nextFloat() * .1f);
                FunThings.noise(L, p.blockPosition(), 32, p);
                p.getCooldowns().addCooldown(p.getItemInHand(h), 30);
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    static final class Scrap extends Item {
        Scrap(Properties p) { super(p); }

        @Override
        public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level l, Player p, net.minecraft.world.InteractionHand h) {
            if (!(l instanceof net.minecraft.server.level.ServerLevel L) || !(p instanceof net.minecraft.server.level.ServerPlayer sp)) return net.minecraft.world.InteractionResult.SUCCESS;
            String way = Fun.in(L) ? PartypooperEntity.way(L, p.blockPosition()) : null;
            sp.sendOverlayMessage(Component.literal(way == null ? "Pencil lines. None of it looks like anywhere you can see." : "An arrow, " + way + ", and in small letters: quiet one."));
            if (way != null) p.getItemInHand(h).shrink(1);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    static final class Present extends Item {
        Present(Properties p) { super(p); }

        @Override
        public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level l, Player p, net.minecraft.world.InteractionHand h) {
            if (l instanceof net.minecraft.server.level.ServerLevel L && p instanceof net.minecraft.server.level.ServerPlayer sp) { p.getItemInHand(h).shrink(1); FunThings.unwrap(L, sp, true); }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** Whether the smoke is kept out; wearing it is what wears it out. */
    static boolean masked(net.minecraft.server.level.ServerPlayer p) {
        ItemStack s = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (!s.is(MASK)) return false;
        if (p.tickCount % 20 == 0) s.hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.HEAD);
        return true;
    }

    public static void init() {}

    static Item register(String n, Function<Item.Properties, Item> make, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lf_" + n));
        Item it = Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
        ALL.add(it);
        return it;
    }

    /** One made out to somebody. */
    public static ItemStack invitation(Player p) {
        ItemStack s = new ItemStack(INVITATION);
        s.set(DataComponents.LORE, new ItemLore(List.of(line("To: " + p.getPlainTextName()), line("You are invited to my birthday."), line("It is today. It is always today."), line("Bring this. = )"))));
        return s;
    }

    private static Component line(String t) { return Component.literal(t).withStyle(st -> st.withItalic(true).withColor(ChatFormatting.GRAY)); }

    /** Takes one of an item off a player, if they have one (a creative player only has to have it). */
    static boolean take(Player p, Item what) {
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
            ItemStack s = p.getInventory().getItem(k);
            if (!s.is(what)) continue;
            if (!p.hasInfiniteMaterials()) s.shrink(1);
            return true;
        }
        return false;
    }
}
