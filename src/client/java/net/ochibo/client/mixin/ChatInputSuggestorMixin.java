package net.ochibo.client.mixin;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.ochibo.client.ChatSuggestionManager;
import net.ochibo.client.MentionHighlighter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
public abstract class ChatInputSuggestorMixin {

    @Shadow @Final EditBox input;
    @Final
    @Shadow private boolean commandsOnly;
    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;
    @Shadow
    public abstract void showSuggestions(boolean immediateNarration);

    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void wrapRenderTextProviderForMentions(CallbackInfo ci) {

        this.input.addFormatter((string, firstCharacterIndex) ->
                MentionHighlighter.highlightMentions(
                        string
                ).getVisualOrderText()
        );
    }
    @Inject(method = "updateCommandInfo", at = @At("HEAD"), cancellable = true)
    private void onRefreshSuggestions(CallbackInfo ci) {
        String text = this.input.getValue();

        StringReader stringReader = new StringReader(text);
        boolean bl = stringReader.canRead() && stringReader.peek() == '/';
        if (bl) {
            stringReader.skip();
        }

        boolean bl2 = this.commandsOnly || bl;
        if (bl2) return;

        int cursor = this.input.getCursorPosition();
        String textBeforeCursor = text.substring(0, cursor);

        int lastAtIdx = textBeforeCursor.lastIndexOf('@');
        int lastAtSpace = textBeforeCursor.lastIndexOf(' ');

        if (lastAtIdx != -1 && lastAtSpace < lastAtIdx) {
            if (lastAtIdx == 0 || textBeforeCursor.charAt(lastAtIdx - 1) == ' ') {

                SuggestionsBuilder builder = new SuggestionsBuilder(textBeforeCursor, lastAtIdx + 1);

                this.pendingSuggestions = ChatSuggestionManager.getCustomSuggestions(builder);

                this.showSuggestions(true);

                ci.cancel();
            }
        }
    }
}