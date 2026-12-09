package net.lal.backrooms.clock;

/**
 * A clock guy's job (Clockwork Suburbs, Beta 1.1). Each job wears one of the {@link #hat} styles (0 = none: the propeller stays bare); the
 * hats are drawn by ClockManModel and every one of them covers the propeller (stem, bar and blades).
 * Hat styles: 1 police cap, 2 security cap, 3 military helmet, 4 firefighter helmet, 5 medical cap, 6 postal cap, 7 hard hat, 8 chef's hat,
 * 9 cashier's visor, 10 straw hat, 11 beret, 12 flat cap.
 */
public enum Occupation {
    RESIDENT(0), OFFICE(0), MANAGER(0), RECEPTIONIST(0), ACCOUNTANT(0), CLERK(0), ADMIN(0),
    CASHIER(9), GROCER(9), GAS_ATTENDANT(9), SHOP_MANAGER(9), STOCKROOM(9),
    COOK(8), WAITER(8),
    TEACHER(11), LIBRARIAN(11), SCHOOL_ADMIN(11), JANITOR(12),
    MECHANIC(12), ELECTRICIAN(7), PLUMBER(7), BUILDER(7), TECHNICIAN(7), ROAD_WORKER(7),
    LANDSCAPER(10), GARDENER(10), PARK_WORKER(10),
    POSTAL(6), MEDIC(5), FIREFIGHTER(4), MUNICIPAL(12),
    SECURITY(2), POLICE(1), SOLDIER(3);

    public final int hat;

    Occupation(int hat) {
        this.hat = hat;
    }

    public boolean armed() {
        return this == SOLDIER;
    }

    public boolean law() {
        return this == POLICE || this == SECURITY || this == SOLDIER;
    }

    public static Occupation byId(int i) {
        Occupation[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
