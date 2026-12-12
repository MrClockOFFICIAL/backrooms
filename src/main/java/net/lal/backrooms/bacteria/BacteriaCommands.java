package net.lal.backrooms.bacteria;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /bacteria spawn [common|skitterer|hulk|shade|blight]: operator tool to call one in, out of sight and hunting you. */
public final class BacteriaCommands {
    private BacteriaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var spawn = Commands.literal("spawn").executes(c -> spawn(c.getSource(), null));
        for (BacteriaVariant v : BacteriaVariant.values())
            spawn.then(Commands.literal(v.id).executes(c -> spawn(c.getSource(), v)));
        d.register(Commands.literal("bacteria").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))).then(spawn));
    }

    private static int spawn(CommandSourceStack src, BacteriaVariant v) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BacteriaEntity b = BacteriaSpawner.spawnFor(src.getLevel(), p, v);
        src.sendSuccess(() -> Component.literal(b == null
                ? "No spot for it (it needs 3-high room out of your sight, 24-40 blocks away, and only one at a time)."
                : "Something is coming for you: " + b.getName().getString() + "."), false);
        return b == null ? 0 : 1;
    }
}
