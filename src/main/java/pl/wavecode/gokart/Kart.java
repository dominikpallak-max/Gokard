package pl.wavecode.gokart;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class KartManager {

    private static final int MARK_LIFE = 140;
    private static final int MARK_LIMIT = 400;

    private static final class Mark {
        final BlockDisplay display;
        int ttl = MARK_LIFE;

        Mark(BlockDisplay display) {
            this.display = display;
        }
    }

    private final WaveGokart plugin;
    private final NamespacedKey key;
    private final File skinFile;
    private final Map<UUID, Kart> karts = new HashMap<>();
    private final Map<UUID, Skin> skins = new HashMap<>();
    private final List<Mark> marks = new ArrayList<>();

    public KartManager(WaveGokart plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "gokart");
        plugin.getDataFolder().mkdirs();
        this.skinFile = new File(plugin.getDataFolder(), "skiny.yml");
        loadSkins();
    }

    private void loadSkins() {
        if (!skinFile.exists()) {
            return;
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(skinFile);
        for (String k : cfg.getKeys(false)) {
            try {
                Skin s = Skin.find(cfg.getString(k));
                if (s != null) {
                    skins.put(UUID.fromString(k), s);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void saveSkins() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<UUID, Skin> en : skins.entrySet()) {
            cfg.set(en.getKey().toString(), en.getValue().id);
        }
        try {
            cfg.save(skinFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Nie udalo sie zapisac skinow: " + e.getMessage());
        }
    }

    public Skin skinOf(UUID id) {
        return skins.getOrDefault(id, Skin.NORMALNY);
    }

    public void setSkin(Player p, Skin skin) {
        skins.put(p.getUniqueId(), skin);
        saveSkins();
        Kart k = karts.get(p.getUniqueId());
        if (k != null) {
            k.setSkin(skin);
        }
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
        lore.add("&7Jeździ po wodzie, lawie i wjeżdża na bloki");
        lore.add("");
        lore.add("&7Sterowanie: &fW &7gaz, &fS &7hamulec, &fA/D &7skręt");
        lore.add("&7Spacja + skręt: &fdrift &7(ładuje mini-turbo)");
        lore.add("&7Ctrl albo F: &bnitro");
        lore.add("&7Wygląd: &f/wgokart skin <nazwa>");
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

    public void addMark(Location at, float yaw) {
        while (marks.size() >= MARK_LIMIT) {
            marks.remove(0).display.remove();
        }
        Location l = at.clone();
        l.setYaw(yaw);
        l.setPitch(0);
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, e -> {
            e.setBlock(Material.BLACK_CONCRETE.createBlockData());
            e.setPersistent(false);
            e.setViewRange(0.6f);
            e.setBrightness(new Display.Brightness(3, 3));
            e.setTransformation(new Transformation(
                    new Vector3f(-0.12f, 0f, -0.3f),
                    new Quaternionf(),
                    new Vector3f(0.24f, 0.012f, 0.6f),
                    new Quaternionf()));
        });
        marks.add(new Mark(d));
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
        Kart kart = new Kart(plugin, p, skinOf(p.getUniqueId()));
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
        if (karts.isEmpty() && marks.isEmpty()) {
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
        Iterator<Mark> it = marks.iterator();
        while (it.hasNext()) {
            Mark m = it.next();
            if (--m.ttl <= 0 || !m.display.isValid()) {
                m.display.remove();
                it.remove();
            }
        }
    }

    public void stopAll() {
        for (Kart k : new ArrayList<>(karts.values())) {
            k.remove();
        }
        karts.clear();
        for (Mark m : marks) {
            m.display.remove();
        }
        marks.clear();
    }
}
