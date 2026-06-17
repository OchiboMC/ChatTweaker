package net.ochibo.client;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class ChatSuggestionManager {
    private ChatSuggestionManager() {
    }

    public static CompletableFuture<Suggestions> getCustomSuggestions(SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        Minecraft client = Minecraft.getInstance();

        if ("all".startsWith(remaining)) {
            builder.suggest("all");
        }

        var networkHandler = client.getConnection();
        if (networkHandler != null) {
            String clientPlayerName = client.player.getName().getString();

            for (PlayerInfo player : networkHandler.getOnlinePlayers()) {
                String playerName = player.getProfile().name();
                if (playerName.toLowerCase(Locale.ROOT).startsWith(remaining)
                        && !playerName.equals(clientPlayerName)) {
                    builder.suggest(playerName);
                }
            }
        }

        return builder.buildFuture();
    }
}