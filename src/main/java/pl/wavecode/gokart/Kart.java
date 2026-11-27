package pl.wavecode.gokart;

import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Kart {

    private static final int ACTIONBAR_TICKS = 140;  // 7 sekund
    private static final int MARK_LIFE = 200;        // 10 sekund
    private static final int MAX_MARKS = 150;
    private static final int UNRIDDEN_LIMIT = 2400;  // 2 minuty bez kierowcy

    private record Part(double lx, double ly, double lz, float sx, float sy, float sz, Material mat) {}
    private record Surface(double y, boolean liquid) {}
    private record Mark(BlockDisplay display, long expires) {}

    // lx = w prawo, lz = w przód (względem kierunku gokarta)
    private static final List<Part> LAYOUT = List.of(
            new Part(0.0, 0.3, 0.0, 0.9f, 0.3f, 1.2f, Material.BLACK_CONCRETE),     // podwozie
            new Part(-0.55, 0.0, -0.6, 0.25f, 0.25f, 0.4f, Material.BLACK_CONCRETE), // tylne koło L
            new Part(0.55, 0.0, -0.6, 0.25f, 0.25f, 0.4f, Material.BLACK_CONCRETE),  // tylne koło P
            new Part(-0.55, 0.0, 0.6, 0.25f, 0.25f, 0.4f, Material.BLACK_CONCRETE),  // przednie koło L
            new Part(0.55, 0.0, 0.6, 0.25f, 0.25f, 0.4f, Material.BLACK_CONCRETE),   // przednie koło P
            new Part(0.0, 0.7, -0.2, 0.6f, 0.2f, 0.6f, Material.RED_CONCRETE),       // siedzenie
            new Part(0.0, 0.9, 0.5, 0.5f, 0.1f, 0.5f, Material.YELLOW_CONCRETE)      // kierownica
    );
    private static final int REAR_LEFT = -1;   // lx tylnego koła lewego
    private static final int REAR_RIGHT = 1;   // lx tylnego koła prawego

    private final KartManager manager;
    private final World world;
    private final Pig pig;
    private final TextDisplay label;
    private final List<BlockDisplay> parts = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();

    private double x, y, z, yaw;
    private double speed;      // bloki na tick, ujemna = wstecz
    private double distance;   // przejechane bloki
    private Player rider;
    private Input input;
    private long ticks;
    private long mountedAt;
    private int unridden;
    private boolean drifting;

    Kart(KartManager manager, Location at) {
        this.manager = manager;
        this.world = at.getWorld();
        this.x = at.getX();
        this.y = at.getY();
        this.z = at.getZ();
        this.yaw = at.getYaw();

        this.pig = world.spawn(at, Pig.class, p -> {
            p.setAI(false);
            p.setSilent(true);
            p.setInvisible(true);
            p.setGravity(false);
            p.setInvulnerable(true);
            p.setPersistent(true);
            p.setRemoveWhenFarAway(false);
        });

        this.label = world.spawn(at, TextDisplay.class, t -> {
            t.setBillboard(Display.Billboard.CENTER);
            t.setShadowed(true);
            t.setTeleportDuration(2);
        });

        for (Part part : LAYOUT) {
            parts.add(world.spawn(at, BlockDisplay.class, d -> {
                d.setBlock(part.mat().createBlockData());
                d.setTransformation(new Transformation(
                        new Vector3f(-part.sx() / 2f, 0f, -part.sz() / 2f),
                        new Quaternionf(),
                        new Vector3f(part.sx(), part.sy(), part.sz()),
                        new Quaternionf()));
                d.setTeleportDuration(2);
            }));
        }
        updateModel();
    }

    Pig pig() {
        return pig;
    }

    Player rider() {
        return rider;
    }

    void mount(Player player) {
        if (rider != null || !pig.getPassengers().isEmpty()) return;
        if (!pig.addPassenger(player)) return;
        rider = player;
        input = null;
        mountedAt = ticks;
        unridden = 0;

        Location at = loc(x, y, z);
        // dźwięk uruchamiania
        world.playSound(at, Sound.BLOCK_PISTON_EXTEND, 1f, 0.5f);
        world.playSound(at, Sound.ENTITY_MINECART_INSIDE, 1f, 0.6f);
        world.playSound(at, Sound.ENTITY_MINECART_RIDING, 1f, 0.8f);
        player.sendActionBar(actionBarText());
    }

    void onInput(Input in) {
        this.input = in;
        if (in.isSneak()) dismount();
    }

    void dismount() {
        if (rider == null) return;
        pig.removePassenger(rider);
        rider = null;
        input = null;
    }

    void destroy() {
        rider = null;
        if (pig.isValid()) pig.remove();
        label.remove();
        parts.forEach(BlockDisplay::remove);
        marks.forEach(m -> m.display().remove());
        marks.clear();
        manager.forget(this);
    }

    void tick(KartManager.Settings s) {
        ticks++;
        if (!pig.isValid()) {
            destroy();
            return;
        }

        if (rider != null && (!rider.isOnline() || !pig.getPassengers().contains(rider))) {
            rider = null;
            input = null;
        }
        if (rider == null) {
            unridden++;
            if (unridden > UNRIDDEN_LIMIT) {
                destroy();
                return;
            }
        } else {
            unridden = 0;
            rider.setFireTicks(0);
            if (rider.getRemainingAir() < rider.getMaximumAir()) {
                rider.setRemainingAir(rider.getMaximumAir());
            }
        }

        boolean fwd = false, back = false, left = false, right = false, jump = false, sprint = false;
        if (rider != null && input != null) {
            fwd = input.isForward();
            back = input.isBackward();
            left = input.isLeft();
            right = input.isRight();
            jump = input.isJump();
            sprint = input.isSprint();
        }

        // --- prędkość ---
        double maxTick = s.maxKmh() / 3.6 / 20.0;
        double boost = sprint ? s.nitroMul() : 1.0;
        double top = maxTick * boost;
        double accel = maxTick / (s.accelSec() * 20.0) * boost;

        if (fwd) {
            speed += accel;
        } else if (back) {
            speed -= (speed > 0 ? accel * 2.0 : accel);   // hamulec
        } else {
            speed *= 0.99;                                 // tarcie
        }
        if (rider == null) speed *= 0.96;
        if (speed > top) speed = Math.max(top, speed - accel);
        speed = Math.max(-maxTick * 0.3, Math.min(speed, top));

        // --- skręt i drift ---
        double absSpeed = Math.abs(speed);
        boolean turning = left ^ right;
        drifting = jump && turning && absSpeed > maxTick * 0.3;
        if (turning && absSpeed > 0.005) {
            double factor = Math.min(1.0, absSpeed / (maxTick * 0.6));
            double rate = 3.0 * factor * (drifting ? 1.8 : 1.0);
            double dir = left ? -1.0 : 1.0;
            if (speed < 0) dir = -dir;
            yaw = normalize(yaw + dir * rate);
        }
        if (drifting) speed *= 0.995;

        // --- ruch (w krokach, żeby nie przeskakiwać bloków) ---
        double rad = Math.toRadians(yaw);
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        if (speed != 0) {
            int steps = Math.max(1, (int) Math.ceil(Math.abs(speed) / 0.35));
            double stepLen = speed / steps;
            for (int i = 0; i < steps; i++) {
                double nx = x + fx * stepLen;
                double nz = z + fz * stepLen;
                Surface sf = scan(nx, y, nz, floor(y) + 1);
                if (sf == null) {
                    x = nx;
                    z = nz;
                    y -= 0.6;                  // spada
                } else if (sf.y() - y > 1.01) {
                    speed = 0;                 // ściana wyższa niż 1 blok
                    break;
                } else {
                    x = nx;                    // jedzie / wjeżdża na blok
                    z = nz;
                    y = sf.y();
                }
            }
        }

        // --- podparcie: lawa i woda też trzymają gokarta ---
        Surface here = scan(x, y, z, floor(y + 0.01));
        boolean onLiquid = false;
        if (here == null) {
            y -= 0.6;
        } else {
            y = here.y();
            onLiquid = here.liquid();
        }
        if (y < world.getMinHeight()) {
            destroy();
            return;
        }
        if (onLiquid) speed *= 0.97;
        absSpeed = Math.abs(speed);

        distance += absSpeed;
        pig.teleport(loc(x, y, z));
        updateModel();

        label.text(Msg.c(String.format(Locale.US,
                "&6&lGokart &8| &e%.0f km/h &8| &b%.2f km",
                absSpeed * 72.0, distance / 1000.0)));

        // --- efekty ---
        double[] rear = offset(0, -1.1);
        Location rearLoc = loc(x + rear[0], y + 0.4, z + rear[1]);
        if (absSpeed > 0.02 && ticks % 2 == 0) {
            world.spawnParticle(Particle.CLOUD, rearLoc, 2, 0.15, 0.05, 0.15, 0.01);
        }
        if (drifting) {
            world.spawnParticle(Particle.LARGE_SMOKE, rearLoc, 6, 0.3, 0.1, 0.3, 0.02);
            world.spawnParticle(Particle.LAVA, rearLoc, 1);
            if (ticks % 2 == 0) {
                addMark(REAR_LEFT * 0.55);
                addMark(REAR_RIGHT * 0.55);
            }
            if (ticks % 8 == 0) {
                world.playSound(rearLoc, Sound.BLOCK_GRINDSTONE_USE, 0.6f, 1.8f);
            }
        }
        if (absSpeed > 0.02 && ticks % 8 == 0) {
            float pitch = (float) Math.min(1.8, 0.5 + absSpeed / maxTick);
            world.playSound(loc(x, y, z), Sound.ENTITY_MINECART_RIDING, 0.7f, pitch);
        }

        marks.removeIf(m -> {
            if (ticks >= m.expires()) {
                m.display().remove();
                return true;
            }
            return false;
        });

        // --- actionbar przez 7 sekund po wsiadnięciu ---
        if (rider != null && ticks - mountedAt < ACTIONBAR_TICKS && ticks % 10 == 0) {
            rider.sendActionBar(actionBarText());
        }
    }

    // ------------------------------------------------------------------

    private static net.kyori.adventure.text.Component actionBarText() {
        return Msg.c("&fW &7- Przód &8| &fD &7- Prawo &8| &fA &7- Lewo &8| &fS &7- Hamulec");
    }

    /** Zwraca najwyższą powierzchnię (ciało stałe lub ciecz) w kolumnie od topK w dół. */
    private Surface scan(double px, double py, double pz, int topK) {
        int bx = floor(px), bz = floor(pz);
        for (int k = topK; k >= topK - 5; k--) {
            Material m = world.getBlockAt(bx, k, bz).getType();
            if (m == Material.WATER || m == Material.LAVA) return new Surface(k + 0.9, true);
            if (m.isSolid()) return new Surface(k + 1.0, false);
        }
        return null;
    }

    private void updateModel() {
        for (int i = 0; i < LAYOUT.size(); i++) {
            Part p = LAYOUT.get(i);
            double[] o = offset(p.lx(), p.lz());
            parts.get(i).teleport(loc(x + o[0], y + p.ly(), z + o[1]));
        }
        label.teleport(loc(x, y + 2.1, z));
    }

    private void addMark(double lx) {
        double[] o = offset(lx, -0.6);
        Location at = loc(x + o[0], y + 0.02, z + o[1]);
        float w = 0.22f, d = 0.35f;
        Quaternionf rot = new Quaternionf().rotateY((float) Math.toRadians(yaw));
        Vector3f t = rot.transform(new Vector3f(-w / 2f, 0f, -d / 2f));
        BlockDisplay mark = world.spawn(at, BlockDisplay.class, b -> {
            b.setBlock(Material.BLACK_CONCRETE.createBlockData());
            b.setTransformation(new Transformation(t, rot, new Vector3f(w, 0.01f, d), new Quaternionf()));
        });
        marks.add(new Mark(mark, ticks + MARK_LIFE));
        if (marks.size() > MAX_MARKS) marks.remove(0).display().remove();
    }

    /** Przesunięcie lokalne (w prawo, w przód) przeliczone na współrzędne świata. */
    private double[] offset(double lx, double lz) {
        double rad = Math.toRadians(yaw);
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        double rx = -Math.cos(rad), rz = -Math.sin(rad);
        return new double[]{rx * lx + fx * lz, rz * lx + fz * lz};
    }

    private Location loc(double px, double py, double pz) {
        return new Location(world, px, py, pz, (float) yaw, 0f);
    }

    private static double normalize(double a) {
        a = (a + 180) % 360;
        if (a < 0) a += 360;
        return a - 180;
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }
}
