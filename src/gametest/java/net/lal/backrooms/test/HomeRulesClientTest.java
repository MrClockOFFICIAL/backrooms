package net.lal.backrooms.test;

import java.util.EnumMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomeConfig;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.home.HomePlan.Kind;
import net.lal.backrooms.home.HomeProps;
import net.lal.backrooms.home.HomeRooms;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;

/** Liminal Home's rules, from its plans: how often doors and rooms come up, that stairs line up, that nothing hangs on air or blocks a doorway; and that the settings do what they say. */
public class HomeRulesClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            System.out.println("[homerules] " + sp.getServer().computeOnServer(s -> rules(Home.level(s).getSeed())));
        } finally {
            HomeConfig.set(new HomeConfig());
        }
    }

    private static String rules(long seed) {
        HomeConfig.set(new HomeConfig());
        int S = HomePlan.S, back = 0, front = 0, all = 0, up = 0;
        for (int i = 100; i < 200; i++) for (int j = 100; j < 200; j++) for (int k = 0; k < HomePlan.FLOORS; k++) {
            all++;
            if (HomePlan.wayBack(seed, k, i, j)) back++;
            if (HomePlan.frontDoor(seed, k, i, j)) { front++; if (k < HomePlan.GROUND) throw new AssertionError("a Front Door in a basement"); }
        }
        double b = all / (double) back, f = all / (double) front;
        check(b > 36 && b < 44, "a way back in " + b);
        check(f > 330 && f < 480, "a Front Door in " + f);
        // what's in the rooms: on walls, on floors, clear of doorways; and each sort of room there
        Map<Kind, Integer> rooms = new EnumMap<>(Kind.class);
        int things = 0, hung = 0, links = 0, fronts = 0, streets = 0, suburbs = 0;
        for (int i = 3; i < 15; i++) for (int j = 3; j < 15; j++) for (int k = 0; k < HomePlan.FLOORS; k++) {
            HomePlan p = HomePlan.get(seed, k, i, j);
            for (var a : p.areas) { rooms.merge(a.kind, 1, Integer::sum); if (HomePlan.houseFront(a) >= 0) fronts++; }
            if (p.street == 1) streets++;
            var ways = HomePlan.links(seed, k, i, j);
            if (HomePlan.suburb(seed, k, i, j) == 1) suburbs++;
            if (k < HomePlan.FLOORS - 1 && p.street == 0 && HomePlan.street(seed, k + 1, i, j) == 0 && HomePlan.suburb(seed, k, i, j) == 0 && HomePlan.suburb(seed, k + 1, i, j) == 0 && HomePlan.big(seed, k, i, j) == 0 && HomePlan.big(seed, k + 1, i, j) == 0) { check(!ways.isEmpty(), "no way up from " + k + " " + i + " " + j); links += ways.size(); }
            HomeRooms r = new HomeRooms(p);
            if (p.areas.stream().anyMatch(a -> HomePlan.houseFront(a) >= 0)) check(r.house != null, "a house front with no door in " + k + " " + i + " " + j);
            boolean[][][] at = new boolean[S][8][S];
            for (var t : r.things) for (var q : HomeProps.spec(t.name()).parts()) {
                BlockPos o = StudioProps.offset(q, new net.minecraft.core.Direction[]{net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.WEST}[t.f()]);
                int x = t.x() + o.getX(), y = t.y() + o.getY(), z = t.z() + o.getZ();
                String who = t.name() + " at " + x + "," + y + "," + z + " of " + k + " " + i + " " + j;
                check(HomePlan.in(x, z) && p.cell[x][z] == HomePlan.FREE, who + " is in a wall or over a hole");
                check(!at[x][y][z], who + " is inside something else");
                at[x][y][z] = true;
                things++;
                if (t.y() == 1 && HomeProps.spec(t.name()).solid()) for (var d : p.doors) check(Math.abs(d.x() - x) + Math.abs(d.z() - z) > 1, who + " blocks a doorway");
            }
            for (var t : r.things) if (t.name().startsWith("picture") || t.name().startsWith("sconce") || t.name().equals("clock") || t.name().equals("thermostat") || t.name().equals("doorbell")) {
                int[][] d = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
                check(p.cell[t.x() + d[t.f()][0]][t.z() + d[t.f()][1]] == HomePlan.WALL, t.name() + " hangs on nothing in " + k + " " + i + " " + j);
                hung++;
            }
        }
        for (Kind k : new Kind[]{Kind.HALL, Kind.LIVING, Kind.KITCHEN, Kind.DINING, Kind.BED, Kind.BATH, Kind.BASEMENT, Kind.LAUNDRY, Kind.CLOSET, Kind.GREAT, Kind.SUNROOM, Kind.THEATRE, Kind.ATTIC, Kind.GARAGE, Kind.NOOK, Kind.NORMAL,
                Kind.RENOVATION, Kind.ODD, Kind.BLACK, Kind.STAIRWELL}) check(rooms.getOrDefault(k, 0) > 0, "no " + k);
        check(fronts > 0 && suburbs > 0, "house fronts " + fronts + ", streets " + streets + ", with houses " + suburbs);
        // the settings
        HomeConfig c = new HomeConfig();
        c.floorsUp = 1; c.floorsDown = 2; c.rooms.put("kitchen", 0.); c.frontDoor = 0; c.wayBack = 0; c.basementDarkness = 9;
        HomeConfig.set(c);
        check(HomePlan.LOW == HomePlan.GROUND - 2 && HomePlan.HIGH == HomePlan.GROUND + 1 && HomePlan.DARKER == .1, "floors " + HomePlan.LOW + " to " + HomePlan.HIGH);
        for (int i = 3; i < 9; i++) for (int j = 3; j < 9; j++) {
            check(HomePlan.links(seed, HomePlan.HIGH, i, j).isEmpty() && HomePlan.links(seed, HomePlan.LOW - 1, i, j).isEmpty(), "stairs out of the house");
            for (int k = HomePlan.LOW; k <= HomePlan.HIGH; k++) {
                check(!HomePlan.frontDoor(seed, k, i, j) && !HomePlan.wayBack(seed, k, i, j), "a door that was switched off");
                for (var a : HomePlan.get(seed, k, i, j).areas) check(a.kind != Kind.KITCHEN, "a kitchen, with none wanted");
            }
        }
        return "a way back in " + Math.round(b) + ", a Front Door in " + Math.round(f) + "; " + things + " pieces, " + hung + " on walls, " + links + " ways up, " + fronts + " house fronts, " + streets + " street sections, " + suburbs + " of streets with houses; " + rooms;
    }
}
