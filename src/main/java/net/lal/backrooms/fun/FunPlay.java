package net.lal.backrooms.fun;

import java.util.Random;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.fun.FunPits.Hole;
import net.lal.backrooms.fun.FunPits.Pit;
import net.lal.backrooms.fun.FunPits.Zone;
import net.lal.backrooms.fun.FunPlan.Room;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Builds the inside of a Play Room: frames to climb with slides off them, a bounce house, foam, toys, and the pits. */
final class FunPlay {
    interface Set { void at(int x, int y, int z, BlockState s); }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final FunPlan p;
    private final Room m;
    private final Set set;
    private final int wear;
    private final Random r;

    FunPlay(FunPlan p, Room m, Set set, int wear) { this.p = p; this.m = m; this.set = set; this.wear = wear; r = new Random(m.roll ^ 0x9A3); }

    private BlockState hued(Block b, int hue) { return b.defaultBlockState().setValue(FunBlocks.HUE, Math.floorMod(hue, 6)).setValue(FunBlocks.WEAR, wear); }

    private BlockState net(int f) { return FunBlocks.NET.defaultBlockState().setValue(LadderBlock.FACING, FunRooms.FACES[f]); }

    void build() {
        for (int x = m.x0 + 1; x < m.x1; x++) for (int z = m.z0 + 1; z < m.z1; z++) if (((x - m.x0) / 6 + (z - m.z0) / 6) % 5 == 0) set.at(x, 0, z, hued(FunBlocks.FOAM, x / 2 + z / 2));
        for (Zone z : FunPits.zones(p, m)) switch (z.part()) {
            case FRAME -> frame(z);
            case BOUNCE -> bounce(z);
            case FOAM -> foam(z);
            case TOYS -> toys(z);
            default -> { }
        }
        for (Hole h : FunPits.holes(p)) if (h.x0() > m.x0 && h.x1() < m.x1 && h.z0() > m.z0 && h.z1() < m.z1) pit(h);
        lamps();
    }

    private void pit(Hole h) {
        int hue = r.nextInt(6);
        for (int x = h.x0() - 1; x <= h.x1() + 1; x++) for (int z = h.z0() - 1; z <= h.z1() + 1; z++) {
            boolean rim = x < h.x0() || x > h.x1() || z < h.z0() || z > h.z1();
            if (rim) {
                if ((x + z) % 7 != 0) set.at(x, 1, z, hued(FunBlocks.BLOCK, hue + (x + z & 1)));                  // a low padded wall, with gaps in it
                for (int y = 0; y >= -h.depth(); y--) set.at(x, y, z, y > -5 && h.kind() != Pit.NET ? hued(FunBlocks.BLOCK, hue) : FunBlocks.SHAFT.defaultBlockState());
                continue;
            }
            for (int y = 0; y > -h.depth(); y--) set.at(x, y, z, h.kind() == Pit.NET ? y > -h.depth() + 3 ? y == 0 ? FunBlocks.NET_FLAT.defaultBlockState() : AIR : balls(y) : balls(y));
            set.at(x, -h.depth(), z, FunBlocks.SHAFT.defaultBlockState());
        }
    }

    static BlockState balls(int y) { return FunBlocks.BALLS.defaultBlockState().setValue(FunBalls.DEEP, y < -5); }

    /** Floors four apart on posts, nets up the outside, a hole and a net from each to the next, and slides off the upper ones. */
    private void frame(Zone z) {
        int w = Math.min(11, z.x1() - z.x0() + 1), d = Math.min(11, z.z1() - z.z0() + 1), floors = Math.min(5, (m.high - 3) / 4), x0 = z.x0(), z0 = z.z0(), x1 = x0 + w - 1, z1 = z0 + d - 1;
        for (int k = 1; k <= floors; k++) {
            int y = k * 4;
            for (int x = x0; x <= x1; x++) for (int v = z0; v <= z1; v++) {
                boolean post = (x == x0 || x == x1 || x == (x0 + x1) / 2) && (v == z0 || v == z1 || v == (z0 + z1) / 2) && !(x == (x0 + x1) / 2 && v == (z0 + z1) / 2);
                if (post) for (int q = y - 3; q < y; q++) set.at(x, q, v, hued(FunBlocks.BLOCK, k));
                set.at(x, y, v, hued(FunBlocks.FOAM, k + x / 3 + v / 3));
                boolean edge = x == x0 || x == x1 || v == z0 || v == z1;
                if (edge && !post && k > 1) for (int q = y - 3; q < y; q++) set.at(x, q, v, net(v == z0 ? 2 : v == z1 ? 0 : x == x0 ? 1 : 3));    // held in on every side, once you're off the ground
            }
        }
        for (int k = 1; k <= floors; k++) {                                                    // the way up: a net on a padded pillar, in alternate corners
            int cx = k % 2 == 1 ? x0 + 2 : x1 - 2, cz = z0 + 2 + (k % 3);
            for (int q = k * 4 - 3; q <= k * 4; q++) { set.at(cx, q, cz + 1, hued(FunBlocks.BLOCK, 2)); set.at(cx, q, cz, net(0)); }
        }
        // a rail round the top, and a slide from it or from the floor below, whichever has room to come down in
        for (int x = x0; x <= x1; x++) for (int v = z0; v <= z1; v++) if (x == x0 || x == x1 || v == z0 || v == z1) set.at(x, floors * 4 + 1, v, net(v == z0 ? 2 : v == z1 ? 0 : x == x0 ? 1 : 3));
        for (int k = floors, n = 0; k >= 1 && n < 2; k--) if (slide(x1, z0 + 1 + n * 3, 1, k * 4) || slide(x0, z0 + 1 + n * 3, 3, k * 4)) n++;
    }

    /** A slide two wide from a floor at height y, starting past the edge cell, going down the way f. */
    private boolean slide(int ex, int z, int f, int y) {
        int dx = FunPlan.DX[f], hue = r.nextInt(3);
        for (int q = 1; q <= y + 1; q++) for (int s = 0; s < 2; s++) { int x = ex + dx * q; if (x <= m.x0 + 1 || x >= m.x1 - 1 || q > y - 4 && FunPits.over(p, x, z + s) && y - q + 1 < 3) return false; }
        for (int s = 0; s < 2; s++) {
            for (int h = 1; h < 4; h++) set.at(ex, y + h, z + s, AIR);
            for (int q = 1; q <= y; q++) {
                int x = ex + dx * q, h = y - q + 1;
                set.at(x, h, z + s, FunBlocks.SLIDE.defaultBlockState().setValue(FunBalls.Slide.FACING, FunRooms.FACES[f]).setValue(FunBlocks.HUE, hue));
                if (h > 1) set.at(x, h - 1, z + s, hued(FunBlocks.BLOCK, hue));
                for (int c = 1; c <= 3; c++) set.at(x, h + c, z + s, AIR);
            }
        }
        return true;
    }

    /** A castle of air: a floor that bounces, fat walls, towers, and one way in. */
    private void bounce(Zone z) {
        int x0 = z.x0(), z0 = z.z0(), x1 = Math.min(z.x1(), x0 + 11), z1 = Math.min(z.z1(), z0 + 11), hue = r.nextInt(6);
        if (m.step >= 3 && Math.floorMod(m.roll, 3) != 0) { sagging(x0, z0, x1, z1, hue); return; }
        for (int x = x0; x <= x1; x++) for (int v = z0; v <= z1; v++) {
            boolean edge = x == x0 || x == x1 || v == z0 || v == z1, tower = (x < x0 + 2 || x > x1 - 2) && (v < z0 + 2 || v > z1 - 2);
            set.at(x, 1, v, hued(FunBlocks.INFLATE, edge ? hue : 1));
            if (tower) for (int y = 2; y <= 7; y++) set.at(x, y, v, hued(FunBlocks.INFLATE, y == 7 ? 2 : hue + 1));
            else if (edge) for (int y = 2; y <= 5; y++) {
                boolean door = v == z1 && Math.abs(x - (x0 + x1) / 2) < 1 && y < 4;
                if (!door) set.at(x, y, v, y == 5 || y == 2 ? hued(FunBlocks.INFLATE, hue) : net(v == z0 ? 2 : v == z1 ? 0 : x == x0 ? 1 : 3));      // (and mesh, so you can't quite see who's in there)
            } else set.at(x, 6, v, hued(FunBlocks.INFLATE, hue + (x + v) % 2 * 2));
        }
        set.at((x0 + x1) / 2, 1, z1, hued(FunBlocks.INFLATE, 2));
        if (z1 + 1 < z.z1() && x1 - x0 > 7 && (slide(x1, z0 + 4, 1, 6) || slide(x0, z0 + 4, 3, 6))) for (int y = 1; y <= 6; y++) set.at(x0 + 3, y, z1 + 1, net(2));       // a slide off its roof, and a net up to it
        if (r.nextInt(3) == 0) set.at((x0 + x1) / 2, 5, (z0 + z1) / 2, FunProps.state("balloon_black", Direction.NORTH, 0));
    }

    /** The same, with most of the air gone: the towers have slumped, and the roof hangs so low you have to duck under its folds. */
    private void sagging(int x0, int z0, int x1, int z1, int hue) {
        int mid = (x0 + x1) / 2;
        for (int x = x0; x <= x1; x++) for (int v = z0; v <= z1; v++) {
            boolean edge = x == x0 || x == x1 || v == z0 || v == z1, tower = (x < x0 + 2 || x > x1 - 2) && (v < z0 + 2 || v > z1 - 2);
            set.at(x, 1, v, hued(FunBlocks.INFLATE, edge ? hue : 1));
            if (tower) for (int y = 2, h = 3 + FunPlan.dice(3, m.roll, x, v); y <= h; y++) set.at(x, y, v, hued(FunBlocks.INFLATE, hue + 1));
            else if (edge) { for (int y = 2; y <= 4; y++) if (!(v == z1 && x == mid && y < 4)) set.at(x, y, v, hued(FunBlocks.INFLATE, hue)); }
            else {
                set.at(x, 4, v, hued(FunBlocks.INFLATE, hue + (x + v) % 2 * 2));
                if (v < z1 - 1 && FunPlan.dice(5, m.roll, x / 2, v / 2, 0x5A6) < 3) set.at(x, 3, v, FunProps.state("bounce_sag", FunRooms.FACES[(x / 2 + v / 2) & 3], 0));
            }
        }
        set.at(mid, 1, z1, hued(FunBlocks.INFLATE, 2));
    }

    /** Steps and heaps of foam to climb on, with a crawl hole through them. */
    private void foam(Zone z) {
        int cx = (z.x0() + z.x1()) / 2, cz = (z.z0() + z.z1()) / 2;
        for (int x = z.x0(); x <= z.x1(); x++) for (int v = z.z0(); v <= z.z1(); v++) {
            int h = Math.min(7, 7 - (Math.max(Math.abs(x - cx), Math.abs(v - cz))) + (FunPlan.dice(3, m.roll, x / 2, v / 2) == 0 ? 1 : 0));
            for (int y = 1; y <= h; y++) if (!(v == cz && y == 1)) set.at(x, y, v, hued(FunBlocks.BLOCK, x / 2 + v / 2 + y));
        }
    }

    private void toys(Zone z) {
        String[] of = {"rocking_horse", "trampoline", "arcade", "beanbag", "roller", "trampoline", "arcade_off", "stool", "ring_seat", "ring_seat", "circle_mat"};
        int end = z.z1();
        if (z.x1() - z.x0() >= 9 && z.z1() - z.z0() >= 8) { bridge(z); end -= 5; }
        for (int x = z.x0(); x + 1 <= z.x1(); x += 4) for (int v = z.z0() + 1; v + 1 <= end; v += 4) {
            String n = of[r.nextInt(of.length)];
            var parts = FunProps.spec(n).parts();
            for (int q = 0; q < parts.size(); q++) { var o = parts.get(q); set.at(x + o.x(), 1 + o.y(), v + o.z(), FunProps.state(n, Direction.NORTH, q)); }
        }
    }

    /** Two foam towers with steps up them, and a rope bridge from one to the other. */
    private void bridge(Zone z) {
        int v = z.z1() - 1, x0 = z.x0(), x1 = Math.min(z.x1(), x0 + 13), hue = r.nextInt(6);
        for (int s = 0; s < 2; s++) for (int a = 0; a < 2; a++) {
            int x = s == 0 ? x0 + a : x1 - a;
            for (int b = 0; b < 2; b++) for (int y = 1; y <= 3; y++) set.at(x, y, v + b, hued(FunBlocks.BLOCK, hue + y));
            for (int q = 1; q <= 2; q++) for (int y = 1; y <= 3 - q; y++) set.at(x, y, v - q, hued(FunBlocks.BLOCK, hue + q + y));
        }
        for (int x = x0 + 2; x <= x1 - 2; x++) set.at(x, 3, v, FunProps.state("bridge", Direction.NORTH, 0));
    }

    /** The ceiling is too high for its lights to do much: there are lamps in the walls as well. */
    private void lamps() {
        for (int x = m.x0 + 1; x < m.x1; x++) for (int z = m.z0 + 1; z < m.z1; z++) if ((x - m.x0) % 7 == 3 && (z - m.z0) % 7 == 3) set.at(x, m.high + 1, z, lamp(0, x, z));
        for (int y = 5; y < m.high; y += 7) {
            for (int x = m.x0 + 4; x < m.x1 - 2; x += 6) { set.at(x, y, m.z0 + (m.z0 > 0 ? 0 : 1), lamp(2, x, y)); set.at(x, y, m.z1 < FunPlan.S ? m.z1 : m.z1 - 1, lamp(2, x, y + 50)); }
            for (int z = m.z0 + 4; z < m.z1 - 2; z += 6) { set.at(m.x0, y, z, lamp(2, z, y + 100)); set.at(m.x1 < FunPlan.S ? m.x1 : m.x1 - 1, y, z, lamp(2, z, y + 150)); }
        }
    }

    private BlockState lamp(int style, int a, int b) {
        int d = FunPlan.dice(100, m.roll, a, b, 0x1A), out = new int[]{0, 17, 33, 50, 66}[m.step - 1];
        if (d < out / 2) return FunBlocks.LIGHT.defaultBlockState().setValue(LightPanelBlock.STYLE, style).setValue(LightPanelBlock.LIT, false).setValue(LightPanelBlock.SWITCHED_OFF, true);
        return (d < out ? FunBlocks.LIGHT_FLICKER : FunBlocks.LIGHT).defaultBlockState().setValue(LightPanelBlock.STYLE, style);
    }
}
