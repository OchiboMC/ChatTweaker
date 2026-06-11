package net.ochibo.client.mixin.mixinterface;

import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatHud.class)
public interface ChatHudAccessor {
    @Invoker("isChatHidden")
    boolean invokeIsChatHidden();
    @Invoker("isChatFocused")
    boolean invokeIsChatFocused();
}