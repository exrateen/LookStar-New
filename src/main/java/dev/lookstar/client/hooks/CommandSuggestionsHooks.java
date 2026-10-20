package dev.lookstar.client.hooks;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.commands.SharedSuggestionProvider;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class CommandSuggestionsHooks {

    public record SuggestionData(@NonNull String text, @NonNull List<String> options, int startWord) {
    }

    public interface SuggestionsBridge {
        void setPendingSuggestions(@NonNull CompletableFuture<Suggestions> future);

        void clearSuggestions();

        boolean isPendingSuggestions(@NonNull CompletableFuture<Suggestions> future);

        boolean hasSuggestions();

        void showFirstSuggestion();
    }

    private CommandSuggestionsHooks() {
    }

    public static void updateCommandInfoEnd(@NonNull String text, boolean hasSuggestions, @NonNull SuggestionsBridge bridge) {
        SuggestionData data = suggestionData(text, hasSuggestions);

        if (data == null) {
            return;
        }

        SuggestionsBuilder builder = new SuggestionsBuilder(data.text(), data.startWord());
        CompletableFuture<Suggestions> future = SharedSuggestionProvider.suggest(data.options(), builder);
        bridge.setPendingSuggestions(future);
        bridge.clearSuggestions();

        future.thenRun(() -> {
            if (bridge.isPendingSuggestions(future) && !bridge.hasSuggestions()) {
                bridge.showFirstSuggestion();
            }
        });
    }

    @Nullable
    private static SuggestionData suggestionData(@NonNull String text, boolean hasSuggestions) {
        if (hasSuggestions || !text.startsWith(ChatTextFormatter.COMMAND_PREFIX)) {
            return null;
        }

        if (LookStarClient.getInstance().getCommandRegistry() == null) {
            return null;
        }

        if (!text.contains(" ")) {
            return new SuggestionData(text, LookStarClient.getInstance().getCommandRegistry().getCommandSuggestions(), 0);
        }

        int startWord = text.lastIndexOf(' ') + 1;
        return new SuggestionData(text, argsSuggestions(text), startWord);
    }

    @NonNull
    private static List<String> argsSuggestions(@NonNull String fullText) {
        String[] parts = fullText.split(" ", -1);
        if (parts.length == 0) {
            return List.of();
        }

        String cmdName = parts[0].substring(ChatTextFormatter.COMMAND_PREFIX.length());
        Command cmd = LookStarClient.getInstance().getCommandRegistry().getCommandByName(cmdName);

        if (cmd != null) {
            String[] args = new String[parts.length - 1];
            System.arraycopy(parts, 1, args, 0, parts.length - 1);
            return cmd.getSuggestions(args);
        }

        return List.of();
    }
}
