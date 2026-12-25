package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A machine's brain, in its computer interface. Switched on, it runs five stages: initialisation, coil synchronisation,
 * dimensional instability, rift formation, then the rift held open, drawing power from its generator all the way and warming up
 * as it goes. Lower tiers can go wrong (power failure, synchronisation failure, core instability, early closure, interference),
 * sometimes with a shock to whoever's next to the frame (never enough to kill at full health); their scrap parts wear. Every
 * run goes in the experiment log.
 */
public class RddController extends BlockEntity {
    public static final int IDLE = 0, INIT = 1, SYNC = 2, UNSTABLE = 3, FORMING = 4, OPEN = 5;
    public enum Fault { NONE, POWER, SYNC, CORE, EARLY_CLOSE, INTERFERENCE }

    int stage, stageTick, stageLength, tier = 1, shortTicks, runs;
    double heat, sync, stability = 100;
    long portal = -1;
    Fault fault = Fault.NONE;
    int faultAt = -1;                            // the stage tick in the faulting stage at which it goes wrong
    String status = "idle";
    final List<String> log = new ArrayList<>();
    final List<String> modules = new ArrayList<>();
    RddMultiblock.Frame frame;                   // last check (not saved)
    /** The finished ring this machine runs (its corner and which way it stands), or null: saved, and sent to clients to draw. */
    BlockPos ringOrigin;
    Direction.Axis ringAxis = Direction.Axis.X;
    /** When the current stage started (world time), for drawing the animation smoothly. */
    long stageStart;
    boolean outward;
    /** The console's controls: switched on, the power it's driven at (0-120%, past 100 is overdrive) and the towers' field strength. */
    boolean on;
    int powerPct, fieldPct;
    /** The ring sits in a whole cradle (saved, and sent to clients to draw it). */
    boolean cradled;
    /** How long stability has been dangerously low (ticks), and when it last tried to start itself. */
    int lowStability, retry;
    /** The cassette in the computer's drive, and the burn in progress (ticks done of how many; what it's burning). */
    ItemStack cassette = ItemStack.EMPTY;
    int burnTick, burnLength;
    net.lal.backrooms.cassette.Cassettes.Tape burning;

    public RddController(BlockPos pos, BlockState state) {
        super(Rdd.CONTROLLER, pos, state);
    }

    public int stage() {
        return stage;
    }

    public long portal() {
        return portal;
    }

    public List<String> log() {
        return log;
    }

    boolean has(Rdd.ModuleKind k) {
        return modules.contains(k.name());
    }

    // ---------------------------------------------------------------- the console's controls

    /** The power each stage needs: the towers and coils come up at low power, the rift forms at medium, it opens at high. */
    public static int powerFor(int stage) {
        return switch (stage) {
            case INIT, SYNC -> 1;
            case UNSTABLE, FORMING -> 34;
            case OPEN -> 67;
            default -> 0;
        };
    }

    public static final int MAX_POWER = 120;

    /** The field the towers ought to hold for this power: past that, or short of it, the rift wobbles. */
    int idealField() {
        return Math.min(100, powerPct);
    }

    /** How badly the field and power disagree (0 = matched), counting overdrive as a mismatch too. */
    double mismatch() {
        return Math.abs(fieldPct - idealField()) + Math.max(0, powerPct - 100) * 1.5;
    }

    public boolean on() { return on; }

    public int powerPct() { return powerPct; }

    public int fieldPct() { return fieldPct; }

    /** From the console: switch, power, field. Everyone's view follows the server's. */
    public void setting(ServerPlayer p, String key, int value) {
        switch (key) {
            case "on" -> {
                on = value != 0;
                if (!on && stage != IDLE) shutdown("off", Component.translatable("rdd.backrooms.log.powered_down").getString(), false);
                if (on && stage == IDLE) retry = 0;
                if (on && powerPct == 0 && fieldPct == 0) {                       // switched on from nothing: it starts at full power with the field matched (the sliders still change it)
                    powerPct = 100;
                    fieldPct = idealField();
                }
            }
            case "power" -> powerPct = Math.max(0, Math.min(MAX_POWER, value));
            case "field" -> fieldPct = Math.max(0, Math.min(100, value));
            default -> {}
        }
        setChanged();
        driveTowers();
        send(p, false);
    }

    /** Tells the towers how they're driven (they draw their coils, lamps and arcs from it). */
    void driveTowers() {
        if (!(level instanceof ServerLevel s) || frame == null) return;
        BlockPos centre = frame.origin != null ? BlockPos.containing(frame.centre()) : null;
        int pw = on ? powerPct : 0;
        for (BlockPos t : frame.towers)
            if (s.getBlockEntity(t) instanceof RddInstall.TowerEntity te) te.drive(pw, on ? fieldPct : 0, stage, pw > 100 || (stage != IDLE && mismatch() > 40), centre);
    }

    // ---------------------------------------------------------------- the computer's cassette drive and its burner

    /** The last thing the burner had to say (shown in CASSETTE BURNER). */
    String burnMsg = "";

    public ItemStack cassette() { return cassette; }

    /** A tape into the drive (one at a time). */
    public boolean insertCassette(ItemStack stack, Player p) {
        if (!cassette.isEmpty() || !net.lal.backrooms.cassette.Cassettes.isTape(stack)) return false;
        cassette = stack.split(1);
        burnMsg = "";
        level.playSound(null, worldPosition, net.lal.backrooms.cassette.TapeNet.INSERT, SoundSource.BLOCKS, 0.8f, 1f);
        setChanged();
        resync();
        return true;
    }

    /** The tape out of the drive, back to whoever asked (a burn under way is abandoned). */
    public void ejectCassette(Player p) {
        if (cassette.isEmpty()) return;
        burning = null;
        burnTick = burnLength = 0;
        if (p != null) p.getInventory().placeItemBackInInventory(cassette, net.minecraft.util.Prediction.SERVER_ONLY);
        else net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, cassette);
        cassette = ItemStack.EMPTY;
        level.playSound(null, worldPosition, net.lal.backrooms.cassette.TapeNet.EJECT, SoundSource.BLOCKS, 0.8f, 1f);
        setChanged();
        resync();
    }

    /** From the computer's programs: settings, and the burner's burn and eject. */
    public void command(ServerPlayer p, String cmd, String arg, int value) {
        switch (cmd) {
            case "set" -> { setting(p, arg, value); return; }
            case "eject" -> ejectCassette(p);
            case "burn" -> burn(p, arg, value);
            default -> {}
        }
        send(p, false);
    }

    /** Burn onto the tape in the drive: arg is the source (a file's name, or a link) and, after a newline, a title (optional). */
    void burn(ServerPlayer p, String arg, int flags) {
        if (burning != null) return;
        if (cassette.isEmpty()) { burnMsg = "cassette.backrooms.err.no_tape"; return; }
        if (cassette.is(net.lal.backrooms.cassette.Cassettes.CASSETTE) && (flags & 1) == 0) { burnMsg = "cassette.backrooms.err.overwrite"; return; }
        String[] parts = arg.split("\n", 2);
        String input = parts[0].trim(), title = parts.length > 1 ? parts[1].trim() : "";
        if (title.length() > 48) title = title.substring(0, 48);
        var src = net.lal.backrooms.cassette.TapeSources.sourceFor(input);
        if (src == null) { burnMsg = "cassette.backrooms.err.unknown"; return; }
        burnMsg = "cassette.backrooms.msg.reading";
        ServerLevel s = (ServerLevel) level;
        src.prepare(input, title).whenComplete((tape, err) -> s.getServer().execute(() -> {
            if (isRemoved()) return;
            if (tape == null || cassette.isEmpty()) { burnMsg = err != null && err.getCause() != null ? err.getCause().getMessage() : "cassette.backrooms.err.failed"; return; }
            burning = tape;
            burnTick = 0;
            burnLength = tape.kind().equals("file") ? Math.min(400, 100 + tape.seconds() / 2) : 100;
            burnMsg = "cassette.backrooms.msg.burning";
            setChanged();
        }));
    }

    void burnTick(ServerLevel s) {
        if (burning == null) return;
        if (cassette.isEmpty()) { burning = null; return; }
        burnTick++;
        if (burnTick % 20 == 0) s.playSound(null, worldPosition, net.lal.backrooms.cassette.TapeNet.WHIR, SoundSource.BLOCKS, 0.5f, 0.9f + s.getRandom().nextFloat() * 0.2f);
        if (burnTick < burnLength) return;
        cassette = net.lal.backrooms.cassette.Cassettes.burned(burning);
        addLog(Component.translatable("cassette.backrooms.log.burned", burning.title(), burning.id()).getString());
        burnMsg = "cassette.backrooms.msg.done";
        burning = null;
        burnTick = burnLength = 0;
        s.playSound(null, worldPosition, net.lal.backrooms.cassette.TapeNet.DONE, SoundSource.BLOCKS, 0.8f, 1f);
        setChanged();
        resync();
    }

    /** The research computer's screen, opened from its monitor or keyboard (or the computer itself). */
    public void openDesktop(ServerPlayer p) {
        open(p);
        RddInstall.screens(level, worldPosition, true);
    }

    // ---------------------------------------------------------------- timings and power

    int activationTicks() {
        double t = RddConfig.get().activationSeconds[tier - 1] * 20.0;
        if (has(Rdd.ModuleKind.SPEED)) t *= 0.75;
        return (int) t;
    }

    int stageTicks(int s) {
        double[] share = {0, 0.2, 0.3, 0.25, 0.25};
        return Math.max(20, (int) (activationTicks() * share[s]));
    }

    int riftTicks() {
        double t = RddConfig.get().riftSeconds[tier - 1] * 20.0;
        if (has(Rdd.ModuleKind.DURATION)) t *= 1.5;
        return (int) t;
    }

    int draw(RandomSource r) {
        RddConfig c = RddConfig.get();
        double d = c.stageDraw[stage - 1] * c.efficiency[tier - 1];
        if (has(Rdd.ModuleKind.EFFICIENCY)) d *= 0.75;
        if (tier == 1) d *= 0.7 + r.nextDouble() * 0.6;                    // the scrap regulator can't hold it steady
        d *= Math.max(0.1, powerPct / 100.0);                               // driven harder, it draws more
        return Math.max(1, (int) Math.round(d));
    }

    double malfunctionChance() {
        double m = RddConfig.get().malfunctionChance[tier - 1];
        if (has(Rdd.ModuleKind.RELIABILITY)) m *= 0.5;
        if (heat > 75) m *= 1.5;
        m *= 1 + mismatch() / 50;
        if (cradled) m *= 0.75;                                              // held steady in its cradle                                            // a badly matched field, or overdrive, makes it worse
        return Math.min(1, m);
    }

    // ---------------------------------------------------------------- player actions

    public void open(ServerPlayer p) {
        frame = RddMultiblock.check(level, worldPosition);
        if (stage == IDLE && frame.valid) tier = frame.tier;
        VIEWERS.put(p.getUUID(), worldPosition.immutable());
        send(p, true);
        level.playSound(null, worldPosition, RddSounds.BOOT, SoundSource.BLOCKS, 0.4f, 0.8f + 0.2f * tier);
    }

    public void install(ItemStack stack, Player p) {
        if (!(stack.getItem() instanceof Rdd.Module m)) return;
        if (modules.size() >= 2) { p.sendOverlayMessage(Component.translatable("rdd.backrooms.modules_full")); return; }
        if (modules.contains(m.kind.name())) { p.sendOverlayMessage(Component.translatable("rdd.backrooms.module_already")); return; }
        modules.add(m.kind.name());
        stack.consume(1, p);
        setChanged();
        p.sendOverlayMessage(Component.translatable("rdd.backrooms.module_fitted", stack.getHoverName()));
    }

    public void action(ServerPlayer p, int a) {
        switch (a) {
            case 0 -> {                                                       // switch on at full power, field matched
                on = true;
                if (powerPct == 0) powerPct = 100;
                if (fieldPct == 0) fieldPct = idealField();
                activate(p);
            }
            case 1 -> {                                                       // emergency shutdown: everything off
                on = false;
                powerPct = 0;
                if (stage != IDLE) shutdown("emergency", Component.translatable("rdd.backrooms.log.emergency").getString(), true);
                driveTowers();
            }
            case 3 -> {
                VIEWERS.remove(p.getUUID());
                if (!VIEWERS.containsValue(worldPosition)) RddInstall.screens(level, worldPosition, false);
            }
            default -> {}
        }
        send(p, false);
    }

    void activate(ServerPlayer p) {
        if (stage != IDLE || !on || powerPct <= 0) return;
        if (!RddPortals.allowedIn(level)) {
            if (p != null) p.sendSystemMessage(Component.translatable("rdd.backrooms.incompatible"));
            status = "incompatible";
            return;
        }
        frame = RddMultiblock.check(level, worldPosition);
        if (!frame.valid) {
            status = "invalid";
            if (p != null) p.sendOverlayMessage(frame.problems.get(0));
            return;
        }
        form((ServerLevel) level, frame);
        if (heat > 90) { status = "too_hot"; return; }
        RddGenerator g = generator();
        if (g == null || g.buffer() < 200) { status = "no_power"; if (p != null) p.sendOverlayMessage(Component.translatable("rdd.backrooms.status.no_power")); return; }
        tier = frame.tier;
        RandomSource r = level.getRandom();
        fault = Fault.NONE;
        faultAt = -1;
        if (r.nextDouble() < malfunctionChance()) {
            Fault[] kinds = {Fault.POWER, Fault.SYNC, Fault.CORE, Fault.EARLY_CLOSE, Fault.INTERFERENCE};
            fault = kinds[r.nextInt(kinds.length)];
        }
        runs++;
        sync = 0;
        stability = tier == 3 ? 100 : 60;
        go(INIT);
        status = "running";
        level.playSound(null, worldPosition, RddSounds.STARTUP, SoundSource.BLOCKS, 1.5f, 0.8f + 0.1f * tier);
        setChanged();
    }

    void go(int s) {
        stage = s;
        stageTick = 0;
        stageStart = level.getGameTime();
        stageLength = s == OPEN ? riftTicks() : stageTicks(s);
        resync();
        // where in its stage this run's fault strikes
        faultAt = -1;
        int faultStage = switch (fault) {
            case POWER -> 1 + level.getRandom().nextInt(4);
            case SYNC -> SYNC;
            case CORE -> UNSTABLE;
            case INTERFERENCE -> FORMING;
            default -> 0;
        };
        if (faultStage == s) faultAt = stageLength / 3 + level.getRandom().nextInt(Math.max(1, stageLength / 2));
    }

    // ---------------------------------------------------------------- running

    RddGenerator generator() {
        if (frame == null || frame.generator == null) return null;
        return level.getBlockEntity(frame.generator) instanceof RddGenerator g ? g : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RddController c) {
        c.tick((ServerLevel) level);
    }

    void tick(ServerLevel s) {
        RddConfig cfg = RddConfig.get();
        burnTick(s);
        if (stage == IDLE && (s.getGameTime() + worldPosition.hashCode()) % 40 == 0) {
            frame = RddMultiblock.check(s, worldPosition);
            form(s, frame);
            driveTowers();
        }
        if (stage == IDLE) {
            if (heat > 0) { heat = Math.max(0, heat - cfg.coolPerSecond / 20); if (s.getGameTime() % 20 == 0) setChanged(); }
            // switched on and powered from the console: it starts itself (trying again every few seconds if it can't)
            if (on && powerPct > 0 && ++retry >= 60) {
                retry = 0;
                activate(null);
            }
            return;
        }
        if (!on || powerPct <= 0) {
            shutdown("off", Component.translatable("rdd.backrooms.log.powered_down").getString(), false);
            driveTowers();
            return;
        }
        RandomSource r = s.getRandom();
        if (frame == null || s.getGameTime() % 20 == 0) {
            frame = RddMultiblock.check(s, worldPosition);
            if (!frame.valid) { shutdown("invalid", Component.translatable("rdd.backrooms.log.broken").getString(), false); form(s, frame); return; }
            driveTowers();
        }
        // turned down below what this stage needs: it falls back (an open rift collapses) and, still powered, builds up again as far as the power allows
        if (powerPct < powerFor(stage)) {
            shutdown("dropped", Component.translatable("rdd.backrooms.log.power_dropped").getString(), false);
            return;
        }
        // power
        RddGenerator g = generator();
        int want = draw(r), got = g == null ? 0 : g.draw(want);
        if (got < want) shortTicks++;
        else shortTicks = 0;
        if (shortTicks > (tier == 1 ? 3 : 10)) { failure(Component.translatable("rdd.backrooms.log.power").getString(), true); return; }
        // heat
        heat += cfg.heatPerSecond[tier - 1] / 20 * (stage == OPEN ? 0.6 : 1.0) * Math.max(0.3, powerPct / 100.0)
                * (1 + Math.max(0, powerPct - 100) / 10.0);                   // overdrive runs it hot, fast
        if (heat >= 100) { heat = 100; shutdown("overheated", Component.translatable("rdd.backrooms.log.overheat").getString(), true); return; }
        stageTick++;
        // readings
        if (stage == SYNC) sync = Math.min(100, 100.0 * stageTick / stageLength);
        double target = (tier == 3 ? 100 : tier == 2 ? 88 : 72) + (cradled ? 4 : 0) - mismatch() * 0.9;
        double jitter = (tier == 3 ? 0 : (r.nextDouble() - 0.5) * (tier == 1 ? 6 : 2.5)) + (mismatch() > 20 ? (r.nextDouble() - 0.5) * Math.min(12, mismatch() / 6) : 0);
        stability += (target - stability) * 0.05 + jitter;
        stability = Math.max(0, Math.min(100, stability));
        // a field too far off the power can't hold the rift: it tears itself apart
        if (stage >= UNSTABLE && stability < 20) {
            if (++lowStability > 60) { failure(Component.translatable("rdd.backrooms.log.field").getString(), true); return; }
        } else lowStability = Math.max(0, lowStability - 2);              // (a moment's respite doesn't save it)
        effects(s, r);
        if (stageTick == faultAt) {
            switch (fault) {
                case POWER -> { failure(Component.translatable("rdd.backrooms.log.power").getString(), true); return; }
                case SYNC -> { sync = 40 + r.nextInt(30); failure(Component.translatable("rdd.backrooms.log.sync").getString(), true); return; }
                case CORE -> { stability = 12; failure(Component.translatable("rdd.backrooms.log.core").getString(), true); return; }
                case INTERFERENCE -> interference(s, r);
                default -> {}
            }
        }
        if (stage == OPEN) {
            RddPortals.Portal p = RddPortals.byId(s.getServer(), portal);
            if (p == null) { riftClosed(portal, false); return; }
            if (s.getGameTime() % 100 == 0) s.playSound(null, frame.at(4, 4), RddSounds.HUM, SoundSource.BLOCKS, 1.2f, 0.7f + 0.15f * tier);
            return;
        }
        if (stageTick >= stageLength) {
            int next = stage == FORMING ? OPEN : stage + 1;
            if (powerPct < powerFor(next)) {                                 // not driven hard enough to go further: it holds here
                stageTick = stageLength;
                if (s.getGameTime() % 20 == 0) setChanged();
                return;
            }
            if (stage == FORMING) openRift(s);
            else {
                go(stage + 1);
                SoundEvent sound = stage == SYNC ? RddSounds.SYNC : stage == UNSTABLE ? RddSounds.DISTORT : RddSounds.CRACKLE;
                s.playSound(null, frame.at(4, 4), sound, SoundSource.BLOCKS, 1.5f, 0.8f + 0.1f * tier);
            }
        }
        if (s.getGameTime() % 20 == 0) setChanged();
    }

    void openRift(ServerLevel s) {
        Component[] why = new Component[1];
        int ticks = riftTicks();
        if (fault == Fault.EARLY_CLOSE) ticks = (int) (ticks * (0.3 + s.getRandom().nextDouble() * 0.3));
        RddPortals.Portal p = RddPortals.open(s, frame, tier, ticks, worldPosition, why);
        if (p == null) { failure(why[0].getString(), false); return; }
        portal = p.id();
        outward = p.toDim().equals("minecraft:overworld");
        go(OPEN);
        net.lal.backrooms.momo.phone.PhoneRules.rddOpened(s.getServer());          // from now on she can be texted in the overworld too (never resets)
        for (net.minecraft.server.level.ServerPlayer near : s.getServer().getPlayerList().getPlayers()) if (near.level() == s && near.blockPosition().closerThan(worldPosition, 48)) net.lal.backrooms.momo.mind.Bonds.event(near, "opened_rdd");
        stageLength = ticks;
        status = "open";
        addLog(Component.translatable("rdd.backrooms.log.opened", p.toDim().endsWith("level0") ? "Level 0" : "Overworld",
                p.to().getX(), p.to().getY(), p.to().getZ(), ticks / 20).getString());
        setChanged();
    }

    /** The far end shut (timed out, or the record is gone). */
    public void riftClosed(long id, boolean early) {
        if (id != portal) return;
        portal = -1;
        if (stage == OPEN) {
            addLog(Component.translatable(fault == Fault.EARLY_CLOSE ? "rdd.backrooms.log.early" : "rdd.backrooms.log.closed").getString());
            finish("idle");
        }
    }

    void failure(String what, boolean shock) {
        if (shock && tier < 3 && level instanceof ServerLevel s && s.getRandom().nextFloat() < 0.6f) shock(s);
        level.playSound(null, worldPosition, RddSounds.ALARM, SoundSource.BLOCKS, 1.2f, 1f);
        shutdown("failed", what, false);
    }

    void shutdown(String why, String logLine, boolean emergency) {
        if (portal >= 0 && level instanceof ServerLevel s) RddPortals.close(s.getServer(), portal);
        portal = -1;
        addLog(logLine);
        if (emergency) level.playSound(null, worldPosition, RddSounds.CLOSE, SoundSource.BLOCKS, 1.2f, 0.6f);
        finish(why);
    }

    void finish(String why) {
        if (tier == 1 && level instanceof ServerLevel s) wear(s);
        stage = IDLE;
        stageTick = 0;
        sync = 0;
        fault = Fault.NONE;
        status = why;
        setChanged();
        resync();
    }

    /** Tells the clients nearby (the ring's look and animation). */
    void resync() {
        if (level == null || level.isClientSide()) return;
        BlockState st = getBlockState();
        if (st.hasProperty(RddBlocks.Computer.LOADED) && st.getValue(RddBlocks.Computer.LOADED) == cassette.isEmpty()) {
            level.setBlock(worldPosition, st.setValue(RddBlocks.Computer.LOADED, !cassette.isEmpty()), Block.UPDATE_CLIENTS);
            st = getBlockState();
        }
        level.sendBlockUpdated(worldPosition, st, st, Block.UPDATE_CLIENTS);
    }

    /** A finished ring locks together (its blocks hide, and this draws it smooth); a broken one comes apart into blocks again. */
    void form(ServerLevel s, RddMultiblock.Frame f) {
        boolean whole = f != null && f.valid && f.origin != null;
        boolean cradle = whole && f.cradled();
        if (cradle != cradled) {
            BlockPos co = f != null && f.origin != null ? f.origin : ringOrigin;
            Direction.Axis ca = f != null && f.origin != null ? f.axis : ringAxis;
            if (co != null) for (BlockPos q : RddMultiblock.cradleCells(co, ca)) {
                BlockState st = s.getBlockState(q);
                if (st.is(RddInstall.RING_FRAME) && st.getValue(RddBlocks.FORMED) != cradle) s.setBlock(q, st.setValue(RddBlocks.FORMED, cradle), Block.UPDATE_ALL);
            }
            cradled = cradle;
            setChanged();
            resync();
        }
        if (whole && f.origin.equals(ringOrigin) && f.axis == ringAxis) return;
        if (ringOrigin != null) setFormed(s, ringOrigin, ringAxis, false);
        ringOrigin = whole ? f.origin : null;
        if (whole) {
            ringAxis = f.axis;
            tier = f.tier;
            setFormed(s, ringOrigin, ringAxis, true);
            s.playSound(null, BlockPos.containing(f.centre()), RddSounds.BOOT, SoundSource.BLOCKS, 1f, 0.6f);
        }
        setChanged();
        resync();
    }

    static void setFormed(ServerLevel s, BlockPos origin, Direction.Axis axis, boolean on) {
        for (int i = 0; i < RddMultiblock.W; i++)
            for (int j = 0; j < RddMultiblock.H; j++) {
                if (!RddMultiblock.ring(i, j)) continue;
                BlockPos q = RddMultiblock.Frame.at(origin, axis, i, j);
                BlockState st = s.getBlockState(q);
                if (st.hasProperty(RddBlocks.FORMED) && st.getValue(RddBlocks.FORMED) != on) s.setBlock(q, st.setValue(RddBlocks.FORMED, on), Block.UPDATE_ALL);
            }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (ringOrigin != null && level instanceof ServerLevel s) {
            setFormed(s, ringOrigin, ringAxis, false);
            for (BlockPos q : RddMultiblock.cradleCells(ringOrigin, ringAxis)) {
                BlockState st = s.getBlockState(q);
                if (st.is(RddInstall.RING_FRAME) && st.getValue(RddBlocks.FORMED)) s.setBlock(q, st.setValue(RddBlocks.FORMED, false), Block.UPDATE_ALL);
            }
        }
        if (portal >= 0 && level instanceof ServerLevel s) RddPortals.close(s.getServer(), portal);
        if (!cassette.isEmpty() && level != null) net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, cassette);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    // ---------------------------------------------------------------- for the renderer (client side)

    public BlockPos ringOrigin() { return ringOrigin; }

    public Direction.Axis ringAxis() { return ringAxis; }

    public int tier() { return tier; }

    public long stageStart() { return stageStart; }

    public int stageLength() { return stageLength; }

    public boolean outward() { return outward; }

    public boolean cradled() { return cradled; }

    /** One of a rudimentary machine's scrap parts wears a step (at three it burns out until it's mended). */
    void wear(ServerLevel s) {
        if (frame == null || frame.worn.isEmpty() || s.getRandom().nextDouble() >= RddConfig.get().wearChance) return;
        BlockPos q = frame.worn.get(s.getRandom().nextInt(frame.worn.size()));
        BlockState st = s.getBlockState(q);
        if (!st.hasProperty(RddBlocks.Worn.WEAR)) return;
        int w = Math.min(3, st.getValue(RddBlocks.Worn.WEAR) + 1);
        s.setBlock(q, st.setValue(RddBlocks.Worn.WEAR, w), Block.UPDATE_ALL);
        s.sendParticles(ParticleTypes.SMOKE, q.getX() + 0.5, q.getY() + 0.7, q.getZ() + 0.5, 10, 0.25, 0.25, 0.25, 0.01);
        addLog(Component.translatable(w >= 3 ? "rdd.backrooms.log.burnt" : "rdd.backrooms.log.worn", st.getBlock().getName()).getString());
    }

    /** How many shocks have been given (tests). */
    public static int shocks;

    /** A jolt to anyone right by the frame: it hurts, and never kills at full health. */
    void shock(ServerLevel s) {
        if (frame == null) return;
        Vec3 c = frame.centre();
        AABB box = new AABB(c, c).inflate(6, 9, 6);
        for (ServerPlayer p : s.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (p.isCreative() || p.isSpectator()) continue;
            float dmg = Math.min(4f + tier, p.getHealth() - 1f);
            if (dmg > 0) p.hurtServer(s, s.damageSources().lightningBolt(), dmg);
            shocks++;
            s.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 20, 0.3, 0.6, 0.3, 0.2);
            p.sendOverlayMessage(Component.translatable("rdd.backrooms.shocked"));
        }
        s.playSound(null, BlockPos.containing(c), RddSounds.SHOCK, SoundSource.BLOCKS, 1.5f, 1f);
    }

    /** The machine's effects on the room as it builds: sparks at the coils, a shimmer in the opening, nearby lights stuttering. */
    void effects(ServerLevel s, RandomSource r) {
        if (frame == null || frame.origin == null) return;
        long t = s.getGameTime();
        int every = switch (stage) { case INIT -> 20; case SYNC -> 8; case UNSTABLE -> 4; case FORMING -> 3; default -> 10; };
        if (t % every != 0) return;
        // the coils
        for (int[] ij : RddMultiblock.COILS) {
            BlockPos q = frame.at(ij[0], ij[1]);
            if (stage >= SYNC) s.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 2 + tier, 0.4, 0.4, 0.4, 0.05);
        }
        // the opening, warping
        if (stage >= UNSTABLE && stage < OPEN) {
            DustParticleOptions yellow = new DustParticleOptions(0xE8D27A, 1.2f);
            List<BlockPos> op = frame.opening();
            for (int k = 0; k < 6 + 4 * (stage - UNSTABLE); k++) {
                BlockPos q = op.get(r.nextInt(op.size()));
                s.sendParticles(yellow, q.getX() + r.nextDouble(), q.getY() + r.nextDouble(), q.getZ() + r.nextDouble(), 1, 0, 0, 0, 0);
            }
            if (r.nextInt(3) == 0) s.sendParticles(ParticleTypes.REVERSE_PORTAL, frame.centre().x, frame.centre().y, frame.centre().z, 6, 2, 2, 2, 0.02);
        }
        // the room reacting: lights and redstone nearby flicker and spark
        if (stage >= UNSTABLE && r.nextInt(2) == 0) {
            BlockPos c = BlockPos.containing(frame.centre());
            for (int k = 0; k < 24; k++) {
                BlockPos q = c.offset(r.nextInt(25) - 12, r.nextInt(13) - 3, r.nextInt(25) - 12);
                BlockState st = s.getBlockState(q);
                if (st.getLightEmission() > 0 && !st.is(Rdd.RIFT) || st.isSignalSource()) {
                    s.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.05);
                    if (r.nextInt(3) == 0) s.playSound(null, q, RddSounds.CRACKLE, SoundSource.BLOCKS, 0.4f, 1.4f);
                    break;
                }
            }
        }
        if (stage == SYNC && t % 40 == 0) s.playSound(null, worldPosition, RddSounds.HUM, SoundSource.BLOCKS, 0.6f + 0.1f * stageTick / Math.max(1, stageLength), 0.6f + 0.1f * tier);
    }

    /** Dimensional interference: harmless, but the whole room stutters and the lights go strange for a moment. */
    void interference(ServerLevel s, RandomSource r) {
        addLog(Component.translatable("rdd.backrooms.log.interference").getString());
        Vec3 c = frame.centre();
        s.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 40, 2, 2, 2, 0.05);
        s.playSound(null, BlockPos.containing(c), RddSounds.DISTORT, SoundSource.BLOCKS, 2f, 0.5f);
        for (ServerPlayer p : s.getEntitiesOfClass(ServerPlayer.class, new AABB(c, c).inflate(16)))
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 60, 0, false, false));
    }

    void addLog(String line) {
        String day = "Run " + runs;
        log.add(0, day + ": " + line);
        while (log.size() > 12) log.remove(log.size() - 1);
        setChanged();
    }

    // ---------------------------------------------------------------- the screen

    private static final Map<UUID, BlockPos> VIEWERS = new HashMap<>();

    public static void tickViewers(MinecraftServer server) {
        if (VIEWERS.isEmpty() || server.getTickCount() % 5 != 0) return;
        VIEWERS.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || p.distanceToSqr(Vec3.atCenterOf(e.getValue())) > 144) return true;
            if (!(p.level().getBlockEntity(e.getValue()) instanceof RddController c)) return true;
            c.send(p, false);
            return false;
        });
    }

    public static void clearViewers() {
        VIEWERS.clear();
    }

    CompoundTag snapshot(boolean openScreen) {
        CompoundTag t = new CompoundTag();
        t.putLong("pos", worldPosition.asLong());
        t.putBoolean("open", openScreen);
        if (frame == null) frame = RddMultiblock.check(level, worldPosition);
        int shownTier = stage == IDLE && frame.valid ? frame.tier : tier;
        t.putInt("tier", shownTier);
        t.putInt("screen", getBlockState().getBlock() instanceof RddBlocks.PartOf po ? po.tier() : 1);
        t.putInt("stage", stage);
        t.putInt("stageTick", stageTick);
        t.putInt("stageLength", stageLength);
        int total = 0, done = 0;
        for (int s = INIT; s <= FORMING; s++) {
            int len = stageTicks(s);
            total += len;
            if (stage > s) done += len;
            else if (stage == s) done += stageTick;
        }
        t.putInt("progress", stage == OPEN ? 100 : stage == IDLE ? 0 : 100 * done / Math.max(1, total));
        RddGenerator g = generator();
        t.putInt("power", g == null ? 0 : g.buffer());
        t.putInt("powerCap", g == null ? 0 : g.capacity());
        t.putInt("draw", stage == IDLE ? 0 : (int) Math.round(RddConfig.get().stageDraw[stage - 1] * RddConfig.get().efficiency[tier - 1] * (has(Rdd.ModuleKind.EFFICIENCY) ? 0.75 : 1)));
        t.putInt("stability", (int) stability);
        t.putInt("sync", (int) (stage > SYNC ? 100 : sync));
        t.putInt("heat", (int) heat);
        RddPortals.Portal p = portal >= 0 && level instanceof ServerLevel s ? RddPortals.byId(s.getServer(), portal) : null;
        t.putInt("riftLeft", p == null ? 0 : p.secondsLeft(level.getGameTime()));
        String dest = level.dimension() == Level.OVERWORLD ? "Level 0" : RddPortals.allowedIn(level) ? "Overworld" : "-";
        BlockPos c = frame.origin != null ? frame.floor() : worldPosition;
        if (level.dimension() == Level.OVERWORLD) dest += String.format(" (%d, %d)", Math.floorDiv(c.getX(), RddPortals.SCALE), Math.floorDiv(c.getZ(), RddPortals.SCALE));
        else if (RddPortals.allowedIn(level)) dest += String.format(" (%d, %d)", c.getX() * RddPortals.SCALE, c.getZ() * RddPortals.SCALE);
        t.putString("dest", dest);
        t.putString("status", status);
        t.putBoolean("valid", frame.valid);
        t.putBoolean("allowed", RddPortals.allowedIn(level));
        ListTag probs = new ListTag();
        for (Component pr : frame.problems) probs.add(StringTag.valueOf(pr.getString()));
        t.put("problems", probs);
        ListTag lg = new ListTag();
        for (String l : log) lg.add(StringTag.valueOf(l));
        t.put("log", lg);
        ListTag md = new ListTag();
        for (String m : modules) md.add(StringTag.valueOf(m));
        t.put("modules", md);
        t.putBoolean("on", on);
        t.putInt("powerPct", powerPct);
        t.putInt("fieldPct", fieldPct);
        t.putInt("idealField", idealField());
        t.putInt("towers", frame.towers.size());
        t.putInt("wiredTowers", (int) frame.towers.stream().filter(frame.wiredTowers::contains).count());
        t.putBoolean("generator", frame.generator != null);
        t.putInt("cradle", frame.cradle.size() - frame.cradleMissing.size());
        ListTag cm = new ListTag();
        for (BlockPos q : frame.cradleMissing) cm.add(StringTag.valueOf(q.getX() + ", " + q.getY() + ", " + q.getZ()));
        t.put("cradleMissing", cm);
        t.putInt("input", stage == IDLE ? 0 : draw(level.getRandom()));
        t.putInt("temperature", 18 + (int) (heat * 0.9));
        t.putBoolean("overdrive", powerPct > 100);
        t.putInt("mismatch", (int) mismatch());
        net.lal.backrooms.cassette.Cassettes.describe(t, cassette, burnTick, burnLength, burning);
        t.putString("burnMsg", burnMsg);
        t.putInt("activationSeconds", activationTicks() / 20);
        t.putInt("riftSeconds", riftTicks() / 20);
        ListTag cams = new ListTag();
        for (BlockPos q : Cameras.near(level, worldPosition)) cams.add(net.minecraft.nbt.LongTag.valueOf(q.asLong()));
        t.put("cameras", cams);
        return t;
    }

    /** Test hook: what the screen would be sent. */
    public CompoundTag snapshotForTest() {
        return snapshot(false);
    }

    void send(ServerPlayer p, boolean openScreen) {
        CompoundTag t = snapshot(openScreen);
        net.lal.backrooms.momo.mind.Director.decorateSnapshot(p, t);           // what this player's screen shows that isn't so
        ServerPlayNetworking.send(p, new Rdd.Status(t));
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("stage", stage);
        out.putInt("stageTick", stageTick);
        out.putInt("stageLength", stageLength);
        out.putInt("tier", tier);
        out.putInt("runs", runs);
        out.putDouble("heat", heat);
        out.putDouble("sync", sync);
        out.putDouble("stability", stability);
        out.putLong("portal", portal);
        out.putString("fault", fault.name());
        out.putInt("faultAt", faultAt);
        out.putLong("stageStart", stageStart);
        out.putBoolean("outward", outward);
        if (ringOrigin != null) {
            out.putLong("ring", ringOrigin.asLong());
            out.putString("ringAxis", ringAxis.getName());
        }
        out.putString("status", status);
        out.putBoolean("on", on);
        out.putBoolean("cradled", cradled);
        out.putInt("powerPct", powerPct);
        out.putInt("fieldPct", fieldPct);
        if (!cassette.isEmpty()) out.store("cassette", ItemStack.CODEC, cassette);
        out.store("log", Codec.STRING.listOf(), List.copyOf(log));
        out.store("modules", Codec.STRING.listOf(), List.copyOf(modules));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        stage = in.getIntOr("stage", 0);
        stageTick = in.getIntOr("stageTick", 0);
        stageLength = in.getIntOr("stageLength", 0);
        tier = Math.max(1, Math.min(3, in.getIntOr("tier", 1)));
        runs = in.getIntOr("runs", 0);
        heat = in.getDoubleOr("heat", 0);
        sync = in.getDoubleOr("sync", 0);
        stability = in.getDoubleOr("stability", 100);
        portal = in.getLongOr("portal", -1);
        try { fault = Fault.valueOf(in.getStringOr("fault", "NONE")); } catch (IllegalArgumentException e) { fault = Fault.NONE; }
        faultAt = in.getIntOr("faultAt", -1);
        stageStart = in.getLongOr("stageStart", 0);
        outward = in.getBooleanOr("outward", false);
        long ring = in.getLongOr("ring", Long.MIN_VALUE);
        ringOrigin = ring == Long.MIN_VALUE ? null : BlockPos.of(ring);
        ringAxis = "z".equals(in.getStringOr("ringAxis", "x")) ? Direction.Axis.Z : Direction.Axis.X;
        status = in.getStringOr("status", "idle");
        on = in.getBooleanOr("on", false);
        cradled = in.getBooleanOr("cradled", false);
        powerPct = in.getIntOr("powerPct", 0);
        fieldPct = in.getIntOr("fieldPct", 0);
        cassette = in.read("cassette", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        log.clear();
        log.addAll(in.read("log", Codec.STRING.listOf()).orElse(List.of()));
        modules.clear();
        modules.addAll(in.read("modules", Codec.STRING.listOf()).orElse(List.of()));
    }
}
