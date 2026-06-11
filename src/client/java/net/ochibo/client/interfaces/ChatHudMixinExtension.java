package net.ochibo.client.interfaces;

import net.minecraft.network.message.MessageSignatureData;

public interface ChatHudMixinExtension {
    void chatTweaker$retractMessageAtIndex(int index);
    void chatTweaker$retractMessageBySig(int creationTick, MessageSignatureData signature, String msgContent, String senderName);
}