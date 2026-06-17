package net.ochibo.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.ochibo.client.interfaces.ChatComponentMixinExtension;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static net.ochibo.client.ChatSelectionManager.clearSelection;
import static net.ochibo.client.ChatSelectionManager.selectedIndex;

@Mixin(ChatScreen.class)
public class ChatScreenDeleteKeyMixin {

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onDeleteKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.key() != GLFW.GLFW_KEY_DELETE) return;
        if (selectedIndex == -1) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        var chatHud = client.gui.getChat();
        ((ChatComponentMixinExtension) chatHud).chatTweaker$retractMessageAtIndex(selectedIndex);
        clearSelection();
        cir.setReturnValue(true);
    }
}