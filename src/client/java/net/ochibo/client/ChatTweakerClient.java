package net.ochibo.client;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.ochibo.client.interfaces.ChatHudMixinExtension;
import net.ochibo.client.mixin.mixinterface.ChatHudAccessor;
import net.ochibo.custom.ModPackets;

import java.util.List;

public class ChatTweakerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                ModPackets.RETRACT_MESSAGE_ID, (client, handler, buf, responseSender) -> {
                    int contentIndex = buf.readInt();
                    boolean hasSig = buf.readBoolean();
                    MessageSignatureData signature = hasSig ? MessageSignatureData.fromBuf(buf) : null;
                    String msgContent = buf.readString();
                    String senderName = buf.readString();

                    client.execute(() -> {
                        if (client.inGameHud == null) return;
                        var hud = client.inGameHud.getChatHud();
                        ((ChatHudMixinExtension) hud).chatTweaker$retractMessageBySig(contentIndex, signature, msgContent, senderName);
                    });
                }
        );

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            if (sender == null) return;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null) return;
            GameProfile myProfile = client.getSession().getProfile();
            if (sender.getId().equals(myProfile.getId()))return;
            String chatText = message.getString();
            if (chatText.contains("@" + myProfile.getName()) || chatText.contains("@all")) {
                client.player.playSound(SoundEvents.ENTITY_ARROW_HIT_PLAYER, 1, 1.5f);
                client.player.sendMessage(Text.translatable("chat.chattweaker.mentioned", sender.getName()), true);
            }
        });
    }
}