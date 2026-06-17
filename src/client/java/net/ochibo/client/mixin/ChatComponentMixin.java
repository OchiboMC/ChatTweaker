package net.ochibo.client.mixin;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.ochibo.client.interfaces.ChatComponentMixinExtension;
import net.ochibo.custom.RetractMessagePayload;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.ochibo.client.ChatSelectionManager.clearSelection;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin implements ChatComponentMixinExtension {

    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private Minecraft minecraft;
    @Shadow protected abstract void rescaleChat();

    @Unique
    private final Set<Integer> localMyMessageTicks = new HashSet<>();

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;"
                    + "Lnet/minecraft/network/chat/MessageSignature;"
                    + "Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;"
                    + "Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("TAIL")
    )
    private void onAddMessage(Component contents, MessageSignature signature,
                              GuiMessageSource source, GuiMessageTag tag,
                              CallbackInfo ci) {
        if (minecraft.player == null) return;
        if (allMessages.isEmpty()) return;

        String playerName = minecraft.player.getName().getString();
        if (contents.getString().contains("<" + playerName + ">")) {
            int tick = allMessages.getFirst().addedTime();
            localMyMessageTicks.add(tick);
        }
    }

    @Override
    public void chatTweaker$retractMessageAtIndex(int index) {
        if (index < 0 || index >= allMessages.size()) return;
        if (minecraft.player == null) return;

        GuiMessage target = allMessages.get(index);
        if (!localMyMessageTicks.contains(target.addedTime())) return;

        String msgContent = target.content().getString();
        MessageSignature signature = target.signature();
        int creationTick = target.addedTime();

        int contentIndex = 0;
        for (GuiMessage line : allMessages) {
            if (line.addedTime() == creationTick) break;
            if (line.content().getString().equals(msgContent)) contentIndex++;
        }

        ClientPlayNetworking.send(
                new RetractMessagePayload(contentIndex, signature, msgContent, null));

        applyRetraction(creationTick, minecraft.player.getName().getString());
    }

    @Override
    public void chatTweaker$retractMessageBySig(int contentIndex, MessageSignature signature,
                                                String msgContent, String senderName) {
        if (minecraft.player == null) return;
        if (senderName.equals(minecraft.player.getName().getString())) return;

        int targetTick = -1;

        if (signature != null) {
            for (GuiMessage line : allMessages) {
                if (line.signature() != null
                        && Arrays.equals(line.signature().bytes(), signature.bytes())) {
                    targetTick = line.addedTime();
                    break;
                }
            }
        }

        if (targetTick == -1) {
            int count = 0;
            for (GuiMessage line : allMessages) {
                if (line.content().getString().equals(msgContent)) {
                    if (count == contentIndex) {
                        targetTick = line.addedTime();
                        break;
                    }
                    count++;
                }
            }
        }

        if (targetTick == -1) return;
        applyRetraction(targetTick, senderName);
    }

    @Unique
    private void applyRetraction(int creationTick, String senderName) {
        Component retractedText = Component
                .translatable("chat.chattweaker.retracted", senderName)
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);

        for (int i = 0; i < allMessages.size(); i++) {
            if (allMessages.get(i).addedTime() == creationTick) {
                allMessages.set(
                        i,
                        new GuiMessage(
                                creationTick,
                                retractedText,
                                null,
                                GuiMessageSource.SYSTEM_SERVER,
                                GuiMessageTag.system()
                        )
                );
            }
        }

        rescaleChat();
        clearSelection();
    }
}