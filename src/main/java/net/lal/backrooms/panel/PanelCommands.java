package net.lal.backrooms.panel;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * {@code /backrooms admin}: opens the panel. {@code /backrooms admin <operation> key=value key="two words"}: anything the panel can do, by the same road, so that
 * a console or a command block can do it too. What an operation takes is worked out from the source (tools/make_panel_api.py).
 */
public final class PanelCommands {
    private PanelCommands() {}

    private static JsonObject takes;

    private static JsonObject takes(String op) {
        if (takes == null) try (var in = new InputStreamReader(PanelCommands.class.getResourceAsStream("/data/backrooms/panel_api.json"), StandardCharsets.UTF_8)) {
            takes = JsonParser.parseReader(in).getAsJsonObject();
        } catch (java.io.IOException | RuntimeException e) { takes = new JsonObject(); }
        return takes.has(op) ? takes.getAsJsonObject(op) : new JsonObject();
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        var root = Commands.literal("admin").requires(s -> Rank.of(s) != Rank.NONE).executes(c -> {
            var p = c.getSource().getPlayer();
            if (p == null) {
                c.getSource().sendFailure(Component.literal("Only a player can open the panel. From here: /backrooms admin <operation> key=value"));
                return 0;
            }
            ServerPlayNetworking.send(p, new PanelNet.Push("open", new CompoundTag()));
            return 1;
        });
        for (PanelApi.Op op : PanelApi.all()) {
            if (op.tile() || op.name().equals("hello") || op.name().equals("bye") || op.name().equals("map.watch")) continue;                         // (only of use to a screen)
            root.then(Commands.literal(op.name()).requires(s -> Rank.of(s).atLeast(op.rank())).executes(c -> run(c, op, ""))
                    .then(Commands.argument("with", StringArgumentType.greedyString()).suggests((c, b) -> suggest(c, b, op)).executes(c -> run(c, op, StringArgumentType.getString(c, "with")))));
        }
        return root;
    }

    private static int run(CommandContext<CommandSourceStack> c, PanelApi.Op op, String with) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        CompoundTag a = read(op.name(), with);
        if (a == null) {
            s.sendFailure(Component.literal(op.about() + " Write it as key=value: " + String.join(", ", takes(op.name()).keySet())));
            return 0;
        }
        PanelApi.ask(PanelApi.Caller.of(s), PanelNet.VERSION, op.name(), a, (why, d) -> {
            if (!why.isEmpty()) s.sendFailure(Component.literal(why.endsWith(".") ? why : why + "."));
            else s.sendSuccess(() -> Component.literal(op.name() + ": ").withStyle(ChatFormatting.GRAY).append(Component.literal(say(d)).withStyle(ChatFormatting.WHITE)), op.rank() == Rank.ADMIN);
        });
        return 1;
    }

    /** What was typed, each as the sort of thing the operation wants it to be; null if it can't be made out. */
    static CompoundTag read(String op, String with) throws CommandSyntaxException {
        JsonObject may = takes(op);
        CompoundTag a = new CompoundTag();
        StringReader r = new StringReader(with);
        for (r.skipWhitespace(); r.canRead(); r.skipWhitespace()) {
            int from = r.getCursor();
            while (r.canRead() && r.peek() != '=' && r.peek() != ' ') r.skip();
            String k = with.substring(from, r.getCursor());
            if (!r.canRead() || r.read() != '=' || !may.has(k)) return null;
            String v;
            if (r.canRead() && StringReader.isQuotedStringStart(r.peek())) v = r.readQuotedString();
            else { from = r.getCursor(); while (r.canRead() && r.peek() != ' ') r.skip(); v = with.substring(from, r.getCursor()); }
            try {
                switch (may.get(k).getAsString()) {
                    case "number" -> { long n = Long.parseLong(v); if (n == (int) n) a.putInt(k, (int) n); else a.putLong(k, n); }
                    case "decimal" -> a.putDouble(k, Double.parseDouble(v));
                    case "yes or no" -> { String w = v.toLowerCase(Locale.ROOT); if (!List.of("true", "false", "yes", "no", "on", "off").contains(w)) return null; a.putBoolean(k, List.of("true", "yes", "on").contains(w)); }
                    default -> a.putString(k, v);
                }
            } catch (NumberFormatException e) { return null; }
        }
        return a;
    }

    /** An answer in one line, or a few: what's in it, and how many of what there's a lot of. */
    private static String say(CompoundTag d) {
        if (d.isEmpty() || d.size() == 1 && d.getBooleanOr("ok", false)) return "done";
        StringBuilder b = new StringBuilder();
        for (String k : d.keySet()) if (b.length() < 900) b.append(b.isEmpty() ? "" : "\\n").append(k).append(": ").append(say(d.get(k), 0));
        return b.length() > 1200 ? b.substring(0, 1200) + "…" : b.toString();
    }

    private static String say(Tag t, int deep) {
        if (t instanceof ListTag l) {
            StringBuilder b = new StringBuilder(l.size() + (l.isEmpty() ? "" : ": "));
            for (int i = 0; i < l.size() && i < (deep == 0 ? 12 : 4); i++) b.append(i > 0 ? "; " : "").append(say(l.get(i), deep + 1));
            return b.append(l.size() > (deep == 0 ? 12 : 4) ? "; …" : "").toString();
        }
        if (t instanceof CompoundTag c) {
            for (String k : new String[]{"title", "name", "what", "id"}) if (deep > 0 && c.contains(k)) return c.getStringOr(k, c.get(k).toString());
            return c.keySet().stream().limit(8).map(k -> k + " " + say(c.get(k), deep + 1)).collect(java.util.stream.Collectors.joining(", "));
        }
        return t.asString().orElse(t.toString());
    }

    private static CompletableFuture<Suggestions> suggest(CommandContext<CommandSourceStack> c, SuggestionsBuilder b, PanelApi.Op op) {
        String s = b.getRemaining();
        int at = s.lastIndexOf(' ') + 1, eq = s.indexOf('=', at);
        SuggestionsBuilder o = b.createOffset(b.getStart() + (eq < 0 ? at : eq + 1));
        String so = o.getRemaining().toLowerCase(Locale.ROOT);
        JsonObject may = takes(op.name());
        if (eq < 0) { for (String k : may.keySet()) if (k.startsWith(so) && !(" " + s).contains(" " + k + "=")) o.suggest(k + "="); return o.buildFuture(); }
        String k = s.substring(at, eq);
        java.util.function.Consumer<String> put = v -> { if (v.toLowerCase(Locale.ROOT).startsWith(so)) o.suggest(v); };
        if (k.equals("player") || k.equals("id") && (op.name().startsWith("player.") || op.name().startsWith("momo.") || op.name().equals("clock.free") || op.name().equals("map.where") || op.name().equals("map.trail")))
            for (String n : c.getSource().getOnlinePlayerNames()) put.accept(n);
        else if (k.equals("level")) for (Locator.Lvl v : Locator.LEVELS) { if (!v.secret() || Rank.of(c.getSource()).secrets()) put.accept(v.word()); }
        else if (may.has(k) && may.get(k).getAsString().equals("yes or no")) { put.accept("yes"); put.accept("no"); }
        return o.buildFuture();
    }
}
