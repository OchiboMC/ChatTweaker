package net.ochibo.client;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.ochibo.client.interfaces.ChatComponentMixinExtension;
import net.ochibo.custom.RetractMessagePayload;

public class ChatTweakerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                RetractMessagePayload.TYPE,
                (payload, context) -> {
                    context.client().execute(() -> {
                        var hud = context.client().gui.getChat();
                        ((ChatComponentMixinExtension) hud).chatTweaker$retractMessageBySig(
                                payload.contentIndex(),
                                payload.signature(),
                                payload.msgContent(),
                                payload.senderName()
                        );
                    });
                }
        );

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            if (sender == null) return;
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) return;
            GameProfile myProfile = client.getGameProfile();
            if (sender.id().equals(myProfile.id())) return;
            String chatText = message.getString();
            if (chatText.contains("@" + myProfile.name()) || chatText.contains("@all")) {
                client.player.playSound(SoundEvents.ARROW_HIT_PLAYER, 1, 1.5f);
                client.player.sendOverlayMessage(Component.translatable("chat.chattweaker.mentioned", sender.name()));
            }
        });
    }
}