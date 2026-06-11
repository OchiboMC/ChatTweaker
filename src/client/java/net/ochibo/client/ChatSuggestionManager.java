package net.ochibo.client;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import java.util.concurrent.CompletableFuture;

public class ChatSuggestionManager {
    public static CompletableFuture<Suggestions> getCustomSuggestions(SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase();

        if ("all".startsWith(remaining)) {
            builder.suggest("all");
        }

        var networkHandler = MinecraftClient.getInstance().getNetworkHandler();
        String clientPlayerName = MinecraftClient.getInstance().getSession().getUsername();
        if (networkHandler != null) {
            for (PlayerListEntry player : networkHandler.getPlayerList()) {
                String playerName = player.getProfile().getName();
                if (playerName.toLowerCase().startsWith(remaining) && !playerName.equals(clientPlayerName)) {
                    builder.suggest(playerName);
                }
            }
        }

        return builder.buildFuture();
    }
}