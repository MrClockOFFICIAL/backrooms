package net.lal.backrooms.facility;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A keypad. Its code is kept only here, on the server, salted and hashed: it's in no packet, no item and no log. Whoever's at it sends which buttons they press; what they've
 * pressed so far is kept here too, and they're only told how many that is.
 */
public class KeypadEntity extends BoxEntity {
    public static final int CLEAR = 10, ENTER = 11, LEAVE = 12, MODE = 20, REDSTONE = 21;
    public enum Step { NEW, AGAIN, CODE, OLD }
    /** What its display says for a moment. */
    public enum Say { NONE, GRANTED, DENIED, SET, DIFFERENT, SHORT, OUT, LOCKED, NO_DOOR, CARD }

    private static final class At {
        Step step;
        String typed = "", first = "";
        At(Step s) { step = s; }
    }

    private UUID owner;
    private String salt = "", hash = "";
    private boolean toggle, redstone = DoorConfig.get().redstoneOverride;
    private int tries;
    /** Ticks until it answers again after too many wrong tries. */
    private int out;
    private final Map<UUID, At> here = new HashMap<>();

    /** On the client: how many have been pressed, and what it says and for how long. */
    public int dots, saying;
    public Say say = Say.NONE;
    public boolean set, isOut;

    public KeypadEntity(BlockPos p, BlockState s) { super(Facility.KEYPAD_TYPE, p, s); }

    public UUID owner() { return owner; }
    /** Whether it has a code yet: until then its door works as any other. */
    public boolean ready() { return !hash.isEmpty(); }
    public boolean redstone() { return redstone; }
    public boolean toggles() { return toggle; }
    public boolean out() { return out > 0; }

    @Override protected int range() { return DoorConfig.get().keypadRange; }

    @Override
    void up(Player by) {
        if (owner == null && by != null) owner = by.getUUID();
        super.up(by);
        setChanged();
    }

    private boolean owns(Player p) { return owner != null && owner.equals(p.getUUID()); }

    @Override
    public boolean mayBreak(Player by) { return !DoorConfig.get().keypadProtects || level.isClientSide() || owner == null || owns(by) || Facility.operator(by); }

    // ---- the code ------------------------------------------------------------------------------------------------------------------

    private static String hash(String code, String salt) {
        try {
            var k = new PBEKeySpec(code.toCharArray(), HexFormat.of().parseHex(salt), 4096, 256);
            return HexFormat.of().formatHex(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(k).getEncoded());
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    public void keep(String code) {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        salt = HexFormat.of().formatHex(b);
        hash = hash(code, salt);
        tries = 0;
        tell();
    }

    private boolean right(String code) { return ready() && MessageDigest.isEqual(hash(code, salt).getBytes(), hash.getBytes()); }

    /** Forgets its code (an operator's doing): its owner sets a new one the next time they use it. */
    public void reset() {
        salt = hash = "";
        tries = out = 0;
        here.clear();
        tell();
    }

    // ---- being used -----------------------------------------------------------------------------------------------------------------

    @Override
    void used(ServerPlayer by) {
        if (!ready() && !owns(by)) {
            if (owner != null || !by.isCreative()) { by.sendOverlayMessage(Component.translatable("door.backrooms.not_set")); return; }
            owner = by.getUUID();                                                                                 // (nobody put it up: a command did)
        }
        here.keySet().removeIf(u -> level.getServer().getPlayerList().getPlayer(u) == null);
        here.put(by.getUUID(), new At(!ready() ? Step.NEW : by.isShiftKeyDown() && owns(by) ? Step.OLD : Step.CODE));
        tell(by, Say.NONE, true);
    }

    /** A button pressed by somebody at it. */
    void press(ServerPlayer by, int key) {
        At a = here.get(by.getUUID());
        if (a == null) return;
        if (key == LEAVE) { here.remove(by.getUUID()); return; }
        if (key == MODE || key == REDSTONE) {
            if (!owns(by) || !ready()) return;
            if (key == MODE) toggle = !toggle; else { redstone = !redstone; if (door() instanceof Opener d) d.power(); }
            setChanged();
            click(key);
            tell(by, Say.NONE, true);
            return;
        }
        boolean letter = DoorConfig.get().keypadLetters && (key >= 'A' && key <= 'Z');
        if (key < 0 || key > ENTER && !letter) return;
        click(key);
        if (out > 0) { tell(by, Say.OUT, true); return; }
        if (key == CLEAR) { a.typed = ""; tell(by, Say.NONE, true); return; }
        if (key != ENTER) {
            if (a.typed.length() < DoorConfig.get().keypadMaxLength) a.typed += letter ? "" + (char) key : "" + key;
            tell(by, Say.NONE, true);
            return;
        }
        String t = a.typed;
        a.typed = "";
        if ((a.step == Step.NEW || a.step == Step.AGAIN) && owns(by)) {
            if (a.step == Step.NEW) {
                if (t.length() < DoorConfig.get().keypadMinLength) { say(by, Say.SHORT, true); return; }
                a.first = t;
                a.step = Step.AGAIN;
                tell(by, Say.NONE, true);
            } else if (t.equals(a.first)) { keep(t); here.remove(by.getUUID()); say(by, Say.SET, false); }
            else { a.step = Step.NEW; a.first = ""; say(by, Say.DIFFERENT, true); }
            return;
        }
        if (!right(t)) {
            if (t.isEmpty()) return;
            if (++tries >= DoorConfig.get().keypadTries) {
                tries = 0;
                out = (int) (DoorConfig.get().keypadLockoutSeconds * 20);
                tell();
                Facility.sound(level, at(), "keypad_lockout", 1);
                say(by, Say.OUT, true);
            } else { Facility.sound(level, at(), "keypad_deny", 1); say(by, Say.DENIED, true); }
            return;
        }
        tries = 0;
        setChanged();
        if (a.step == Step.OLD) { a.step = Step.NEW; tell(by, Say.NONE, true); return; }
        here.remove(by.getUUID());
        Opener d = door();
        if (d == null) { say(by, Say.NO_DOOR, false); return; }
        boolean flip = toggle || !d.timed(), open = !flip || !d.motion().want;
        if (open && d.wantsCard(front(d))) { Facility.sound(level, at(), "keypad_deny", 1); say(by, Say.CARD, false); return; }
        String no = d.ask(open, Opener.By.CODE);
        if ("locked".equals(no) || "lockdown".equals(no)) { say(by, Say.LOCKED, false); return; }
        if (open && !flip && !d.cycling()) d.shutIn(d.ticks() + (int) (DoorConfig.get().keypadOpenSeconds * 20));
        if (open) CellEntity.opened(d, by);
        Facility.sound(level, at(), "keypad_accept", 1);
        say(by, Say.GRANTED, false);
    }

    private Vec3 at() { return Vec3.atCenterOf(worldPosition); }

    /** Everybody near sees which button went in, as they'd see it for real. */
    private void click(int key) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, Math.min(key, 255));
        Facility.sound(level, at(), "keypad_key", 1);
    }

    private void say(ServerPlayer by, Say s, boolean stay) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), 2, s.ordinal());
        tell(by, s, stay);
    }

    private void tell(ServerPlayer by, Say s, boolean stay) {
        At a = here.get(by.getUUID());
        CompoundTag t = new CompoundTag();
        t.store("pos", BlockPos.CODEC, worldPosition);
        t.putString("step", a == null ? "" : a.step.name());
        t.putInt("typed", a == null ? 0 : a.typed.length());
        t.putInt("max", DoorConfig.get().keypadMaxLength);
        t.putInt("min", DoorConfig.get().keypadMinLength);
        t.putString("say", s.name());
        t.putBoolean("stay", stay);
        t.putBoolean("owner", owns(by));
        t.putBoolean("toggle", toggle);
        t.putBoolean("redstone", redstone);
        t.putBoolean("letters", DoorConfig.get().keypadLetters);
        t.putInt("out", out);
        ServerPlayNetworking.send(by, new BoxNet.Pad(t));
    }

    @Override
    void tick() {
        super.tick();
        if (saying > 0 && --saying == 0) { say = Say.NONE; dots = 0; }
        if (out > 0 && --out == 0 && !level.isClientSide()) tell();
    }

    @Override
    public boolean triggerEvent(int what, int n) {
        if (what == 1 && level.isClientSide()) {
            if (n == CLEAR || saying > 0) dots = 0;
            if (n < 10 || n >= 'A') dots++;
            saying = 0;
            say = Say.NONE;
        }
        if (what == 2) {
            if (level.isClientSide()) { say = Say.values()[Math.clamp(n, 0, Say.values().length - 1)]; saying = 40; dots = 0; }
            return true;
        }
        return super.triggerEvent(what, n);
    }

    // ---- kept -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        if (owner != null) o.store("owner", UUIDUtil.CODEC, owner);
        o.putString("salt", salt);
        o.putString("hash", hash);
        o.putBoolean("toggle", toggle);
        o.putBoolean("redstone", redstone);
        o.putInt("tries", tries);
        o.putInt("out", out);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        owner = i.read("owner", UUIDUtil.CODEC).orElse(null);
        salt = i.getStringOr("salt", "");
        hash = i.getStringOr("hash", "");
        toggle = i.getBooleanOr("toggle", false);
        redstone = i.getBooleanOr("redstone", true);
        tries = i.getIntOr("tries", 0);
        out = i.getIntOr("out", 0);
        set = i.getBooleanOr("set", ready());
        isOut = out > 0;
    }

    /** (Picking one in creative, with its data, doesn't take its code along.) */
    @Override
    public void removeComponentsFromTag(ValueOutput o) {
        super.removeComponentsFromTag(o);
        for (String s : new String[]{"salt", "hash", "owner", "door", "given", "tries", "out"}) o.discard(s);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = super.getUpdateTag(r);
        t.putBoolean("set", ready());
        t.putInt("out", out);
        return t;
    }
}
