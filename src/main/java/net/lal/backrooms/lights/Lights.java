package net.lal.backrooms.lights;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.AnimationEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Light you carry. The <b>flashlight</b> (found now and then in Level 0's supply boxes): right-click
 * to switch it on and off; on, it lights where you point it, up to 24 blocks ahead, and the light
 * around your hands. Its battery lasts about ten minutes of light (the bar under it); when it's flat,
 * sneak and right-click with a <b>battery</b> in your inventory to put a new one in. Animations hate
 * real light: one caught in the beam for two seconds gives up and fades away. The <b>old lantern</b>
 * (found in the Fisher Mill's rusted chests) lights all round you while you hold it, never runs out,
 * and can be set down like a block.
 *
 * <p>Minecraft doesn't light the world from what you hold, so an unseen light block follows the beam
 * and your hands about, put down and taken up again as you move. Any left behind (if the game stops
 * suddenly, say) go out by themselves a moment later.
 */
public final class Lights {
    private Lights() {}

    /** The flashlight's battery, in seconds of light. */
    public static final int BATTERY_SECONDS = 600;
    /** How far the beam reaches. */
    public static final int BEAM = 24;
    /** How long (ticks) an Animation stands in the beam before it gives up. */
    public static final int SCARE_TICKS = 40;

    // ------------------------------------------------------------------ blocks and items

    /** The unseen light a flashlight or lantern leaves where it shines. Goes out on its own unless it's kept up. */
    public static class HeldLightBlock extends Block {
        public static final IntegerProperty LEVEL = IntegerProperty.create("level", 1, 15);

        public HeldLightBlock(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(LEVEL, 15));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LEVEL);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide()) level.scheduleTick(pos, this, 10);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!LIT.contains(key(level, pos))) level.removeBlock(pos, false);    // nobody's shining it any more
            else level.scheduleTick(pos, this, 10);
        }
    }

    public static final Block HELD_LIGHT = BackroomsMod.register("held_light", HeldLightBlock::new,
            BlockBehaviour.Properties.of().replaceable().noCollision().noLootTable().noOcclusion()
                    .lightLevel(s -> s.getValue(HeldLightBlock.LEVEL)).isValidSpawn((s, l, p, t) -> false));

    /** The old mill lantern, as a block: a rusty hurricane lamp. */
    public static final Block OLD_LANTERN = BackroomsMod.register("old_lantern",
            p -> new net.lal.backrooms.level94.DecorBlock(p, 4.5, 0, 4.5, 11.5, 13, 11.5),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.LANTERN).strength(0.6f).noOcclusion().lightLevel(s -> 15));

    public static class Flashlight extends Item {
        public Flashlight(Item.Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (player.isShiftKeyDown()) {                                   // a fresh battery
                if (stack.getDamageValue() == 0) {
                    player.sendOverlayMessage(Component.literal("The battery's still good."));
                    return InteractionResult.SUCCESS;
                }
                int slot = player.getInventory().findSlotMatchingItem(new ItemStack(BATTERY));
                if (slot < 0 && !player.isCreative()) {
                    player.sendOverlayMessage(Component.literal("You need a battery."));
                    return InteractionResult.FAIL;
                }
                if (slot >= 0 && !player.isCreative()) player.getInventory().getItem(slot).shrink(1);
                stack.setDamageValue(0);
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6f, 1.8f);
                player.sendOverlayMessage(Component.literal("A fresh battery. The beam's bright again."));
                return InteractionResult.SUCCESS;
            }
            if (!isOn(stack) && stack.getDamageValue() >= stack.getMaxDamage() - 1) {
                player.sendOverlayMessage(Component.literal("Click. Nothing. The battery's flat (sneak + use with a battery to change it)."));
                level.playSound(null, player.blockPosition(), SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.PLAYERS, 0.6f, 1.6f);
                return InteractionResult.FAIL;
            }
            setOn(stack, !isOn(stack));
            level.playSound(null, player.blockPosition(), isOn(stack) ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF,
                    SoundSource.PLAYERS, 0.6f, 1.6f);
            return InteractionResult.SUCCESS;
        }
    }

    public static boolean isOn(ItemStack stack) {
        CustomModelData d = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return d != null && !d.flags().isEmpty() && d.flags().getFirst();
    }

    public static void setOn(ItemStack stack, boolean on) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(on), List.of(), List.of()));
    }

    private static Item item(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static final Item FLASHLIGHT = item("flashlight", new Item.Properties().stacksTo(1).durability(BATTERY_SECONDS), Flashlight::new);
    public static final Item BATTERY = item("battery", new Item.Properties().stacksTo(16), Item::new);
    /** The old lantern's item is the block's own (registered with it). */
    public static final Item LANTERN = OLD_LANTERN.asItem();

    // ------------------------------------------------------------------ the lights that follow you

    /** Every unseen light that's being kept up, as "dimension|pos". */
    private static final Set<String> LIT = new HashSet<>();
    /** Each player's lights, last tick. */
    private static final Map<UUID, Set<String>> MINE = new HashMap<>();
    private static final Map<UUID, ServerLevel> WHERE = new HashMap<>();
    /** How long each Animation has been in someone's beam. */
    private static final Map<UUID, Integer> SCARED = new HashMap<>();

    private static String key(Level level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.asLong();
    }

    private static boolean holding(Player p, Item item) {
        return p.getMainHandItem().is(item) || p.getOffhandItem().is(item);
    }

    private static ItemStack litFlashlight(Player p) {
        for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem()))
            if (s.is(FLASHLIGHT) && isOn(s) && s.getDamageValue() < s.getMaxDamage() - 1) return s;
        return null;
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            seen.add(p.getUUID());
            ServerLevel level = p.level();
            Map<BlockPos, Integer> want = new HashMap<>();
            ItemStack torch = p.isSpectator() || !p.isAlive() ? null : litFlashlight(p);
            if (torch != null) {
                // the beam: bright where it lands, and along the way
                Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
                var hit = level.clip(new ClipContext(eye, eye.add(look.scale(BEAM)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 end = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(BEAM)) : hit.getLocation().subtract(look.scale(0.6));
                double len = end.distanceTo(eye);
                // a pool of light just ahead of you, fading out along the beam (not a bright spot wherever the crosshair lands)
                double[][] steps = {{1.6, 15}, {3.5, 14}, {6, 12}, {9, 10}, {13, 8}, {18, 6}};
                for (double[] st : steps) {
                    if (st[0] > len) break;
                    want.merge(BlockPos.containing(eye.add(look.scale(st[0]))), (int) st[1], Math::max);
                }
                if (len < 3.5) want.merge(BlockPos.containing(end), 14, Math::max);
                if (now % 20 == 0 && !p.isCreative()) {                     // the battery runs down
                    torch.setDamageValue(torch.getDamageValue() + 1);
                    if (torch.getDamageValue() >= torch.getMaxDamage() - 1) {
                        setOn(torch, false);
                        p.sendOverlayMessage(Component.literal("The flashlight flickers and dies. You'll need a battery."));
                        level.playSound(null, p.blockPosition(), SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.PLAYERS, 0.6f, 0.8f);
                    }
                }
                scareAnimations(level, p, eye, look, len);
            }
            if (!p.isSpectator() && p.isAlive() && holding(p, LANTERN)) want.put(BlockPos.containing(p.getEyePosition()), 14);
            if (!p.isSpectator() && p.isAlive()) {                                       // a camp's lights, carried
                if (holding(p, net.lal.backrooms.camp.CampGear.CAMP_LANTERN.asItem())) want.merge(BlockPos.containing(p.getEyePosition()), 14, Math::max);
                else if (holding(p, net.lal.backrooms.camp.CampGear.JAR_CANDLE.asItem())) want.merge(BlockPos.containing(p.getEyePosition()), 11, Math::max);
                else for (var c : net.lal.backrooms.camp.CampGear.CHEM_LIGHTS)
                    if (holding(p, c.asItem())) {
                        want.merge(BlockPos.containing(p.getEyePosition()), 9, Math::max);
                        break;
                    }
                ItemStack lamp = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
                if (lamp.is(net.lal.backrooms.camp.CampItems.HEADLAMP) && lamp.getDamageValue() < lamp.getMaxDamage() - 1) {
                    // a headlamp: a shorter, dimmer beam than a flashlight's, wherever you look
                    Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
                    var hit = level.clip(new ClipContext(eye, eye.add(look.scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                    Vec3 end = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(16)) : hit.getLocation().subtract(look.scale(0.6));
                    want.merge(BlockPos.containing(end), 13, Math::max);
                    double len = end.distanceTo(eye);
                    for (double d = 5; d < len - 2; d += 6) want.merge(BlockPos.containing(eye.add(look.scale(d))), 10, Math::max);
                    want.merge(BlockPos.containing(eye.add(look.scale(1.2))), 9, Math::max);
                    if (now % 20 == 0 && !p.isCreative()) {
                        lamp.setDamageValue(lamp.getDamageValue() + 1);
                        if (lamp.getDamageValue() >= lamp.getMaxDamage() - 1)
                            p.sendOverlayMessage(Component.literal("The headlamp dims, and goes out. It needs a battery."));
                    }
                    if (level.dimension() == net.lal.backrooms.level1.Level1.KEY)
                        for (var sm : level.getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, p.getBoundingBox().inflate(16)))
                            if (sm.getBoundingBox().inflate(0.4).clip(eye, end).isPresent()) sm.inBeam();
                }
            }
            for (ItemStack g : List.of(p.getMainHandItem(), p.getOffhandItem()))              // a glow stick: a dim green glow, for two minutes
                if (g.is(net.lal.backrooms.level1.Level1Items.GLOW_STICK_LIT) && p.isAlive() && !p.isSpectator()) {
                    want.putIfAbsent(BlockPos.containing(p.getEyePosition()), 10);
                    if (now % 20 == 0) {
                        g.setDamageValue(g.getDamageValue() + 1);
                        if (g.getDamageValue() >= g.getMaxDamage()) {
                            g.shrink(1);
                            p.sendOverlayMessage(Component.literal("The glow stick fades out."));
                        }
                    }
                    break;
                }
            // a Smiler's grin gives off a dim, cold glow round it (dim enough that it never lights itself away)
            if (level.dimension() == net.lal.backrooms.level1.Level1.KEY)
                for (var sm : level.getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, p.getBoundingBox().inflate(40)))
                    if (!sm.isRemoved()) want.putIfAbsent(BlockPos.containing(sm.getX(), sm.getY() + 1.6, sm.getZ()), 7);
            // put down the new lights, take up the old
            Set<String> mine = new HashSet<>();
            for (var e : want.entrySet()) {
                BlockPos at = e.getKey();
                BlockState here = level.getBlockState(at);
                if (here.is(HELD_LIGHT)) {
                    if (here.getValue(HeldLightBlock.LEVEL) < e.getValue()) level.setBlock(at, here.setValue(HeldLightBlock.LEVEL, e.getValue()), Block.UPDATE_ALL);
                } else if (here.isAir()) level.setBlock(at, HELD_LIGHT.defaultBlockState().setValue(HeldLightBlock.LEVEL, e.getValue()), Block.UPDATE_ALL);
                else continue;
                String k = key(level, at);
                mine.add(k);
                LIT.add(k);
                LEVEL_OF.put(k, level);
            }
            drop(p.getUUID(), mine, level);
            MINE.put(p.getUUID(), mine);
            WHERE.put(p.getUUID(), level);
        }
        for (UUID gone : new HashSet<>(MINE.keySet())) if (!seen.contains(gone)) drop(gone, Set.of(), WHERE.get(gone));
    }

    /** Takes up the player's lights that aren't wanted any more. */
    private static void drop(UUID player, Set<String> keep, ServerLevel unused) {
        Set<String> was = MINE.get(player);
        if (was == null) return;
        for (String k : was) {
            if (keep.contains(k)) continue;
            boolean someoneElse = false;
            for (var e : MINE.entrySet()) if (!e.getKey().equals(player) && e.getValue().contains(k)) someoneElse = true;
            if (someoneElse) continue;
            LIT.remove(k);
            ServerLevel in = LEVEL_OF.remove(k);
            BlockPos pos = BlockPos.of(Long.parseLong(k.substring(k.lastIndexOf('|') + 1)));
            if (in != null && in.isLoaded(pos) && in.getBlockState(pos).is(HELD_LIGHT)) in.removeBlock(pos, false);
        }
        if (keep.isEmpty()) {
            MINE.remove(player);
            WHERE.remove(player);
        }
    }

    private static final Map<String, ServerLevel> LEVEL_OF = new HashMap<>();

    /** Animations caught in the beam: two seconds of real light and they give up, and fade away. */
    private static void scareAnimations(ServerLevel level, ServerPlayer p, Vec3 eye, Vec3 look, double len) {
        for (AnimationEntity a : level.getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.containing(eye)).inflate(BEAM))) {
            Vec3 to = a.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > BEAM || to.normalize().dot(look) < Math.cos(Math.toRadians(14)) || !p.hasLineOfSight(a)) continue;
            int t = SCARED.merge(a.getUUID(), 1, Integer::sum);
            if (t >= SCARE_TICKS) {
                SCARED.remove(a.getUUID());
                a.fadeAway();
                p.sendOverlayMessage(Component.literal("It flinches from the light, shrieks, and comes apart like old film."));
            }
        }
        if (level.getGameTime() % 100 == 0) SCARED.keySet().removeIf(id -> level.getEntity(id) == null);
        // Smilers can't bear it at all: half a second in the beam and they're gone
        for (net.lal.backrooms.level1.SmilerEntity sm : level.getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, new AABB(BlockPos.containing(eye)).inflate(BEAM))) {
            Vec3 to = sm.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > BEAM || to.normalize().dot(look) < Math.cos(Math.toRadians(16)) || !p.hasLineOfSight(sm)) continue;
            sm.inBeam();
            if (sm.isRemoved()) p.sendOverlayMessage(Component.literal("The beam finds it. The grin goes out like a light, and it's gone."));
        }
    }

    /** Where the lights are and how bright (tests). */
    public static String describe() {
        StringBuilder sb = new StringBuilder();
        for (String k : LIT) {
            ServerLevel l = LEVEL_OF.get(k);
            BlockPos pos = BlockPos.of(Long.parseLong(k.substring(k.lastIndexOf('|') + 1)));
            BlockState st = l == null ? null : l.getBlockState(pos);
            sb.append(pos.toShortString()).append('=').append((int) (st != null && st.is(HELD_LIGHT) ? st.getValue(HeldLightBlock.LEVEL) : -1)).append(' ');
        }
        return sb.toString();
    }

    /** Lights currently kept up (tests). */
    public static int litCount() {
        return LIT.size();
    }

    public static void clear() {
        LIT.clear();
        LEVEL_OF.clear();
        MINE.clear();
        WHERE.clear();
        SCARED.clear();
    }

    public static void init() {}
}
