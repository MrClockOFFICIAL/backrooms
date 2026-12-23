package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.server.level.ServerLevel;

/**
 * Every zone kind of the Deep Poolrooms' main floor (all but the dark, which must not be there): finds a region of it (or builds the plan of one if none is near)
 * and checks that no two open columns side by side differ in floor height by more than one block (every one-block rise gets its stair; a bigger step would be a
 * cliff you cannot climb) unless a wall or post sits between, and that the region's doorways lead onto open floor. (The pool halls, flooded halls, ring tunnels
 * have deliberate cliffs: a pool's wall, a tunnel's ledge; they are counted but not failed.)
 */
public class PoolStepsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v2";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            Poolrooms.pauseBuilding = true;
            List<String> bad = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                PoolBuilder b = Poolrooms.builder(L);
                List<String> out = new ArrayList<>();
                for (int zone = 0; zone <= 20; zone++) {
                    int fx = Integer.MIN_VALUE, fz = 0;
                    for (int rz = -25; rz <= 25 && fx == Integer.MIN_VALUE; rz++)
                        for (int rx = -25; rx <= 25 && fx == Integer.MIN_VALUE; rx++)
                            if (!(rx == 0 && rz == 0) && Poolrooms.zoneOf(L, rx, rz) == zone) {
                                fx = rx;
                                fz = rz;
                            }
                    if (zone == 10) {                                                      // the dark is only below: no region of the main floor may be the dim halls
                        if (fx != Integer.MIN_VALUE) out.add("zone 10 (the dark) is on the main floor at " + fx + "," + fz);
                        continue;
                    }
                    if (fx == Integer.MIN_VALUE) {
                        out.add("zone " + zone + ": no region found within 25");
                        continue;
                    }
                    int cliffs = 0, doors = 0, openCols = 0;
                    String first = "";
                    for (int x = fx * 128; x < fx * 128 + 128; x++)
                        for (int z = fz * 128; z < fz * 128 + 128; z++) {
                            var c = b.column(PoolBuilder.MAIN, x, z);
                            if (c.kind != PoolBuilder.Col.OPEN) continue;
                            openCols++;
                            for (int d = 0; d < 2; d++) {
                                var n = b.column(PoolBuilder.MAIN, x + (d == 0 ? 1 : 0), z + (d == 1 ? 1 : 0));
                                if (n.kind != PoolBuilder.Col.OPEN || c.built || n.built) continue;            // (a stairwell, a basin, the side of a walkway's stair: PoolFloorsClientTest walks those)
                                int lo = Math.max(c.floor, n.floor), hi = Math.min(c.ceil, n.ceil);
                                if (Math.abs(c.floor - n.floor) > 1 && hi - lo >= 3) {
                                    cliffs++;
                                    if (first.isEmpty()) first = " first at " + x + "," + z + " floors " + c.floor + "/" + n.floor;
                                }
                            }
                        }
                    for (int k = 0; k < 4; k++) {                                               // the middle of each region wall's doorway: open?
                        int dx = k == 0 ? 0 : k == 1 ? 127 : 64 + 13 - 64 + 64, dz = k < 2 ? 64 + 13 - 64 + 64 : k == 2 ? 0 : 127;
                        dx = k < 2 ? (k == 0 ? 0 : 127) : 77;
                        dz = k < 2 ? 77 : (k == 2 ? 0 : 127);
                        var w = b.column(PoolBuilder.MAIN, fx * 128 + dx, fz * 128 + dz);
                        if (w.kind == PoolBuilder.Col.OPEN) doors++;
                    }
                    System.out.println("[steps] zone " + zone + " region " + fx + "," + fz + ": " + openCols + " open columns, " + cliffs + " cliffs, " + doors + "/4 doorways open");
                    if (cliffs > 0 && zone != 0 && zone != 1 && zone != 3) out.add("zone " + zone + " has " + cliffs + " cliffs" + first);
                    if (doors < 4) out.add("zone " + zone + ": only " + doors + " of 4 doorways open");
                }
                return out;
            });
            if (!bad.isEmpty()) throw new AssertionError(String.join("; ", bad));
        }
    }
}
