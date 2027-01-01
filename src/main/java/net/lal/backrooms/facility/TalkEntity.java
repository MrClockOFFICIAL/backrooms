package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** An intercom on a line with others. What's said near one whose line's open comes out of the rest. */
public class TalkEntity extends BlockEntity implements Links {
    /** How near one has to be to be picked up, and how far from the others it's heard. */
    public static final double PICKS_UP = 6, HEARD = 14;
    /** The line stays open this long after the button's let go: nobody can type with a finger on it. */
    private static final int AFTER = 240, HELD = 7;
    /** One opened line in this many has something faint under the static. */
    private static final int FAINT = 60;

    /** The intercoms that are loaded, on whichever server's running. */
    private static final Set<TalkEntity> ALL = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    private UUID line = UUID.randomUUID();
    private int open, faint;
    private long last = -100, buzzed = -100;
    /** For the tests: what's come out of it. */
    public final List<String> said = new ArrayList<>();

    public TalkEntity(BlockPos p, BlockState s) { super(Facility.TALK_TYPE, p, s); }

    public boolean open() { return open > 0; }
    public UUID line() { return line; }

    @Override public void setLevel(net.minecraft.world.level.Level l) { super.setLevel(l); if (!l.isClientSide()) ALL.add(this); }
    @Override public void setRemoved() { super.setRemoved(); ALL.remove(this); }
    @Override public void clearRemoved() { super.clearRemoved(); if (level != null && !level.isClientSide()) ALL.add(this); }

    /** The others on its line. */
    public List<TalkEntity> others() { return ALL.stream().filter(o -> o != this && !o.isRemoved() && o.line.equals(line)).toList(); }

    @Override public boolean many() { return true; }

    @Override
    public String link(BlockEntity o, Player by) {
        if (!(o instanceof TalkEntity t)) return null;
        if (t.line.equals(line)) { t.line = UUID.randomUUID(); t.open = 0; t.setChanged(); return "talk_off"; }
        UUID was = t.line;
        for (TalkEntity e : List.copyOf(ALL)) if (e.line.equals(was)) { e.line = line; e.setChanged(); }
        return "linked";
    }

    public void used(Player by) {
        long now = level.getGameTime();
        if (others().isEmpty()) { by.sendOverlayMessage(Component.translatable("door.backrooms.talk_none")); return; }
        if (by.isShiftKeyDown()) {
            if (now - buzzed < 20) return;
            buzzed = now;
            for (TalkEntity e : others()) Facility.sound(e.level, Vec3.atCenterOf(e.worldPosition), "intercom_buzzer", 1);
            Facility.sound(level, Vec3.atCenterOf(worldPosition), "intercom_press", 1);
            by.sendOverlayMessage(Component.translatable("door.backrooms.talk_buzz"));
            return;
        }
        boolean held = now - last <= HELD;
        last = now;
        if (!held) {
            Facility.sound(level, Vec3.atCenterOf(worldPosition), "intercom_press", 1);
            if (open == 0) {
                for (TalkEntity e : others()) Facility.sound(e.level, Vec3.atCenterOf(e.worldPosition), "intercom_static", 1);
                if (level.getRandom().nextInt(FAINT) == 0) faint = 40 + level.getRandom().nextInt(60);
            }
            by.sendOverlayMessage(Component.translatable("door.backrooms.talk_open"));
        }
        open = AFTER;
        lit(true);
    }

    void tick(ServerLevel L) {
        if (open <= 0) return;
        if (faint > 0 && --faint == 0) Facility.sound(L, Vec3.atCenterOf(worldPosition), "intercom_faint", 1);
        if (--open == 0) { lit(false); faint = 0; Facility.sound(L, Vec3.atCenterOf(worldPosition), "intercom_release", 1); }
    }

    private void lit(boolean on) { if (getBlockState().getValue(BlockStateProperties.LIT) != on) level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.LIT, on), 3); }

    /** The open intercoms that pick up somebody here. */
    public static List<TalkEntity> near(net.minecraft.world.level.Level L, Vec3 at) {
        return ALL.stream().filter(e -> e.open > 0 && e.level == L && !e.isRemoved() && Vec3.atCenterOf(e.worldPosition).closerThan(at, PICKS_UP)).toList();
    }

    /** Every intercom that what's said here comes out of. */
    public static Set<TalkEntity> outOf(net.minecraft.world.level.Level L, Vec3 at) {
        Set<TalkEntity> to = new HashSet<>();
        for (TalkEntity e : near(L, at)) to.addAll(e.others());
        return to;
    }

    static void init() {
        ServerMessageEvents.CHAT_MESSAGE.register((m, by, how) -> heard(by, m.decoratedContent()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> ALL.clear());
    }

    /** Chat near an open one: whoever's by the others gets it out of theirs. */
    public static void heard(ServerPlayer by, Component what) {
        Set<ServerPlayer> told = new HashSet<>();
        for (TalkEntity e : outOf(by.level(), by.getEyePosition())) {
            Vec3 at = Vec3.atCenterOf(e.worldPosition);
            e.said.add(what.getString());
            Facility.sound(e.level, at, "intercom_crackle", 1);
            for (ServerPlayer p : ((ServerLevel) e.level).players())
                if (p != by && p.position().closerThan(at, HEARD) && told.add(p)) p.sendSystemMessage(Component.translatable("door.backrooms.talk_says", by.getDisplayName(), what).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putString("line", line.toString()); }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        try { line = UUID.fromString(i.getStringOr("line", "")); } catch (IllegalArgumentException e) { line = UUID.randomUUID(); }
    }
}
