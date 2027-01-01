package net.lal.backrooms.facility;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;

/** A keycard of level 1 to 5, or (level 0) a blank one. It knows who made it, and the base it's for. */
public class Keycard extends Item {
    public final int level;

    public Keycard(int level, Properties p) { super(p); this.level = level; }

    private static CompoundTag tag(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    /** Whose readers it's for; null if it's blank (or out of the creative tab). */
    public static UUID of(ItemStack s) { return tag(s).read("of", UUIDUtil.CODEC).orElse(null); }
    public static String whose(ItemStack s) { return tag(s).getStringOr("whose", "?"); }
    public static String base(ItemStack s) { return tag(s).getStringOr("base", ""); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        if (level == 0) return;
        if (of(s) == null) { out.accept(Component.translatable("keycard.backrooms.unwritten").withStyle(ChatFormatting.GRAY)); return; }
        if (!base(s).isEmpty()) out.accept(Component.literal(base(s)).withStyle(ChatFormatting.GRAY));
        out.accept(Component.translatable("keycard.backrooms.of", whose(s)).withStyle(ChatFormatting.DARK_GRAY));
    }

    public static ItemStack make(int level, UUID of, String whose, String name, String base) {
        ItemStack s = new ItemStack(Facility.CARDS.get(level));
        CompoundTag t = new CompoundTag();
        t.store("of", UUIDUtil.CODEC, of);
        t.putString("whose", whose);
        t.putString("base", base);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        if (!name.isEmpty()) s.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(x -> x.withItalic(false)));
        return s;
    }

    /** At a programmer: writes the card in their hand. Only blank ones, their own, and ones nobody's written on. */
    static void write(ServerPlayer p, BoxNet.Card w) {
        ItemStack in = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(in.getItem() instanceof Keycard)) { p.sendOverlayMessage(Component.translatable("door.backrooms.card_hold")); return; }
        UUID of = of(in);
        if (of != null && !of.equals(p.getUUID())) { p.sendOverlayMessage(Component.translatable("door.backrooms.card_theirs")); return; }
        int l = Math.clamp(w.level(), 1, Math.clamp(FacilityConfig.get().cardLevels, 1, 5));
        ItemStack out = make(l, p.getUUID(), p.getGameProfile().name(), DoorEntity.clean(w.name()), DoorEntity.clean(w.base()));
        in.shrink(1);
        if (in.isEmpty()) p.setItemInHand(InteractionHand.MAIN_HAND, out); else if (!p.getInventory().add(out)) p.drop(out, false, null);
        Facility.sound(p.level(), Vec3.atCenterOf(w.pos()), "card_written", 1);
        p.sendOverlayMessage(Component.translatable("door.backrooms.card_done", l));
    }
}
