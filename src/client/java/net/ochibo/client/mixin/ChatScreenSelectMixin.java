package net.ochibo.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;
import net.ochibo.client.mixin.mixinterface.ChatComponentAccessor;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

import static net.ochibo.client.ChatSelectionManager.lastClickedTick;
import static net.ochibo.client.ChatSelectionManager.selectedIndex;

@Mixin(ChatScreen.class)
public class ChatScreenSelectMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci){

    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_1) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        ChatComponent chat = client.gui.getChat();
        ChatComponentAccessor accessor = (ChatComponentAccessor) chat;

        List<?> lines = accessor.getMessages();
        if (lines.isEmpty()) return;

        double scale = client.options.chatScale().get();
        int width = ChatComponent.getWidth(client.options.chatWidth().get());
        int lineHeight = (int) (9.0 * (client.options.chatLineSpacing().get() + 1.0));
        int screenHeight = this.minecraftScreenHeight();
        int chatBottom = Mth.floor((screenHeight - 40) / scale);

        double localX = event.x() / scale - 4.0;
        double localY = event.y() / scale;

        int maxVisible = Math.min(lines.size() - accessor.getScrollbarPos(), chat.getLinesPerPage());
        if (maxVisible <= 0) return;

        if (localX < -4.0 || localX > width + 4.0) return;
        if (localY > chatBottom || localY < chatBottom - (double) maxVisible * lineHeight) return;

        int lineIndex = (int) Math.floor((chatBottom - localY) / lineHeight);
        if (lineIndex < 0 || lineIndex >= maxVisible) return;

        int selected = accessor.getScrollbarPos() + lineIndex;
        if (selected < 0 || selected >= lines.size()) return;

        selectedIndex = selected;
        lastClickedTick = client.level != null ? client.level.getGameTime() : 0L;
        cir.setReturnValue(true);
    }

    @Unique
    private int minecraftScreenHeight() {
        Minecraft client = Minecraft.getInstance();
        return client.getWindow().getGuiScaledHeight();
    }
}