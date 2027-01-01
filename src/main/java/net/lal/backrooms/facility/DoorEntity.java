package net.lal.backrooms.facility;

import java.util.List;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** An industrial door's mind, in the cell at the bottom left of its opening. The server decides; clients are told each time it changes its mind, and work out the movement themselves. */
public class DoorEntity extends Opener {
    private DoorKind kind = DoorKind.of("bolted_2x2");
    private boolean lift, opened;
    private String line1 = "", line2 = "";
    public DoorEntity(BlockPos p, BlockState s) { super(Facility.DOOR_TYPE, p, s); }

    public DoorKind kind() { return kind; }
    public boolean lift() { return lift; }
    public String[] words() { return new String[]{line1, line2}; }
    public Direction facing() { return getBlockState().getValue(DoorBlock.FACING); }

    /** The middle of the opening. */
    public Vec3 middle() {
        Direction r = DoorBlock.right(facing());
        double o = (kind.w() - 1) / 2.0;
        return new Vec3(worldPosition.getX() + .5 + r.getStepX() * o, worldPosition.getY() + kind.h() / 2.0, worldPosition.getZ() + .5 + r.getStepZ() * o);
    }

    /** A new one, as its item says. */
    void begin(DoorKind k, ItemStack from) {
        kind = k;
        CompoundTag t = from.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        line1 = t.getStringOr("line1", k.style().words[0]);
        line2 = t.getStringOr("line2", k.style().words[1]);
        lift = k.canLift() && t.getBooleanOr("lift", false);
        tell();
    }

    ItemStack asItem() {
        ItemStack st = new ItemStack(Facility.door(kind));
        if (!line1.equals(kind.style().words[0]) || !line2.equals(kind.style().words[1]) || lift) {
            CompoundTag t = new CompoundTag();
            t.putString("line1", line1);
            t.putString("line2", line2);
            if (lift) t.putBoolean("lift", true);
            st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        }
        return st;
    }

    /** What's stencilled on it, and (until it's first been opened) whether it goes up instead of aside. */
    public void write(String a, String b, boolean up) {
        line1 = clean(a);
        line2 = clean(b);
        if (!opened) lift = up && kind.canLift();
        tell();
    }

    static String clean(String s) {
        String t = s.replaceAll("[\\p{Cntrl}§]", "").strip();
        return t.length() > 20 ? t.substring(0, 20) : t;
    }

    public boolean mayWrite(Player p) { return owner() == null || mine(p); }

    void used(Player by, BlockHitResult hit) {
        if (by.isShiftKeyDown() && by.getMainHandItem().isEmpty() && mayWrite(by) && by instanceof net.minecraft.server.level.ServerPlayer p) {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new BoxNet.Write(worldPosition, line1, line2, lift, kind.canLift() && !opened));
            return;
        }
        from(front(by.position()), by, By.HAND);
    }

    /** A facility door comes with its panel, on the wall to its right (or left) in front, if there's a wall there. It goes when the door does. */
    void ownPanel() {
        if (kind.style() != DoorKind.Style.FACILITY) return;
        for (int u : new int[]{kind.w() + 2, -1}) {
            BlockPos p = DoorBlock.cell(worldPosition, facing(), u, 1).relative(facing());
            if (!level.getBlockState(p).canBeReplaced() || !BoxBlock.wall(level, p, facing())) continue;
            level.setBlock(p, Facility.PANEL.defaultBlockState().setValue(BoxBlock.FACING, facing()), Block.UPDATE_ALL);
            if (level.getBlockEntity(p) instanceof BoxEntity b) { b.give(); b.join(this, null); }
            return;
        }
    }

    // ---- moving ----------------------------------------------------------------------------------------------------------------------

    public int ticks() { return DoorConfig.get().ticks(kind); }

    @Override
    protected void did(DoorMotion.Did did) {
        if (level instanceof ServerLevel && did == DoorMotion.Did.CRACK) swing(true);
        if (level instanceof ServerLevel && did == DoorMotion.Did.SLAM) swing(false);
        DoorFx.did(this, did);
        if (level instanceof ServerLevel) DoorSounds.did(level, middle(), worldPosition, kind, did);
        if (level instanceof ServerLevel && did == DoorMotion.Did.SLAM && DoorSounds.worn(worldPosition)) loose = 5;
    }

    /** Ticks until what's loose on it has its say, after a slam. */
    private int loose;

    @Override
    void tick() {
        super.tick();
        if (loose > 0 && --loose == 0) Facility.sound(level, middle(), "loose", DoorConfig.get().volume(kind));
    }

    @Override
    protected void between(double b0, double b1, double a0, double a1) { DoorSounds.between(level, middle(), worldPosition, kind, lift, b0, b1, a0, a1); }

    @Override
    public String loop() { return (lift ? "lift_" : "slide_") + kind.id(); }

    @Override
    public double loud() { return DoorConfig.get().volume(kind); }

    @Override
    public List<BlockPos> cells() { return DoorBlock.cells(worldPosition, facing(), kind); }

    @Override
    protected void opened() { opened = true; }

    /** Tells every cell of the opening whether there's a way through. */
    private void swing(boolean open) {
        for (int v = 0; v < kind.h(); v++) for (int u = 1; u <= kind.w(); u++) {
            BlockPos q = DoorBlock.cell(worldPosition, facing(), u, v);
            BlockState s = level.getBlockState(q);
            if (s.getBlock() instanceof DoorBlock) level.setBlock(q, s.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** What its leaves fill of the world, this far open. */
    @Override
    public List<AABB> leaves(double at) {
        Direction f = facing();
        return kind.covered(lift, at).stream().map(r -> {
            double[] a = DoorBlock.turn(r[0], kind.style().z0, f), b = DoorBlock.turn(r[2], kind.style().z1, f);
            return new AABB(a[0], r[1], a[1], b[0], r[3], b[1]).move(worldPosition);
        }).toList();
    }

    // ---- kept and told -----------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putString("kind", kind.id());
        o.putString("line1", line1);
        o.putString("line2", line2);
        o.putBoolean("lift", lift);
        o.putBoolean("opened", opened);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        kind = DoorKind.of(i.getStringOr("kind", "bolted_2x2"));
        line1 = i.getStringOr("line1", "");
        line2 = i.getStringOr("line2", "");
        lift = i.getBooleanOr("lift", false);
        opened = i.getBooleanOr("opened", false);
    }
}
