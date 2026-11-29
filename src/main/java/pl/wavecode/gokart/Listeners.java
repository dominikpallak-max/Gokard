package pl.wavecode.gokart;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class Listeners implements Listener {

    private final WaveGokart plugin;

    public Listeners(WaveGokart plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!plugin.karts().isKartItem(e.getItem())) {
            return;
        }
        e.setCancelled(true);
        e.setUseItemInHand(Event.Result.DENY);
        e.setUseInteractedBlock(Event.Result.DENY);

        Player p = e.getPlayer();
        if (!p.hasPermission("wavegokart.use")) {
            Msg.send(p, "&cNie masz uprawnień do jazdy gokartem.");
            return;
        }
        if (p.hasCooldown(Material.MINECART)) {
            return;
        }
        p.setCooldown(Material.MINECART, 10);
        plugin.karts().toggle(p);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (plugin.karts().has(e.getPlayer())) {
            e.setCancelled(true);
            plugin.karts().nitro(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityClick(PlayerInteractEntityEvent e) {
        if (plugin.karts().isKartEntity(e.getRightClicked())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCombust(EntityCombustEvent e) {
        Entity en = e.getEntity();
        if (plugin.karts().isKartEntity(en) || (en instanceof Player p && plugin.karts().has(p))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent e) {
        Entity en = e.getEntity();
        if (plugin.karts().isKartEntity(en)) {
            e.setCancelled(true);
            return;
        }
        if (en instanceof Player p && plugin.karts().has(p)) {
            switch (e.getCause()) {
                case LAVA, FIRE, FIRE_TICK, HOT_FLOOR, DROWNING, FALL -> e.setCancelled(true);
                default -> {
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.karts().stop(e.getPlayer());
    }
}
