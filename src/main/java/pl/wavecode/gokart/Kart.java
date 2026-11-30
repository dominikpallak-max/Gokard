package pl.wavecode.gokart;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.Turtle;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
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
        final Skin.Role role;
        final Vector3f rel;
        final Vector3f size;
        float extra;
        boolean light;
        boolean brake;

        Piece(Group group, Skin.Role role, double x, double y, double z, double sx, double sy, double sz) {
            this.group = group;
            this.role = role;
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
        b(Skin.Role.MAIN, -0.40, 0.14, -0.55, 0.80, 0.08, 1.55);
        b(Skin.Role.DARK, -0.36, 0.10, -0.50, 0.72, 0.05, 1.40);
        b(Skin.Role.NEON, -0.30, 0.06, -0.30, 0.60, 0.04, 1.00).light = true;
        b(Skin.Role.MAIN, -0.28, 0.16, 1.00, 0.56, 0.12, 0.30);
        b(Skin.Role.MAIN, -0.18, 0.16, 1.28, 0.36, 0.10, 0.20);
        b(Skin.Role.ACCENT, -0.07, 0.28, 1.00, 0.14, 0.02, 0.48);
        b(Skin.Role.DARK, -0.62, 0.10, 1.32, 1.24, 0.04, 0.22);
        m(Skin.Role.MAIN, 0.58, 0.10, 1.30, 0.04, 0.14, 0.26, false, false);
        m(Skin.Role.MAIN, 0.40, 0.16, -0.15, 0.26, 0.22, 0.70, false, false);
        m(Skin.Role.ACCENT, 0.47, 0.38, -0.10, 0.10, 0.02, 0.60, false, false);
        m(Skin.Role.DARK, 0.42, 0.20, 0.55, 0.22, 0.14, 0.04, false, false);
        b(Skin.Role.DARK, -0.26, 0.22, -0.32, 0.52, 0.10, 0.55);
        b(Skin.Role.DARK, -0.26, 0.22, -0.44, 0.52, 0.62, 0.12);
        b(Skin.Role.MAIN, -0.20, 0.80, -0.46, 0.40, 0.14, 0.10);
        b(Skin.Role.ENGINE, -0.26, 0.22, -0.75, 0.52, 0.34, 0.28);
        b(Skin.Role.METAL, -0.18, 0.56, -0.70, 0.36, 0.08, 0.18);
        m(Skin.Role.METAL, 0.14, 0.30, -0.86, 0.08, 0.08, 0.14, false, false);
        m(Skin.Role.DARK, 0.22, 0.30, -0.80, 0.05, 0.28, 0.05, false, false);
        b(Skin.Role.MAIN, -0.62, 0.58, -0.86, 1.24, 0.05, 0.30);
        m(Skin.Role.ACCENT, 0.60, 0.50, -0.88, 0.04, 0.24, 0.34, false, false);
        m(Skin.Role.BRAKE, 0.30, 0.585, -0.89, 0.20, 0.045, 0.03, true, true);
        m(Skin.Role.HEAD, 0.08, 0.19, 1.47, 0.10, 0.07, 0.03, true, false);
        b(Skin.Role.DARK, -0.03, 0.30, 0.38, 0.06, 0.32, 0.06);
        b(Skin.Role.DARK, -0.15, 0.30, 0.28, 0.30, 0.10, 0.18);
        b(Skin.Role.DARK, -0.50, 0.14, 0.77, 1.00, 0.05, 0.05);
        b(Skin.Role.DARK, -0.55, 0.19, -0.60, 1.10, 0.05, 0.05);
        m(Skin.Role.DARK, 0.25, 0.30, -0.48, 0.05, 0.75, 0.05, false, false);
        b(Skin.Role.DARK, -0.30, 1.00, -0.48, 0.60, 0.05, 0.05);

        b(Skin.Role.HAT_A, -0.20, 1.05, -0.50, 0.40, 0.06, 0.14);
        b(Skin.Role.HAT_B, -0.09, 1.11, -0.47, 0.18, 0.14, 0.08);
        b(Skin.Role.DECOR, -0.15, 0.63, -0.80, 0.30, 0.30, 0.30);

        wheel(Group.FL, 0.18, 0.34);
        wheel(Group.FR, 0.18, 0.34);
        wheel(Group.RL, 0.26, 0.42);
        wheel(Group.RR, 0.26, 0.42);

        s(Skin.Role.DARK, -0.17, -0.015, -0.17, 0.34, 0.03, 0.05);
        s(Skin.Role.DARK, -0.17, -0.015, 0.12, 0.34, 0.03, 0.05);
        s(Skin.Role.DARK, -0.17, -0.015, -0.17, 0.05, 0.03, 0.34);
        s(Skin.Role.DARK, 0.12, -0.015, -0.17, 0.05, 0.03, 0.34);
        s(Skin.Role.MAIN, -0.05, -0.02, -0.05, 0.10, 0.04, 0.10);
    }

    private static Piece b(Skin.Role role, double x, double y, double z, double sx, double sy, double sz) {
        Piece p = new Piece(Group.BODY, role, x, y, z, sx, sy, sz);
        MODEL.add(p);
        return p;
    }

    private static void m(Skin.Role role, double x, double y, double z, double sx, double sy, double sz, boolean light, boolean brake) {
        for (int side = 0; side < 2; side++) {
            double px = side == 0 ? x : -x - sx;
            Piece p = new Piece(Group.BODY, role, px, y, z, sx, sy, sz);
            p.light = light;
            p.brake = brake;
            MODEL.add(p);
        }
    }

    private static void s(Skin.Role role, double x, double y, double z, double sx, double sy, double sz) {
        MODEL.add(new Piece(Group.STEER, role, x, y, z, sx, sy, sz));
    }

    private static void wheel(Group g, double w, double d) {
        Piece a = new Piece(g, Skin.Role.DARK, -w / 2, -d / 2, -d / 2, w, d, d);
        Piece c = new Piece(g, Skin.Role.DARK, -w / 2, -d / 2, -d / 2, w, d, d);
        c.extra = (float) (Math.PI / 4);
        MODEL.add(a);
        MODEL.add(c);
        MODEL.add(new Piece(g, Skin.Role.METAL, -w / 2 - 0.02, -0.09, -0.02, w + 0.04, 0.18, 0.04));
        MODEL.add(new Piece(g, Skin.Role.METAL, -w / 2 - 0.02, -0.02, -0.09, w + 0.04, 0.04, 0.18));
    }

    private static Transformation transform(Piece p, float spin, float front, float ring, float yawRad, float yShift) {
        Quaternionf qp = new Quaternionf();
        switch (p.group) {
            case FL, FR -> qp.rotateY(front).rotateX(spin + p.extra);
            case RL, RR -> qp.rotateX(spin + p.extra);
            case STEER -> qp.rotateX(-0.95f).rotateZ(ring);
            default -> {
            }
        }
        Vector3f off = new Vector3f(p.rel);
        qp.transform(off);
        off.add(PIVOTS[p.group.ordinal()]);
        off.add(0f, yShift, SEAT_Z);
        Quaternionf qg = new Quaternionf().rotateY(-yawRad);
        qg.transform(off);
        Quaternionf left = new Quaternionf(qg).mul(qp);
        return new Transformation(off, left, new Vector3f(p.size), new Quaternionf());
    }

    private static Material material(Piece p, Skin skin, boolean brakeOn) {
        if (p.role == Skin.Role.BRAKE) {
            return brakeOn ? Material.REDSTONE_BLOCK : Material.RED_TERRACOTTA;
        }
        return skin.material(p.role);
    }

    private static final int HELP_TICKS = 140;
    private static final double HOVER = 0.05;
    private static final double SEAT_HEIGHT = 0.32;
    private static final float SEAT_Z = 0.045f;

    private final WaveGokart plugin;
    final Player owner;
    final Turtle vehicle;
    private final BlockDisplay[] displays;
    private Skin skin;
    private double attach = SEAT_HEIGHT;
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
    private boolean hover;
    private double lastYaw = Double.NaN;
    private float lastSpin = Float.NaN;
    private double lastSteer = Double.NaN;
    private Location last;
    private Location lastMark;
    private int t;
    private boolean removed;

    Kart(WaveGokart plugin, Player owner, Skin skinIn) {
        this.plugin = plugin;
        this.owner = owner;
        this.skin = skinIn;

        Location at = owner.getLocation();
        yaw = at.getYaw();
        moveYaw = yaw;
        at.setPitch(0);
        at.setYaw((float) yaw);
        World w = at.getWorld();
        float y0 = (float) yaw;
        float yr = (float) Math.toRadians(yaw);

        vehicle = w.spawn(at, Turtle.class, tt -> {
            tt.setAware(false);
            tt.setInvisible(true);
            tt.setSilent(true);
            tt.setInvulnerable(true);
            tt.setPersistent(false);
            tt.setCollidable(false);
            tt.setAdult();
            tt.setAgeLock(true);
            tt.setVisualFire(false);
            tt.setRotation(y0, 0f);
            AttributeInstance step = tt.getAttribute(Attribute.STEP_HEIGHT);
            if (step != null) {
                step.setBaseValue(1.25);
            }
            AttributeInstance scale = tt.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(0.8);
            }
        });

        displays = new BlockDisplay[MODEL.size()];
        for (int i = 0; i < MODEL.size(); i++) {
            Piece p = MODEL.get(i);
            Material mat = material(p, skinIn, false);
            Transformation tr = transform(p, 0f, 0f, 0f, yr, (float) -SEAT_HEIGHT);
            displays[i] = w.spawn(at, BlockDisplay.class, e -> {
                e.setBlock(mat.createBlockData());
                e.setPersistent(false);
                e.setInterpolationDelay(0);
                e.setInterpolationDuration(1);
                if (p.light) {
                    e.setBrightness(new Display.Brightness(p.brake ? 6 : 15, 15));
                }
                e.setTransformation(tr);
            });
        }

        vehicle.addPassenger(owner);
        for (BlockDisplay d : displays) {
            vehicle.addPassenger(d);
        }
        last = vehicle.getLocation();
    }

    boolean mounted() {
        return vehicle.isValid() && vehicle.getPassengers().contains(owner);
    }

    void setSkin(Skin s) {
        this.skin = s;
        for (int i = 0; i < displays.length; i++) {
            displays[i].setBlock(material(MODEL.get(i), s, brakeOn).createBlockData());
        }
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

    private static double height(Block b) {
        if (b.getBlockData() instanceof Levelled lv) {
            int l = lv.getLevel();
            return l >= 8 ? 1.0 : (8 - l) / 9.0;
        }
        return 0.9;
    }

    private int fluid(Location cur, double[] surf) {
        Block feet = cur.getBlock();
        Block mid = cur.clone().add(0, 0.5, 0).getBlock();
        Block base = feet.isLiquid() ? feet : mid.isLiquid() ? mid : null;
        if (base != null) {
            Block top = base;
            for (int i = 0; i < 8 && top.getRelative(BlockFace.UP).isLiquid(); i++) {
                top = top.getRelative(BlockFace.UP);
            }
            surf[0] = top.getY() + height(top);
            return top.getType() == Material.LAVA ? 2 : 1;
        }
        RayTraceResult hit = cur.getWorld().rayTraceBlocks(cur.clone().add(0, 0.5, 0), new Vector(0, -1, 0), 2.2, FluidCollisionMode.ALWAYS, false);
        if (hit != null && hit.getHitBlock() != null && hit.getHitBlock().isLiquid()) {
            surf[0] = hit.getHitPosition().getY();
            return hit.getHitBlock().getType() == Material.LAVA ? 2 : 1;
        }
        return 0;
    }

    private void ignition() {
        Location l = vehicle.getLocation();
        World w = l.getWorld();
        switch (t) {
            case 1 -> w.playSound(l, Sound.BLOCK_LEVER_CLICK, 1f, 0.8f);
            case 4 -> w.playSound(l, Sound.BLOCK_PISTON_EXTEND, 0.7f, 0.5f);
            case 8 -> w.playSound(l, Sound.BLOCK_PISTON_EXTEND, 0.7f, 0.7f);
            case 11 -> w.playSound(l, Sound.BLOCK_PISTON_EXTEND, 0.8f, 0.6f);
            case 14 -> {
                w.playSound(l, Sound.ENTITY_BLAZE_SHOOT, 0.6f, 0.5f);
                w.playSound(l, Sound.BLOCK_PISTON_EXTEND, 0.9f, 1.0f);
                for (int side = -1; side <= 1; side += 2) {
                    Location ex = l.clone().add(world(0.18 * side, -1.0)).add(0, 0.34, 0);
                    w.spawnParticle(Particle.LARGE_SMOKE, ex, 6, 0.05, 0.05, 0.05, 0.03);
                }
            }
            case 18 -> w.playSound(l, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.5f, 0.6f);
            default -> {
            }
        }
    }

    private double measureAttach() {
        return displays[0].getLocation().getY() - vehicle.getLocation().getY();
    }

    private void rescale() {
        double a = measureAttach();
        AttributeInstance sc = vehicle.getAttribute(Attribute.SCALE);
        if (sc == null || a < 0.05 || a > 3.0) {
            return;
        }
        double now = sc.getBaseValue();
        double next = Math.max(0.5, Math.min(1.5, now * SEAT_HEIGHT / a));
        if (Math.abs(next - now) > 0.02) {
            sc.setBaseValue(next);
        }
    }

    boolean tick() {
        if (removed || !owner.isOnline() || !mounted()) {
            return false;
        }
        t++;
        ignition();
        if (t == 3) {
            rescale();
        }

        double max = plugin.maxSpeed();
        double mult = plugin.nitroMultiplier();
        double secs = plugin.accelSeconds();
        Input in = owner.getCurrentInput();
        boolean fw = in.isForward();
        boolean bw = in.isBackward();
        boolean hand = in.isJump();
        double steer = (in.isRight() ? 1 : 0) - (in.isLeft() ? 1 : 0);

        Location cur = vehicle.getLocation();
        double[] surf = new double[1];
        int liq = fluid(cur, surf);
        boolean over = liq != 0;
        if (over != hover) {
            hover = over;
            vehicle.setGravity(!over);
        }

        double dx = cur.getX() - last.getX();
        double dz = cur.getZ() - last.getZ();
        double moved = Math.sqrt(dx * dx + dz * dz);
        if (!over && Math.abs(prevFwd) > 0.08 && moved < Math.abs(prevFwd) * 0.45) {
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
        Vector vel = vehicle.getVelocity();
        double vy = over ? Math.max(-0.5, Math.min(0.5, (surf[0] + HOVER - cur.getY()) * 0.6)) : vel.getY();
        vehicle.setVelocity(new Vector(-Math.sin(rad) * fwd, vy, Math.cos(rad) * fwd));
        vehicle.setRotation((float) yaw, 0f);

        vehicle.setFireTicks(0);
        owner.setFireTicks(0);
        owner.setFallDistance(0f);
        if (over) {
            owner.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0, false, false, false));
        }

        spin += (float) (fwd / 0.19);
        steerVis += (-steer * 0.45 - steerVis) * 0.35;

        boolean braking = (bw && speed > 1) || (hand && speed > 1);
        if (braking != brakeOn) {
            brakeOn = braking;
            for (int i = 0; i < MODEL.size(); i++) {
                if (MODEL.get(i).brake) {
                    displays[i].setBlock(material(MODEL.get(i), skin, brakeOn).createBlockData());
                    displays[i].setBrightness(new Display.Brightness(brakeOn ? 15 : 6, 15));
                }
            }
        }

        updateModel();
        effects(max, boostOn, liq, fw);
        skidMarks(liq);

        if (t <= HELP_TICKS) {
            if (t % 10 == 1) {
                owner.sendActionBar(Msg.c("&fW &7- przód &8| &fD &7- prawo &8| &fA &7- lewo &8| &fS &7- hamulec"));
            }
        } else if (t % 2 == 0) {
            hud(max, mult, boostOn);
        }
        return true;
    }

    private void updateModel() {
        boolean attachChanged = false;
        double a = measureAttach();
        if (a > 0.05 && a < 1.5 && Math.abs(a - attach) > 0.005) {
            attach = a;
            attachChanged = true;
        }
        boolean yawChanged = yaw != lastYaw || attachChanged;
        boolean animChanged = spin != lastSpin || steerVis != lastSteer;
        lastYaw = yaw;
        lastSpin = spin;
        lastSteer = steerVis;
        if (!yawChanged && !animChanged) {
            return;
        }

        float yr = (float) Math.toRadians(yaw);
        float ys = (float) -attach;
        float front = (float) steerVis;
        float ring = (float) (steerVis * 2.0);
        for (int i = 0; i < displays.length; i++) {
            Piece p = MODEL.get(i);
            if (yawChanged || p.group != Group.BODY) {
                displays[i].setTransformation(transform(p, spin, front, ring, yr, ys));
            }
        }
    }

    private void effects(double max, boolean boostOn, int liq, boolean fw) {
        Location base = vehicle.getLocation();
        World w = base.getWorld();
        double abs = Math.abs(speed);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        if (liq == 0 && drifting) {
            Particle sparks = driftCharge >= 60 ? Particle.FLAME : driftCharge >= 25 ? Particle.ELECTRIC_SPARK : Particle.LAVA;
            for (int side = -1; side <= 1; side += 2) {
                Location at = base.clone().add(world(0.62 * side, -0.6)).add(0, 0.1, 0);
                w.spawnParticle(Particle.LARGE_SMOKE, at, 3, 0.1, 0.03, 0.1, 0.01);
                w.spawnParticle(Particle.SMOKE, at, 4, 0.2, 0.05, 0.2, 0.02);
                w.spawnParticle(sparks, at, 1, 0.05, 0.02, 0.05, 0.02);
            }
            if (t % 6 == 0) {
                w.playSound(base, Sound.BLOCK_GRINDSTONE_USE, 0.3f, 1.5f);
            }
        }

        if (liq != 0 && abs > 3 && t % 2 == 0) {
            for (int side = -1; side <= 1; side += 2) {
                Location at = base.clone().add(world(0.62 * side, -0.6)).add(0, -0.05, 0);
                if (liq == 1) {
                    w.spawnParticle(Particle.SPLASH, at, 10, 0.25, 0.05, 0.25, 0.1);
                    w.spawnParticle(Particle.BUBBLE_POP, at, 2, 0.2, 0.05, 0.2, 0.02);
                } else {
                    w.spawnParticle(Particle.LAVA, at, 2, 0.2, 0.05, 0.2, 0.0);
                    w.spawnParticle(Particle.SMOKE, at, 2, 0.15, 0.05, 0.15, 0.02);
                }
            }
            if (t % 6 == 0) {
                w.playSound(base, liq == 1 ? Sound.ENTITY_PLAYER_SPLASH : Sound.BLOCK_LAVA_POP, 0.4f, 1.2f);
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            Location ex = base.clone().add(world(0.18 * side, -1.0)).add(0, 0.34, 0);
            if (boostOn) {
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, ex, 3, 0.03, 0.03, 0.03, 0.04);
            } else if (t > 18 && t % 2 == 0) {
                int puff = fw ? 2 : 1;
                w.spawnParticle(Particle.SMOKE, ex, puff, 0.03, 0.03, 0.03, 0.01);
                if (abs > 20) {
                    w.spawnParticle(Particle.CLOUD, ex, 1, 0.02, 0.02, 0.02, 0.01);
                }
            }
        }

        if (skin.particle != null && abs > 3 && t % 2 == 0) {
            Location at = base.clone().add(world(0, -1.1)).add(0, 0.6, 0);
            w.spawnParticle(skin.particle, at, 2, 0.35, 0.3, 0.35, 0.01);
        }

        if (t > 18) {
            if (abs > 1) {
                if (t % 3 == 0) {
                    w.playSound(base, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 0.22f, (float) Math.min(2.0, 0.6 + 1.4 * abs / max));
                }
            } else if (t % 8 == 0) {
                w.playSound(base, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 0.12f, 0.5f);
            }
        }

        if (abs > max * 0.55) {
            Location eye = owner.getEyeLocation();
            Vector look = eye.getDirection();
            Location at = eye.clone().add(look.clone().multiply(2.2))
                    .add(rnd.nextDouble(-1.4, 1.4), rnd.nextDouble(-0.9, 0.9), rnd.nextDouble(-1.4, 1.4));
            owner.spawnParticle(Particle.END_ROD, at, 0, -look.getX(), -look.getY(), -look.getZ(), 0.5);
        }
    }

    private void skidMarks(int liq) {
        if (!drifting || liq != 0) {
            lastMark = null;
            return;
        }
        Location base = vehicle.getLocation();
        if (lastMark != null && lastMark.getWorld() == base.getWorld() && lastMark.distanceSquared(base) < 0.3) {
            return;
        }
        lastMark = base.clone();
        for (int side = -1; side <= 1; side += 2) {
            Location at = base.clone().add(world(0.62 * side, -0.6));
            at.setY(base.getY() + 0.015);
            plugin.karts().addMark(at, (float) moveYaw);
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
        vehicle.remove();
    }
}
