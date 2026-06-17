package net.ochibo.custom;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.ochibo.ChatTweaker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public record RetractMessagePayload(
        int contentIndex,
        @Nullable MessageSignature signature,
        String msgContent,
        @Nullable String senderName
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(ChatTweaker.MOD_ID, "retract_message");

    public static final CustomPacketPayload.Type<@NotNull RetractMessagePayload> TYPE =
            new CustomPacketPayload.Type<>(ID);

    public static final StreamCodec<@NotNull RegistryFriendlyByteBuf, @NotNull RetractMessagePayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    RetractMessagePayload::contentIndex,

                    ByteBufCodecs.optional(ByteBufCodecs.BYTE_ARRAY),
                    payload -> payload.signature == null
                            ? Optional.empty()
                            : Optional.of(payload.signature.bytes()),

                    ByteBufCodecs.STRING_UTF8,
                    RetractMessagePayload::msgContent,

                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8),
                    payload -> Optional.ofNullable(payload.senderName),

                    (contentIndex, signatureBytes, msgContent, senderName) ->
                            new RetractMessagePayload(
                                    contentIndex,
                                    signatureBytes.map(MessageSignature::new).orElse(null),
                                    msgContent,
                                    senderName.orElse(null)
                            )
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}