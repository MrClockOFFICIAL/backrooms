package net.lal.backrooms.stilllife;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** {@code /stilllife}, for operators. */
public final class StillLifeCommands {
    private StillLifeCommands() {}

    private static List<String> skins(net.minecraft.server.MinecraftServer s) {
        List<String> l = new ArrayList<>(StillSkins.local());
        for (StillSkins.Shipped q : StillSkins.SHIPPED) l.add(q.name());
        for (ServerPlayer p : s.getPlayerList().getPlayers()) l.add(p.getGameProfile().name());
        return l.stream().filter(n -> n.matches("[A-Za-z0-9_.+-]+")).toList();
    }

    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> SKINS = ((ServerOnlyCustomSuggestion) (srv, c, b) -> {
        for (String n : skins(srv)) if (n.toLowerCase(java.util.Locale.ROOT).startsWith(b.getRemainingLowerCase())) b.suggest(n);
        return b.buildFuture();
    }).toBrigadier();

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, access, env) -> {
            var spawn = Commands.literal("spawn").executes(c -> spawn(c.getSource(), -1, null));
            for (int k = 0; k < 4; k++) {
                int kind = k;
                spawn.then(Commands.literal(StillLifeEntity.KINDS[k]).executes(c -> spawn(c.getSource(), kind, null))
                        .then(Commands.argument("skin or player", StringArgument.string()).suggests(SKINS)
                                .executes(c -> spawn(c.getSource(), kind, StringArgument.getString(c, "skin or player")))));
            }
            d.register(Commands.literal("stilllife").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                    .then(spawn)
                    .then(Commands.literal("preview").then(Commands.argument("skin", StringArgument.string()).suggests(SKINS)
                            .executes(c -> preview(c.getSource(), StringArgument.getString(c, "skin")))))
                    .then(Commands.literal("sheet").then(Commands.argument("count", IntegerArgument.integer(1, 100)).executes(c -> sheet(c.getSource(), IntegerArgument.getInteger(c, "count")))))
                    .then(Commands.literal("list").executes(c -> list(c.getSource())))
                    .then(Commands.literal("reload").executes(c -> reload(c.getSource()))));
        });
    }

    /** A skin's id, or a player's; an error the person can read if it is neither. */
    private static String who(CommandSourceStack s, String n) {
        String id = StillSkins.find(n);
        if (id != null) return id;
        ServerPlayer p = s.getServer().getPlayerList().getPlayerByName(n);
        if (p != null) return StillLifeDirector.player(p);
        s.sendFailure(Component.translatable("commands.backrooms.still_life.unknown", n));
        return null;
    }

    private static Vec3 ahead(ServerPlayer p, double out, double side) {
        double y = Math.toRadians(p.getYRot());
        return new Vec3(p.getX() - Math.sin(y) * out - Math.cos(y) * side, p.getY(), p.getZ() + Math.cos(y) * out - Math.sin(y) * side);
    }

    private static int spawn(CommandSourceStack s, int kind, String skin) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        String id = skin == null ? StillSkins.pick(p.getRandom(), StillSkins.Place.OFFICE) : who(s, skin);
        if (id == null) return 0;
        int k = kind < 0 ? StillLifeEntity.roll(p.getRandom()) : kind;
        ServerLevel L = p.level();
        StillLifeEntity e = StillLifeDirector.make(L, new StillLifeDirector.Spot(ahead(p, 4, 0), p.getYRot() + 180, -1, StillSkins.Place.OFFICE), k, id, p.getRandom().nextInt(1 << 30) + 1);
        if (e == null) return 0;
        if (id.startsWith(StillSkins.PLAYER) && L.getServer().getPlayerList().getPlayer(e.copied()) instanceof ServerPlayer of) StillLifeDirector.dress(e, of);
        L.addFreshEntity(e);
        s.sendSuccess(() -> Component.translatable("commands.backrooms.still_life.spawned", StillLifeEntity.KINDS[k], StillSkins.title(id)), true);
        return 1;
    }

    /** The skin as it is, standing properly, and what becomes of it, side by side; neither does anything. */
    private static int preview(CommandSourceStack s, String skin) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        String id = who(s, skin);
        if (id == null) return 0;
        put(p, ahead(p, 4, -1), id, 0, p.getYRot() + 180);
        put(p, ahead(p, 4, 1), id, p.getRandom().nextInt(1 << 30) + 1, p.getYRot() + 180);
        s.sendSuccess(() -> Component.translatable("commands.backrooms.still_life.preview", StillSkins.title(id)), false);
        return 1;
    }

    /** A model for looking at: it has no mind. Seed 0 is the skin untouched. */
    public static StillLifeEntity put(ServerPlayer p, Vec3 at, String id, int seed, float yaw) {
        ServerLevel L = p.level();
        StillLifeEntity e = StillLives.TYPE.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        e.be(StillLifeEntity.POSER, id, seed);
        e.show();
        e.snapTo(at.x, at.y, at.z, yaw, 0);
        e.setYBodyRot(yaw);
        e.setYHeadRot(yaw);
        L.addFreshEntity(e);
        return e;
    }

    private static int sheet(CommandSourceStack s, int count) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        int across = Math.min(count, 10);
        for (int i = 0; i < count; i++) put(p, ahead(p, 6 + i / 10 * 2.5, (i % 10 - (across - 1) / 2.0) * 1.8), StillSkins.pick(p.getRandom(), StillSkins.Place.values()[i % 7]), p.getRandom().nextInt(1 << 30) + 1, p.getYRot() + 180);
        s.sendSuccess(() -> Component.translatable("commands.backrooms.still_life.sheet", count), false);
        return count;
    }

    private static int list(CommandSourceStack s) {
        List<String> l = StillSkins.local();
        s.sendSuccess(() -> l.isEmpty() ? Component.translatable("commands.backrooms.still_life.none", StillSkins.folder().toString()) : Component.translatable("commands.backrooms.still_life.list", l.size(), String.join(", ", l)), false);
        return l.size();
    }

    private static int reload(CommandSourceStack s) {
        List<String> bad = StillSkins.reload();
        StillLifeConfig.load();
        for (ServerPlayer p : s.getServer().getPlayerList().getPlayers()) if (ServerPlayNetworking.canSend(p, StillNet.Reloaded.TYPE)) ServerPlayNetworking.send(p, new StillNet.Reloaded(StillSkins.local().size()));
        for (String b : bad) s.sendFailure(Component.translatable("commands.backrooms.still_life.bad", b));
        return list(s);
    }
}
