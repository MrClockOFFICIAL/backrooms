package net.lal.backrooms.panel;

import net.lal.backrooms.Locator;
import net.lal.backrooms.rdd.Lore;

/** What a viewer isn't told of, asked of the places that already know: a level is secret if {@link Locator#LEVELS} says so. */
public final class Secrets {
    private Secrets() {}

    /** A paper's place, or a level's word. */
    public static boolean place(String word) {
        Locator.Lvl l = word == null ? null : Locator.level(word);
        return l != null && l.secret();
    }

    /** The creatures that are secrets, or that live only in a secret level (a test checks that each of them is real). */
    public static final java.util.Set<String> CREATURES = java.util.Set.of("oosna", "lattice_core", "lodger", "wallflower", "clock_man", "suburb_car", "baylin");

    /** Events that would tell of one of them. */
    public static boolean event(String id) { return id.equals("lodger"); }

    public static boolean entity(String id) { return CREATURES.contains(id); }
}
