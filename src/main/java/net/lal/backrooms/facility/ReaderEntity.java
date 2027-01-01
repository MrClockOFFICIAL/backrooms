package net.lal.backrooms.facility;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A card reader: opens its door (or works its lockdown control) for a card of its owner's, or of somebody they've let in, of a high enough level. */
public class ReaderEntity extends BoxEntity {
    /** What its screen sends: a level down or up, whether a code's wanted too, whether redstone gets by; and from 40, whose cards to stop taking. */
    public static final int DOWN = 30, UP = 31, BOTH = 32, REDSTONE = 33, FORGET = 40;

    private UUID owner;
    private int least = 1;
    private boolean both, redstone = true;
    private final Map<UUID, String> others = new LinkedHashMap<>();
    /** On the client: 1 granted, 2 denied, and for how long still. */
    public int said, saying;

    public ReaderEntity(BlockPos p, BlockState s) { super(Facility.READER_TYPE, p, s); }

    @Override public UUID owner() { return owner; }
    public int least() { return least; }
    /** Whether the door's keypad wants its code as well. */
    public boolean both() { return both; }
    public boolean redstone() { return redstone; }

    @Override protected int range() { return DoorConfig.get().keypadRange; }

    @Override
    void up(Player by) {
        if (owner == null && by != null) owner = by.getUUID();
        super.up(by);
        tell();
    }

    boolean owns(Player p) { return owner != null && owner.equals(p.getUUID()); }

    @Override
    public boolean mayBreak(Player by) { return !DoorConfig.get().keypadProtects || level.isClientSide() || owner == null || owns(by) || Facility.operator(by); }

    @Override
    void used(ServerPlayer by) {
        ItemStack st = by.getMainHandItem().getItem() instanceof Keycard ? by.getMainHandItem() : by.getOffhandItem();
        if (owner == null && by.isCreative()) { owner = by.getUUID(); tell(); }
        if (by.isShiftKeyDown() && owns(by)) {
            if (st.getItem() instanceof Keycard && Keycard.of(st) instanceof UUID u && !u.equals(owner)) {
                others.put(u, Keycard.whose(st));
                setChanged();
                by.sendOverlayMessage(Component.translatable("door.backrooms.card_added", Keycard.whose(st)));
            } else screen(by);
            return;
        }
        if (!(st.getItem() instanceof Keycard k) || k.level < 1) { by.sendOverlayMessage(Component.translatable("door.backrooms.swipe")); return; }
        swipe(by, st, k);
    }

    private void swipe(ServerPlayer by, ItemStack st, Keycard k) {
        by.swingAndResetAttackStrength(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        Facility.sound(level, at(), "card_swipe", 1);
        UUID u = Keycard.of(st);
        Opener d = door();
        if (d == null) { by.sendOverlayMessage(Component.translatable("door.backrooms.no_door")); return; }
        String no = u == null || owner == null || !u.equals(owner) && !others.containsKey(u) ? "card_whose" : k.level < least ? "card_level" : null;
        boolean open = !d.timed() || d.keypads().stream().anyMatch(KeypadEntity::toggles) ? !d.motion().want : true;
        if (no == null && open && both && d.keypads().stream().anyMatch(q -> q.front(d) == front(d))) {
            d.carded = 200;
            say(1);
            by.sendOverlayMessage(Component.translatable("door.backrooms.card_code"));
            return;
        }
        if (no == null) no = d.ask(open, Opener.By.CARD);
        if (no != null) {
            say(2);
            by.sendOverlayMessage(no.equals("card_level") ? Component.translatable("door.backrooms.card_level", least) : Component.translatable("door.backrooms." + no));
            return;
        }
        say(1);
        if (open) CellEntity.opened(d, by);
        if (open && d.timed() && !d.cycling() && d.keypads().stream().noneMatch(KeypadEntity::toggles)) d.shutIn(d.ticks() + (int) (DoorConfig.get().keypadOpenSeconds * 20));
    }

    private Vec3 at() { return Vec3.atCenterOf(worldPosition); }

    private void say(int what) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), 2, what);
        Facility.sound(level, at(), what == 1 ? "card_granted" : "card_denied", 1);
    }

    @Override
    public boolean triggerEvent(int what, int n) {
        if (what == 2) { if (level.isClientSide()) { said = n; saying = 30; } return true; }
        return super.triggerEvent(what, n);
    }

    @Override
    void tick() {
        super.tick();
        if (saying > 0) saying--;
    }

    // ---- its owner setting it ----------------------------------------------------------------------------------------------------------

    private void screen(ServerPlayer by) {
        CompoundTag t = new CompoundTag();
        t.store("pos", BlockPos.CODEC, worldPosition);
        t.putBoolean("reader", true);
        t.putInt("least", least);
        t.putInt("most", Math.clamp(FacilityConfig.get().cardLevels, 1, 5));
        t.putBoolean("both", both);
        t.putBoolean("redstone", redstone);
        t.store("others", Codec.STRING.listOf(), List.copyOf(others.values()));
        ServerPlayNetworking.send(by, new BoxNet.Pad(t));
    }

    void set(ServerPlayer by, int key) {
        if (!owns(by)) return;
        if (key == DOWN) least = Math.max(1, least - 1);
        else if (key == UP) least = Math.min(Math.clamp(FacilityConfig.get().cardLevels, 1, 5), least + 1);
        else if (key == BOTH) both = !both;
        else if (key == REDSTONE) { redstone = !redstone; if (door() instanceof Opener d) d.power(); }
        else if (key >= FORGET && key - FORGET < others.size()) others.remove(List.copyOf(others.keySet()).get(key - FORGET));
        else return;
        tell();
        screen(by);
    }

    // ---- kept --------------------------------------------------------------------------------------------------------------------------

    private record Other(UUID who, String name) {
        static final Codec<Other> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("who").forGetter(Other::who), Codec.STRING.fieldOf("name").forGetter(Other::name)).apply(i, Other::new));
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        if (owner != null) o.store("owner", UUIDUtil.CODEC, owner);
        o.putInt("least", least);
        o.putBoolean("both", both);
        o.putBoolean("redstone", redstone);
        o.store("others", Other.CODEC.listOf(), others.entrySet().stream().map(e -> new Other(e.getKey(), e.getValue())).toList());
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        owner = i.read("owner", UUIDUtil.CODEC).orElse(null);
        least = i.getIntOr("least", 1);
        both = i.getBooleanOr("both", false);
        redstone = i.getBooleanOr("redstone", true);
        others.clear();
        for (Other o : i.read("others", Other.CODEC.listOf()).orElse(List.of())) others.put(o.who, o.name);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput o) {
        super.removeComponentsFromTag(o);
        for (String s : new String[]{"owner", "door", "given", "others"}) o.discard(s);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = super.getUpdateTag(r);
        t.putInt("least", least);
        return t;
    }
}
