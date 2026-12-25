package net.lal.backrooms;

import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;

/** What a command suggests, worked out on the server. */
@FunctionalInterface
public interface ServerSuggestion {
    CompletableFuture<Suggestions> suggest(MinecraftServer server, CommandContext<CommandSourceStack> c, SuggestionsBuilder b) throws CommandSyntaxException;

    default SuggestionProvider<CommandSourceStack> toBrigadier() { return (c, b) -> suggest(c.getSource().getServer(), c, b); }
}
