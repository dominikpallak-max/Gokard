package pl.wavecode.gokart;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class Listeners implements Listener {

    private final WaveGokart plugin;

    public Listeners(WaveGokart plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = e.getItem();
        KartManager manager = plugin.karts();
        if (!manager.isKartItem(item)) return;

        e.setCancelled(true);
        Player player = e.getPlayer();
        if (!player.hasPermission("wavegokart.use")) {
            Msg.send(player, "&cNie masz uprawnień do jazdy gokartem.");
            return;
        }
        if (manager.ridingKart(player) != null) return;

        Location at = e.getClickedBlock() != null
                ? e.getClickedBlock().getLocation().add(0.5, 1, 0.5)
                : player.getLocation();
        at.setYaw(player.getLocation().getYaw());
        manager.spawn(at, player);
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        KartManager manager = plugin.karts();
        Kart kart = manager.kartOf(e.getRightClicked());
        if (kart == null) return;

        e.setCancelled(true);
        if (manager.ridingKart(e.getPlayer()) != null) return;
        kart.mount(e.getPlayer());
    }

    @EventHandler
    public void onInput(PlayerInputEvent e) {
        plugin.karts().onInput(e.getPlayer(), e.getInput());
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (plugin.karts().ridingKart(player) == null) return;
        switch (e.getCause()) {
            case LAVA, FIRE, FIRE_TICK, DROWNING, HOT_FLOOR -> e.setCancelled(true);
            default -> { }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.karts().onQuit(e.getPlayer());
    }
}
