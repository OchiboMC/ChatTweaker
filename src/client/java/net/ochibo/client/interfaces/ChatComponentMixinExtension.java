package net.ochibo.client.interfaces;

import net.minecraft.network.chat.MessageSignature;

public interface ChatComponentMixinExtension {
    void chatTweaker$retractMessageAtIndex(int index);
    void chatTweaker$retractMessageBySig(int creationTick, MessageSignature signature, String msgContent, String senderName);
}