package net.lal.backrooms.bacteria;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /bacteria spawn [hunt] | debug [on|off]: operator tools. */
public final class BacteriaCommands {
    private BacteriaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var spawn = Commands.literal("spawn").executes(c -> spawn(c.getSource(), false))
                .then(Commands.literal("hunt").executes(c -> spawn(c.getSource(), true)));
        var debug = Commands.literal("debug")
                .executes(c -> debug(c.getSource(), !BacteriaDebug.on(c.getSource().getPlayerOrException())))
                .then(Commands.literal("on").executes(c -> debug(c.getSource(), true)))
                .then(Commands.literal("off").executes(c -> debug(c.getSource(), false)));
        var nest = Commands.literal("nest").executes(c -> nest(c.getSource(), false))
                .then(Commands.literal("clear").executes(c -> nest(c.getSource(), true)));
        d.register(Commands.literal("bacteria").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                .then(spawn).then(debug).then(nest));
    }

    private static int spawn(CommandSourceStack src, boolean hunt) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BacteriaEntity b = BacteriaSpawner.spawnFor(src.getLevel(), p, hunt);
        src.sendSuccess(() -> Component.literal(b == null
                ? "No spot for it (it needs 3-high room out of your sight, 40-64 blocks away, and only one at a time)."
                : hunt ? "Something is coming for you." : "Something is walking this way."), false);
        return b == null ? 0 : 1;
    }

    private static int debug(CommandSourceStack src, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        BacteriaDebug.set(src.getPlayerOrException(), on);
        src.sendSuccess(() -> Component.literal("Bacteria debug " + (on ? "on: state, suspicion, guess and last-known marks above each one." : "off.")), false);
        return 1;
    }

    private static int nest(CommandSourceStack src, boolean clear) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        var nests = BacteriaNests.get(src.getLevel());
        if (clear) {
            nests.clearAll();
            src.sendSuccess(() -> Component.literal("All nests forgotten."), false);
            return 1;
        }
        boolean added = nests.add(p.blockPosition());
        if (added) BacteriaNests.scatter(src.getLevel(), p.blockPosition(), 3, 9);
        src.sendSuccess(() -> Component.literal(added ? "A nest here (" + nests.all().size() + " in all)." : "There is already a nest within 12 blocks."), false);
        return added ? 1 : 0;
    }
}
