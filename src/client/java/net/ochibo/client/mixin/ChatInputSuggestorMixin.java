package net.ochibo.client.mixin;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.gui.screen.ChatInputSuggestor;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.ochibo.client.ChatSuggestionManager;
import net.ochibo.client.MentionHighlighter;
import net.ochibo.client.mixin.mixinterface.TextFieldWidgetAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

@Mixin(ChatInputSuggestor.class)
public abstract class ChatInputSuggestorMixin {

    @Shadow @Final TextFieldWidget textField;
    @Shadow private boolean slashOptional;
    @Shadow protected CompletableFuture<Suggestions> pendingSuggestions;
    @Shadow protected abstract void show(boolean arrangeWindow);

    @Inject(method = "refresh", at = @At("TAIL"))
    private void wrapRenderTextProviderForMentions(CallbackInfo ci) {
        BiFunction<String, Integer, OrderedText> current =
                ((TextFieldWidgetAccessor) this.textField).getRenderTextProvider();

        this.textField.setRenderTextProvider((string, firstCharacterIndex) -> {
            OrderedText base;
            if (current != null) {
                base = current.apply(string, firstCharacterIndex);
            } else {
                base = OrderedText.styledForwardsVisitedString(string, Style.EMPTY);
            }
            return MentionHighlighter.overlayMentions(base, string, firstCharacterIndex);
        });
    }

    @Inject(method = "refresh", at = @At("HEAD"), cancellable = true)
    private void onRefreshSuggestions(CallbackInfo ci) {
        String text = this.textField.getText();

        StringReader stringReader = new StringReader(text);
        boolean bl = stringReader.canRead() && stringReader.peek() == '/';
        if (bl) {
            stringReader.skip();
        }

        boolean bl2 = this.slashOptional || bl;
        if (bl2)return;

        int cursor = this.textField.getCursor();
        String textBeforeCursor = text.substring(0, cursor);

        int lastAtIdx = textBeforeCursor.lastIndexOf('@');
        int lastAtSpace = textBeforeCursor.lastIndexOf(' ');

        if (lastAtIdx != -1 && lastAtSpace < lastAtIdx) {
            if (lastAtIdx == 0 || textBeforeCursor.charAt(lastAtIdx - 1) == ' ') {

                SuggestionsBuilder builder = new SuggestionsBuilder(textBeforeCursor, lastAtIdx + 1);

                this.pendingSuggestions = ChatSuggestionManager.getCustomSuggestions(builder);

                this.show(true);

                ci.cancel();
            }
        }
    }


}