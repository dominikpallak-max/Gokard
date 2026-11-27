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
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

final class Kart {

    private enum Group { BODY, FL, FR, RL, RR, STEER }

    private static final class Piece {
        final Group group;
        final Material material;
        final Vector3f rel;
        final Vector3f size;
        float extra;
        boolean light;
        boolean brake;

        Piece(Group group, Material material, double x, double y, double z, double sx, double sy, double sz) {
            this.group = group;
            this.material = material;
            this.rel = new Vector3f((float) x, (float) y, (float) z);
            this.size = new Vector3f((float) sx, (float) sy, (float) sz);
        }
    }

    private static final Vector3f[] PIVOTS = {
            new Vector3f(0f, 0f, 0f),
            new Vector3f(0.58f, 0.17f, 0.77f),
            new Vector3f(-0.58f, 0.17f, 0.77f),
            new Vector3f(0.62f, 0.21f, -0.60f),
            new Vector3f(-0.62f, 0.21f, -0.60f),
            new Vector3f(0f, 0.68f, 0.47f)
    };

    private static final List<Piece> MODEL = new ArrayList<>();

    static {
        b(Material.RED_CONCRETE, -0.40, 0.14, -0.55, 0.80, 0.08, 1.55);
        b(Material.BLACK_CONCRETE, -0.36, 0.10, -0.50, 0.72, 0.05, 1.40);
        b(Material.SEA_LANTERN, -0.30, 0.06, -0.30, 0.60, 0.04, 1.00).light = true;
        b(Material.RED_CONCRETE, -0.28, 0.16, 1.00, 0.56, 0.12, 0.30);
        b(Material.RED_CONCRETE, -0.18, 0.16, 1.28, 0.36, 0.10, 0.20);
        b(Material.WHITE_CONCRETE, -0.07, 0.28, 1.00, 0.14, 0.02, 0.48);
        b(Material.BLACK_CONCRETE, -0.62, 0.10, 1.32, 1.24, 0.04, 0.22);
        m(Material.RED_CONCRETE, 0.58, 0.10, 1.30, 0.04, 0.14, 0.26, false, false);
        m(Material.RED_CONCRETE, 0.40, 0.16, -0.15, 0.26, 0.22, 0.70, false, false);
        m(Material.WHITE_CONCRETE, 0.47, 0.38, -0.10, 0.10, 0.02, 0.60, false, false);
        m(Material.BLACK_CONCRETE, 0.42, 0.20, 0.55, 0.22, 0.14, 0.04, false, false);
        b(Material.BLACK_CONCRETE, -0.26, 0.22, -0.32, 0.52, 0.10, 0.55);
        b(Material.BLACK_CONCRETE, -0.26, 0.22, -0.44, 0.52, 0.62, 0.12);
        b(Material.RED_CONCRETE, -0.20, 0.80, -0.46, 0.40, 0.14, 0.10);
        b(Material.GRAY_CONCRETE, -0.26, 0.22, -0.75, 0.52, 0.34, 0.28);
        b(Material.LIGHT_GRAY_CONCRETE, -0.18, 0.56, -0.70, 0.36, 0.08, 0.18);
        m(Material.LIGHT_GRAY_CONCRETE, 0.14, 0.30, -0.86, 0.08, 0.08, 0.14, false, false);
        m(Material.BLACK_CONCRETE, 0.22, 0.30, -0.80, 0.05, 0.28, 0.05, false, false);
        b(Material.RED_CONCRETE, -0.62, 0.58, -0.86, 1.24, 0.05, 0.30);
        m(Material.WHITE_CONCRETE, 0.60, 0.50, -0.88, 0.04, 0.24, 0.34, false, false);
        m(Material.RED_TERRACOTTA, 0.30, 0.585, -0.89, 0.20, 0.045, 0.03, true, true);
        m(Material.GLOWSTONE, 0.08, 0.19, 1.47, 0.10, 0.07, 0.03, true, false);
        b(Material.BLACK_CONCRETE, -0.03, 0.30, 0.38, 0.06, 0.32, 0.06);
        b(Material.BLACK_CONCRETE, -0.15, 0.30, 0.28, 0.30, 0.10, 0.18);
        b(Material.BLACK_CONCRETE, -0.50, 0.14, 0.77, 1.00, 0.05, 0.05);
        b(Material.BLACK_CONCRETE, -0.55, 0.19, -0.60, 1.10, 0.05, 0.05);
        m(Material.BLACK_CONCRETE, 0.25, 0.30, -0.48, 0.05, 0.75, 0.05, false, false);
        b(Material.BLACK_CONCRETE, -0.30, 1.00, -0.48, 0.60, 0.05, 0.05);

        wheel(Group.FL, 0.18, 0.34);
        wheel(Group.FR, 0.18, 0.34);
        wheel(Group.RL, 0.26, 0.42);
        wheel(Group.RR, 0.26, 0.42);

        s(Material.BLACK_CONCRETE, -0.17, -0.015, -0.17, 0.34, 0.03, 0.05);
        s(Material.BLACK_CONCRETE, -0.17, -0.015, 0.12, 0.34, 0.03, 0.05);
        s(Material.BLACK_CONCRETE, -0.17, -0.015, -0.17, 0.05, 0.03, 0.34);
        s(Material.BLACK_CONCRETE, 0.12, -0.015, -0.17, 0.05, 0.03, 0.34);
        s(Material.RED_CONCRETE, -0.05, -0.02, -0.05, 0.10, 0.04, 0.10);
    }

    private static Piece b(Material mat, double x, double y, double z, double sx, double sy, double sz) {
        Piece p = new Piece(Group.BODY, mat, x, y, z, sx, sy, sz);
        MODEL.add(p);
        return p;
    }

    private static void m(Material mat, double x, double y, double z, double sx, double sy, double sz, boolean light, boolean brake) {
        for (int side = 0; side < 2; side++) {
            double px = side == 0 ? x : -x - sx;
            Piece p = new Piece(Group.BODY, mat, px, y, z, sx, sy, sz);
            p.light = light;
            p.brake = brake;
            MODEL.add(p);
        }
    }

    private static void s(Material mat, double x, double y, double z, double sx, double sy, double sz) {
        MODEL.add(new Piece(Group.STEER, mat, x, y, z, sx, sy, sz));
    }

    private static void wheel(Group g, double w, double d) {
        Piece a = new Piece(g, Material.BLACK_CONCRETE, -w / 2, -d / 2, -d / 2, w, d, d);
        Piece c = new Piece(g, Material.BLACK_CONCRETE, -w / 2, -d / 2, -d / 2, w, d, d);
        c.extra = (float) (Math.PI / 4);
        MODEL.add(a);
        MODEL.add(c);
        MODEL.add(new Piece(g, Material.LIGHT_GRAY_CONCRETE, -w / 2 - 0.02, -0.09, -0.02, w + 0.04, 0.18, 0.04));
        MODEL.add(new Piece(g, Material.LIGHT_GRAY_CONCRETE, -w / 2 - 0.02, -0.02, -0.09, w + 0.04, 0.04, 0.18));
    }

    private static Transformation transform(Piece p, float spin, float front, float ring) {
        Quaternionf q = new Quaternionf();
        switch (p.group) {
            case FL, FR -> q.rotateY(front).rotateX(spin + p.extra);
            case RL, RR -> q.rotateX(spin + p.extra);
            case STEER -> q.rotateX(-0.95f).rotateZ(ring);
            default -> {
            }
        }
        Vector3f off = new Vector3f(p.rel);
        q.transform(off);
        off.add(PIVOTS[p.group.ordinal()]);
        return new Transformation(off, q, new Vector3f(p.size), new Quaternionf());
    }

    private final WaveGokart plugin;
    final Player owner;
    final Pig pig;
    private final BlockDisplay[] displays;
    private double speed;
    private double yaw;
    private double moveYaw;
    private double prevFwd;
    private double steerVis;
    private float spin;
    private boolean drifting;
    private int driftDir;
    private int driftCharge;
    private int turbo;
    private double nitro = 1.0;
    private boolean latch;
    private boolean wasBoost;
    private boolean brakeOn;
    private double lastX;
    private double lastY;
    private double lastZ;
    private double lastYaw = Double.NaN;
    private Location last;
    private int t;
    private boolean removed;

    Kart(WaveGokart plugin, Player owner) {
        this.plugin = plugin;
        this.owner = owner;

        Location at = owner.getLocation();
        yaw = at.getYaw();
        moveYaw = yaw;
        at.setPitch(0);
        at.setYaw((float) yaw);
        World w = at.getWorld();
        float y0 = (float) yaw;

        pig = w.spawn(at, Pig.class, pg -> {
            pg.setAware(false);
            pg.setInvisible(true);
            pg.setSilent(true);
            pg.setInvulnerable(true);
            pg.setPersistent(false);
            pg.setCollidable(false);
            pg.setAdult();
            pg.setAgeLock(true);
            pg.setRotation(y0, 0f);
        });

        displays = new BlockDisplay[MODEL.size()];
        for (int i = 0; i < MODEL.size(); i++) {
            Piece p = MODEL.get(i);
            Transformation tr = transform(p, 0f, 0f, 0f);
            displays[i] = w.spawn(at, BlockDisplay.class, e -> {
                e.setBlock(p.material.createBlockData());
                e.setPersistent(false);
                e.setTeleportDuration(1);
                e.setInterpolationDuration(2);
                if (p.light) {
                    e.setBrightness(new Display.Brightness(p.brake ? 6 : 15, 15));
                }
                e.setTransformation(tr);
            });
        }

        pig.addPassenger(owner);
        last = pig.getLocation();
    }

    boolean mounted() {
        return pig.isValid() && pig.getPassengers().contains(owner);
    }

    void toggleNitro() {
        if (nitro <= 0.05) {
            owner.playSound(owner.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1.4f);
            return;
        }
        latch = !latch;
    }

    private static double wrap(double a) {
        return ((a + 180) % 360 + 360) % 360 - 180;
    }

    private Vector world(double lx, double lz) {
        double r = Math.toRadians(yaw);
        return new Vector(lx * Math.cos(r) - lz * Math.sin(r), 0, lx * Math.sin(r) + lz * Math.cos(r));
    }

    boolean tick() {
        if (removed || !owner.isOnline() || !mounted()) {
            return false;
        }
        t++;

        double max = plugin.maxSpeed();
        double mult = plugin.nitroMultiplier();
        double secs = plugin.accelSeconds();
        Input in = owner.getCurrentInput();
        boolean fw = in.isForward();
        boolean bw = in.isBackward();
        boolean hand = in.isJump();
        double steer = (in.isRight() ? 1 : 0) - (in.isLeft() ? 1 : 0);

        Location cur = pig.getLocation();
        double dx = cur.getX() - last.getX();
        double dz = cur.getZ() - last.getZ();
        double moved = Math.sqrt(dx * dx + dz * dz);
        if (Math.abs(prevFwd) > 0.08 && moved < Math.abs(prevFwd) * 0.45) {
            speed *= 0.4;
            drifting = false;
            driftCharge = 0;
            owner.playSound(owner.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.6f, 1.6f);
            cur.getWorld().spawnParticle(Particle.CRIT, cur.clone().add(0, 0.6, 0), 14, 0.3, 0.2, 0.3, 0.25);
        }
        last = cur.clone();

        boolean wantBoost = (in.isSprint() || latch) && nitro > 0.01 && !bw;
        boolean boostOn = wantBoost || turbo > 0;
        if (wantBoost) {
            nitro = Math.max(0, nitro - 1.0 / 60.0);
        } else {
            nitro = Math.min(1, nitro + 1.0 / 220.0);
        }
        if (nitro <= 0.01) {
            latch = false;
        }
        if (turbo > 0) {
            turbo--;
        }
        if (boostOn && !wasBoost) {
            owner.getWorld().playSound(owner.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.8f, 0.8f);
            owner.getWorld().playSound(owner.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.5f, 1.4f);
        }
        wasBoost = boostOn;

        double cap = max * (boostOn ? mult : 1.0);
        double accel = max / (secs * 20.0) * (boostOn ? 2.5 : 1.0);

        if (boostOn && !bw) {
            speed += accel;
        } else if (fw && !bw) {
            speed += accel;
        } else if (bw && !fw) {
            speed -= speed > 0 ? accel * 3 : accel * 0.6;
        } else {
            speed *= 0.975;
            if (Math.abs(speed) < 0.6) {
                speed = 0;
            }
        }
        if (hand && !drifting) {
            speed *= 0.96;
        }
        if (speed > cap) {
            speed = Math.max(cap, speed - 1.2);
        }
        speed = Math.max(-max * 0.3, speed);

        double thr = Math.max(18, max * 0.35);
        if (!drifting) {
            if (hand && steer != 0 && speed > thr) {
                drifting = true;
                driftDir = (int) steer;
                driftCharge = 0;
            }
        } else if (!hand || speed < 10) {
            drifting = false;
            if (driftCharge >= 60) {
                turbo = 34;
                owner.playSound(owner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
            } else if (driftCharge >= 25) {
                turbo = 16;
                owner.playSound(owner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.3f);
            }
            driftCharge = 0;
        }
        if (drifting) {
            driftCharge++;
            if (driftCharge == 25 || driftCharge == 60) {
                owner.playSound(owner.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, driftCharge == 25 ? 1.2f : 1.8f);
            }
        }

        if (Math.abs(speed) > 0.5) {
            double ratio = Math.min(1.0, Math.abs(speed) / max);
            double rate = 5.5 * Math.min(1.0, Math.abs(speed) / 12.0) * (1.0 - 0.45 * ratio);
            if (drifting) {
                double along = steer == 0 ? 0.0 : (steer == driftDir ? 1.25 : 0.5);
                yaw += driftDir * (steer == 0 ? 2.2 : rate * 1.35 * along);
            } else if (steer != 0) {
                yaw += steer * rate * Math.signum(speed);
            }
        }

        double grip = drifting ? 0.07 : 0.4;
        if (Math.abs(speed) < 1) {
            moveYaw = yaw;
        } else {
            moveYaw += wrap(yaw - moveYaw) * grip;
        }

        double fwd = speed / 72.0;
        prevFwd = fwd;
        double rad = Math.toRadians(moveYaw);
        Vector vel = pig.getVelocity();
        pig.setVelocity(new Vector(-Math.sin(rad) * fwd, vel.getY(), Math.cos(rad) * fwd));
        pig.setRotation((float) yaw, 0f);

        spin += (float) (fwd / 0.19);
        steerVis += (-steer * 0.45 - steerVis) * 0.35;

        boolean braking = (bw && speed > 1) || (hand && speed > 1);
        if (braking != brakeOn) {
            brakeOn = braking;
            for (int i = 0; i < MODEL.size(); i++) {
                if (MODEL.get(i).brake) {
                    displays[i].setBlock((brakeOn ? Material.REDSTONE_BLOCK : Material.RED_TERRACOTTA).createBlockData());
                    displays[i].setBrightness(new Display.Brightness(brakeOn ? 15 : 6, 15));
                }
            }
        }

        updateModel();
        effects(max, steer, boostOn);

        if (t % 2 == 0) {
            hud(max, mult, boostOn);
        }
        return true;
    }

    private void updateModel() {
        Location base = pig.getLocation();
        base.setYaw((float) yaw);
        base.setPitch(0);
        boolean moved = base.getX() != lastX || base.getY() != lastY || base.getZ() != lastZ || yaw != lastYaw;
        lastX = base.getX();
        lastY = base.getY();
        lastZ = base.getZ();
        lastYaw = yaw;

        float front = (float) steerVis;
        float ring = (float) (steerVis * 2.0);
        for (int i = 0; i < displays.length; i++) {
            if (moved) {
                displays[i].teleport(base);
            }
            Piece p = MODEL.get(i);
            if (p.group != Group.BODY) {
                displays[i].setTransformation(transform(p, spin, front, ring));
            }
        }
    }

    private void effects(double max, double steer, boolean boostOn) {
        Location base = pig.getLocation();
        World w = base.getWorld();
        double abs = Math.abs(speed);

        if (drifting) {
            Particle sparks = driftCharge >= 60 ? Particle.FLAME : driftCharge >= 25 ? Particle.ELECTRIC_SPARK : Particle.SMOKE;
            for (int side = -1; side <= 1; side += 2) {
                Location at = base.clone().add(world(0.62 * side, -0.6)).add(0, 0.1, 0);
                w.spawnParticle(sparks, at, 2, 0.05, 0.02, 0.05, 0.02);
            }
            if (t % 6 == 0) {
                w.playSound(base, Sound.BLOCK_GRINDSTONE_USE, 0.25f, 1.5f);
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            Location ex = base.clone().add(world(0.18 * side, -1.0)).add(0, 0.34, 0);
            if (boostOn) {
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, ex, 3, 0.03, 0.03, 0.03, 0.04);
            } else if (abs > 20 && t % 3 == 0) {
                w.spawnParticle(Particle.CLOUD, ex, 1, 0.02, 0.02, 0.02, 0.01);
            }
        }

        if (abs > 1 && t % 4 == 0) {
            w.playSound(base, Sound.ENTITY_MINECART_RIDING, 0.35f, (float) Math.min(2.0, 0.5 + 1.4 * abs / max));
        }

        if (abs > max * 0.55) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            Location eye = owner.getEyeLocation();
            Vector look = eye.getDirection();
            Location at = eye.clone().add(look.clone().multiply(2.2))
                    .add(rnd.nextDouble(-1.4, 1.4), rnd.nextDouble(-0.9, 0.9), rnd.nextDouble(-1.4, 1.4));
            owner.spawnParticle(Particle.END_ROD, at, 0, -look.getX(), -look.getY(), -look.getZ(), 0.5);
        }
    }

    private void hud(double max, double mult, boolean boostOn) {
        int total = 20;
        double scale = max * mult;
        int filled = (int) Math.round(Math.min(1.0, Math.abs(speed) / scale) * total);
        int green = (int) Math.round(total * (max * 0.55) / scale);
        int yellow = (int) Math.round(total * (max * 0.85) / scale);
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < total; i++) {
            String color;
            if (i >= filled) {
                color = "&8";
            } else if (boostOn && i >= yellow) {
                color = "&b";
            } else if (i < green) {
                color = "&a";
            } else if (i < yellow) {
                color = "&e";
            } else {
                color = "&c";
            }
            bar.append(color).append("▌");
        }

        int nLen = 10;
        int nFilled = (int) Math.round(nitro * nLen);
        StringBuilder nb = new StringBuilder();
        for (int i = 0; i < nLen; i++) {
            nb.append(i < nFilled ? (boostOn ? "&b" : "&3") : "&8").append("▌");
        }

        String drift = "";
        if (drifting) {
            drift = driftCharge >= 60 ? " &8┃ &6drift max" : driftCharge >= 25 ? " &8┃ &bdrift" : " &8┃ &7drift";
        }
        String gear = speed < -0.5 ? " &8┃ &cwsteczny" : "";

        owner.sendActionBar(Msg.c("&f" + (int) Math.round(Math.abs(speed)) + " &7km/h &8┃ " + bar
                + " &8┃ &bnitro " + nb + drift + gear));
    }

    void remove() {
        if (removed) {
            return;
        }
        removed = true;
        for (BlockDisplay d : displays) {
            if (d != null) {
                d.remove();
            }
        }
        pig.remove();
    }
}
