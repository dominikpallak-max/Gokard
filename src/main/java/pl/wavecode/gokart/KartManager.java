package pl.wavecode.gokart;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class KartManager {

    private final WaveGokart plugin;
    private final NamespacedKey key;
    private final Map<UUID, Kart> karts = new HashMap<>();

    public KartManager(WaveGokart plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "gokart");
    }

    public ItemStack createItem() {
        double max = plugin.maxSpeed();
        double sec = plugin.accelSeconds();
        double nitro = max * plugin.nitroMultiplier();

        ItemStack item = new ItemStack(Material.MINECART);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Msg.c(Msg.keep("&6&lGokart")));

        List<String> lore = new ArrayList<>();
        lore.add("&7Prędkość maksymalna: &f" + fmt(max) + " km/h");
        lore.add("&7Z nitro: &b" + fmt(nitro) + " km/h");
        lore.add("&7Przyspieszenie: &f0-" + fmt(max) + " km/h w " + fmt(sec) + " s");
        lore.add("");
        lore.add("&7Sterowanie: &fW &7gaz, &fS &7hamulec, &fA/D &7skręt");
        lore.add("&7Spacja + skręt: &fdrift &7(ładuje mini-turbo)");
        lore.add("&7Ctrl albo F: &bnitro");
        lore.add("");
        lore.add("&ePPM &7- włącz lub wyłącz gokarta");
        lore.add("&eShift &7- zejdź z gokarta");
        meta.lore(Msg.lore(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.1f", v);
    }

    public boolean isKartItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public boolean has(Player p) {
        return karts.containsKey(p.getUniqueId());
    }

    public boolean isKartEntity(Entity e) {
        for (Kart k : karts.values()) {
            if (k.pig.getUniqueId().equals(e.getUniqueId())) {
                return true;
            }
        }
        return false;
    }

    public void nitro(Player p) {
        Kart k = karts.get(p.getUniqueId());
        if (k != null) {
            k.toggleNitro();
        }
    }

    public void toggle(Player p) {
        Kart existing = karts.remove(p.getUniqueId());
        if (existing != null) {
            existing.remove();
            Msg.send(p, "&cGokart wyłączony.");
            return;
        }
        if (p.isInsideVehicle()) {
            Msg.send(p, "&cNajpierw zejdź z pojazdu.");
            return;
        }
        Kart kart = new Kart(plugin, p);
        if (!kart.mounted()) {
            kart.remove();
            Msg.send(p, "&cNie udało się wsiąść do gokarta.");
            return;
        }
        karts.put(p.getUniqueId(), kart);
        Msg.send(p, "&aGokart włączony! &7Shift - zejście, PPM z przedmiotem - wyłączenie.");
    }

    public boolean stop(Player p) {
        Kart k = karts.remove(p.getUniqueId());
        if (k == null) {
            return false;
        }
        k.remove();
        return true;
    }

    public void tick() {
        if (karts.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Kart> en : new ArrayList<>(karts.entrySet())) {
            Kart k = en.getValue();
            if (!k.tick()) {
                karts.remove(en.getKey());
                k.remove();
                if (k.owner.isOnline()) {
                    Msg.send(k.owner, "&7Zszedłeś z gokarta. Kliknij przedmiot, aby włączyć go ponownie.");
                }
            }
        }
    }

    public void stopAll() {
        for (Kart k : new ArrayList<>(karts.values())) {
            k.remove();
        }
        karts.clear();
    }
}
