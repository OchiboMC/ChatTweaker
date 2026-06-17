package net.ochibo;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.ochibo.custom.RetractMessagePayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChatTweaker implements ModInitializer {
    public static final String MOD_ID = "chattweaker";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(RetractMessagePayload.TYPE, RetractMessagePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RetractMessagePayload.TYPE, RetractMessagePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(
                RetractMessagePayload.TYPE,
                (payload, context) -> {
                    String senderName = context.player().getName().getString();

                    context.server().execute(() -> {
                        RetractMessagePayload outPayload = new RetractMessagePayload(
                                payload.contentIndex(),
                                payload.signature(),
                                payload.msgContent(),
                                senderName
                        );
                        PlayerLookup.all(context.server()).forEach(p ->
                                ServerPlayNetworking.send(p, outPayload)
                        );
                    });
                }
        );
    }
}