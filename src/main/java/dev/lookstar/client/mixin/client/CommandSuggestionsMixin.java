package dev.lookstar.client.mixin.client;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SharedSuggestionProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {

    @Shadow
    @Final
    EditBox input;
    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean bl);

    @Shadow
    public abstract void hide();

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void onUpdateCommandInfo(CallbackInfo ci) {
        String text = this.input.getValue();

        if (text.startsWith(ChatTextFormatter.COMMAND_PREFIX)) {
            if (LookStarClient.getInstance().getCommandRegistry() == null) return;

            List<String> suggestions;
            int startWord;

            if (!text.contains(" ")) {
                suggestions = LookStarClient.getInstance().getCommandRegistry().getCommandSuggestions();
                startWord = 0;
            } else {
                startWord = text.lastIndexOf(' ') + 1;
                suggestions = getLookStarArgs(text);
            }

            String currentWord = text.substring(startWord);
            if (!currentWord.isEmpty()) {
                suggestions = suggestions.stream()
                        .filter(suggestion -> !suggestion.equalsIgnoreCase(currentWord))
                        .toList();
            }

            SuggestionsBuilder builder = new SuggestionsBuilder(text, startWord);
            CompletableFuture<Suggestions> future = SharedSuggestionProvider.suggest(suggestions, builder);
            this.pendingSuggestions = future;

            future.thenAccept(result -> {
                if (this.pendingSuggestions != future) {
                    return;
                }

                if (result.getList().isEmpty()) {
                    this.hide();
                } else {
                    this.showSuggestions(true);
                }
            });
        }
    }

    @Unique
    private List<String> getLookStarArgs(String fullText) {
        String[] parts = fullText.split(" ", -1);
        if (parts.length == 0) return List.of();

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
