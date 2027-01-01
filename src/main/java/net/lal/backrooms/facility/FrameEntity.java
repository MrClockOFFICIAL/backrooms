package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The panels in a frame somebody has built: how big, how they part, in what style; and the small door in the big one, if there is one. Its mind's in the bottom left cell (as somebody in front sees it). */
public class FrameEntity extends Opener {
    /** How it opens: split sideways, lifting, split up and down, or lifting with a door for people in it. */
    public enum Way { SIDEWAYS, LIFT, SPLIT, TWO_STAGE }

    private int w = 5, h = 5, plates;
    private Way way = Way.SIDEWAYS;
    private DoorKind.Style style = DoorKind.Style.values()[0];
    private BlockPos control = BlockPos.ZERO;
    /** The small door. */
    public final DoorMotion small = new DoorMotion();
    public double smallWas;
    /** The wall round it's gone: it's coming down. */
    private boolean going;

    public FrameEntity(BlockPos p, BlockState s) { super(Facility.FRAME_TYPE, p, s); }

    public int w() { return w; }
    public int h() { return h; }
    public Way way() { return way; }
    public DoorKind.Style style() { return style; }
    /** Where the control in its frame is. */
    public BlockPos control() { return worldPosition.offset(control); }

    void begin(int w, int h, Way way, DoorKind.Style style, BlockPos control, int plates) {
        this.w = w; this.h = h; this.way = way; this.style = style; this.plates = plates;
        this.control = control.subtract(worldPosition);
        tell();
    }

    void look(Way w, DoorKind.Style s) { way = w; style = s; tell(); }

    @Override public Direction facing() { return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING); }
    /** Blocks a leaf has to go. */
    private double travel() { return switch (way) { case SIDEWAYS -> w / 2.0; case SPLIT -> h / 2.0; default -> h; }; }
    @Override public int ticks() { return (int) Math.max(40, travel() * 20 / Math.max(.05, FacilityConfig.get().frameSpeed)) + unlock(); }
    @Override protected int unlock() { return 26; }

    @Override
    public Vec3 middle() {
        Direction r = DoorBlock.right(facing());
        return new Vec3(worldPosition.getX() + .5 + r.getStepX() * (w - 1) / 2.0, worldPosition.getY() + h / 2.0, worldPosition.getZ() + .5 + r.getStepZ() * (w - 1) / 2.0);
    }

    @Override
    public List<BlockPos> cells() {
        List<BlockPos> l = new ArrayList<>();
        for (int v = 0; v < h; v++) for (int u = 0; u < w; u++) l.add(FrameBlock.cell(worldPosition, facing(), u, v));
        return l;
    }

    /** Where its leaves are this far open, {x0, y0, x1, y1} from the bottom left corner of the opening, before anything's cut off; the small door's hole isn't taken out. */
    public double[][] at(double a) {
        return switch (way) {
            case SIDEWAYS -> new double[][]{{-a * w / 2, 0, w / 2.0 - a * w / 2, h}, {w / 2.0 + a * w / 2, 0, w + a * w / 2, h}};
            case SPLIT -> new double[][]{{0, -a * h / 2, w, h / 2.0 - a * h / 2}, {0, h / 2.0 + a * h / 2, w, h + a * h / 2}};
            default -> new double[][]{{0, a * h, w, h + a * h}};
        };
    }

    /** Which column the small door's in, or -1. It's two high and slides behind the leaf. */
    public int door() { return way == Way.TWO_STAGE ? w / 2 : -1; }
    boolean isDoor(int u, int v) { return u == door() && v < 2; }

    /** The parts that are solid just now, in the opening: as {@link #at}, cut to it, with the small door's hole taken out as far as it's open. */
    List<double[]> solid(double a) {
        List<double[]> o = new ArrayList<>();
        for (double[] q : at(a)) {
            double x0 = Math.max(0, q[0]), y0 = Math.max(0, q[1]), x1 = Math.min(w, q[2]), y1 = Math.min(h, q[3]);
            if (x1 - x0 < .01 || y1 - y0 < .01) continue;
            int d = door();
            if (d < 0 || small.at <= 0 || a > 0) { o.add(new double[]{x0, y0, x1, y1}); continue; }
            o.add(new double[]{0, 0, d, h});
            o.add(new double[]{d + 1, 0, w, h});
            o.add(new double[]{d, 2, d + 1, h});
            if (small.at < 1) o.add(new double[]{d + small.at, 0, d + 1, 2});
        }
        return o;
    }

    @Override
    public List<AABB> leaves(double a) {
        List<AABB> l = new ArrayList<>();
        for (double[] q : solid(a)) l.add(box(q));
        return l;
    }

    private AABB box(double[] q) {
        double[] a = DoorBlock.turn(q[0], FrameBlock.Z0, facing()), b = DoorBlock.turn(q[2], FrameBlock.Z1, facing());
        return new AABB(a[0], q[1], a[1], b[0], q[3], b[1]).move(worldPosition);
    }

    // ---- being told ----------------------------------------------------------------------------------------------------------------

    @Override
    public String ask(boolean open, By by) {
        if (open && (small.want || small.at > 0)) { small.want = false; tell(); }                                                // (it waits for the small one: see tick)
        return super.ask(open, by);
    }

    /** Used by hand on the small door. */
    void step(Player by, boolean front) {
        if (m.want || m.at > 0 || m.bolts > 0) return;
        String no = null;
        if (!small.want) no = held() ? "lockdown" : locked ? "locked" : guarded(front) ? readers().isEmpty() ? "code" : "card" : null;
        if (no != null) { by.sendOverlayMessage(Component.translatable("door.backrooms." + no)); return; }
        small.want = !small.want;
        tell();
    }

    @Override void hold(BlockPos control, boolean on) { if (on) small.want = false; super.hold(control, on); }
    @Override public boolean sealed() { return super.sealed() && small.at <= 0 && !small.want; }

    /** Whether the wall's still all the way round it. */
    boolean framed() {
        if (level == null) return true;
        for (int u = 0; u < w; u++) for (int v : new int[]{-1, h}) if (!FrameControl.ring(level, FrameBlock.cell(worldPosition, facing(), u, v))) return false;
        for (int v = 0; v < h; v++) for (int u : new int[]{-1, w}) if (!FrameControl.ring(level, FrameBlock.cell(worldPosition, facing(), u, v))) return false;
        return level.getBlockEntity(control()) instanceof FrameControl.Entity;
    }

    /** Open for good: the panels come down where they stood, and what they were made of with them. */
    void down() {
        if (going || !(level instanceof ServerLevel L)) return;
        going = true;
        List<BlockPos> all = cells();
        Vec3 c = middle();
        for (int n = plates; n > 0; n -= 64) Block.popResource(L, BlockPos.containing(c.x, worldPosition.getY(), c.z), new ItemStack(FrameControl.PANEL.get(), Math.min(64, n)));
        plates = 0;
        L.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, c.x, c.y, c.z, 40, w / 4.0, h / 4.0, .4, .05);
        Facility.sound(L, c, "frame_fall", 1);
        gone();
        for (BlockPos p : all) if (L.getBlockState(p).getBlock() instanceof FrameBlock) L.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
    }

    /** Taken down by hand in creative, or by something that empties the place: nothing to give back. */
    void forget() { going = true; }
    boolean going() { return going; }

    @Override
    public String loop() { return "frame_move"; }

    @Override
    void tick() {
        smallWas = small.drawn();
        if (level instanceof ServerLevel L && L.getGameTime() % 20 == 0 && ready(L) && !framed()) { down(); return; }
        if (!small.still()) {
            if (level instanceof ServerLevel L && !small.want && small.at > 0) pinch(L);
            DoorMotion.Did d = small.step(20);
            if (d != DoorMotion.Did.NOTHING) {
                setChanged();
                if (d == DoorMotion.Did.STOP_OPEN || d == DoorMotion.Did.SLAM) shapes();
                if (level instanceof ServerLevel) DoorSounds.did(level, middle(), worldPosition, DoorKind.of("bolted_1x2"), d);
            }
            if (m.want && m.at <= 0 && small.at > 0) return;                                                                      // the big one doesn't go up with the small one standing open
        }
        super.tick();
        if (m.moving() && m.at > 0) {
            if (level.isClientSide()) { if (level.getGameTime() % 5 == 0 && DoorConfig.get().screenShake) DoorFx.shake.accept(middle(), .12f + w * h / 192f * .25f); }
            else if (level.getGameTime() % 34 == 0) Facility.sound(level, middle(), "frame_groan", 1);
        }
    }

    /** All the chunks it's in are there: a wall that isn't loaded isn't one that's gone. */
    private boolean ready(ServerLevel L) { Direction r = DoorBlock.right(facing()); return L.isLoaded(worldPosition.relative(r, -1)) && L.isLoaded(worldPosition.relative(r, w)) && L.isLoaded(control()); }

    private void pinch(ServerLevel L) {
        double a = Math.max(0, small.at - .06);
        AABB b = box(new double[]{door() + a, 0, door() + 1, 2});
        if (L.getEntities((net.minecraft.world.entity.Entity) null, b, e -> e.isAlive() && !e.isSpectator() && e.isPickable()).isEmpty()) return;
        small.want = true;
        small.speed = 0;
        blocked = 40;
        Facility.sound(level, middle(), "door_buzz", 1);
        tell();
    }

    /** What light and paths go by: open cells are open. */
    private void shapes() {
        if (!(level instanceof ServerLevel)) return;
        boolean big = m.at >= 1;
        for (int v = 0; v < h; v++) for (int u = 0; u < w; u++) {
            BlockPos p = FrameBlock.cell(worldPosition, facing(), u, v);
            BlockState s = level.getBlockState(p);
            boolean o = big || isDoor(u, v) && small.at >= 1;
            if (s.getBlock() instanceof FrameBlock && s.getValue(BlockStateProperties.OPEN) != o) level.setBlock(p, s.setValue(BlockStateProperties.OPEN, o), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void did(DoorMotion.Did did) {
        if (level.isClientSide()) {
            Vec3 c = middle();
            Direction r = DoorBlock.right(facing()), f = facing();
            var g = level.getRandom();
            if (did == DoorMotion.Did.CRACK) for (int i = 0; i < w * h / 2; i++) {
                boolean up = way == Way.SIDEWAYS;
                double x = up ? 0 : (g.nextDouble() - .5) * w, y = up ? (g.nextDouble() - .5) * h : way == Way.SPLIT ? 0 : -h / 2.0 + .1, s = g.nextBoolean() ? 1 : -1;
                level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, c.x + r.getStepX() * x + f.getStepX() * s * .5, c.y + y, c.z + r.getStepZ() * x + f.getStepZ() * s * .5, f.getStepX() * s * .08, .01, f.getStepZ() * s * .08);
            }
            if (did == DoorMotion.Did.SLIDE || did == DoorMotion.Did.SLAM || did == DoorMotion.Did.STOP_OPEN) {
                for (int i = 0; i < w * 6; i++) {
                    double x = (g.nextDouble() - .5) * w, z = (g.nextDouble() - .5) * .9;
                    level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.FALLING_DUST, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()),
                            c.x + r.getStepX() * x + f.getStepX() * z, worldPosition.getY() + h - .05, c.z + r.getStepZ() * x + f.getStepZ() * z, 0, 0, 0);
                }
                if (DoorConfig.get().screenShake) DoorFx.shake.accept(c, did == DoorMotion.Did.SLAM ? 1.4f : .7f);
            }
            return;
        }
        if (did == DoorMotion.Did.STOP_OPEN || did == DoorMotion.Did.SLAM) shapes();
        if (did == DoorMotion.Did.CRACK && level instanceof ServerLevel) shapes();
        Facility.sound(level, middle(), "frame_" + did.name().toLowerCase(java.util.Locale.ROOT), 1);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putInt("w", w);
        o.putInt("h", h);
        o.putInt("plates", plates);
        o.putString("way", way.name());
        o.putString("style", style.name());
        o.store("control", BlockPos.CODEC, control);
        o.putBoolean("small_want", small.want);
        o.putDouble("small_at", small.at);
        o.putDouble("small_bolts", small.bolts);
        o.putDouble("small_speed", small.speed);
        o.putInt("small_since", small.since);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        w = Math.clamp(i.getIntOr("w", 5), 1, 16);
        h = Math.clamp(i.getIntOr("h", 5), 1, 12);
        plates = i.getIntOr("plates", 0);
        try { way = Way.valueOf(i.getStringOr("way", "SIDEWAYS")); } catch (IllegalArgumentException e) { way = Way.SIDEWAYS; }
        try { style = DoorKind.Style.valueOf(i.getStringOr("style", "BOLTED")); } catch (IllegalArgumentException e) { style = DoorKind.Style.values()[0]; }
        control = i.read("control", BlockPos.CODEC).orElse(BlockPos.ZERO);
        small.want = i.getBooleanOr("small_want", false);
        small.at = i.getDoubleOr("small_at", 0);
        small.bolts = i.getDoubleOr("small_bolts", 0);
        small.speed = i.getDoubleOr("small_speed", 0);
        small.since = i.getIntOr("small_since", 1000);
    }
}
