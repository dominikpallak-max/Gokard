package pl.wavecode.gokart;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class WaveGokart extends JavaPlugin {

    private KartManager karts;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        karts = new KartManager(this);

        GokartCommand command = new GokartCommand(this);
        PluginCommand pc = getCommand("wgokart");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }

        getServer().getPluginManager().registerEvents(new Listeners(this), this);
        getServer().getScheduler().runTaskTimer(this, karts::tick, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (karts != null) {
            karts.stopAll();
            karts.saveSkins();
        }
    }

    public KartManager karts() {
        return karts;
    }

    public double maxSpeed() {
        return Math.max(1, Math.min(99, getConfig().getDouble("max-predkosc", 60)));
    }

    public double accelSeconds() {
        return Math.max(0.5, Math.min(20, getConfig().getDouble("przyspieszenie-sekundy", 3.0)));
    }

    public double nitroMultiplier() {
        return Math.max(1.0, Math.min(2.5, getConfig().getDouble("nitro-mnoznik", 1.35)));
    }

    public double modelY() {
        return Math.max(-1.0, Math.min(1.0, getConfig().getDouble("model-y", 0.1)));
    }

    public double modelZ() {
        return Math.max(-1.0, Math.min(1.0, getConfig().getDouble("model-z", 0.0)));
    }

    public void setMaxSpeed(double v) {
        getConfig().set("max-predkosc", Math.max(1, Math.min(99, v)));
        saveConfig();
    }

    public void setAccelSeconds(double v) {
        getConfig().set("przyspieszenie-sekundy", Math.max(0.5, Math.min(20, v)));
        saveConfig();
    }

    public void setNitroMultiplier(double v) {
        getConfig().set("nitro-mnoznik", Math.max(1.0, Math.min(2.5, v)));
        saveConfig();
    }

    public void setModel(double y, double z) {
        getConfig().set("model-y", Math.max(-1.0, Math.min(1.0, y)));
        getConfig().set("model-z", Math.max(-1.0, Math.min(1.0, z)));
        saveConfig();
    }
}
