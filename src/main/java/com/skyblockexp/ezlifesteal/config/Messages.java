package com.skyblockexp.ezlifesteal.config;

import java.util.Map;
import org.bukkit.command.CommandSender;

/**
 * Sends a configured message, or an English fallback when the message service has no text for the key.
 */
public final class Messages {
    private Messages() {
    }

    public static void send(MessageService service, CommandSender receiver, String key,
            Map<String, String> placeholders, String fallback) {
        final String configured = service == null ? null : service.getMessage(key);
        if (configured == null || configured.isBlank()) {
            receiver.sendMessage(fallback);
            return;
        }
        service.sendMessage(receiver, key, placeholders);
    }

    public static void usage(MessageService service, CommandSender receiver, String command) {
        send(service, receiver, "usage", Map.of("command", command), "Usage: " + command);
    }
}
