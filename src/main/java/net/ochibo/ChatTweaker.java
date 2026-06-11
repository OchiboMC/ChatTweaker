package net.ochibo;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.message.MessageSignatureData;
import net.ochibo.custom.ModPackets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChatTweaker implements ModInitializer {
    public static final String MOD_ID = "chattweaker";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(
                ModPackets.RETRACT_MESSAGE_ID, (server, player, handler, buf, responseSender) -> {
                    int contentIndex = buf.readInt();
                    boolean hasSig = buf.readBoolean();
                    MessageSignatureData signature = hasSig ? MessageSignatureData.fromBuf(buf) : null;
                    String msgContent = buf.readString();
                    String senderName = player.getName().getString();

                    server.execute(() -> {
                        PlayerLookup.all(server).forEach(p -> {
                            PacketByteBuf outBuf = PacketByteBufs.create();
                            outBuf.writeInt(contentIndex);
                            outBuf.writeBoolean(hasSig);
                            if (hasSig) {
                                MessageSignatureData.write(outBuf, signature);
                            }
                            outBuf.writeString(msgContent);
                            outBuf.writeString(senderName);
                            ServerPlayNetworking.send(p, ModPackets.RETRACT_MESSAGE_ID, outBuf);
                        });
                    });
                }
        );

        ServerMessageEvents.CHAT_MESSAGE.register((signedMessage,serverPlayer,parameters) -> {

        });
    }
}