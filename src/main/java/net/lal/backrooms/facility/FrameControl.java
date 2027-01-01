package net.lal.backrooms.facility;

import java.util.Locale;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The control for a door of your own size: one block of a frame of anomalous-proof blocks round an opening from 5 by 5 to 16 by 12. It finds the frame when
 * it's used, takes a steel plate for each block of the opening, and fills it with panels. Use: opens and shuts. Sneaking: the next way of opening. A dye,
 * or an iron ingot for plain bolted steel, changes the style, as at a smithing table for the smaller doors.
 */
public class FrameControl extends Block implements EntityBlock {
    /** What the panels are made of. */
    static final Supplier<Item> PANEL = () -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "steel_plate"));
    public static final int LEAST = 5;

    public FrameControl(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }

    static boolean ring(Level l, BlockPos p) { BlockState s = l.getBlockState(p); return s.is(Tough.PROOF) && !(s.getBlock() instanceof Tough.Shuts); }
    private static boolean room(Level l, BlockPos p) { BlockState s = l.getBlockState(p); return s.canBeReplaced() || s.getBlock() instanceof FrameBlock; }

    /** An opening this one's in the frame of: its bottom left cell, how wide and how high. */
    public record Opening(BlockPos at, int w, int h) {}

    /** Looks for it on each side. A string: what's the matter with the nearest thing to one. */
    public static Object find(Level l, BlockPos p, Direction f) {
        Direction r = DoorBlock.right(f);
        int W = Math.clamp(FacilityConfig.get().frameWidth, LEAST, 16), H = Math.clamp(FacilityConfig.get().frameHeight, LEAST, 12);
        String why = "frame_none";
        for (Direction d : new Direction[]{Direction.DOWN, Direction.UP, r, r.getOpposite()}) {
            BlockPos q = p.relative(d);
            if (!room(l, q)) continue;
            int n = 0;
            while (n <= 16 && room(l, q.below())) { q = q.below(); n++; }
            int k = 0;
            while (k <= 16 && room(l, q.relative(r, -1))) { q = q.relative(r, -1); k++; }
            if (n > 16 || k > 16) continue;
            int w = 1, h = 1;
            while (w <= 17 && room(l, q.relative(r, w))) w++;
            while (h <= 17 && room(l, q.above(h))) h++;
            if (w > W || h > H) { why = "frame_big"; continue; }
            if (w < LEAST || h < LEAST) { if (w * h > 1) why = "frame_small"; continue; }
            boolean good = true;
            for (int v = 0; v < h && good; v++) for (int u = 0; u < w; u++) good &= room(l, q.relative(r, u).above(v));
            for (int u = 0; u < w; u++) good &= ring(l, q.relative(r, u).below()) && ring(l, q.relative(r, u).above(h));
            for (int v = 0; v < h; v++) good &= ring(l, q.relative(r, -1).above(v)) && ring(l, q.relative(r, w).above(v));
            if (good) return new Opening(q, w, h);
            why = "frame_gap";
        }
        return why;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand hand, BlockHitResult hit) {
        net.minecraft.world.item.DyeColor dye = st.get(net.minecraft.core.component.DataComponents.DYE);
        DoorKind.Style to = st.is(Items.IRON_INGOT) ? DoorKind.Style.BOLTED : dye == null ? null : switch (dye) { case BLACK -> DoorKind.Style.BLAST; case RED -> DoorKind.Style.BULKHEAD; case BROWN -> DoorKind.Style.CHEVRON; case GRAY -> DoorKind.Style.FACILITY; default -> null; };
        if (to == null && !st.is(PANEL.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof Entity e) {
            if (to != null) {
                if (e.style != to) { e.style = to; e.told(); st.consume(1, by); }
                by.sendOverlayMessage(Component.translatable("door.backrooms.frame_style", Component.translatable("door.backrooms.style_" + to.name().toLowerCase(Locale.ROOT))));
            } else e.fill(by, st);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof Entity e) {
            FrameEntity d = e.door();
            if (by.isShiftKeyDown()) {
                if (d != null && !d.sealed()) by.sendOverlayMessage(Component.translatable("door.backrooms.frame_shut"));
                else {
                    e.way = FrameEntity.Way.values()[(e.way.ordinal() + 1) % FrameEntity.Way.values().length];
                    e.told();
                    by.sendOverlayMessage(Component.translatable("door.backrooms.frame_way", Component.translatable("door.backrooms.way_" + e.way.name().toLowerCase(Locale.ROOT))));
                }
            } else if (d != null) d.from(d.front(by.position()), by, Opener.By.PANEL);
            else e.fill(by, ItemStack.EMPTY);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof Entity e && e.door() instanceof FrameEntity d) d.power(); }

    public static class Entity extends BlockEntity {
        FrameEntity.Way way = FrameEntity.Way.SIDEWAYS;
        DoorKind.Style style = DoorKind.Style.BOLTED;
        int plates;
        private BlockPos at;

        public Entity(BlockPos p, BlockState s) { super(Facility.FRAME_CONTROL_TYPE, p, s); }

        public FrameEntity door() { return at != null && level != null && level.isLoaded(worldPosition.offset(at)) && level.getBlockEntity(worldPosition.offset(at)) instanceof FrameEntity e && e.control().equals(worldPosition) ? e : null; }
        public int plates() { return plates; }

        /** Which way it's to open, and in what style. */
        public void look(FrameEntity.Way w, DoorKind.Style s) { way = w; style = s; told(); }

        void told() { setChanged(); if (door() instanceof FrameEntity d) d.look(way, style); }

        /** Takes plates, and hangs the panels once there are enough. */
        void fill(Player by, ItemStack st) {
            if (door() != null) return;
            Direction f = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            Object o = find(level, worldPosition, f);
            if (!(o instanceof Opening q)) { by.sendOverlayMessage(Component.translatable("door.backrooms." + o, LEAST, FacilityConfig.get().frameWidth, FacilityConfig.get().frameHeight)); return; }
            int need = q.w * q.h;
            if (by.isCreative() && !st.isEmpty()) plates = need;
            else { int n = Math.min(st.getCount(), Math.max(0, need - plates)); plates += n; st.shrink(n); }
            setChanged();
            if (plates < need) { by.sendOverlayMessage(Component.translatable("door.backrooms.frame_plates", q.w, q.h, need - plates)); return; }
            if (!level.getEntities((net.minecraft.world.entity.Entity) null, net.minecraft.world.phys.AABB.encapsulatingFullBlocks(q.at, FrameBlock.cell(q.at, f, q.w - 1, q.h - 1)), e -> e.isAlive() && !e.isSpectator() && e.isPickable()).isEmpty()) { by.sendOverlayMessage(Component.translatable("door.backrooms.frame_clear")); return; }
            hang(q, f);
            by.sendOverlayMessage(Component.translatable("door.backrooms.frame_done"));
        }

        /** Hangs the panels, shut. */
        public FrameEntity hang(Opening q, Direction f) {
            for (int v = 0; v < q.h; v++) for (int u = 0; u < q.w; u++) level.setBlock(FrameBlock.cell(q.at, f, u, v), Facility.FRAME.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f).setValue(FrameBlock.U, u).setValue(FrameBlock.V, v), 2 | 16);
            FrameEntity e = (FrameEntity) level.getBlockEntity(q.at);
            e.begin(q.w, q.h, way, style, worldPosition, plates);
            plates = 0;
            at = q.at.subtract(worldPosition);
            setChanged();
            e.power();
            Facility.sound(level, e.middle(), "frame_slam", 1);
            return e;
        }

        @Override
        public void preRemoveSideEffects(BlockPos p, BlockState s) {
            super.preRemoveSideEffects(p, s);
            if (level instanceof ServerLevel L) {
                for (; plates > 0; plates -= 64) Block.popResource(L, p, new ItemStack(PANEL.get(), Math.min(64, plates)));
                if (door() instanceof FrameEntity d) d.down();
            }
        }

        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putString("way", way.name()); o.putString("style", style.name()); o.putInt("plates", plates); if (at != null) o.store("at", BlockPos.CODEC, at); }

        @Override
        protected void loadAdditional(ValueInput i) {
            super.loadAdditional(i);
            try { way = FrameEntity.Way.valueOf(i.getStringOr("way", "SIDEWAYS")); style = DoorKind.Style.valueOf(i.getStringOr("style", "BOLTED")); } catch (IllegalArgumentException e) { way = FrameEntity.Way.SIDEWAYS; }
            plates = i.getIntOr("plates", 0);
            at = i.read("at", BlockPos.CODEC).orElse(null);
        }
    }
}
