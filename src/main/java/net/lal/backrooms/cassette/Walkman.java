package net.lal.backrooms.cassette;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * A portable cassette player. With a cassette in your other hand, use it to put the tape in; use it to play or stop; sneak and use
 * it to take the tape out. A Walkman is for your headphones only; a boombox, carried, plays out loud to everyone round you.
 */
public class Walkman extends Item {
    /** A boombox: everyone near hears it, not just you. */
    final boolean loud;

    public Walkman(Properties p) {
        this(p, false);
    }

    public Walkman(Properties p, boolean loud) {
        super(p);
        this.loud = loud;
    }

    static boolean player(ItemStack s) {
        return s.getItem() instanceof Walkman;
    }

    public static ItemStack tapeIn(ItemStack walkman) {
        ItemContainerContents c = walkman.get(DataComponents.CONTAINER);
        if (c == null) return ItemStack.EMPTY;
        return c.nonEmptyItemCopyStream().findFirst().orElse(ItemStack.EMPTY);
    }

    public static void setTape(ItemStack walkman, ItemStack tape) {
        if (tape.isEmpty()) walkman.remove(DataComponents.CONTAINER);
        else walkman.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(tape)));
    }

    /** Whether this player still has a Walkman with this tape in it. */
    static boolean carrying(ServerPlayer p, String tapeId) {
        for (ItemStack s : p.getInventory().getNonEquipmentItems()) if (player(s) && matches(s, tapeId)) return true;
        return player(p.getOffhandItem()) && matches(p.getOffhandItem(), tapeId);
    }

    static boolean matches(ItemStack walkman, String tapeId) {
        Cassettes.Tape t = Cassettes.tapeOf(tapeIn(walkman));
        return t != null && t.id().equals(tapeId);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        ItemStack walkman = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        ItemStack in = tapeIn(walkman);
        level.playSound(null, p.blockPosition(), TapeNet.CLICK, SoundSource.PLAYERS, 0.6f, 1f);
        if (p.isShiftKeyDown()) {                                                 // the tape out
            if (in.isEmpty()) return InteractionResult.SUCCESS;
            Broadcasts.stopWalkman(p.getUUID());
            setTape(walkman, ItemStack.EMPTY);
            p.getInventory().placeItemBackInInventory(in, net.minecraft.util.Prediction.SERVER_ONLY);
            level.playSound(null, p.blockPosition(), TapeNet.EJECT, SoundSource.PLAYERS, 0.6f, 1.1f);
            return InteractionResult.SUCCESS;
        }
        if (in.isEmpty()) {                                                       // a tape in
            if (!Cassettes.isTape(other)) {
                p.sendOverlayMessage(Component.translatable("item.backrooms.walkman.empty"));
                return InteractionResult.SUCCESS;
            }
            setTape(walkman, other.split(1));
            level.playSound(null, p.blockPosition(), TapeNet.INSERT, SoundSource.PLAYERS, 0.6f, 1.1f);
            in = tapeIn(walkman);
        }
        Cassettes.Tape t = Cassettes.tapeOf(in);
        if (Broadcasts.walkmanPlaying(p.getUUID())) {
            Broadcasts.stopWalkman(p.getUUID());
            p.sendOverlayMessage(Component.translatable("item.backrooms.walkman.stopped"));
        } else if (t == null) {
            p.sendOverlayMessage(Component.translatable("item.backrooms.walkman.blank"));
        } else {
            Broadcasts.startWalkman(p, t, loud);
            p.sendOverlayMessage(Component.translatable("item.backrooms.walkman.playing", t.title()));
        }
        return InteractionResult.SUCCESS;
    }
}
