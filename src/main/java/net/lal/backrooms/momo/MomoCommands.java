package net.lal.backrooms.momo;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.encounter.EncounterProgression;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /momo: operator tools for testing her. spawn observe|stalk|hunt, apparition,
 * status, encounters reset|set N, reload (re-reads the config file).
 */
public final class MomoCommands {
    private MomoCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("momo").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for (MomoState s : new MomoState[]{MomoState.OBSERVING, MomoState.STALKING, MomoState.HUNTING}) {
            String name = switch (s) { case OBSERVING -> "observe"; case STALKING -> "stalk"; default -> "hunt"; };
            root.then(Commands.literal("spawn").then(Commands.literal(name).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                MomoEntity m = MomoSpawner.spawnMomo(c.getSource().getLevel(), p, s, true);
                c.getSource().sendSuccess(() -> Component.literal(m == null
                        ? "No suitable spot for Momo nearby (she needs room out of your sight)."
                        : "Momo is " + s.name().toLowerCase() + " you."), false);
                return m == null ? 0 : 1;
            })));
        }
        root.then(Commands.literal("apparition").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean ok = MomoSpawner.spawnApparition(c.getSource().getLevel(), p) != null;
            c.getSource().sendSuccess(() -> Component.literal(ok ? "Something is standing far away." : "No spot for an apparition."), false);
            return ok ? 1 : 0;
        }));
        root.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            EncounterTracker.Record r = EncounterTracker.get(c.getSource().getLevel()).get(p.getUUID());
            MomoConfig.Stage st = EncounterProgression.stage(r);
            boolean inside = MomoSpawner.inBackrooms(c.getSource().getLevel(), p);
            c.getSource().sendSuccess(() -> Component.literal("Encounters: " + r.encounters() + " (" + st.note + ")"
                    + "\nRecent: " + r.history() + "\nIn the backrooms: " + inside), false);
            return 1;
        }));
        root.then(Commands.literal("encounters")
                .then(Commands.literal("reset").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    EncounterTracker.get(c.getSource().getLevel()).reset(p.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal("Momo has forgotten you."), false);
                    return 1;
                }))
                .then(Commands.literal("set").then(Commands.argument("count", IntegerArgumentType.integer(0, 99)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int n = IntegerArgumentType.getInteger(c, "count");
                    EncounterTracker t = EncounterTracker.get(c.getSource().getLevel());
                    t.setEncounters(p.getUUID(), n);
                    t.clearCooldowns(p.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal("Encounter count set to " + n + "."), false);
                    return 1;
                }))));
        root.then(Commands.literal("reload").executes(c -> {
            MomoConfig.load();
            c.getSource().sendSuccess(() -> Component.literal("Reloaded " + MomoConfig.path().getFileName()
                    + " (attribute changes apply to newly spawned Momo after a restart)."), false);
            return 1;
        }));
        d.register(root);
    }
}
