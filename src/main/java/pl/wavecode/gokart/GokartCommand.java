package pl.wavecode.gokart;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class GokartCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "wavegokart.admin";
    private static final String USE = "wavegokart.use";
    private static final List<String> SUBS = List.of("daj", "predkosc", "przyspieszenie", "nitro", "model", "wylacz", "przeladuj", "pomoc");

    private static final String[] HELP = {
            "&b/wgokart daj <nick> [ilość] &8- &7daje gokarta do ekwipunku",
            "&b/wgokart skin <nazwa> &8- &7zmienia wygląd gokarta (normalny, swiateczny, halloween, wakacyjny)",
            "&b/wgokart predkosc <1-99> &8- &7maksymalna prędkość w km/h",
            "&b/wgokart przyspieszenie <sekundy> &8- &7czas rozpędzania do maksimum",
            "&b/wgokart nitro <1.0-2.5> &8- &7mnożnik prędkości z nitro",
            "&b/wgokart model <wysokość> <przód> &8- &7ustawia pozycję gokarta względem gracza",
            "&b/wgokart wylacz <nick> &8- &7wyłącza gokarta graczowi",
            "&b/wgokart przeladuj &8- &7wczytuje konfigurację od nowa"
    };

    private final WaveGokart plugin;

    public GokartCommand(WaveGokart plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("skin")) {
            skin(sender, a);
            return true;
        }
        if (!sender.hasPermission(PERMISSION)) {
            if (sender.hasPermission(USE)) {
                Msg.send(sender, "&7Użycie: &f/wgokart skin <nazwa>");
            } else {
                Msg.send(sender, "&cNie masz uprawnień.");
            }
            return true;
        }
        if (a.length == 0) {
            help(sender);
            return true;
        }
        switch (a[0].toLowerCase()) {
            case "daj" -> give(sender, a);
            case "predkosc" -> speed(sender, a);
            case "przyspieszenie" -> accel(sender, a);
            case "nitro" -> nitro(sender, a);
            case "model" -> model(sender, a);
            case "wylacz" -> off(sender, a);
            case "przeladuj" -> {
                plugin.reloadConfig();
                Msg.send(sender, "&aWczytano konfigurację. Prędkość: &f" + (int) plugin.maxSpeed() + " km/h&a.");
            }
            default -> help(sender);
        }
        return true;
    }

    private void help(CommandSender sender) {
        Msg.send(sender, "&7Komendy:");
        for (String line : HELP) {
            sender.sendMessage(Msg.c("&8 » " + line));
        }
    }

    private void skin(CommandSender sender, String[] a) {
        if (!(sender instanceof Player p)) {
            Msg.send(sender, "&cTylko dla graczy.");
            return;
        }
        if (!p.hasPermission(USE) && !p.hasPermission(PERMISSION)) {
            Msg.send(p, "&cNie masz uprawnień.");
            return;
        }
        if (a.length < 2) {
            Skin cur = plugin.karts().skinOf(p.getUniqueId());
            Msg.send(p, "&7Twój skin: &f" + cur.display + "&7. Dostępne: " + Skin.list());
            Msg.send(p, "&7Użycie: &f/wgokart skin <nazwa>");
            return;
        }
        Skin s = Skin.find(a[1]);
        if (s == null) {
            Msg.send(p, "&cNie ma takiego skina. Dostępne: " + Skin.list());
            return;
        }
        plugin.karts().setSkin(p, s);
        Msg.send(p, "&aUstawiono skin gokarta: &f" + s.display + "&a.");
    }

    private void give(CommandSender sender, String[] a) {
        if (a.length < 2) {
            Msg.send(sender, "&cUżycie: &f/wgokart daj <nick> [ilość]");
            return;
        }
        Player target = Bukkit.getPlayerExact(a[1]);
        if (target == null) {
            Msg.send(sender, "&cGracz &f" + a[1] + " &cjest offline.");
            return;
        }
        int amount = 1;
        if (a.length > 2) {
            try {
                amount = Math.max(1, Math.min(36, Integer.parseInt(a[2])));
            } catch (NumberFormatException ex) {
                Msg.send(sender, "&cIlość musi być liczbą.");
                return;
            }
        }
        for (int i = 0; i < amount; i++) {
            ItemStack item = plugin.karts().createItem();
            for (ItemStack left : target.getInventory().addItem(item).values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), left);
            }
        }
        Msg.send(sender, "&aDałeś &f" + target.getName() + " &agokarta &ax" + amount + "&a.");
        Msg.send(target, "&aDostałeś gokarta &ax" + amount + "&a.");
    }

    private void speed(CommandSender sender, String[] a) {
        if (a.length < 2) {
            Msg.send(sender, "&7Obecna prędkość: &f" + (int) plugin.maxSpeed() + " km/h&7. Użycie: &f/wgokart predkosc <1-99>");
            return;
        }
        try {
            double v = Double.parseDouble(a[1].replace(',', '.'));
            if (v < 1 || v > 99) {
                Msg.send(sender, "&cPodaj liczbę od 1 do 99.");
                return;
            }
            plugin.setMaxSpeed(v);
            Msg.send(sender, "&aUstawiono prędkość gokarta na &f" + (int) v + " km/h&a.");
        } catch (NumberFormatException ex) {
            Msg.send(sender, "&cTo nie jest liczba.");
        }
    }

    private void accel(CommandSender sender, String[] a) {
        if (a.length < 2) {
            Msg.send(sender, "&7Obecnie: &f" + plugin.accelSeconds() + " s&7. Użycie: &f/wgokart przyspieszenie <sekundy>");
            return;
        }
        try {
            double v = Double.parseDouble(a[1].replace(',', '.'));
            if (v < 0.5 || v > 20) {
                Msg.send(sender, "&cPodaj liczbę od 0.5 do 20.");
                return;
            }
            plugin.setAccelSeconds(v);
            Msg.send(sender, "&aGokart rozpędza się teraz do maksimum w &f" + v + " s&a.");
        } catch (NumberFormatException ex) {
            Msg.send(sender, "&cTo nie jest liczba.");
        }
    }

    private void nitro(CommandSender sender, String[] a) {
        if (a.length < 2) {
            Msg.send(sender, "&7Obecnie: &fx" + plugin.nitroMultiplier() + "&7. Użycie: &f/wgokart nitro <1.0-2.5>");
            return;
        }
        try {
            double v = Double.parseDouble(a[1].replace(',', '.'));
            if (v < 1.0 || v > 2.5) {
                Msg.send(sender, "&cPodaj liczbę od 1.0 do 2.5.");
                return;
            }
            plugin.setNitroMultiplier(v);
            Msg.send(sender, "&aNitro zwiększa teraz prędkość &f" + v + " &arazy.");
        } catch (NumberFormatException ex) {
            Msg.send(sender, "&cTo nie jest liczba.");
        }
    }

    private void model(CommandSender sender, String[] a) {
        if (a.length < 3) {
            Msg.send(sender, "&7Obecnie: wysokość &f" + plugin.modelY() + "&7, przód &f" + plugin.modelZ()
                    + "&7. Użycie: &f/wgokart model <wysokość> <przód>");
            return;
        }
        try {
            double y = Double.parseDouble(a[1].replace(',', '.'));
            double z = Double.parseDouble(a[2].replace(',', '.'));
            plugin.setModel(y, z);
            Msg.send(sender, "&aUstawiono pozycję gokarta: wysokość &f" + plugin.modelY() + "&a, przód &f" + plugin.modelZ() + "&a.");
        } catch (NumberFormatException ex) {
            Msg.send(sender, "&cTo nie są liczby.");
        }
    }

    private void off(CommandSender sender, String[] a) {
        if (a.length < 2) {
            Msg.send(sender, "&cUżycie: &f/wgokart wylacz <nick>");
            return;
        }
        Player target = Bukkit.getPlayerExact(a[1]);
        if (target == null) {
            Msg.send(sender, "&cGracz &f" + a[1] + " &cjest offline.");
            return;
        }
        if (plugin.karts().stop(target)) {
            Msg.send(sender, "&aWyłączono gokarta graczowi &f" + target.getName() + "&a.");
            Msg.send(target, "&7Twój gokart został wyłączony.");
        } else {
            Msg.send(sender, "&cTen gracz nie jedzie gokartem.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] a) {
        boolean admin = sender.hasPermission(PERMISSION);
        boolean use = sender.hasPermission(USE);
        if (!admin && !use) {
            return List.of();
        }
        if (a.length == 1) {
            List<String> subs = new ArrayList<>();
            if (admin) {
                subs.addAll(SUBS);
            }
            subs.add("skin");
            return filter(subs, a[0]);
        }
        String sub = a[0].toLowerCase();
        if (sub.equals("skin")) {
            if (a.length == 2) {
                List<String> ids = new ArrayList<>();
                for (Skin s : Skin.values()) {
                    ids.add(s.id);
                }
                return filter(ids, a[1]);
            }
            return List.of();
        }
        if (!admin) {
            return List.of();
        }
        if (a.length == 2) {
            return switch (sub) {
                case "daj", "wylacz" -> filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), a[1]);
                case "predkosc" -> filter(List.of("30", "60", "80", "99"), a[1]);
                case "przyspieszenie" -> filter(List.of("1", "2", "3", "5"), a[1]);
                case "nitro" -> filter(List.of("1.2", "1.35", "1.5", "2"), a[1]);
                case "model" -> filter(List.of("0", "0.1", "0.2", "-0.1"), a[1]);
                default -> List.of();
            };
        }
        if (a.length == 3 && sub.equals("daj")) {
            return filter(List.of("1", "2", "5"), a[2]);
        }
        if (a.length == 3 && sub.equals("model")) {
            return filter(List.of("0", "0.1", "-0.1"), a[2]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String typed) {
        String lower = typed.toLowerCase();
        List<String> out = new ArrayList<>();
        for (String o : options) {
            if (o.toLowerCase().startsWith(lower)) {
                out.add(o);
            }
        }
        return out;
    }
}
