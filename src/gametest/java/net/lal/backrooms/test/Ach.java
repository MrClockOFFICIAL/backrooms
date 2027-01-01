package net.lal.backrooms.test;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.achieve.Feats;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Writes down every achievement anybody earns in any of the tests ("[ach] ..."), and lets a test ask for the ones that what it has just done should have earned. The tests are
 * mostly in creative, so in them that counts too, but for the tests that are about just that.
 */
public final class Ach implements ModInitializer {
    /** All earned since the world was opened. */
    private static final Set<String> EARNED = Collections.synchronizedSet(new LinkedHashSet<>());

    @Override
    public void onInitialize() {
        Feats.anyone = true;
        ServerLifecycleEvents.SERVER_STARTING.register(s -> EARNED.clear());
        ServerTickEvents.END_SERVER_TICK.register(Ach::look);
    }

    private static void look(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) for (AdvancementHolder a : s.getAdvancements().getAllAdvancements())
            if (ours(a.id()) && !EARNED.contains(a.id().getPath()) && p.getAdvancements().getOrStartProgress(a).isDone()) {
                EARNED.add(a.id().getPath());
                System.out.println("[ach] " + a.id().getPath());
            }
    }

    static Set<String> earned() { return Set.copyOf(EARNED); }

    /** They've all been earned by now, in this test's world, by what really happened in it. */
    public static void check(TestSingleplayerContext w, String... ids) {
        w.getServer().runOnServer(s -> {
            look(s);
            Set<String> missing = new TreeSet<>(List.of(ids));
            missing.removeAll(EARNED);
            if (!missing.isEmpty()) throw new AssertionError("not earned: " + missing + "; earned: " + new TreeSet<>(EARNED));
        });
    }

    /** An achievement of the mod's (and not the recipe book's entry for a recipe, which is an advancement too). */
    static boolean ours(net.minecraft.resources.Identifier i) { return i.getNamespace().equals("backrooms") && !i.getPath().startsWith("recipes/"); }
}
