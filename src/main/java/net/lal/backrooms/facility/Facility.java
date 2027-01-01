package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Reinforced blocks, industrial doors and what goes with them (docs/plans/reinforced-blocks-and-doors.md). Textures, models and data: tools/make_facility.py. */
public final class Facility {
    private Facility() {}

    /** Everything here, in the creative tab's order. */
    public static final List<Item> ITEMS = new ArrayList<>();

    public static final Item STEEL_INGOT = item("steel_ingot", p -> new Item(p) {
        @Override
        public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {               // it puts dents and scorching right
            if (!Wear.shows(c.getLevel().getBlockState(c.getClickedPos())) || !(c.getLevel() instanceof ServerLevel L)) return net.minecraft.world.InteractionResult.PASS;
            if (!Wear.mend(L, c.getClickedPos())) return net.minecraft.world.InteractionResult.PASS;
            if (c.getPlayer() == null || !c.getPlayer().isCreative()) c.getItemInHand().shrink(1);
            sound(L, c.getClickLocation(), "mend", 1);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    });
    public static final Item REBAR = item("rebar", Item::new);
    public static final Item WIRE_MESH = item("wire_mesh", Item::new);
    /** What the doors are built up out of: four plates on ribs. */
    public static final Item SECTION = item("door_section", Item::new);

    public static final Block DOOR = bare("industrial_door", DoorBlock::new, solid(MapColor.METAL).strength(100, 3600000).noOcclusion().dynamicShape().noLootTable());
    public static final BlockEntityType<DoorEntity> DOOR_TYPE = type("industrial_door", DoorEntity::new, DOOR);
    private static final Map<DoorKind, DoorItem> DOORS = new LinkedHashMap<>();
    static { for (DoorKind k : DoorKind.ALL) DOORS.put(k, (DoorItem) item("door_" + k.id(), new Item.Properties().stacksTo(16), p -> new DoorItem(k, p))); }

    public static DoorItem door(DoorKind k) { return DOORS.get(k); }

    // ---- on the walls by them
    public static final BoxBlock PANEL = box("door_panel_box", BoxBlock.Kind.PANEL, 6, 9, 3);
    public static final BoxBlock KEYPAD = box("door_keypad", BoxBlock.Kind.KEYPAD, 8, 12, 3);
    public static final BoxBlock STATUS = box("airlock_light", BoxBlock.Kind.STATUS, 10, 4, 3);
    public static final BlockEntityType<BoxEntity> BOX_TYPE = type("door_box", BoxEntity::new, PANEL, STATUS);
    public static final BlockEntityType<KeypadEntity> KEYPAD_TYPE = type("door_keypad", KeypadEntity::new, KEYPAD);
    public static final BoxBlock READER = box("door_reader", BoxBlock.Kind.READER, 6, 9, 3);
    public static final BlockEntityType<ReaderEntity> READER_TYPE = type("door_reader", ReaderEntity::new, READER);
    public static final LockdownBlock LOCKDOWN = (LockdownBlock) bare("lockdown_control", LockdownBlock::new, solid(MapColor.COLOR_RED).strength(20, 3600000).noOcclusion().noCollision().noLootTable());
    public static final BlockEntityType<LockdownEntity> LOCKDOWN_TYPE = type("lockdown_control", LockdownEntity::new, LOCKDOWN);
    static { item("lockdown_control", p -> new net.minecraft.world.item.BlockItem(LOCKDOWN, p.useBlockDescriptionPrefix())); }
    public static final Block PROGRAMMER = bare("card_programmer", CardProgrammer::new, solid(MapColor.METAL).strength(4, 12).noOcclusion());
    static { item("card_programmer", p -> new net.minecraft.world.item.BlockItem(PROGRAMMER, p.useBlockDescriptionPrefix())); }
    /** The blank one, then levels 1 to 5. */
    public static final List<Item> CARDS = new ArrayList<>();
    static { for (int i = 0; i <= 5; i++) { int n = i; CARDS.add(item(i == 0 ? "keycard_blank" : "keycard_" + i, new Item.Properties().stacksTo(16), p -> new Keycard(n, p))); } }
    // ---- emergency lights, their battery, signs
    private static Block withItem(String name, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties p) {
        Block b = bare(name, make, p);
        item(name, q -> new net.minecraft.world.item.BlockItem(b, q.useBlockDescriptionPrefix()));
        return b;
    }

    private static Block lamp(String name, LampBlock.Kind k) {
        return withItem(name, p -> new LampBlock(k, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.LANTERN).strength(1.5f, 12).noOcclusion().noCollision().lightLevel(s -> s.getValue(LampBlock.LIT) ? k.light : 0));
    }

    public static final Block RED_BEACON = lamp("red_beacon", LampBlock.Kind.RED_BEACON), AMBER_BEACON = lamp("amber_beacon", LampBlock.Kind.AMBER_BEACON), STRIP_LIGHT = lamp("emergency_strip_light", LampBlock.Kind.STRIP),
            CAGED_LIGHT = lamp("emergency_bulkhead_light", LampBlock.Kind.CAGED), EXIT_SIGN = lamp("facility_exit_sign", LampBlock.Kind.EXIT);
    public static final BlockEntityType<LampEntity> LAMP_TYPE = type("emergency_light", LampEntity::new, RED_BEACON, AMBER_BEACON, STRIP_LIGHT, CAGED_LIGHT, EXIT_SIGN);
    public static final Block BATTERY_BLOCK = withItem("battery_cabinet", BatteryBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops().strength(4, 12));
    public static final BlockEntityType<BatteryEntity> BATTERY_TYPE = type("battery_cabinet", BatteryEntity::new, BATTERY_BLOCK);
    public static final Map<SignBlock.Style, SignBlock> SIGNS = new LinkedHashMap<>();
    static {
        for (SignBlock.Style s : SignBlock.Style.values())
            SIGNS.put(s, (SignBlock) withItem("stencil_sign_" + s.name().toLowerCase(java.util.Locale.ROOT), p -> new SignBlock(s, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(1, 6).noOcclusion().noCollision()));
    }
    public static final BlockEntityType<SignBlock.Entity> SIGN_TYPE = type("stencil_sign", SignBlock.Entity::new, SIGNS.values().toArray(Block[]::new));

    /** The signs that come with words on, for the creative tab. */
    public static List<net.minecraft.world.item.ItemStack> signs() { return SignBlock.READY.stream().map(w -> SIGNS.get(w.style()).with(w.text())).toList(); }

    public static final Block SHUTTER = bare("roller_shutter", ShutterBlock::new, solid(MapColor.METAL).strength(20, 1200).noOcclusion().dynamicShape().noLootTable());
    public static final BlockEntityType<ShutterEntity> SHUTTER_TYPE = type("roller_shutter", ShutterEntity::new, SHUTTER);
    public static final Item SHUTTER_ITEM = item("roller_shutter", ShutterItem::new);
    public static final Block HATCH = withItem("pressure_hatch", HatchBlock::new, solid(MapColor.METAL).strength(50, 3600000).noOcclusion());
    public static final BlockEntityType<HatchEntity> HATCH_TYPE = type("pressure_hatch", HatchEntity::new, HATCH);
    public static final Block DUCT = withItem("ventilation_duct", DuctBlock::new, solid(MapColor.METAL).strength(3, 8).noOcclusion());
    public static final Block GRATE = withItem("ventilation_grate", GrateBlock::new, solid(MapColor.METAL).strength(3, 8).noOcclusion());

    public static final Block WATCH = withItem("facility_camera", WatchBlock::new, solid(MapColor.COLOR_LIGHT_GRAY).strength(3, 12).noOcclusion());
    public static final BlockEntityType<WatchEntity> WATCH_TYPE = type("facility_camera", WatchEntity::new, WATCH);
    public static final Block MONITOR = withItem("facility_monitor", MonitorBlock::new, solid(MapColor.COLOR_BLACK).strength(3, 12).noOcclusion());
    public static final BlockEntityType<MonitorEntity> MONITOR_TYPE = type("facility_monitor", MonitorEntity::new, MONITOR);
    public static final Block TALK = withItem("facility_intercom", TalkBlock::new, solid(MapColor.METAL).strength(3, 12).noOcclusion().lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 3 : 0));
    public static final BlockEntityType<TalkEntity> TALK_TYPE = type("facility_intercom", TalkEntity::new, TALK);

    public static final Block FRAME = bare("frame_panel", FrameBlock::new, solid(MapColor.METAL).strength(-1, 3600000).noOcclusion().dynamicShape().noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    public static final BlockEntityType<FrameEntity> FRAME_TYPE = type("frame_panel", FrameEntity::new, FRAME);
    public static final Block FRAME_CONTROL = withItem("frame_controller", FrameControl::new, solid(MapColor.METAL).strength(50, 1200).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    public static final BlockEntityType<FrameControl.Entity> FRAME_CONTROL_TYPE = type("frame_controller", FrameControl.Entity::new, FRAME_CONTROL);

    // ---- the containment cell
    public static final Block CELL = withItem("cell_controller", CellBlock::new, solid(MapColor.METAL).strength(20, 3600000).noOcclusion().lightLevel(s -> 4));
    public static final BlockEntityType<CellEntity> CELL_TYPE = type("cell_controller", CellEntity::new, CELL);
    public static final Item CELL_KIT = item("cell_kit", new Item.Properties().stacksTo(1), CellKit::new);

    public static final Item LINK_TOOL = item("linking_tool", new Item.Properties().stacksTo(1), LinkTool::new);

    private static BoxBlock box(String name, BoxBlock.Kind k, double w, double h, double d) {
        BoxBlock b = (BoxBlock) bare(name, p -> new BoxBlock(k, w, h, d, p), solid(MapColor.METAL).strength(20, 3600000).noOcclusion().noCollision().noLootTable());
        item(name, p -> new net.minecraft.world.item.BlockItem(b, p.useBlockDescriptionPrefix()));
        return b;
    }

    /** Whether somebody may do what only operators may. */
    static boolean operator(net.minecraft.world.entity.player.Player p) {
        return p instanceof net.minecraft.server.level.ServerPlayer s && s.createCommandSourceStack().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    /** One of the doors' sounds, heard by everybody near. */
    public static void sound(net.minecraft.world.level.Level l, net.minecraft.world.phys.Vec3 at, String name, double volume) { DoorSounds.play(l, at, name, volume, 1); }

    /** A block that has no item of its own. */
    static Block bare(String name, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties p) {
        ResourceKey<Block> k = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.BLOCK, k, make.apply(p.setId(k)));
    }

    static BlockBehaviour.Properties solid(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(DoorSounds.STEEL).requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE).isValidSpawn((s, l, p, t) -> false);
    }

    private static <T extends BlockEntity> BlockEntityType<T> type(String id, BlockEntityType.BlockEntitySupplier<T> make, Block... on) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id), new BlockEntityType<>(make, Set.of(on)));
    }

    static Item item(String name, Function<Item.Properties, Item> make) { return item(name, new Item.Properties(), make); }

    static Item item(String name, Item.Properties p, Function<Item.Properties, Item> make) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        Item i = Registry.register(BuiltInRegistries.ITEM, k, make.apply(p.setId(k)));
        ITEMS.add(i);
        return i;
    }

    public static void init() {
        TalkEntity.init();
        Reinforced.init();
        ReinforcedConfig.get();
        DoorConfig.get();
        FacilityConfig.get();
        Wear.init();
        BoxNet.init();
        DoorCommands.init();
        PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, be) -> !(Opener.at(l, at) instanceof Opener d && !d.mayBreak(p) || be instanceof BoxEntity b && !b.mayBreak(p)));   // (in creative too)
        PlayerBlockBreakEvents.AFTER.register((l, p, at, s, be) -> { if (l instanceof ServerLevel W) Wear.gone(W, at); if (l instanceof ServerLevel L && L.dimension() == net.lal.backrooms.level1.Level1.KEY) Placed.get(L).remove(at); });
    }
}
