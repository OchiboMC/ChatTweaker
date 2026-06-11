package net.ochibo.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.ochibo.client.ChatSelectionManager;
import net.ochibo.client.interfaces.ChatHudMixinExtension;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenDeleteKeyMixin {

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onDeleteKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (keyCode == GLFW.GLFW_KEY_DELETE && ChatSelectionManager.selectedIndex != -1) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.inGameHud != null && client.player != null) {
                var chatHud = client.inGameHud.getChatHud();
                ((ChatHudMixinExtension) chatHud).chatTweaker$retractMessageAtIndex(ChatSelectionManager.selectedIndex);
                ChatSelectionManager.clearSelection();
                cir.setReturnValue(true);
            }
        }
    }
}