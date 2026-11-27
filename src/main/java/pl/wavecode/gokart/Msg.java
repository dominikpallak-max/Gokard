package pl.wavecode.gokart;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

public final class Msg {

    private Msg() {}

    public static Component c(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    public static void send(CommandSender sender, String text) {
        sender.sendMessage(c(text));
    }
}
