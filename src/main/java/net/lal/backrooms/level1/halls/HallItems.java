package net.lal.backrooms.level1.halls;

import java.util.List;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** What the crates have in them that's found nowhere else. */
public final class HallItems {
    private HallItems() {}

    /** A cut: a little is lost every few seconds, till it closes or it's bandaged. It never kills by itself. */
    public static final Holder<MobEffect> BLEEDING = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bleeding"), new MobEffect(MobEffectCategory.HARMFUL, 0x8A1F1F) {
        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return duration % 60 == 0; }

        @Override
        public boolean applyEffectTick(ServerLevel l, LivingEntity e, int amplifier) {
            if (e.getHealth() > 1.5f) e.hurtServer(l, l.damageSources().generic(), 1);
            return true;
        }
    });

    public static final Item FLASK = item("almond_water_flask", new Item.Properties().stacksTo(16).food(new FoodProperties(2, .3f, true))
            .component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.4f).animation(ItemUseAnimation.DRINK).sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), SanityItems.AlmondWater::new);
    public static final Item BANDAGE = item("bandage", new Item.Properties().stacksTo(16), Bandage::new), BACKPACK = item("backpack", new Item.Properties().stacksTo(1), Backpack::new);
    public static final Item ROBOT = plain("tin_robot"), TOY = plain("old_toy"), NAILS = plain("tin_of_nails"), MOUSE = plain("dead_mouse"), STRAW = plain("packing_straw");
    public static final Item SHARDS = plain("glass_shards"), JAR = plain("chemical_jar"), NITROGEN = plain("nitrogen_cube"), CHARGE = plain("blasting_charge");
    /** Torn off somebody's: where the nearest settlement is, from where you're standing. */
    public static final Item MAP = item("map_scrap", new Item.Properties().stacksTo(16), MapScrap::new);
    public static final List<Item> ALL = List.of(FLASK, BANDAGE, BACKPACK, ROBOT, TOY, NAILS, MOUSE, STRAW, SHARDS, JAR, NITROGEN, CHARGE, MAP);

    public static class MapScrap extends Item {
        public MapScrap(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp) Settlements.map(sp, -1);
            return InteractionResult.SUCCESS;
        }
    }

    /** Wrap it on: it stops the bleeding, and mends you a little. */
    public static class Bandage extends Item {
        public Bandage(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            if (p.getHealth() >= p.getMaxHealth() && !p.hasEffect(BLEEDING)) return InteractionResult.PASS;
            p.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }

        @Override
        public int getUseDuration(ItemStack s, LivingEntity e) { return 30; }

        @Override
        public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BLOCK; }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            if (l.isClientSide()) return s;
            e.removeEffect(BLEEDING);
            e.heal(4);
            l.playSound(null, e.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, .7f, 1.2f);
            s.consume(1, e);
            return s;
        }
    }

    /** Twenty-seven more places to put things. Not another of itself. */
    public static class Backpack extends Item {
        public Backpack(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            ItemStack bag = p.getItemInHand(hand);
            if (!l.isClientSide()) {
                l.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, .6f, .9f);
                p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Open(id, inv, bag), bag.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }

        /** What's in one, kept in the bag itself at every change. */
        static final class Inside extends SimpleContainer {
            private final ItemStack bag;
            private boolean filling = true;

            Inside(ItemStack bag) {
                super(27);
                this.bag = bag;
                NonNullList<ItemStack> l = NonNullList.withSize(27, ItemStack.EMPTY);
                bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(l);
                for (int i = 0; i < 27; i++) setItem(i, l.get(i));
                filling = false;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                if (!filling) bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
            }

            @Override
            public boolean stillValid(Player p) {
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i) == bag) return true;
                return false;
            }
        }

        /** While one's open no backpack can be picked up, moved or thrown: not the open one, and none can go in it. */
        static final class Open extends ChestMenu {
            Open(int id, Inventory inv, ItemStack bag) { super(MenuType.GENERIC_9x3, id, inv, new Inside(bag), 3); }

            private static boolean bag(ItemStack s) { return s.is(BACKPACK) || !s.getItem().canFitInsideContainerItems(); }

            @Override
            public void clicked(int slot, int button, ContainerInput how, Player p) {
                boolean no = slot >= 0 && slot < slots.size() && bag(getSlot(slot).getItem()) || bag(getCarried())
                        || how == ContainerInput.SWAP && button >= 0 && button < p.getInventory().getContainerSize() && bag(p.getInventory().getItem(button));
                if (no) { sendAllDataToRemote(); return; }
                super.clicked(slot, button, how, p);
            }
        }
    }

    private static Item plain(String n) { return item(n, new Item.Properties().stacksTo(16), Item::new); }

    private static Item item(String n, Item.Properties p, Function<Item.Properties, Item> make) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n));
        return Registry.register(BuiltInRegistries.ITEM, k, make.apply(p.setId(k)));
    }

    public static void init() {}
}
