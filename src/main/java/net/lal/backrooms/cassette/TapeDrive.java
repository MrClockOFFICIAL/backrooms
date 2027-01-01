package net.lal.backrooms.cassette;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A computer's cassette drive and its burner: one tape in, a burn onto it, the tape out. Whatever computer it's in keeps it. */
public final class TapeDrive {
    private final BlockEntity in;
    private final Runnable changed;
    private final Consumer<String> log;
    private ItemStack cassette = ItemStack.EMPTY;
    private int burnTick, burnLength;
    private Cassettes.Tape burning;
    /** The last thing the burner had to say (shown in CASSETTE BURNER). */
    private String said = "";

    public TapeDrive(BlockEntity in, Runnable changed, Consumer<String> log) {
        this.in = in;
        this.changed = changed;
        this.log = log;
    }

    public ItemStack cassette() { return cassette; }

    private void sound(net.minecraft.sounds.SoundEvent s, float v, float p) { in.getLevel().playSound(null, in.getBlockPos(), s, SoundSource.BLOCKS, v, p); }

    /** A tape into the drive (one at a time). */
    public boolean insert(ItemStack s) {
        if (!cassette.isEmpty() || !Cassettes.isTape(s)) return false;
        cassette = s.split(1);
        said = "";
        sound(TapeNet.INSERT, .8f, 1);
        changed.run();
        return true;
    }

    /** The tape out of the drive, back to whoever asked (a burn under way is abandoned). */
    public void eject(Player p) {
        if (cassette.isEmpty()) return;
        burning = null;
        burnTick = burnLength = 0;
        if (p != null) p.getInventory().placeItemBackInInventory(cassette, Prediction.SERVER_ONLY);
        else drop(in.getBlockPos());
        cassette = ItemStack.EMPTY;
        sound(TapeNet.EJECT, .8f, 1);
        changed.run();
    }

    /** The computer's gone: the tape falls out. */
    public void drop(BlockPos at) {
        if (!cassette.isEmpty() && in.getLevel() != null) Containers.dropItemStack(in.getLevel(), at.getX() + .5, at.getY() + 1, at.getZ() + .5, cassette);
        cassette = ItemStack.EMPTY;
    }

    public void command(ServerPlayer p, String cmd, String arg, int flags) {
        if (cmd.equals("eject")) eject(p);
        else if (cmd.equals("burn")) burn(arg, flags);
    }

    /** Burn onto the tape in the drive: arg is the source (a file's name, or a link) and, after a newline, a title (optional). */
    private void burn(String arg, int flags) {
        if (burning != null) return;
        if (cassette.isEmpty()) { said = "cassette.backrooms.err.no_tape"; return; }
        if (cassette.is(Cassettes.CASSETTE) && (flags & 1) == 0) { said = "cassette.backrooms.err.overwrite"; return; }
        String[] parts = arg.split("\n", 2);
        String input = parts[0].trim(), title = parts.length > 1 ? parts[1].trim() : "";
        if (title.length() > 48) title = title.substring(0, 48);
        var src = TapeSources.sourceFor(input);
        if (src == null) { said = "cassette.backrooms.err.unknown"; return; }
        said = "cassette.backrooms.msg.reading";
        ServerLevel s = (ServerLevel) in.getLevel();
        src.prepare(input, title).whenComplete((tape, err) -> s.getServer().execute(() -> {
            if (in.isRemoved()) return;
            if (tape == null || cassette.isEmpty()) { said = err != null && err.getCause() != null ? err.getCause().getMessage() : "cassette.backrooms.err.failed"; return; }
            burning = tape;
            burnTick = 0;
            burnLength = tape.kind().equals("file") ? Math.min(400, 100 + tape.seconds() / 2) : 100;
            said = "cassette.backrooms.msg.burning";
            in.setChanged();
        }));
    }

    public void tick(ServerLevel s) {
        if (burning == null) return;
        if (cassette.isEmpty()) { burning = null; return; }
        burnTick++;
        if (burnTick % 20 == 0) sound(TapeNet.WHIR, .5f, .9f + s.getRandom().nextFloat() * .2f);
        if (burnTick < burnLength) return;
        cassette = Cassettes.burned(burning);
        log.accept(Component.translatable("cassette.backrooms.log.burned", burning.title(), burning.id()).getString());
        said = "cassette.backrooms.msg.done";
        burning = null;
        burnTick = burnLength = 0;
        sound(TapeNet.DONE, .8f, 1);
        changed.run();
    }

    /** What the computer's screen is told about it. */
    public void describe(CompoundTag t) {
        Cassettes.describe(t, cassette, burnTick, burnLength, burning);
        t.putString("burnMsg", said);
    }

    public void save(ValueOutput o) { if (!cassette.isEmpty()) o.store("cassette", ItemStack.CODEC, cassette); }

    public void load(ValueInput i) { cassette = i.read("cassette", ItemStack.CODEC).orElse(ItemStack.EMPTY); }
}
