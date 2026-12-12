package net.lal.backrooms.camp;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lights.Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a camp holds, besides its blocks:
 * <ul>
 * <li><b>Rope</b>: on a wall, pulls tight across to the wall opposite, ankle high (a tripwire); on a ceiling
 * (or sneaking), hangs straight down to the floor, to climb;</li>
 * <li><b>Fairy Lights</b>: strung across the same way, at the height you hang them;</li>
 * <li><b>Duct Tape</b>, <b>Empty Cans</b> (hang them on a tripwire), <b>Ball Bearings</b> (for the slingshot);</li>
 * <li><b>Headlamp</b>: wear it; it lights where you look, hands free, while its battery lasts;</li>
 * <li><b>Road Flare</b>: strike it and throw it; it burns bright red where it lands for a minute;</li>
 * <li>weapons: the <b>Nail Plank</b>, the <b>Taped Spear</b> (a kitchen knife taped to a broom handle), the
 * <b>Rebar Club</b>, the <b>Machete</b>, the <b>Hatchet</b>, the <b>Pipe Wrench</b>, the <b>Slingshot</b>, and
 * <b>Bottle Bombs</b> (a bottle packed with bolts and something that goes bang).</li>
 * </ul>
 */
public final class CampItems {
    private CampItems() {}

    private static Identifier id(String n) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
    }

    private static Item reg(String name, Item.Properties p, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(p.setId(key)));
    }

    public static final EntityType<CampThrown> THROWN = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, id("camp_thrown")),
            EntityType.Builder.<CampThrown>of(CampThrown::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("camp_thrown"))));

    public static final Item ROPE = reg("rope", new Item.Properties().stacksTo(16), p -> new Stringer(p, false));
    public static final Item FAIRY_STRING = reg("fairy_light_string", new Item.Properties().stacksTo(16), p -> new Stringer(p, true));
    public static final Item DUCT_TAPE = reg("duct_tape", new Item.Properties().stacksTo(16), Item::new);
    public static final Item EMPTY_CAN = reg("empty_can", new Item.Properties().stacksTo(16), Item::new);
    public static final Item BALL_BEARINGS = reg("ball_bearings", new Item.Properties().stacksTo(64), Item::new);
    public static final Item HEADLAMP = reg("headlamp", new Item.Properties().stacksTo(1).durability(Lights.BATTERY_SECONDS)
            .component(net.minecraft.core.component.DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build()),
            Headlamp::new);
    public static final Item ROAD_FLARE = reg("road_flare", new Item.Properties().stacksTo(8), p -> new Thrower(p, 1.2f, 30));
    public static final Item BOTTLE_BOMB = reg("bottle_bomb", new Item.Properties().stacksTo(8), p -> new Thrower(p, 1.0f, 20));
    public static final Item SLINGSHOT = reg("slingshot", new Item.Properties().stacksTo(1).durability(160), Slingshot::new);

    public static final Item NAIL_PLANK = reg("nail_plank", new Item.Properties().stacksTo(1).sword(ToolMaterial.WOOD, 3.5f, -2.8f).durability(90), Item::new);
    public static final Item TAPED_SPEAR = reg("taped_spear", new Item.Properties().stacksTo(1)
            .spear(ToolMaterial.IRON, 0.95f, 0.95f, 0.6f, 2.5f, 11.0f, 6.75f, 5.1f, 11.25f, 4.6f).durability(120), Item::new);
    public static final Item REBAR_CLUB = reg("rebar_club", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 5.5f, -3.3f).durability(220), Item::new);
    public static final Item MACHETE = reg("machete", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 3.5f, -2.2f).durability(180), Item::new);
    public static final Item HATCHET = reg("hatchet", new Item.Properties().stacksTo(1).axe(ToolMaterial.IRON, 5.0f, -3.0f).durability(160), Item::new);
    public static final Item PIPE_WRENCH = reg("pipe_wrench", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 4.5f, -3.0f).durability(260), Item::new);

    public static final List<Item> WEAPONS = List.of(NAIL_PLANK, TAPED_SPEAR, REBAR_CLUB, MACHETE, HATCHET, PIPE_WRENCH, SLINGSHOT, BOTTLE_BOMB);
    public static final List<Item> ALL = List.of(ROPE, FAIRY_STRING, DUCT_TAPE, EMPTY_CAN, BALL_BEARINGS, HEADLAMP, ROAD_FLARE, BOTTLE_BOMB, SLINGSHOT,
            NAIL_PLANK, TAPED_SPEAR, REBAR_CLUB, MACHETE, HATCHET, PIPE_WRENCH);

    /** The longest a rope or a string of lights will reach. */
    public static final int REACH = 24;

    /** Rope, or a string of fairy lights: pulled across from wall to wall, or (rope) hung down to climb. */
    public static class Stringer extends Item {
        private final boolean lights;

        public Stringer(Item.Properties p, boolean lights) {
            super(p);
            this.lights = lights;
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            Player player = ctx.getPlayer();
            Direction face = ctx.getClickedFace();
            BlockPos start = ctx.getClickedPos().relative(face);
            boolean hang = !lights && (face == Direction.DOWN || (player != null && player.isShiftKeyDown()));
            int n = hang ? Camps.hangRope(level, start) : face.getAxis().isHorizontal() ? Camps.stretch(level, start, face, lights) : -1;
            if (n <= 0) {
                if (player != null) player.sendOverlayMessage(Component.literal(n == 0 ? "There's nothing across from here to tie it to (it reaches " + REACH + " blocks)."
                        : lights ? "Hang the lights on a wall: they'll run across to the wall opposite." : "Tie it to a wall (a tripwire across to the wall opposite), or to a ceiling to hang it down."));
                return InteractionResult.FAIL;
            }
            level.playSound(null, start, lights ? net.lal.backrooms.Snd.CHAIN_PLACE : CampSounds.TWANG, SoundSource.BLOCKS, 0.7f, 1.2f);
            if (player != null) {
                ctx.getItemInHand().consume(1, player);
                player.sendOverlayMessage(Component.literal(hang ? "You tie it off and let it fall: " + n + " blocks of rope to climb."
                        : lights ? "You string the lights across: " + n + " blocks of them, glowing." : "You pull it tight across, ankle high: " + n + " blocks of tripwire. (Sneak over it yourself.)"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Worn, it lights where you look. Sneak and use it in your hand with a battery to change its battery. */
    public static class Headlamp extends Item {
        public Headlamp(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isShiftKeyDown()) return super.use(level, player, hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (stack.getDamageValue() == 0) {
                player.sendOverlayMessage(Component.literal("The headlamp's battery is still good."));
                return InteractionResult.SUCCESS;
            }
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Lights.BATTERY));
            if (slot < 0 && !player.isCreative()) {
                player.sendOverlayMessage(Component.literal("You need a battery."));
                return InteractionResult.FAIL;
            }
            if (slot >= 0 && !player.isCreative()) player.getInventory().getItem(slot).shrink(1);
            stack.setDamageValue(0);
            level.playSound(null, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6f, 1.9f);
            player.sendOverlayMessage(Component.literal("A fresh battery in the headlamp."));
            return InteractionResult.SUCCESS;
        }
    }

    /** Thrown: a road flare (struck first) or a bottle bomb. */
    public static class Thrower extends Item {
        private final float speed;
        private final int cooldown;

        public Thrower(Item.Properties p, float speed, int cooldown) {
            super(p);
            this.speed = speed;
            this.cooldown = cooldown;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel server) {
                boolean flare = stack.is(ROAD_FLARE);
                server.playSound(null, player.blockPosition(), flare ? CampSounds.FLARE_STRIKE : SoundEvents.WITCH_THROW, SoundSource.PLAYERS, 0.8f, 0.9f + server.getRandom().nextFloat() * 0.2f);
                Projectile.spawnProjectileFromRotation(CampThrown::new, server, stack, player, 0f, speed, 1.0f);
                player.getCooldowns().addCooldown(stack, cooldown);
            }
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    /** Pull back, let go: a ball bearing, fast and hard. Takes them from your inventory. */
    public static class Slingshot extends Item {
        public Slingshot(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(BALL_BEARINGS));
            if (slot < 0 && !player.isCreative()) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.literal("You've nothing to shoot: you need ball bearings."));
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel server) {
                ItemStack ammo = new ItemStack(BALL_BEARINGS);
                if (slot >= 0 && !player.isCreative()) player.getInventory().getItem(slot).shrink(1);
                server.playSound(null, player.blockPosition(), CampSounds.SLINGSHOT, SoundSource.PLAYERS, 0.8f, 0.9f + server.getRandom().nextFloat() * 0.2f);
                Projectile.spawnProjectileFromRotation(CampThrown::new, server, ammo, player, 0f, 2.6f, 0.6f);
                player.getCooldowns().addCooldown(stack, 14);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Whether a block here is something a rope can be tied to. */
    static boolean sturdy(ServerLevel level, BlockPos p, Direction face) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && s.isFaceSturdy(level, p, face) && !(s.getBlock() instanceof CampGear.Line);
    }

    public static Block block(Item i) {
        return i instanceof net.minecraft.world.item.BlockItem b ? b.getBlock() : null;
    }

    public static void init() {}
}
