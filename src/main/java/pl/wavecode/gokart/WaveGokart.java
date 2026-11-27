package pl.wavecode.gokart;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;

public final class WaveGokart extends JavaPlugin implements CommandExecutor {

    private KartManager karts;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        karts = new KartManager(this);
        getServer().getPluginManager().registerEvents(new Listeners(this), this);
        getCommand("wgokart").setExecutor(this);
        karts.start();
        getLogger().info("WaveGokart wlaczony.");
    }

    @Override
    public void onDisable() {
        if (karts != null) karts.stopAll();
    }

    KartManager karts() {
        return karts;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("pomoc")) {
            help(sender);
            return true;
        }
        if (!sender.hasPermission("wavegokart.admin")) {
            Msg.send(sender, "&cNie masz uprawnień.");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "daj" -> giveKart(sender, args);
            case "predkosc" -> setNumber(sender, args, "max-predkosc", 10, 300);
            case "przyspieszenie" -> setNumber(sender, args, "przyspieszenie-sekundy", 0.5, 30);
            case "nitro" -> setNumber(sender, args, "nitro-mnoznik", 1, 5);
            case "wylacz" -> {
                karts.stopAll();
                Msg.send(sender, "&aWszystkie gokarty usunięte.");
            }
            case "przeladuj" -> {
                reloadConfig();
                karts.loadSettings();
                Msg.send(sender, "&aKonfiguracja przeładowana.");
            }
            default -> help(sender);
        }
        return true;
    }

    private void giveKart(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Msg.send(sender, "&cUżycie: &f/wgokart daj <nick> [ilość]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Msg.send(sender, "&cGracz &f" + args[1] + " &cnie jest online.");
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException e) {
                Msg.send(sender, "&cIlość musi być liczbą.");
                return;
            }
        }
        for (int i = 0; i < amount; i++) {
            target.getInventory().addItem(karts.createItem());
        }
        Msg.send(sender, "&aDano &f" + amount + " &agokart(ów) graczowi &f" + target.getName());
    }

    private void setNumber(CommandSender sender, String[] args, String path, double min, double max) {
        if (args.length < 2) {
            Msg.send(sender, "&cUżycie: &f/wgokart " + args[0] + " <wartość>");
            return;
        }
        double value;
        try {
            value = Double.parseDouble(args[1].replace(',', '.'));
        } catch (NumberFormatException e) {
            Msg.send(sender, "&cWartość musi być liczbą.");
            return;
        }
        if (value < min || value > max) {
            Msg.send(sender, "&cWartość musi być między &f" + min + " &ca &f" + max);
            return;
        }
        getConfig().set(path, value);
        saveConfig();
        reloadConfig();
        karts.loadSettings();
        Msg.send(sender, "&aUstawiono &f" + path + " &a= &f" + value);
    }

    private void help(CommandSender sender) {
        Msg.send(sender, "&6&lWaveGokart &7- komendy:");
        Msg.send(sender, "&e/wgokart pomoc &7- ta lista");
        Msg.send(sender, "&e/wgokart daj <nick> [ilość] &7- daje gokarta");
        Msg.send(sender, "&e/wgokart predkosc <km/h> &7- maks. prędkość");
        Msg.send(sender, "&e/wgokart przyspieszenie <sek> &7- czas do maks. prędkości");
        Msg.send(sender, "&e/wgokart nitro <mnożnik> &7- mnożnik nitro");
        Msg.send(sender, "&e/wgokart wylacz &7- usuwa wszystkie gokarty");
        Msg.send(sender, "&e/wgokart przeladuj &7- przeładowuje config");
    }
}
