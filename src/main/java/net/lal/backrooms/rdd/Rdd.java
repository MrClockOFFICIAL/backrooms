package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The Reality Displacement Device: everything registered in one place. Three tiers of parts (casing, displacement coils, power
 * regulator, computer interface, reality core, control assembly, generator, insulated cable), the materials they're made of, the
 * research papers that unlock them, the upgrade modules, and the rift. See RddController for how the machine runs.
 */
public final class Rdd {
    private Rdd() {}

    public enum Part { CASING, COIL, REGULATOR, COMPUTER, CORE, CONTROL, GENERATOR, CABLE }

    /** What the client does when asked (set by the client entrypoint): read a document, show the machine's screen. */
    public interface Client {
        void openDocument(int doc, boolean terminal);

        void status(CompoundTag data);
    }

    public static Client client;

    // ---------------------------------------------------------------- registration helpers

    static Item.Properties lore(Item.Properties p, String id) {
        return p.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.backrooms." + id + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))));
    }

    static Item item(String id, Function<Item.Properties, Item> make, Item.Properties p) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(lore(p, id).setId(key)));
    }

    static Block block(String id, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties props, Rarity rarity) {
        Identifier rid = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id);
        ResourceKey<Block> bkey = ResourceKey.create(Registries.BLOCK, rid);
        Block b = Registry.register(BuiltInRegistries.BLOCK, bkey, make.apply(props.setId(bkey)));
        ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, rid);
        Registry.register(BuiltInRegistries.ITEM, ikey, new BlockItem(b, lore(new Item.Properties(), "rdd_part_" + id.substring(4)).rarity(rarity).setId(ikey).useBlockDescriptionPrefix()));
        return b;
    }

    static BlockBehaviour.Properties metal(int tier) {
        MapColor[] c = {MapColor.COLOR_ORANGE, MapColor.COLOR_GRAY, MapColor.SNOW};
        return BlockBehaviour.Properties.of().mapColor(c[tier - 1]).sound(tier == 1 ? SoundType.COPPER : SoundType.METAL).strength(3.5f + tier, 6f)
                .requiresCorrectToolForDrops();
    }

    // ---------------------------------------------------------------- parts, by tier (index tier-1)

    public static final Block[] CASING = new Block[3], COIL = new Block[3], REGULATOR = new Block[3], COMPUTER = new Block[3], CORE = new Block[3],
            CONTROL = new Block[3], GENERATOR_BLOCK = new Block[3], CABLE = new Block[3];
    static {
        Rarity[] rar = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE};
        for (int i = 0; i < 3; i++) {
            final int t = i + 1;
            Rarity r = rar[i];
            CASING[i] = block("rdd_casing_" + t, p -> new RddBlocks.Casing(p, t), metal(t), r);
            COIL[i] = block("rdd_coil_" + t, p -> t == 1 ? new RddBlocks.Worn(p, Part.COIL, t) : new RddBlocks.Piece(p, Part.COIL, t), metal(t).noOcclusion().lightLevel(s -> 3), r);
            REGULATOR[i] = block("rdd_regulator_" + t, p -> t == 1 ? new RddBlocks.Worn(p, Part.REGULATOR, t) : new RddBlocks.Piece(p, Part.REGULATOR, t), metal(t).noOcclusion(), r);
            COMPUTER[i] = block("rdd_computer_" + t, p -> new RddBlocks.Computer(p, t), metal(t).noOcclusion().lightLevel(s -> 7), r);
            CORE[i] = block("rdd_core_" + t, p -> t == 1 ? new RddBlocks.Worn(p, Part.CORE, t) : new RddBlocks.Piece(p, Part.CORE, t), metal(t).noOcclusion().lightLevel(s -> 6 + 3 * t), r);
            CONTROL[i] = block("rdd_control_" + t, p -> new RddBlocks.Piece(p, Part.CONTROL, t), metal(t).noOcclusion().lightLevel(s -> 4), r);
            GENERATOR_BLOCK[i] = block("rdd_generator_" + t, p -> new RddBlocks.Generator(p, t),
                    metal(t).noOcclusion().lightLevel(s -> s.getValue(RddBlocks.Generator.LIT) ? 12 : 0), r);
            CABLE[i] = block("rdd_cable_" + t, p -> new RddBlocks.Cable(p, t), metal(t).strength(1f).noOcclusion(), r);
        }
    }

    public static Block partBlock(Part part, int tier) {
        return (switch (part) {
            case CASING -> CASING;
            case COIL -> COIL;
            case REGULATOR -> REGULATOR;
            case COMPUTER -> COMPUTER;
            case CORE -> CORE;
            case CONTROL -> CONTROL;
            case GENERATOR -> GENERATOR_BLOCK;
            case CABLE -> CABLE;
        })[tier - 1];
    }

    /** Debug blocks, one per tier (creative only): right-click builds a whole working device of that tier beside it. */
    public static final Block[] DEBUG = new Block[3];
    static {
        for (int i = 0; i < 3; i++) {
            final int t = i + 1;
            DEBUG[i] = BackroomsMod.register("rdd_debug_" + t, p -> new RddDebugBlock(p, t),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.METAL).strength(2f, 6f));
        }
    }

    public static final Block RIFT = BackroomsMod.register("rdd_rift", RddBlocks.Rift::new,
            BackroomsMod.indestructible(MapColor.COLOR_YELLOW, SoundType.AMETHYST).noCollision().noOcclusion().lightLevel(s -> 11).replaceable());

    // ---------------------------------------------------------------- materials

    public static final Item REINFORCED_ALLOY = item("reinforced_alloy", Item::new, new Item.Properties());
    public static final Item CIRCUIT_BOARD = item("circuit_board", Item::new, new Item.Properties());
    public static final Item RUBBER = item("rubber", Item::new, new Item.Properties());
    public static final Item ADVANCED_CIRCUIT = item("advanced_circuit", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item ANOMALOUS_ALLOY = item("anomalous_alloy", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item REALITY_FRAGMENT = item("reality_fragment", Item::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    // ---------------------------------------------------------------- research papers

    public static final DataComponentType<Integer> DOCUMENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "document"),
            DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** A paper you can read (right-click). */
    public static class Paper extends Item {
        final int fixed;

        public Paper(Item.Properties p, int fixed) {
            super(p);
            this.fixed = fixed;
        }

        public int doc(ItemStack s) {
            return fixed >= 0 ? fixed : s.getOrDefault(DOCUMENT, 3);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide() && client != null) client.openDocument(RddDocs.clamp(doc(player.getItemInHand(hand))), false);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) Papers.opened(sp, RddDocs.clamp(doc(player.getItemInHand(hand))));
            return InteractionResult.SUCCESS;
        }

        @Override
        public Component getName(ItemStack s) {
            if (fixed >= 0) return super.getName(s);
            return Component.literal(RddDocs.get(doc(s)).title());
        }
    }

    public static final Item DOCUMENT_ITEM = item("rdd_document", p -> new Paper(p, -1), new Item.Properties().stacksTo(1));
    /** The RDD build guide: blueprints of every tier and how to put one together. */
    public static final Item GUIDE = item("rdd_guide", p -> new Paper(p, RddDocs.GUIDE), new Item.Properties().stacksTo(1));
    public static final Item[] SCHEMATICS = new Item[3];
    static {
        Rarity[] rar = {Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC};
        for (int i = 0; i < 3; i++) {
            int t = i;
            SCHEMATICS[i] = item("rdd_schematic_" + (i + 1), p -> new Paper(p, t), new Item.Properties().stacksTo(1).rarity(rar[i]));
        }
    }

    public static ItemStack document(int doc) {
        ItemStack s = new ItemStack(DOCUMENT_ITEM);
        s.set(DOCUMENT, doc);
        return s;
    }

    public static int schematicTier(ItemStack s) {
        for (int i = 0; i < 3; i++) if (s.is(SCHEMATICS[i])) return i + 1;
        return 0;
    }

    // ---------------------------------------------------------------- upgrade modules

    public enum ModuleKind { SPEED, DURATION, EFFICIENCY, RELIABILITY }

    /** An experimental upgrade, fitted into a machine's computer (two at most). */
    public static class Module extends Item {
        public final ModuleKind kind;

        public Module(Item.Properties p, ModuleKind kind) {
            super(p);
            this.kind = kind;
        }
    }

    public static final Item[] MODULES = new Item[ModuleKind.values().length];
    static {
        for (ModuleKind k : ModuleKind.values())
            MODULES[k.ordinal()] = item("rdd_module_" + k.name().toLowerCase(java.util.Locale.ROOT), p -> new Module(p, k), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    // ---------------------------------------------------------------- block entities

    public static final BlockEntityType<RddController> CONTROLLER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_controller"), new BlockEntityType<>(RddController::new, Set.of(COMPUTER)));
    public static final BlockEntityType<RddGenerator> GENERATOR = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_generator"), new BlockEntityType<>(RddGenerator::new, Set.of(GENERATOR_BLOCK)));

    /** Which tier a crafted item belongs to (for the research lock), or 0. */
    public static int tierOf(Item item) {
        if (item instanceof BlockItem gi && gi.getBlock() instanceof net.lal.backrooms.gate.GateBlocks.Piece g) return g.tier == 1 ? 0 : g.tier;       // (the first tier's never locked)
        if (item instanceof BlockItem bi && bi.getBlock() instanceof RddBlocks.PartOf p) return p.tier();
        if (item instanceof BlockItem bi && (bi.getBlock() instanceof RddInstall.Wire || bi.getBlock() == RddInstall.TOWER || bi.getBlock() == RddInstall.RING_FRAME
                || bi.getBlock() == RddInstall.MONITOR || bi.getBlock() == RddInstall.KEYBOARD)) return 1;      // the installation: rudimentary research
        if (item == ADVANCED_CIRCUIT || item == ANOMALOUS_ALLOY) return 3;
        if (item == REINFORCED_ALLOY || item == CIRCUIT_BOARD || item == RUBBER || item instanceof Module) return 2;
        return 0;
    }

    public static List<ItemStack> creativeItems() {
        List<ItemStack> out = new ArrayList<>();
        for (Item i : new Item[]{REINFORCED_ALLOY, CIRCUIT_BOARD, RUBBER, ADVANCED_CIRCUIT, ANOMALOUS_ALLOY, REALITY_FRAGMENT}) out.add(new ItemStack(i));
        for (int t = 1; t <= 3; t++) for (var k : net.lal.backrooms.gate.GateBlocks.Kind.values()) out.add(new ItemStack(net.lal.backrooms.gate.GateBlocks.of(k, t)));
        for (Item s : SCHEMATICS) out.add(new ItemStack(s));
        out.add(new ItemStack(GUIDE));
        for (int d = 3; d < RddDocs.ALL.size(); d++) if (d != RddDocs.GUIDE) out.add(document(d));
        for (Block b : new Block[]{RddResearch.RESEARCH_COMPUTER, RddResearch.LAB_BENCH, RddResearch.TERMINAL, RddResearch.CONTAINMENT}) out.add(new ItemStack(b));
        for (Block b : RddLab.ALL) out.add(new ItemStack(b));
        return out;
    }

    // ---------------------------------------------------------------- network

    /** Server to client: the machine's state (and whether to open its screen). */
    public record Status(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Status::data, Status::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client to server: a button on the machine's screen (0 activate, 1 emergency shutdown, 2 still looking, 3 closed). */
    public record Action(BlockPos pos, int action) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Action::pos, ByteBufCodecs.VAR_INT, Action::action, Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void init() {
        RddResearch.init();
        Papers.init();
        RddSounds.init();
        RddLab.init();
        RddInstall.init();
        PayloadTypeRegistry.clientboundPlay().register(Status.TYPE, Status.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (a, ctx) -> {
            var p = ctx.player();
            if (!(p.level() instanceof ServerLevel s) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a.pos())) > 100) return;
            if (a.action() == 3) RddController.Desk.closed(p);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            RddResearch.tick(server);
            RddController.Desk.tick(server);
        });
    }

    public static void clear() {
        RddResearch.clear();
        net.lal.backrooms.facility.CellEntity.forget();
        RddController.Desk.clear();
    }

    /** A piece of the machine before this one: still in old worlds, no longer made or handed out. */
    public static boolean retired(Block b) {
        return b instanceof RddBlocks.PartOf && b != GENERATOR_BLOCK[0] && !(b instanceof net.lal.backrooms.clock.TownGenerator) || b instanceof RddInstall.Wire || b instanceof RddInstall.Tower || b == RddInstall.RING_FRAME || b == RIFT;
    }
}
