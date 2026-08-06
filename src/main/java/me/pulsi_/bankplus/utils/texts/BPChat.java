package me.pulsi_.bankplus.utils.texts;

import me.pulsi_.bankplus.BankPlus;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BPChat {

    private final static Pattern pattern = Pattern.compile("#[a-fA-F0-9]{6}");
    private final static LegacyComponentSerializer legacySerializer = LegacyComponentSerializer.legacySection().toBuilder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    public static String prefix = "&a&lBank&9&lPlus";

    public static String color(String message) {
        if (message.contains("<") && message.contains(">")) {
            try {
                message = legacySerializer.serialize(MiniMessage.miniMessage().deserialize(message));
            } catch (Exception ignored) {
            }
        }
        if (BankPlus.getServerVersionInt() >= 16) {
            Matcher matcher = pattern.matcher(message);

            while (matcher.find()) {
                String color = message.substring(matcher.start(), matcher.end());
                message = message.replace(color, ChatColor.of(color) + "");
                matcher = pattern.matcher(message);
            }
        }
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}