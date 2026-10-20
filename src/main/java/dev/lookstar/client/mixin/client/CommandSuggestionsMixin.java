package dev.lookstar.client.mixin.client;

import com.mojang.brigadier.suggestion.Suggestions;
import dev.lookstar.client.hooks.CommandSuggestionsHooks;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {

    @Shadow
    @Final
    EditBox input;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    private CommandSuggestions.SuggestionsList suggestions;

    @Shadow
    public abstract void showSuggestions(boolean narrateFirstSuggestion);

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void onUpdateCommandInfo(CallbackInfo ci) {
        CommandSuggestionsHooks.updateCommandInfoEnd(this.input.getValue(), this.suggestions != null, new CommandSuggestionsHooks.SuggestionsBridge() {
            @Override
            public void setPendingSuggestions(@NonNull CompletableFuture<Suggestions> future) {
                CommandSuggestionsMixin.this.pendingSuggestions = future;
            }

            @Override
            public void clearSuggestions() {
                CommandSuggestionsMixin.this.suggestions = null;
            }

            @Override
            public boolean isPendingSuggestions(@NonNull CompletableFuture<Suggestions> future) {
                return CommandSuggestionsMixin.this.pendingSuggestions == future;
            }

            @Override
            public boolean hasSuggestions() {
                return CommandSuggestionsMixin.this.suggestions != null;
            }

            @Override
            public void showFirstSuggestion() {
                CommandSuggestionsMixin.this.showSuggestions(false);
            }
        });
    }
}
