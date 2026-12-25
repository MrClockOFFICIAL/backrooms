package net.lal.backrooms.fun;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /partygoer spawn <kind>} and {@code /partygoer debug}. */
final class FunCommands {
    private FunCommands() {}

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, access, env) -> {
            var spawn = Commands.literal("spawn");
            for (int k = 0; k < 4; k++) {
                int kind = k;
                spawn.then(Commands.literal(PartygoerEntity.KINDS[k]).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos at = BlockPos.containing(p.position().add(p.getForward().multiply(1, 0, 1).normalize().scale(4)));
                    FunDirector.spawn((ServerLevel) p.level(), kind, at, p.getRandom().nextInt());
                    c.getSource().sendSuccess(() -> Component.literal("A " + PartygoerEntity.KINDS[kind] + " = )"), true);
                    return 1;
                }));
            }
            d.register(Commands.literal("partygoer").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(spawn.then(Commands.literal("partypooper").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); FunDirector.pooper((ServerLevel) p.level(), BlockPos.containing(p.position().add(p.getForward().multiply(1, 0, 1).normalize().scale(3)))); return 1; })))
                .then(Commands.literal("party").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); return Fun.in(p.level()) && FunParty.now == null && FunParty.start((ServerLevel) p.level(), p) ? 1 : 0; })).then(Commands.literal("debug").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                ServerLevel L = (ServerLevel) p.level();
                StringBuilder o = new StringBuilder();
                if (Fun.in(L)) o.append(Fun.where(L, p.blockPosition())).append(", step ").append(FunPlan.step(p.getX(), p.getZ()));
                int n = 0;
                for (PartygoerEntity g : FunDirector.all(L)) { n++; o.append("\n").append(PartygoerEntity.KINDS[g.kind()]).append(" ").append((int) g.distanceTo(p)).append(" blocks, ").append(g.mood.name().toLowerCase()).append(g.seenBy(p) ? ", seen" : "").append(g.prey != null ? ", has you in mind" : ""); }
                int[] l = FunBody.left(p);
                o.append("\nfuel ").append(Math.round(FunBody.fuel(p) * 100)).append("%, rush ").append(l[0] / 20).append(" s, crash ").append(Math.max(l[1], l[2]) / 20).append(" s, smoke ").append(Math.round(FunBody.smoke(p))).append(" s, found from ").append(FunBody.found(p)).append(" times as far");
                c.getSource().sendSuccess(() -> Component.literal(o.toString()), false);
                return n;
            })));
        });
    }
}
