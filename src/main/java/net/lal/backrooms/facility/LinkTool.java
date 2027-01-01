package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Joins things: a panel, a keypad, a reader or a status light to a door; two doors into an airlock; doors and beacons to a lockdown control; cameras to a monitor. Use it on the one, then on the other. */
public class LinkTool extends Item {
    public static final int REACH = 48;

    public LinkTool(Properties p) { super(p); }

    private static net.minecraft.world.level.block.entity.BlockEntity thing(Level l, BlockPos p) {
        Opener o = Opener.at(l, p);
        return o != null ? o : l.getBlockEntity(p) instanceof Links ? l.getBlockEntity(p) : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Level l = c.getLevel();
        Player by = c.getPlayer();
        var b = thing(l, c.getClickedPos());
        if (by == null || b == null) return InteractionResult.PASS;
        if (l.isClientSide()) return InteractionResult.SUCCESS;
        CompoundTag t = c.getItemInHand().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        BlockPos from = t.read("from", BlockPos.CODEC).orElse(null);
        var a = from == null || by.isShiftKeyDown() || !t.getStringOr("in", "").equals(l.dimension().identifier().toString()) || !l.isLoaded(from) ? null : thing(l, from);
        if (a == null || a == b) {
            if (b instanceof BoxEntity x && !x.mayBreak(by) || b instanceof Opener o && !o.mayBreak(by)) return say(by, "not_yours");
            t = new CompoundTag();
            t.store("from", BlockPos.CODEC, b.getBlockPos());
            t.putString("in", l.dimension().identifier().toString());
            c.getItemInHand().set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            Facility.sound(l, Vec3.atCenterOf(c.getClickedPos()), "panel_press", 1);
            return say(by, "link_from");
        }
        if (!from.closerThan(c.getClickedPos(), REACH)) return say(by, "link_far");
        String said = ((Links) a).link(b, by);
        if (said == null) said = ((Links) b).link(a, by);
        if (said == null) said = "link_no";
        if (!((Links) a).many()) c.getItemInHand().remove(DataComponents.CUSTOM_DATA);
        Facility.sound(l, Vec3.atCenterOf(c.getClickedPos()), "panel_unlock", 1);
        return say(by, said);
    }

    @Override
    public InteractionResult use(Level l, Player by, net.minecraft.world.InteractionHand h) {
        if (!by.isShiftKeyDown() || !by.getItemInHand(h).has(DataComponents.CUSTOM_DATA)) return InteractionResult.PASS;
        by.getItemInHand(h).remove(DataComponents.CUSTOM_DATA);
        if (!l.isClientSide()) say(by, "link_clear");
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult say(Player by, String s) {
        by.sendOverlayMessage(Component.translatable("door.backrooms." + s));
        return InteractionResult.SUCCESS;
    }
}
