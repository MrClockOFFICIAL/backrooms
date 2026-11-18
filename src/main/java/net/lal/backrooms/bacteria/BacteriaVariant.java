package net.lal.backrooms.bacteria;

import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/**
 * The kinds of Bacteria. Stats are multipliers on the base values in
 * {@code config/backrooms-bacteria.json}; how often each turns up is set there too.
 * All of them stay under 3 blocks tall so they fit the same doorways.
 */
public enum BacteriaVariant {
    /** The original: black, glossy, relentless. */
    COMMON("common", 1.0, 1.0, 1.0, 1.0f, 20, 0.9),
    /** Thin and rust-brown: fragile, but very fast and quick to strike. */
    SKITTERER("skitterer", 0.55, 1.35, 0.6, 0.88f, 11, 0.6),
    /** Huge-bodied, veined with red: slow, very hard to kill, hits like a truck. */
    HULK("hulk", 1.9, 0.8, 1.6, 1.03f, 30, 1.0),
    /** Ash-pale and utterly silent: no screech, no clicking, no warning from the lights. */
    SHADE("shade", 0.8, 1.1, 0.9, 1.0f, 18, 0.9),
    /** Sickly green-black and weeping: its lash poisons and sickens. */
    BLIGHT("blight", 1.0, 0.95, 0.7, 1.0f, 20, 0.9);

    public final String id;
    public final double health, speed, damage, knockbackResistance;
    public final float scale;
    /** Ticks between attacks. */
    public final int attackInterval;

    BacteriaVariant(String id, double health, double speed, double damage, float scale, int attackInterval, double kbRes) {
        this.id = id;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
        this.scale = scale;
        this.attackInterval = attackInterval;
        this.knockbackResistance = kbRes;
    }

    public Identifier texture() {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID,
                this == COMMON ? "textures/entity/bacteria.png" : "textures/entity/bacteria_" + id + ".png");
    }

    public static BacteriaVariant byId(int i) {
        BacteriaVariant[] all = values();
        return all[Math.floorMod(i, all.length)];
    }

    public static BacteriaVariant byName(String name) {
        for (BacteriaVariant v : values()) if (v.id.equalsIgnoreCase(name)) return v;
        return null;
    }

    /** A random kind, weighted by the config's {@code variantWeights}. */
    public static BacteriaVariant random(RandomSource r) {
        Map<String, Integer> w = BacteriaConfig.get().variantWeights;
        int total = 0;
        for (BacteriaVariant v : values()) total += Math.max(0, w == null ? 1 : w.getOrDefault(v.id, 0));
        if (total <= 0) return COMMON;
        int roll = r.nextInt(total);
        for (BacteriaVariant v : values()) {
            roll -= Math.max(0, w == null ? 1 : w.getOrDefault(v.id, 0));
            if (roll < 0) return v;
        }
        return COMMON;
    }
}
