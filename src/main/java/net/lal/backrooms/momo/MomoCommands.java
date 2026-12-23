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
        var root = Commands.literal("momo");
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
        phone(root);
        relation(root);
        gift(root);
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
        d.register(operatorsOnly(root));
    }

    /** /momo relation: a player's hidden scores, for operators; and setting them, for testing. */
    private static int give(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String kind, String trap) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
        var k = kind == null ? null : net.lal.backrooms.momo.gift.Gifts.Kind.of(kind);
        var g = net.lal.backrooms.momo.gift.Gifts.leave(p, k, trap);
        if (g == null) {
            c.getSource().sendFailure(Component.literal("Nowhere to put that near " + p.getGameProfile().name() + (trap == null ? "." : " (a " + trap + " gift; not every kind can be every trap, and an edge gift needs a drop of four blocks or more).")));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("momo left a gift for " + p.getGameProfile().name() + ": " + g.kind() + " (" + g.trap() + ") at " + g.pos().toShortString() + ", " + g.place() + "."), false);
        return 1;
    }

    /** /momo gift <player> [type] [real|trap|...]: leaves one near them now, for testing. */
    private static void gift(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        var who = Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> give(c, null, null));
        for (var k : net.lal.backrooms.momo.gift.Gifts.Kind.values()) {
            var kind = Commands.literal(k.id()).executes(c -> give(c, k.id(), null));
            for (String t : net.lal.backrooms.momo.gift.Gifts.TRAPS) kind.then(Commands.literal(t).executes(c -> give(c, k.id(), t)));
            kind.then(Commands.literal("trap").executes(c -> give(c, k.id(), k == net.lal.backrooms.momo.gift.Gifts.Kind.WATER || k == net.lal.backrooms.momo.gift.Gifts.Kind.CRACKERS ? "poison" : "bait")));
            who.then(kind);
        }
        for (String t : net.lal.backrooms.momo.gift.Gifts.TRAPS) who.then(Commands.literal(t).executes(c -> give(c, null, t)));
        root.then(Commands.literal("gift").then(who));
    }

    private static void relation(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        var who = Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
            ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            c.getSource().sendSuccess(() -> Component.literal(net.lal.backrooms.momo.mind.Bonds.describe(p)), false);
            return 1;
        });
        var set = Commands.literal("set");
        for (var k : net.lal.backrooms.momo.mind.Bonds.Score.values())
            set.then(Commands.literal(k.name().toLowerCase()).then(Commands.argument("value", net.minecraft.commands.arguments.DoubleArgument.doubleArg(-100, 100)).executes(c -> {
                ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
                double v = net.minecraft.commands.arguments.DoubleArgument.getDouble(c, "value");
                net.lal.backrooms.momo.mind.Bonds.get(c.getSource().getServer()).set(p.getUUID(), k, v, c.getSource().getServer().overworld().getGameTime());
                c.getSource().sendSuccess(() -> Component.literal(k.name().toLowerCase() + " set to " + v + " (her type follows after a while)."), false);
                return 1;
            })));
        set.then(Commands.literal("grudge").then(Commands.argument("value", net.minecraft.commands.arguments.DoubleArgument.doubleArg(0, 100)).executes(c -> {
            ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            double v = net.minecraft.commands.arguments.DoubleArgument.getDouble(c, "value");
            net.lal.backrooms.momo.mind.Bonds.get(c.getSource().getServer()).setGrudge(p.getUUID(), v, "command", c.getSource().getServer().overworld().getGameTime());
            c.getSource().sendSuccess(() -> Component.literal("grudge set to " + v), false);
            return 1;
        })));
        var type = Commands.literal("type");
        for (var t : net.lal.backrooms.momo.mind.Bonds.Type.values()) type.then(Commands.literal(t.id()).executes(c -> {
            ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            net.lal.backrooms.momo.mind.Bonds.get(c.getSource().getServer()).forceType(p.getUUID(), t, c.getSource().getServer().overworld().getGameTime());
            c.getSource().sendSuccess(() -> Component.literal("type set to " + t.id() + " (the scores may change it again)."), false);
            return 1;
        }));
        root.then(Commands.literal("relation").then(who.then(set.then(type))));
    }

    static int fire(CommandSourceStack src, net.lal.backrooms.momo.mind.Director.Rare rare, net.lal.backrooms.momo.mind.Director.Small small) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        String r = net.lal.backrooms.momo.mind.Director.happen(p, p.getRandom(), rare, small);
        src.sendSuccess(() -> Component.literal(r), false);
        return r.startsWith("couldn't") || r.equals("nothing fit") ? 0 : 1;
    }

    /** Everything under /momo needs operator permission, except /momo phone privacy (each player's own switch). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> operatorsOnly(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        var op = Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        var open = Commands.literal("momo");
        for (var child : root.build().getChildren()) {
            if (child.getName().equals("phone")) {
                var ph = Commands.literal("phone");
                for (var sub : child.getChildren()) {
                    com.mojang.brigadier.builder.ArgumentBuilder b = sub.createBuilder();
                    for (var g : sub.getChildren()) b.then(g);
                    if (!sub.getName().equals("privacy")) b.requires(op);
                    ph.then(b);
                }
                open.then(ph);
            } else {
                com.mojang.brigadier.builder.ArgumentBuilder b = child.createBuilder();
                for (var g : child.getChildren()) b.then(g);
                b.requires(op);
                open.then(b);
            }
        }
        return open;
    }

    /** /momo phone privacy on|off: whoever runs it (no operator permission) stops her quoting their chats. */
    private static int privacy(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        var st = net.lal.backrooms.momo.phone.PhoneState.get(c.getSource().getServer());
        st.of(p.getUUID()).privacy = on;
        st.save();
        c.getSource().sendSuccess(() -> Component.literal(on ? "She will not bring up your chats." : "She may bring up your chats with friends again."), false);
        return 1;
    }

    private static int phoneText(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean force) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
        String[] why = new String[1];
        String situation = null, kind = null;
        try { situation = net.minecraft.commands.arguments.StringArgument.getString(c, "situation"); } catch (IllegalArgumentException ignored) { }
        try { kind = net.minecraft.commands.arguments.StringArgument.getString(c, "kind"); } catch (IllegalArgumentException ignored) { }
        String sent = situation == null ? net.lal.backrooms.momo.phone.PhoneSupport.text(p, null, why, force)
                : net.lal.backrooms.momo.phone.PhoneSupport.textSituation(p, situation, kind, why);
        if (sent == null) {
            c.getSource().sendFailure(Component.literal("Could not text " + p.getGameProfile().name() + ": " + why[0]));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("momo texted " + p.getGameProfile().name() + ": " + sent), false);
        return 1;
    }

    private static int phoneAct(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String what, double days) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
        String[] why = new String[1];
        if (net.lal.backrooms.momo.phone.PhoneSupport.act(p, what, days, why) == null) {
            c.getSource().sendFailure(Component.literal("Could not: " + why[0]));
            return 0;
        }
        String did = switch (what) { case "call" -> "momo is calling"; case "call_silent" -> "momo is calling (no voicemail)"; case "flood" -> "momo is flooding"; case "typing" -> "momo is typing (while her chat isn't open) at"; default -> "momo has gone quiet for " + days + " days on"; };
        c.getSource().sendSuccess(() -> Component.literal(did + " " + p.getGameProfile().name() + "."), false);
        return 1;
    }

    /** /momo text and /momo phone ...: her phone (Mobile Networks). Groundwork: situations and kinds come with her writing. */
    private static void phone(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        var player = Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player());
        var sit = Commands.argument("situation", net.minecraft.commands.arguments.StringArgument.word())
                .suggests(((net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion) (srv, c, b) -> { for (String t : net.lal.backrooms.momo.phone.PhoneSupport.situations()) b.suggest(t); return b.buildFuture(); }).toBrigadier())
                .executes(c -> phoneText(c, true))
                .then(Commands.argument("kind", net.minecraft.commands.arguments.StringArgument.word())
                        .suggests(((net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion) (srv, c, b) -> { for (String t : new String[]{"short", "odd", "sharp"}) b.suggest(t); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> phoneText(c, true)));
        for (String what : new String[]{"call", "call_silent", "flood", "typing"}) player.then(Commands.literal(what).executes(c -> phoneAct(c, what, 0)));
        player.then(Commands.literal("silence").then(Commands.argument("days", net.minecraft.commands.arguments.DoubleArgument.doubleArg(0, 100))
                .executes(c -> phoneAct(c, "silence", net.minecraft.commands.arguments.DoubleArgument.getDouble(c, "days")))));
        root.then(Commands.literal("text").then(player.executes(c -> phoneText(c, true)).then(sit)));
        var ph = Commands.literal("phone");
        ph.then(Commands.literal("text").then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> phoneText(c, true))));
        ph.then(Commands.literal("reveal").then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> phoneText(c, true))));
        ph.then(Commands.literal("forget").then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
            ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "player");
            var st = net.lal.backrooms.momo.phone.PhoneState.get(c.getSource().getServer());
            st.players.remove(p.getUUID().toString());
            st.save();
            c.getSource().sendSuccess(() -> Component.literal("Forgot " + p.getGameProfile().name() + " (her saved side of it; a chat already on their phone stays there)."), false);
            return 1;
        })));
        ph.then(Commands.literal("privacy")
                .then(Commands.literal("on").executes(c -> privacy(c, true)))
                .then(Commands.literal("off").executes(c -> privacy(c, false))));
        ph.then(Commands.literal("reload").executes(c -> {
            net.lal.backrooms.momo.phone.LineBank.reload();
            c.getSource().sendSuccess(() -> Component.literal("Re-read her line bank and your custom lines file."), false);
            return 1;
        }));
        ph.then(Commands.literal("status").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(net.lal.backrooms.momo.phone.PhoneSupport.status(c.getSource().getServer())), false);
            return 1;
        }));
        root.then(ph);
    }
}
