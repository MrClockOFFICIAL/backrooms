package net.lal.backrooms.facility;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A stencilled metal sign in one of four liveries. It comes with words, or is written on. */
public class SignBlock extends Block implements EntityBlock {
    public enum Style { YELLOW, RED, GREEN, STEEL }
    /** Ready-made words, a line each side of the bar. */
    public record Words(Style style, String text) {}
    public static final List<Words> READY = List.of(
            w(Style.YELLOW, "BLAST DOOR|KEEP CLEAR"), w(Style.YELLOW, "DANGER|MOVING DOOR"), w(Style.YELLOW, "HARD HAT|AREA"), w(Style.YELLOW, "AIRLOCK|WAIT FOR GREEN"), w(Style.YELLOW, "LOUD PLANT|COVER YOUR EARS"), w(Style.YELLOW, "UNEVEN FLOOR|COUNT YOUR STEPS"),
            w(Style.RED, "NO ENTRY"), w(Style.RED, "CONTAINMENT"), w(Style.RED, "AUTHORISED|PERSONNEL|ONLY"), w(Style.RED, "DO NOT PROP|THIS DOOR OPEN"), w(Style.RED, "IF IT KNOCKS|DO NOT ANSWER"),
            w(Style.GREEN, "EMERGENCY|EXIT"), w(Style.GREEN, "ASSEMBLY|POINT"), w(Style.GREEN, "COUNT HEADS|BEFORE LEAVING"),
            w(Style.STEEL, "LEVEL 3|ACCESS"), w(Style.STEEL, "SECTOR 4"), w(Style.STEEL, "PLANT ROOM"), w(Style.STEEL, "STORES"), w(Style.STEEL, "CAMERAS|IN USE"));

    private static Words w(Style s, String t) { return new Words(s, t); }

    public final Style style;
    private static final VoxelShape S = box(0, 3, 0, 16, 13, 1), N = box(0, 3, 15, 16, 13, 16), E = box(0, 3, 0, 1, 13, 16), W = box(15, 3, 0, 16, 13, 16);

    public SignBlock(Style s, Properties p) { super(p); style = s; registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(BlockStateProperties.HORIZONTAL_FACING)) { case NORTH -> N; case EAST -> E; case WEST -> W; default -> S; }; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        return f.getAxis().isHorizontal() && BoxBlock.wall(c.getLevel(), c.getClickedPos(), f) ? defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f) : null;
    }

    public ItemStack with(String text) {
        ItemStack s = new ItemStack(this);
        if (text.isEmpty()) return s;
        CompoundTag t = new CompoundTag();
        t.putString("words", text);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.ITEM_NAME, Component.translatable("door.backrooms.sign", text.replace('|', ' ')));
        return s;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {
        if (!(l instanceof ServerLevel) || !(l.getBlockEntity(p) instanceof Entity e)) return;
        String t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("words", "");
        if (!t.isEmpty()) e.write(t); else if (by instanceof ServerPlayer q) ServerPlayNetworking.send(q, new BoxNet.Sign(p, ""));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (by instanceof ServerPlayer q && q.mayBuild() && l.getBlockEntity(p) instanceof Entity e) ServerPlayNetworking.send(q, new BoxNet.Sign(p, e.text));
        return InteractionResult.SUCCESS;
    }

    @Override protected List<ItemStack> getDrops(BlockState s, net.minecraft.world.level.storage.loot.LootParams.Builder b) { return List.of(b.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof Entity e ? with(e.text) : new ItemStack(this)); }

    public static class Entity extends BlockEntity {
        String text = "";

        public Entity(BlockPos p, BlockState s) { super(Facility.SIGN_TYPE, p, s); }

        public String[] lines() { return text.isEmpty() ? new String[0] : text.split("\\|", 3); }

        /** Up to three lines, with a | between. */
        void write(String t) {
            String[] a = t.split("\\|", 3);
            StringBuilder b = new StringBuilder();
            for (String x : a) { String c = DoorEntity.clean(x); if (!c.isEmpty()) b.append(b.isEmpty() ? "" : "|").append(c); }
            text = b.toString();
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putString("words", text); }
        @Override protected void loadAdditional(ValueInput i) { super.loadAdditional(i); text = i.getStringOr("words", ""); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
    }
}
