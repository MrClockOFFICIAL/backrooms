package net.lal.backrooms.test;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Scans freshly built Level 0 sections for holes in the ceilings (a walkable column with nothing overhead), by the kind of zone they are in. */
public class Level0HolesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        Level0Basement.never = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            int base = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), new BlockPos(30 * BackroomsGenerator.TILE + 100, 1, 30 * BackroomsGenerator.TILE + 100), RandomSource.create(5), false).origin.getY());
            Map<String, Integer> byZone = new TreeMap<>(), totals = new TreeMap<>();
            for (int i = 0; i < 10; i++) {
                final int n = i;
                String res = server.computeOnServer(s -> {
                    Layout P = BackroomsGenerator.generateFloor(s.overworld(), 50 + n, 50 + n * 3, 0, base, null, RandomSource.create(n * 31L));
                    if (P == null) return "";
                    ServerLevel L = s.overworld();
                    StringBuilder sb = new StringBuilder();
                    int[] sample = {0};
                    BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                    for (int x = 1; x < BackroomsGenerator.SIZE - 1; x++) for (int z = 1; z < BackroomsGenerator.SIZE - 1; z++) {
                        if (P.airTop[x][z] < 2 || P.noCeil[x][z] || P.pit[x][z]) continue;
                        int wx = P.origin.getX() + x, wz = P.origin.getZ() + z, y0 = P.origin.getY() + P.fy(x, z) + 1;
                        if (!L.getBlockState(m.set(wx, y0, wz)).isAir()) continue;
                        int y = y0;
                        while (y < y0 + 16 && L.getBlockState(m.set(wx, y, wz)).isAir()) y++;
                        if (y >= y0 + 16) {
                            String v = "?";
                            for (int k = 0; k < P.zones.size(); k++) { int[] zz = P.zones.get(k); if (x >= zz[0] && x <= zz[2] && z >= zz[1] && z <= zz[3]) v = P.zoneVariants.get(k).isEmpty() ? "kind" + zz[4] : P.zoneVariants.get(k); }
                            sb.append(v).append(',');
                            if (sample[0]++ < 14) System.out.println("[holes] sample " + v + " x=" + x + " z=" + z + " airTop=" + P.airTop[x][z] + " ceil=" + P.ceil[x][z] + " fy=" + P.fy(x, z) + " light=" + P.light[x][z] + " hang=" + P.hang[x][z] + " noFloor=" + P.noFloor[x][z] + " y0=" + y0 + " below=" + L.getBlockState(m.set(wx, y0 - 1, wz)).getBlock().getName().getString() + " tile=" + P.tileX + "," + P.tileZ);
                        }
                    }
                    return sb.toString();
                });
                for (String v : res.split(",")) if (!v.isEmpty()) byZone.merge(v, 1, Integer::sum);
            }
            System.out.println("[holes] open-to-the-void columns by zone: " + byZone);
            System.out.printf(Locale.ROOT, "[holes] total %d%n", byZone.values().stream().mapToInt(Integer::intValue).sum());
        }
    }
}
