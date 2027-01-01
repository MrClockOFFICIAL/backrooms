package net.lal.backrooms.fisher_mill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Direction;

/**
 * The Fisher Mill's plan, in blocks from the mill's corner: every room, door, stair and column.
 * It's the author's approved layout ({@code docs/fisher_mill_research/plan/layout.py}), number for
 * number; change it there first, check it with {@code verify.py}, then here.
 *
 * <p>x runs west to east 0..149, z north to south 0..124. Floors are numbered 1 to 15 as painted
 * on the walls; floor {@code n}'s floor blocks are at height {@code (n - 1) * 5}. The basement's
 * are at -7. A low wing (floors 1 to 4) stands beside a tower (1 to 15); they join on floor 1
 * and by Stair B only. A bridge runs from the tower's floor 11 down to a gallery over the silos.
 */
public final class MillLayout {
    public static final int W = 150, D = 125, FLOORS = 15, FH = 5, BASEMENT = 7, GALLERY_Y = 40;

    /** What a room's walls and floor are like. */
    public enum Zone { WING, OLD, TOWER, GALLERY }

    public enum Columns { NONE, OCTAGON, SQUARE, ROUND_AND_SQUARE }

    /** A room: {@code floor} 1 to 15 (0 for the gallery), its inside, and a short name for its kind. */
    public record Room(int floor, String id, int x0, int x1, int z0, int z1, String name, Zone zone) {
        public int y() { return floor == 0 ? GALLERY_Y : floorY(floor); }

        public boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }

        public int area() { return (x1 - x0 + 1) * (z1 - z0 + 1); }
    }

    /** A gap in a wall, floor to three blocks up. */
    public record Door(int floor, int x0, int x1, int z0, int z1, String kind) {
        /** Whether you walk through it along x. */
        public boolean alongX() { return x0 == x1 && !(z0 == z1); }
    }

    /** A stair's box: its inside, and the heights of its lowest floor and of the ceiling block at the top. */
    public record Stair(char id, int x0, int x1, int z0, int z1, int y0, int y1) {
        public boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    }

    /** Something to stand on: the block at height {@code y}, a step going up {@code up} or (null) flat. */
    public record Tread(int x, int z, int y, Direction up, char stair) {}

    public static final List<Room> ROOMS = new ArrayList<>();
    public static final List<Door> DOORS = new ArrayList<>();
    public static final List<Stair> STAIRS = List.of(
            new Stair('A', 26, 32, 36, 40, 0, 20), new Stair('B', 70, 78, 46, 47, 15, 25),
            new Stair('C', 141, 147, 60, 64, -BASEMENT, 75), new Stair('D', 90, 100, 72, 74, 25, 35),
            new Stair('E', 119, 125, 48, 52, 25, 35));
    public static final List<Tread> TREADS = new ArrayList<>();
    private static final Map<String, Room> BY_ID = new HashMap<>();
    /** The mill's solid parts: {x0, x1, z0, z1, y0, y1}, rooms and stairs cut out of them. */
    static final int[][] SOLID = {{0, 79, 24, 96, 0, 20}, {78, 149, 36, 88, 0, 75}, {69, 79, 45, 48, 15, 25}};
    /** The bridge's floor in half blocks: from floor 11 at z 36 down to the gallery at z 14, x 135 to 137. */
    public static final int BRIDGE_X0 = 135, BRIDGE_X1 = 137, BRIDGE_Z0 = 14, BRIDGE_Z1 = 36;
    /** The silos' middles along the gallery, and which two are open. */
    public static final int[] SILO_X = {86, 94, 102, 110, 118, 126, 134, 142};
    public static final int SILO_Z = 9, SILO_OPEN_A = 3, SILO_OPEN_B = 4, SILO_BOTTOM = 14, GRAIN_TOP = 18;

    /** Which open silo (its place in {@link #SILO_X}) has this inside it, or -1; the hatch and its ladder count. */
    public static int silo(int x, int y, int z) {
        if (y <= GRAIN_TOP || y > GALLERY_Y) return -1;
        for (int k : new int[]{SILO_OPEN_A, SILO_OPEN_B}) if ((x - SILO_X[k]) * (x - SILO_X[k]) + (z - SILO_Z) * (z - SILO_Z) <= 10) return k;
        return hidden(x, y, z);
    }

    /** The room hidden inside the shut silo next to an open one, and the way through to it: which open silo it belongs to, or -1. It's really there beside only one of the two. */
    public static int hidden(int x, int y, int z) {
        if (y <= GRAIN_TOP || y > GRAIN_TOP + HIDDEN_HIGH) return -1;
        for (int k : new int[]{SILO_OPEN_A, SILO_OPEN_B}) {
            int cx = SILO_X[hiddenBeside(k)];
            if ((x - cx) * (x - cx) + (z - SILO_Z) * (z - SILO_Z) <= 10 || x == (cx + SILO_X[k]) / 2 && z == SILO_Z && y <= GRAIN_TOP + 3) return k;
        }
        return -1;
    }

    /** The shut silo a hidden room would be in, for an open one. */
    public static int hiddenBeside(int open) { return open == SILO_OPEN_A ? open - 1 : open + 1; }

    public static final int HIDDEN_HIGH = 4;

    private MillLayout() {}

    public static int floorY(int floor) {
        return (floor - 1) * FH;
    }

    public static Room room(int floor, String id) {
        return BY_ID.get(floor + ":" + id);
    }

    private static void room(int f, String id, int x0, int x1, int z0, int z1, String name) {
        Room r = new Room(f, id, x0, x1, z0, z1, name, f == 0 ? Zone.GALLERY : id.startsWith("T-") ? Zone.OLD : x0 >= 80 ? Zone.TOWER : Zone.WING);
        ROOMS.add(r);
        BY_ID.put(f + ":" + id, r);
    }

    private static void door(int f, int x0, int x1, int z0, int z1, String kind) {
        DOORS.add(new Door(f, x0, x1, z0, z1, kind));
    }

    private static void tread(int x, int z, int y, Direction up, char stair) {
        TREADS.add(new Tread(x, z, y, up, stair));
    }

    /** Half a storey each way round an open well, in a 7 x 5 box whose floor end is at x0. */
    private static void switchback(char id, int x0, int z0, int y) {
        for (int z = z0; z <= z0 + 1; z++) for (int k = 1; k <= 3; k++) tread(x0 + 1 + k, z, y + k, Direction.EAST, id);
        for (int x = x0 + 5; x <= x0 + 6; x++) for (int z = z0; z < z0 + 5; z++) tread(x, z, y + 3, null, id);
        for (int z = z0 + 3; z <= z0 + 4; z++) {
            tread(x0 + 4, z, y + 4, Direction.WEST, id);
            tread(x0 + 3, z, y + 5, Direction.WEST, id);
        }
    }

    private static void floorEnd(char id, int x0, int z0, int y) {
        for (int x = x0; x <= x0 + 2; x++)
            for (int z = z0; z < z0 + 5; z++) {
                if (x == x0 + 2 && (z < z0 + 2 || y == 0 && z > z0 + 2)) continue;
                tread(x, z, y, null, id);
            }
    }

    static {
        room(1, "FORK", 2, 13, 56, 69, "Forklift room");
        room(1, "HALL-W", 15, 33, 56, 69, "Dark column hall");
        room(1, "SLIDE", 35, 56, 60, 63, "Sliding-door corridor");
        room(1, "STORE-S", 35, 56, 65, 76, "Dark store");
        room(1, "DRIVE", 58, 61, 56, 69, "DRIVE SLOW corridor");
        room(1, "OFFICE", 63, 70, 62, 69, "Wrecked office");
        room(1, "LOBBY", 58, 77, 46, 54, "Shutter lobby");
        room(1, "HALL-COL", 34, 78, 26, 44, "Octagonal column hall");
        room(1, "STORE-NW", 2, 23, 26, 54, "Stores");
        room(1, "STORE-MID", 35, 56, 46, 58, "Stores");
        room(1, "STORE-SW", 2, 56, 78, 94, "Stores");
        room(1, "STORE-SE", 58, 78, 71, 94, "Stores");
        door(1, 14, 14, 62, 63, "opening");
        door(1, 34, 34, 61, 62, "grey double door");
        door(1, 44, 46, 64, 64, "white sliding door");
        door(1, 57, 57, 61, 62, "opening");
        door(1, 62, 62, 65, 66, "white door");
        door(1, 59, 60, 55, 55, "opening");
        door(1, 66, 68, 45, 45, "torn roller shutter");
        door(1, 8, 9, 55, 55, "door");
        door(1, 44, 45, 59, 59, "door");
        door(1, 44, 45, 77, 77, "door");
        door(1, 59, 60, 70, 70, "door");
        String[][] wing = {{"White column hall", "Blower room", "Stores", "Offices", "Column hall, south"},
                {"White column hall", "Workshop", "Stores", "Control rooms", "Column hall, south"},
                {"White column hall", "Stores", "Stores", "Offices", "Ledge hall"}};
        for (int f = 2; f <= 4; f++) {
            String[] n = wing[f - 2];
            room(f, "HALL-N", 34, 78, 26, 44, n[0]);
            room(f, "HALL-S", 25, 56, 76, 94, n[4]);
            room(f, "ROOM-MID", 34, 56, 46, 74, n[1]);
            room(f, "ROOM-E", 58, f < 4 ? 78 : 67, 46, 94, n[2]);
            room(f, "ROOM-W", 2, 23, 26, 94, n[3]);
            room(f, "LINK", 25, 32, 42, 74, "Corridor");
            if (f == 4) {
                room(4, "ROOM-SE", 69, 78, 49, 94, "Stores");
                door(4, 68, 68, 70, 71, "door");
            }
            door(f, 44, 45, 45, 45, "door");
            door(f, 60, 61, 45, 45, "door");
            door(f, 33, 33, 60, 61, "opening");
            door(f, 57, 57, 60, 61, "door");
            door(f, 28, 29, 75, 75, "opening");
            door(f, 24, 24, 58, 59, "door");
            door(f, 44, 45, 75, 75, "door");
        }
        room(1, "T-PASS", 80, 139, 38, 43, "Old passage");
        room(1, "T-LOBBY", 132, 139, 45, 68, "Stair lobby");
        room(1, "T-OLD", 80, 130, 45, 86, "Old rooms");
        door(1, 79, 79, 40, 41, "heavy sliding door");
        door(1, 135, 136, 44, 44, "opening");
        door(1, 100, 101, 44, 44, "taped door");
        String[] old = {"Old lagged-pipe hall", "Old hall and rubble corridor", "Old storage hall"};
        for (int f = 2; f <= 4; f++) {
            room(f, "T-LAND", 132, 139, 56, 68, "Landing");
            room(f, "T-OLD", 80, 130, 38, 86, old[f - 2]);
            door(f, 131, 131, 62, 63, "taped door");
        }
        room(5, "HALL-MACH", 80, 117, 38, 72, "Machine floor");
        room(5, "ROOM-WIN", 119, 130, 38, 50, "Window room");
        room(5, "LOBBY-VAT", 119, 139, 52, 72, "Vat lobby");
        room(5, "STORE", 80, 139, 74, 86, "Stores");
        room(5, "ROOM-NE", 132, 139, 38, 50, "Duct room");
        door(5, 118, 118, 42, 43, "grey door");
        door(5, 118, 118, 60, 61, "opening");
        door(5, 124, 125, 51, 51, "opening");
        door(5, 100, 101, 73, 73, "door");
        door(5, 135, 136, 51, 51, "door");
        room(6, "HALL-BIN", 80, 115, 38, 70, "Bin hall");
        room(6, "HOPPER", 117, 139, 38, 46, "Hopper room");
        room(6, "LOBBY", 127, 139, 48, 70, "Landing lobby");
        room(6, "STORE", 102, 139, 72, 86, "Stores");
        door(6, 116, 116, 42, 43, "opening");
        door(6, 133, 134, 47, 47, "opening");
        door(6, 108, 109, 71, 71, "door");
        room(7, "HALL-COL", 80, 105, 38, 70, "Square-column hall");
        room(7, "SPOUT", 107, 139, 38, 46, "Spout room");
        room(7, "HALL-E", 107, 139, 54, 70, "Dim hall");
        room(7, "STORE", 102, 139, 72, 86, "Stores");
        door(7, 106, 106, 42, 43, "opening");
        door(7, 106, 106, 61, 62, "opening");
        door(7, 110, 111, 71, 71, "door");
        String[] halls = {"Packing", "Roller mills", "Roller mills", "Purifiers", "Sifters", "Bin tops", "Drive floor"};
        for (int f = 8; f <= 14; f++) {
            room(f, "HALL", 80, 130, 38, 86, halls[f - 8]);
            room(f, "LAND", 132, 139, 56, 68, "Landing");
            room(f, "ROOM-N", 132, 139, 38, 54, f == 11 ? "Bridge room" : "Side room");
            room(f, "ROOM-S", 132, 139, 70, 86, "Side room");
            door(f, 131, 131, 62, 63, "opening");
            door(f, 131, 131, 46, 47, "door");
            door(f, 131, 131, 78, 79, "door");
        }
        room(15, "LOBBY", 130, 139, 56, 68, "Top lobby, mesh screen");
        room(15, "DUCT", 108, 128, 50, 74, "Duct room");
        door(15, 129, 129, 62, 63, "yellow frame");
        room(0, "GALLERY", 82, 145, 4, 13, "Gallery over the silos");

        for (int f = 1; f <= 15; f++) floorEnd('C', 141, 60, floorY(f));
        for (int f = 1; f < 15; f++) switchback('C', 141, 60, floorY(f));
        for (int z = 60; z <= 64; z++) tread(141, z, -BASEMENT, null, 'C');
        for (int z = 62; z <= 64; z++) tread(142, z, -BASEMENT, null, 'C');
        for (int z = 60; z <= 61; z++) for (int k = 1; k <= 4; k++) tread(141 + k, z, -BASEMENT + k, Direction.EAST, 'C');
        for (int x = 146; x <= 147; x++) for (int z = 60; z <= 64; z++) tread(x, z, -3, null, 'C');
        for (int z = 63; z <= 64; z++) for (int k = 1; k <= 3; k++) tread(146 - k, z, -3 + k, Direction.WEST, 'C');
        floorEnd('E', 119, 48, floorY(6));
        switchback('E', 119, 48, floorY(6));
        floorEnd('E', 119, 48, floorY(7));
        for (int f = 1; f <= 4; f++) for (int x = 26; x <= 32; x++) for (int z = 39; z <= 40; z++) tread(x, z, floorY(f), null, 'A');
        for (int f = 1; f <= 3; f++) {
            int y = floorY(f);
            for (int x = 26; x <= 27; x++) {
                tread(x, 38, y + 1, Direction.NORTH, 'A');
                tread(x, 36, y + 1, null, 'A');
                tread(x, 37, y + 1, null, 'A');
            }
            for (int z = 36; z <= 37; z++) for (int k = 1; k <= 3; k++) tread(27 + k, z, y + 1 + k, Direction.EAST, 'A');
            for (int x = 31; x <= 32; x++) {
                tread(x, 36, y + 4, null, 'A');
                tread(x, 37, y + 4, null, 'A');
                tread(x, 38, y + 5, Direction.SOUTH, 'A');
            }
        }
        for (int z = 46; z <= 47; z++) {
            for (int x = 70; x <= 71; x++) tread(x, z, floorY(4), null, 'B');
            for (int k = 1; k <= 5; k++) tread(71 + k, z, floorY(4) + k, Direction.EAST, 'B');
            for (int x = 77; x <= 78; x++) tread(x, z, floorY(5), null, 'B');
        }
        for (int z = 72; z <= 74; z++) {
            for (int x = 90; x <= 91; x++) tread(x, z, floorY(6), null, 'D');
            for (int k = 1; k <= 3; k++) tread(91 + k, z, floorY(6) + k, Direction.EAST, 'D');
            for (int x = 95; x <= 96; x++) tread(x, z, floorY(6) + 3, null, 'D');
            for (int k = 1; k <= 2; k++) tread(96 + k, z, floorY(6) + 3 + k, Direction.EAST, 'D');
            for (int x = 99; x <= 100; x++) tread(x, z, floorY(7), null, 'D');
        }
        for (int f = 1; f <= 15; f++) door(f, 140, 140, 62, 63, "yellow frame, floor number");
        for (int f = 1; f <= 4; f++) door(f, 33, 33, 39, 40, "doorway");
        door(4, 70, 71, 45, 45, "opening");
        door(5, 79, 79, 46, 47, "opening");
        door(6, 90, 91, 71, 71, "opening");
        door(7, 99, 100, 71, 71, "opening");
        door(6, 119, 120, 47, 47, "opening");
        door(7, 119, 120, 47, 47, "opening");
        door(11, 135, 137, 37, 37, "bridge door");
    }

    /** What kind of columns a room has, and how far apart they are. */
    public static Columns columns(Room r) {
        return switch (r.floor + ":" + r.id) {
            case "1:HALL-COL" -> Columns.OCTAGON;
            case "1:HALL-W", "2:HALL-N", "3:HALL-N", "4:HALL-N", "2:HALL-S", "3:HALL-S", "4:HALL-S", "5:HALL-MACH", "7:HALL-COL", "7:HALL-E" -> Columns.SQUARE;
            case "6:HALL-BIN" -> Columns.ROUND_AND_SQUARE;
            default -> r.floor >= 8 && r.id.equals("HALL") || r.id.equals("T-OLD") ? Columns.SQUARE : Columns.NONE;
        };
    }

    /** Whether a column stands at (x, z) in this room: about every 6 blocks, 5 on floor 7, and never by a door. */
    public static boolean column(Room r, int x, int z) {
        if (columns(r) == Columns.NONE || !r.has(x, z)) return false;
        int step = r.floor == 7 ? 5 : 6;
        if ((x - r.x0 - 3) % step != 0 || (z - r.z0 - 3) % step != 0 || x < r.x0 + 3 || z < r.z0 + 3 || x > r.x1 - 2 || z > r.z1 - 2) return false;
        for (Door d : DOORS)
            if (d.floor == r.floor && x >= d.x0 - 3 && x <= d.x1 + 3 && z >= d.z0 - 3 && z <= d.z1 + 3) return false;
        return true;
    }

    /** The room on this floor at (x, z), or null. */
    public static Room roomAt(int floor, int x, int z) {
        for (Room r : ROOMS) if (r.floor == floor && r.has(x, z)) return r;
        return null;
    }

    /**
     * Whether someone at height {@code y} (their feet, counted from floor 1's floor blocks) is somewhere real:
     * in a room, a doorway, a stair, the bridge, a silo or the basement, and not on a roof or in the sealed parts between.
     */
    public static boolean real(int x, int y, int z) {
        if (x < 2 || z < 2 || x > W - 3 || z > D - 3) return false;
        if (y < 0) return true;
        for (Stair s : STAIRS) if (s.has(x, z) && y > s.y0 && y < s.y1) return true;
        if (silo(x, y, z) >= 0 || MillAreas.real(x, y, z)) return true;
        if (y > GALLERY_Y && y < GALLERY_Y + FH && roomAt(0, x, z) != null) return true;
        if (x >= BRIDGE_X0 && x <= BRIDGE_X1 && z >= BRIDGE_Z0 && z <= BRIDGE_Z1 + 1) { int top = Math.max(GALLERY_Y, 50 - Math.max(0, BRIDGE_Z1 - z) / 2); return y >= top && y < top + 5; }          // it slopes
        int floor = y / FH + 1, dy = y % FH;
        if (floor > FLOORS || dy == 0) return false;
        if (roomAt(floor, x, z) != null) return true;
        for (Door d : DOORS) if (d.floor == floor && x >= d.x0 && x <= d.x1 && z >= d.z0 && z <= d.z1) return true;
        return false;
    }
}
