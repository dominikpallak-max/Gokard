package pl.wavecode.gokart;

import org.bukkit.Material;
import org.bukkit.Particle;

public enum Skin {

    NORMALNY("normalny", "Normalny", Material.MINECART, null,
            Material.RED_CONCRETE, Material.WHITE_CONCRETE, Material.BLACK_CONCRETE,
            Material.GRAY_CONCRETE, Material.LIGHT_GRAY_CONCRETE, Material.SEA_LANTERN, Material.GLOWSTONE,
            Material.AIR, Material.AIR, Material.AIR),

    SWIATECZNY("swiateczny", "Świąteczny", Material.SNOWBALL, Particle.SNOWFLAKE,
            Material.GREEN_CONCRETE, Material.RED_CONCRETE, Material.BLACK_CONCRETE,
            Material.WHITE_CONCRETE, Material.GOLD_BLOCK, Material.VERDANT_FROGLIGHT, Material.GLOWSTONE,
            Material.RED_CONCRETE, Material.WHITE_CONCRETE, Material.RED_CONCRETE),

    HALLOWEEN("halloween", "Halloween", Material.JACK_O_LANTERN, Particle.SOUL,
            Material.ORANGE_CONCRETE, Material.BLACK_CONCRETE, Material.BLACK_CONCRETE,
            Material.PURPLE_CONCRETE, Material.PURPLE_CONCRETE, Material.SHROOMLIGHT, Material.OCHRE_FROGLIGHT,
            Material.BLACK_CONCRETE, Material.PURPLE_CONCRETE, Material.JACK_O_LANTERN),

    WAKACYJNY("wakacyjny", "Wakacyjny", Material.SUNFLOWER, Particle.WAX_ON,
            Material.LIGHT_BLUE_CONCRETE, Material.YELLOW_CONCRETE, Material.BLACK_CONCRETE,
            Material.WHITE_CONCRETE, Material.ORANGE_CONCRETE, Material.SEA_LANTERN, Material.GLOWSTONE,
            Material.YELLOW_CONCRETE, Material.ORANGE_CONCRETE, Material.ORANGE_CONCRETE);

    public enum Role { MAIN, ACCENT, DARK, ENGINE, METAL, NEON, HEAD, HAT_A, HAT_B, DECOR, BRAKE }

    public final String id;
    public final String display;
    public final Material icon;
    public final Particle particle;
    private final Material main;
    private final Material accent;
    private final Material dark;
    private final Material engine;
    private final Material metal;
    private final Material neon;
    private final Material head;
    private final Material hatA;
    private final Material hatB;
    private final Material decor;

    Skin(String id, String display, Material icon, Particle particle,
         Material main, Material accent, Material dark, Material engine, Material metal, Material neon, Material head,
         Material hatA, Material hatB, Material decor) {
        this.id = id;
        this.display = display;
        this.icon = icon;
        this.particle = particle;
        this.main = main;
        this.accent = accent;
        this.dark = dark;
        this.engine = engine;
        this.metal = metal;
        this.neon = neon;
        this.head = head;
        this.hatA = hatA;
        this.hatB = hatB;
        this.decor = decor;
    }

    public Material material(Role role) {
        return switch (role) {
            case MAIN -> main;
            case ACCENT -> accent;
            case DARK -> dark;
            case ENGINE -> engine;
            case METAL -> metal;
            case NEON -> neon;
            case HEAD -> head;
            case HAT_A -> hatA;
            case HAT_B -> hatB;
            case DECOR -> decor;
            case BRAKE -> Material.RED_TERRACOTTA;
        };
    }

    public static Skin find(String raw) {
        if (raw == null) {
            return null;
        }
        String k = raw.trim().toLowerCase()
                .replace('ś', 's').replace('ą', 'a').replace('ć', 'c').replace('ę', 'e');
        if (k.equals("wakacje") || k.equals("lato")) {
            return WAKACYJNY;
        }
        if (k.equals("swieta") || k.equals("boze_narodzenie")) {
            return SWIATECZNY;
        }
        for (Skin s : values()) {
            if (s.id.equals(k)) {
                return s;
            }
        }
        return null;
    }

    public static String list() {
        StringBuilder sb = new StringBuilder();
        for (Skin s : values()) {
            if (sb.length() > 0) {
                sb.append("&7, ");
            }
            sb.append("&f").append(s.id);
        }
        return sb.toString();
    }
}
