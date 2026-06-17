package net.ochibo.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.Mth;
import net.ochibo.client.ChatSelectionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ChatComponent.class)
public abstract class ChatComponentRenderMixin {

    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;
    @Shadow public abstract int getLinesPerPage();
    @Shadow
    protected abstract int getWidth();
    @Shadow
    protected abstract int getLineHeight();
    @Shadow
    public abstract boolean isChatFocused();

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At("TAIL")
    )
    private void onExtractRenderStateTail(ChatComponent.ChatGraphicsAccess graphics,
                                          int screenHeight,
                                          int ticks,
                                          ChatComponent.DisplayMode displayMode,
                                          CallbackInfo ci) {
        if (!this.isChatFocused()) return;

        float scale = this.minecraft.options.chatScale().get().floatValue();
        int maxWidth = Mth.ceil(this.getWidth() / scale);
        int chatBottom = Mth.floor((screenHeight - 40) / scale);

        double chatLineSpacing = this.minecraft.options.chatLineSpacing().get();
        int entryHeight = (int) (9.0 * (chatLineSpacing + 1.0));
        int lineCount = Math.min(this.trimmedMessages.size() - this.chatScrollbarPos, this.getLinesPerPage());

        int selectedTime = (ChatSelectionManager.selectedIndex >= 0
                && ChatSelectionManager.selectedIndex < this.trimmedMessages.size())
                ? this.trimmedMessages.get(ChatSelectionManager.selectedIndex).addedTime()
                : Integer.MIN_VALUE;

        int hoveredTime = (ChatSelectionManager.hoveredIndex >= 0
                && ChatSelectionManager.hoveredIndex < this.trimmedMessages.size())
                ? this.trimmedMessages.get(ChatSelectionManager.hoveredIndex).addedTime()
                : Integer.MIN_VALUE;

        for (int i = 0; i < lineCount; i++) {
            int index = i + this.chatScrollbarPos;
            if (index < 0 || index >= this.trimmedMessages.size()) continue;

            GuiMessage.Line line = this.trimmedMessages.get(index);
            int entryBottom = chatBottom - i * entryHeight;
            int entryTop = entryBottom - entryHeight;

            if (line.addedTime() == hoveredTime) {
                graphics.fill(-4, entryTop, maxWidth + 8, entryBottom, 0x22FFFFFF);
            }

            if (line.addedTime() == selectedTime) {
                graphics.fill(-4, entryTop, maxWidth + 8, entryBottom, 0x33FFFFFF);
            }
        }
    }
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD")
    )
    private void captureHoveredLine(
            GuiGraphicsExtractor graphics,
            Font font,
            int ticks,
            int mouseX,
            int mouseY,
            ChatComponent.DisplayMode displayMode,
            boolean changeCursorOnInsertions,
            CallbackInfo ci
    ) {
        ChatSelectionManager.hoveredIndex = -1;

        if (!(minecraft.screen instanceof ChatScreen))
            return;

        double scale = minecraft.options.chatScale().get();

        double localX = mouseX / scale - 4.0;
        double localY = mouseY / scale;

        int screenHeight = minecraft.getWindow().getGuiScaledHeight();

        int chatBottom = Mth.floor((screenHeight - 40) / scale);

        int lineHeight =
                (int)(9.0 * (minecraft.options.chatLineSpacing().get() + 1.0));

        int visibleLines =
                Math.min(
                        trimmedMessages.size() - chatScrollbarPos,
                        getLinesPerPage()
                );

        if (visibleLines <= 0)
            return;

        int relativeLine =
                (int)Math.floor((chatBottom - localY) / lineHeight);

        if (relativeLine < 0 || relativeLine >= visibleLines)
            return;

        ChatSelectionManager.hoveredIndex = chatScrollbarPos + relativeLine;
    }
}