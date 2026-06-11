package net.ochibo.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.*;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MentionHighlighter {

    public static final Pattern MENTION_PATTERN = Pattern.compile("@(\\w+)");

    public static Text highlightMentions(String rawText) {
        var networkHandler = MinecraftClient.getInstance().getNetworkHandler();
        if (networkHandler == null) return Text.literal(rawText);

        MutableText result = Text.empty();
        Matcher matcher = MENTION_PATTERN.matcher(rawText);
        int lastIndex = 0;

        while (matcher.find()) {
            result.append(Text.literal(rawText.substring(lastIndex, matcher.start())));

            String fullMention = matcher.group(0);
            String nameWithoutAt = matcher.group(1);

            boolean isValidMention = nameWithoutAt.equalsIgnoreCase("all") ||
                    networkHandler.getPlayerList().stream()
                            .anyMatch(entry -> entry.getProfile().getName().equalsIgnoreCase(nameWithoutAt));

            if (isValidMention) {
                String commandText;

                if (nameWithoutAt.equalsIgnoreCase("all")) {
                    commandText = "/tell @a ";
                } else {
                    commandText = "/tell " + nameWithoutAt + " ";
                }
                String finalCommand = commandText;
                result.append(Text.literal(fullMention).styled(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, finalCommand))
                        .withColor(Formatting.YELLOW)
                ));
            } else {
                result.append(Text.literal(fullMention));
            }

            lastIndex = matcher.end();
        }

        if (lastIndex < rawText.length()) {
            result.append(Text.literal(rawText.substring(lastIndex)));
        }

        return result;
    }

    public static OrderedText overlayMentions(
            OrderedText base, String rawString, int firstCharacterIndex) {

        var networkHandler = MinecraftClient.getInstance().getNetworkHandler();
        if (networkHandler == null) return base;

        Set<Integer> mentionIndices = new HashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(rawString);
        while (matcher.find()) {
            String name = matcher.group(1);
            boolean valid = name.equalsIgnoreCase("all") ||
                    networkHandler.getPlayerList().stream()
                            .anyMatch(e -> e.getProfile().getName().equalsIgnoreCase(name));
            if (valid) {
                for (int i = matcher.start(); i < matcher.end(); i++) {
                    mentionIndices.add(i);
                }
            }
        }

        if (mentionIndices.isEmpty()) return base;

        return visitor -> base.accept((index, style, codePoint) -> {
            int rawIndex = firstCharacterIndex + index;
            Style finalStyle = mentionIndices.contains(rawIndex)
                    ? style.withColor(Formatting.YELLOW).withItalic(false)
                    : style;
            return visitor.accept(index, finalStyle, codePoint);
        });
    }
}