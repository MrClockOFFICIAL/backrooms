package net.lal.backrooms.collective.plan;

/** Furniture and machines from other levels, and which blocks each fills when it looks north. (Written by tools/make_collective_copies.py: change that, not this.) */
public final class Things {
    public static final String[] NAMES = {"lh_bed_blue", "lh_bed_pink", "lh_side_lamp", "lh_floor_lamp", "lh_wardrobe", "lh_dresser", "lh_chair", "lh_picture_same", "lh_tv_old", "lh_tv_stand", "lh_sofa_grey", "lh_armchair_grey", "lh_table_set", "lh_fridge", "lh_stove", "lh_counter_white", "lh_bathtub", "lh_toilet", "lh_crib", "lh_clock", "of_desk_crt_off", "of_desk_papers", "of_chair", "of_files_a", "of_files_b", "of_lateral", "of_shelf_archive", "of_boxes", "of_box", "of_bin", "of_plant", "of_sofa", "of_table_coffee", "of_radiator", "of_mail_slots", "of_cooler", "of_boiler", "of_tank", "of_pump", "of_air_unit", "of_press", "of_gauges", "of_switchboard", "of_exchange", "of_pay_machine", "of_screen", "studio_theatre_seat", "studio_theatre_seat_up", "studio_podium", "studio_grand_piano", "studio_mic"};
    static final boolean[] SOLID = {true, true, true, true, true, true, true, false, true, true, true, true, true, true, true, true, true, true, true, false, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, false, true, true, true, false, true, true, true, true, false};
    static final int[][][] PARTS = {
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}},
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}, {1, 0, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}, {0, 1, 0}, {0, 1, 1}, {1, 1, 0}, {1, 1, 1}, {0, 2, 0}, {0, 2, 1}, {1, 2, 0}, {1, 2, 1}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}, {2, 0, 0}, {2, 0, 1}, {0, 1, 0}, {0, 1, 1}, {1, 1, 0}, {1, 1, 1}, {2, 1, 0}, {2, 1, 1}},
            {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {1, 0, 1}, {2, 0, 0}, {2, 0, 1}, {0, 1, 0}, {0, 1, 1}, {1, 1, 0}, {1, 1, 1}, {2, 1, 0}, {2, 1, 1}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {2, 0, 0}, {0, 1, 0}, {1, 1, 0}, {2, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}, {0, 1, 0}},
            {{0, 0, 0}},
            {{0, 0, 0}, {0, 0, 1}, {0, 0, 2}, {1, 0, 0}, {1, 0, 1}, {1, 0, 2}, {0, 1, 0}, {0, 1, 1}, {0, 1, 2}, {1, 1, 0}, {1, 1, 1}, {1, 1, 2}},
            {{0, 0, 0}, {0, 1, 0}}};
    /** Codes from here up are things: 128 each (cast in concrete or not, which way it looks, which part of it). */
    public static final int FIRST = 0x5000;

    private Things() {}

    static int id(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        throw new IllegalArgumentException(name);
    }

    static short code(int id, boolean real, int d, int part) { return (short) (FIRST + (id << 7 | (real ? 64 : 0) | d << 4 | part)); }

    /** Stands a thing in an opening, looking to side {@code d} (what plans it sees to it that there's room). */
    static void put(Vox v, String name, int x, int y, int z, int d, boolean real) {
        int id = id(name);
        for (int k = 0; k < PARTS[id].length; k++) { int[] p = PARTS[id][k]; v.place(x + dx(p, d), y + p[1], z + dz(p, d), code(id, real, d, k)); }
    }

    static int dx(int[] p, int d) { return switch (d) { case 2 -> -p[0]; case 1 -> -p[2]; case 3 -> p[2]; default -> p[0]; }; }

    static int dz(int[] p, int d) { return switch (d) { case 2 -> -p[2]; case 1 -> p[0]; case 3 -> -p[0]; default -> p[2]; }; }
}
