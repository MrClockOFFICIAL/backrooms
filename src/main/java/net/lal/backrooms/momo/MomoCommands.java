package net.lal.backrooms.momo;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;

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
 * status, encounters reset|set N, reload (re-reads the config files), debug (her mind, on screen), trigger rare|small NAME or
 * trigger next (something happens now), forget (her memory of your habits).
 */
public final class MomoCommands {
    private MomoCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("momo").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)));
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
                .then(Commands.literal("set").then(Commands.argument("count", IntegerArgument.integer(0, 99)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int n = IntegerArgument.getInteger(c, "count");
                    EncounterTracker t = EncounterTracker.get(c.getSource().getLevel());
                    t.setEncounters(p.getUUID(), n);
                    t.clearCooldowns(p.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal("Encounter count set to " + n + "."), false);
                    return 1;
                }))));
        // her mind: the debug panel, and making things happen now
        var dbg = Commands.literal("debug").executes(c -> {
            boolean on = net.lal.backrooms.momo.mind.MomoDebug.toggle(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal("Momo debug " + (on ? "on" : "off") + "."), false);
            return 1;
        });
        // /momo debug sounds: play her events, or a mood's whole palette, one after another, to listen in game
        var snd = Commands.literal("sounds");
        snd.then(Commands.literal("list").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(net.lal.backrooms.momo.sound.MomoSounds.names().size() + " events: "
                    + String.join(", ", net.lal.backrooms.momo.sound.MomoSounds.names())), false);
            return 1;
        }));
        snd.then(Commands.literal("play").then(Commands.argument("event", net.minecraft.commands.arguments.StringArgument.word())
                .suggests(((net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion) (srv, c, b) -> { for (String t : net.lal.backrooms.momo.sound.MomoSounds.names()) b.suggest(t); return b.buildFuture(); }).toBrigadier())
                .executes(c -> {
                    String n = net.minecraft.commands.arguments.StringArgument.getString(c, "event");
                    int k = net.lal.backrooms.momo.sound.MomoSoundDebug.schedule(c.getSource().getPlayerOrException(), List.of(n), 1);
                    c.getSource().sendSuccess(() -> Component.literal(k == 0 ? "No such event: " + n : "Playing " + n), false);
                    return k;
                })));
        var moods = Commands.literal("mood");
        for (var disp : net.lal.backrooms.momo.mind.Personality.Disposition.values())
            moods.then(Commands.literal(disp.name().toLowerCase()).executes(c -> {
                var names = net.lal.backrooms.momo.sound.MomoSoundDebug.palette(disp);
                int k = net.lal.backrooms.momo.sound.MomoSoundDebug.schedule(c.getSource().getPlayerOrException(), names, 50);
                c.getSource().sendSuccess(() -> Component.literal(disp.name().toLowerCase() + " palette: " + names), false);
                return k;
            }));
        snd.then(moods);
        snd.then(Commands.literal("all").executes(c -> {
            int k = net.lal.backrooms.momo.sound.MomoSoundDebug.schedule(c.getSource().getPlayerOrException(),
                    new java.util.ArrayList<>(net.lal.backrooms.momo.sound.MomoSounds.names()), 36);
            c.getSource().sendSuccess(() -> Component.literal("Playing all " + k + " events, one every 1.8 s."), false);
            return k;
        }));
        dbg.then(snd);
        root.then(dbg);
        var trigger = Commands.literal("trigger");
        var rare = Commands.literal("rare");
        for (net.lal.backrooms.momo.mind.Director.Rare k : net.lal.backrooms.momo.mind.Director.Rare.values())
            rare.then(Commands.literal(k.name().toLowerCase()).executes(c -> fire(c.getSource(), k, null)));
        var small = Commands.literal("small");
        for (net.lal.backrooms.momo.mind.Director.Small k : net.lal.backrooms.momo.mind.Director.Small.values())
            small.then(Commands.literal(k.name().toLowerCase()).executes(c -> fire(c.getSource(), null, k)));
        trigger.then(rare).then(small).then(Commands.literal("next").executes(c -> fire(c.getSource(), null, null)));
        root.then(trigger);
        root.then(Commands.literal("forget").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            net.lal.backrooms.momo.mind.BehavioralMemory.get(c.getSource().getServer()).forget(p.getUUID());
            c.getSource().sendSuccess(() -> Component.literal("Momo's memory of how you behave is gone."), false);
            return 1;
        }));
        root.then(Commands.literal("reload").executes(c -> {
            MomoConfig.load();
            net.lal.backrooms.momo.mind.MindConfig.load();
            c.getSource().sendSuccess(() -> Component.literal("Reloaded " + MomoConfig.path().getFileName()
                    + " (attribute changes apply to newly spawned Momo after a restart)."), false);
            return 1;
        }));
        d.register(root);
    }

    static int fire(CommandSourceStack src, net.lal.backrooms.momo.mind.Director.Rare rare, net.lal.backrooms.momo.mind.Director.Small small) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        String r = net.lal.backrooms.momo.mind.Director.happen(p, p.getRandom(), rare, small);
        src.sendSuccess(() -> Component.literal(r), false);
        return r.startsWith("couldn't") || r.equals("nothing fit") ? 0 : 1;
    }
}
