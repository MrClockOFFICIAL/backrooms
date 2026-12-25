package net.lal.backrooms.fun;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.entity.player.Player;

/** Which of their tricks has worked on whom: what has worked is tried less, because you'd know it by now. For as long as the game is open. */
public final class FunMemory {
    public static final int GREETER = 0, AMBUSH = 1, SMOKE = 2;
    private static final Map<UUID, int[]> WORKED = new HashMap<>();

    private FunMemory() {}

    public static void worked(Player p, int trick) { WORKED.computeIfAbsent(p.getUUID(), k -> new int[3])[trick]++; }

    /** 1 if it never has, a half if it did once, and so on. */
    public static float weight(Player p, int trick) { int[] w = WORKED.get(p.getUUID()); return w == null ? 1 : 1f / (1 + w[trick]); }

    static void clear() { WORKED.clear(); }
}
