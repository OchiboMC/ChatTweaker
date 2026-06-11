package net.ochibo.client.mixin.mixinterface;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(ChatHud.class)
public interface ChatHudAccessor {
    @Invoker("isChatHidden")
    boolean invokeIsChatHidden();
    @Invoker("isChatFocused")
    boolean invokeIsChatFocused();
    @Accessor("messages")
    List<ChatHudLine> getMessages();
}