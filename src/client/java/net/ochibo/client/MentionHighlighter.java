package net.ochibo.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MentionHighlighter {

    public static final Pattern MENTION_PATTERN = Pattern.compile("@(\\w+)");

    public static Component highlightMentions(String rawText) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return Component.literal(rawText);

        MutableComponent result = Component.empty();
        Matcher matcher = MENTION_PATTERN.matcher(rawText);
        int lastIndex = 0;

        while (matcher.find()) {
            result.append(Component.literal(rawText.substring(lastIndex, matcher.start())));

            String fullMention = matcher.group(0);
            String nameWithoutAt = matcher.group(1);

            boolean isValidMention = nameWithoutAt.equalsIgnoreCase("all") ||
                    connection.getOnlinePlayers().stream()
                            .anyMatch(entry -> entry.getProfile().name().equalsIgnoreCase(nameWithoutAt));

            if (isValidMention) {
                String commandText;

                if (nameWithoutAt.equalsIgnoreCase("all")) {
                    commandText = "/tell @a ";
                } else {
                    commandText = "/tell " + nameWithoutAt + " ";
                }
                String finalCommand = commandText;
                result.append(Component.literal(fullMention).withStyle(style -> style
                        .withClickEvent(new ClickEvent.SuggestCommand(finalCommand))
                        .withColor(ChatFormatting.YELLOW)
                ));
            } else {
                result.append(Component.literal(fullMention));
            }

            lastIndex = matcher.end();
        }

        if (lastIndex < rawText.length()) {
            result.append(Component.literal(rawText.substring(lastIndex)));
        }

        return result;
    }

    public static FormattedCharSequence overlayMentions(
            FormattedCharSequence base, String rawString, int firstCharacterIndex) {

        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return base;

        Set<Integer> mentionIndices = new HashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(rawString);
        while (matcher.find()) {
            String name = matcher.group(1);
            boolean valid = name.equalsIgnoreCase("all") ||
                    connection.getOnlinePlayers().stream()
                            .anyMatch(e -> e.getProfile().name().equalsIgnoreCase(name));
            if (valid) {
                for (int i = matcher.start(); i < matcher.end(); i++) {
                    mentionIndices.add(i);
                }
            }
        }

        if (mentionIndices.isEmpty()) return base;

        return sink -> base.accept((index, style, codePoint) -> {
            int rawIndex = firstCharacterIndex + index;
            Style finalStyle = mentionIndices.contains(rawIndex)
                    ? style.withColor(ChatFormatting.YELLOW).withItalic(false)
                    : style;
            return sink.accept(index, finalStyle, codePoint);
        });
    }
}