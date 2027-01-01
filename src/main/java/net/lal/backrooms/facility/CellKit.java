package net.lal.backrooms.facility;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * A whole containment cell from a drawing: a room 5 by 5 and 4 high, a window, an airlock of two doors with a keypad on the inner one, a light with its
 * battery, a camera and the control. It takes what it's made of out of your pockets (nothing in creative) and shows its outline while it's in your hand.
 */
public class CellKit extends Item {
    /** Across, up, away; it goes up with the middle of its front wall over the block that's clicked. */
    public static final int W = 7, H = 6, D = 11;

    public CellKit(Item.Properties p) { super(p); }

    /** Where it'd stand: the bottom left corner of its front as you look at it; which way you're looking; whether there's room. */
    public record Spot(BlockPos at, Direction away, boolean room) {
        BlockPos p(int x, int y, int z) { return at.relative(away.getClockWise(), x).above(y).relative(away, z); }
        public AABB box() { return new AABB(p(0, 0, 0)).minmax(new AABB(p(W - 1, H - 1, D - 1))); }
    }

    public static Spot spot(BlockPlaceContext c) {
        Direction f = c.getHorizontalDirection();
        Spot s = new Spot(c.getClickedPos().relative(f.getClockWise(), -W / 2), f, true);
        Level l = c.getLevel();
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < D; z++) {
            BlockPos p = s.p(x, y, z);
            if (l.isOutsideBuildHeight(p.getY()) || !l.getWorldBorder().isWithinBounds(p) || !l.getBlockState(p).canBeReplaced() || c.getPlayer() != null && !c.getPlayer().mayUseItemAt(p, c.getClickedFace(), c.getItemInHand())) return new Spot(s.at, f, false);
        }
        return new Spot(s.at, f, l.getEntities((Entity) null, s.box(), e -> e.isAlive() && e.blocksBuilding && !e.isSpectator()).isEmpty());
    }

    /** What's at a place in it: 0 nothing, 1 wall, 2 window, 3 a door's (see {@link #build}). */
    private static int part(int x, int y, int z) {
        boolean cell = z >= 4;
        int side = cell ? 0 : 1, top = cell ? H - 1 : 4;
        if (x < side || x > W - 1 - side || y > top) return 0;
        if (z == 0 || z == 4) return y >= 1 && y <= 3 && x >= 1 && x <= 4 ? 3 : 1;
        if (x == side || x == W - 1 - side || y == 0 || y == top || z == D - 1) return x == W - 1 && cell && z >= 6 && z <= 8 && (y == 2 || y == 3) ? 2 : 1;
        return 0;
    }

    private static Item it(String n) { return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, n)); }

    /** Everything it takes. */
    public static Map<Item, Integer> needs() {
        Map<Item, Integer> m = new LinkedHashMap<>();
        int walls = 0, glass = 0;
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < D; z++) { int p = part(x, y, z); if (p == 1) walls++; if (p == 2) glass++; }
        m.put(Reinforced.BULKHEAD.asItem(), walls);
        m.put(Reinforced.WINDOW.asItem(), glass);
        m.put(door(), 2);
        for (Block b : new Block[]{Facility.KEYPAD, Facility.CAGED_LIGHT, Facility.BATTERY_BLOCK, Facility.WATCH, Facility.CELL}) m.put(b.asItem(), 1);
        return m;
    }

    private static final DoorKind KIND = new DoorKind(DoorKind.Style.BOLTED, 2, 2);
    private static Item door() { for (Item i : BuiltInRegistries.ITEM) if (i instanceof DoorItem d && d.kind.equals(KIND)) return i; throw new IllegalStateException(); }

    @Override
    public InteractionResult useOn(UseOnContext u) {
        BlockPlaceContext c = new BlockPlaceContext(u);
        if (!(c.getPlayer() instanceof Player by)) return InteractionResult.FAIL;
        Spot s = spot(c);
        if (!(c.getLevel() instanceof ServerLevel L)) return s.room ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        if (!s.room) { by.sendOverlayMessage(Component.translatable("cell.backrooms.no_room", W, D, H)); return InteractionResult.FAIL; }
        if (!by.isCreative()) {
            MutableComponent lack = null;
            for (var e : needs().entrySet()) {
                int n = e.getValue() - by.getInventory().countItem(e.getKey());
                if (n > 0) { Component t = Component.literal(n + " ").append(new ItemStack(e.getKey()).getHoverName()); lack = lack == null ? Component.empty().append(t) : lack.append(", ").append(t); }
            }
            if (lack != null) { by.sendSystemMessage(Component.translatable("cell.backrooms.lack", lack)); return InteractionResult.FAIL; }
            for (var e : needs().entrySet()) take(by, e.getKey(), e.getValue());
        }
        build(L, s, by);
        c.getItemInHand().consume(1, by);
        by.sendOverlayMessage(Component.translatable("cell.backrooms.built"));
        return InteractionResult.SUCCESS;
    }

    private static void take(Player by, Item what, int n) {
        var v = by.getInventory();
        for (int i = 0; i < v.getContainerSize() && n > 0; i++) if (v.getItem(i).is(what)) { int k = Math.min(n, v.getItem(i).getCount()); v.getItem(i).shrink(k); n -= k; }
        v.setChanged();
    }

    public static CellEntity build(ServerLevel L, Spot s, Player by) {
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < D; z++) {
            int p = part(x, y, z);
            if (p == 1) L.setBlock(s.p(x, y, z), Reinforced.BULKHEAD.defaultBlockState(), 3);
        }
        for (int z = 6; z <= 8; z++) for (int y = 2; y <= 3; y++) L.setBlock(s.p(W - 1, y, z), Block.updateFromNeighbourShapes(Reinforced.WINDOW.defaultBlockState(), L, s.p(W - 1, y, z)), 3);
        Direction to = s.away.getOpposite(), right = s.away.getClockWise();
        DoorEntity[] d = new DoorEntity[2];
        for (int i = 0; i < 2; i++) {
            d[i] = DoorItem.put(L, s.p(2, 1, i * 4), to, KIND, ItemStack.EMPTY);
            d[i].gather(by);
        }
        Opener.airlock(d[0], d[1]);
        // the keypad's by the inner door, on the airlock's side wall; the rest's in the cell
        put(L, s.p(4, 2, 3), Facility.KEYPAD.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, right.getOpposite()));
        if (L.getBlockEntity(s.p(4, 2, 3)) instanceof KeypadEntity k) { k.up(by); k.join(d[1], by); }
        put(L, s.p(4, 1, 1), Facility.BATTERY_BLOCK.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, right.getOpposite()));
        put(L, s.p(3, 4, 7), Facility.CAGED_LIGHT.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        put(L, s.p(1, 4, 9), Facility.WATCH.defaultBlockState().setValue(BlockStateProperties.FACING, to));
        put(L, s.p(1, 2, 6), Facility.CELL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, right));
        if (L.getBlockEntity(s.p(4, 1, 1)) instanceof BatteryEntity b && L.getBlockEntity(s.p(3, 4, 7)) instanceof LampEntity l) b.take(l, true);
        L.playSound(null, s.p(3, 1, 0), net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, .7f);
        return (CellEntity) L.getBlockEntity(s.p(1, 2, 6));
    }

    private static void put(Level l, BlockPos p, BlockState s) { l.setBlock(p, s, 3); }
}
