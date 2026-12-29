package com.skyblockexp.ezlifesteal.command.subcommand;

import com.skyblockexp.ezlifesteal.command.LifestealCommand;
import com.skyblockexp.ezlifesteal.config.MessageService;
import com.skyblockexp.ezlifesteal.runtime.PluginAccessor;
import com.skyblockexp.ezlifesteal.service.BloodMoonEventService;
import com.skyblockexp.ezlifesteal.service.BloodMoonService;
import com.skyblockexp.ezlifesteal.util.DurationFormat;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

/**
 * {@code /lifesteal bloodmoon [top | start [minutes] | stop]}.
 */
public class BloodMoonSubcommand implements Subcommand {
    private static final int MAX_MINUTES = 24 * 60;
    private static final String MANAGE_PERMISSION = "lifesteal.bloodmoon.manage";

    @Override
    public boolean execute(CommandSender sender, Command command, String label, String[] args,
            LifestealCommand context) {
        final PluginAccessor plugin = context.getPluginAccessorPublic();
        final MessageService messages = plugin.getMessageService();
        final BloodMoonService bloodMoon = plugin.getBloodMoonService();
        final BloodMoonEventService events = plugin.getBloodMoonEventService();
        if (bloodMoon == null || events == null) {
            messages.sendMessage(sender, "bloodmoon-none");
            return true;
        }
        final String action = args.length < 2 ? "" : args[1];
        if ("start".equalsIgnoreCase(action)) {
            start(sender, args, context, bloodMoon, events);
        }
        else if ("stop".equalsIgnoreCase(action)) {
            if (context.requirePermissionPublic(sender, MANAGE_PERMISSION, "lifesteal.admin") && !events.stop()) {
                messages.sendMessage(sender, "bloodmoon-none");
            }
        }
        else if ("top".equalsIgnoreCase(action)) {
            events.sendRanking(sender);
        }
        else {
            sendStatus(sender, messages, bloodMoon);
        }
        return true;
    }

    private void start(CommandSender sender, String[] args, LifestealCommand context, BloodMoonService bloodMoon,
            BloodMoonEventService events) {
        if (!context.requirePermissionPublic(sender, MANAGE_PERMISSION, "lifesteal.admin")) {
            return;
        }
        final MessageService messages = context.getPluginAccessorPublic().getMessageService();
        int minutes = bloodMoon.getSettings().schedule().durationMinutes();
        if (args.length > 2) {
            try {
                minutes = Integer.parseInt(args[2]);
            }
            catch (NumberFormatException exception) {
                minutes = 0;
            }
        }
        if (minutes <= 0) {
            messages.sendMessage(sender, "modify-invalid-amount");
            return;
        }
        if (minutes > MAX_MINUTES) {
            messages.sendMessage(sender, "bloodmoon-too-long", Map.of("max", Integer.toString(MAX_MINUTES)));
            return;
        }
        if (!events.start(minutes)) {
            messages.sendMessage(sender, "bloodmoon-already-active");
        }
    }

    private void sendStatus(CommandSender sender, MessageService messages, BloodMoonService bloodMoon) {
        if (bloodMoon.isActive()) {
            messages.sendMessage(sender, "bloodmoon-active",
                    Map.of("time", DurationFormat.format(bloodMoon.remainingSeconds())));
            return;
        }
        final long until = bloodMoon.secondsUntilNext();
        if (until >= 0) {
            messages.sendMessage(sender, "bloodmoon-next", Map.of("time", DurationFormat.format(until)));
            return;
        }
        messages.sendMessage(sender, "bloodmoon-none");
    }
}
