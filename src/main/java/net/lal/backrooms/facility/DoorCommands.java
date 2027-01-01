package net.lal.backrooms.facility;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;

/** {@code /doors}. */
public final class DoorCommands {
    private DoorCommands() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("doors").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("keypad").then(Commands.literal("reset").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (p.pick(8, 1, false) instanceof BlockHitResult h && p.level().getBlockEntity(h.getBlockPos()) instanceof KeypadEntity k) {
                        k.reset();
                        c.getSource().sendSuccess(() -> Component.translatable("door.backrooms.reset"), true);
                        return 1;
                    }
                    c.getSource().sendFailure(Component.translatable("door.backrooms.reset_look"));
                    return 0;
                })))));
    }
}
