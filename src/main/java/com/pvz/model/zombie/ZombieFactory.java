package com.pvz.model.zombie;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.pvz.model.board.GameBoard;
import javafx.scene.paint.Color;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Factory responsible for creating and configuring Zombie instances.
 * <p>
 * Specs come from {@code /data/zombies_spec.json}; constructors live in a registry keyed
 * by type, so adding a variant means registering a creator instead of editing a switch.
 * The instance API takes an injected {@link Random} for deterministic swim/drown rolls.
 */
public final class ZombieFactory {

    // ★★ Nhận xét: Registry + functional interface + spec JSON — bộ ba này khiến việc
    // thêm zombie mới chỉ là "đăng ký một dòng", không đụng vào switch/if nào. Tính
    // mở (OCP) đạt mức mẫu mực, lại còn inject Random để test tất định. Quá hay!
    /** One row of zombies_spec.json. Private fields are filled by Gson. */
    public static class ZombieSpec {
        private String type;
        private int maxHp;
        private int armorHp;
        private double speed;
        private double swimSpeed;
        private int attackDamage;
        private double width;
        private double height;
        private String colorHex;
        private double drownChance;

        public ZombieSpec() {}

        public ZombieSpec(String type, int maxHp, int armorHp, double speed,
                          double swimSpeed, int attackDamage, double width,
                          double height, String colorHex) {
            this(type, maxHp, armorHp, speed, swimSpeed, attackDamage, width, height, colorHex,
                    "WATER".equalsIgnoreCase(type) ? 0.0 : 0.8);
        }

        public ZombieSpec(String type, int maxHp, int armorHp, double speed,
                          double swimSpeed, int attackDamage, double width,
                          double height, String colorHex, double drownChance) {
            this.type = type;
            this.maxHp = maxHp;
            this.armorHp = armorHp;
            this.speed = speed;
            this.swimSpeed = swimSpeed;
            this.attackDamage = attackDamage;
            this.width = width;
            this.height = height;
            this.colorHex = colorHex;
            this.drownChance = drownChance;
        }

        public String getType() {
            return type;
        }

        public int getMaxHp() {
            return maxHp;
        }

        public int getArmorHp() {
            return armorHp;
        }

        public double getSpeed() {
            return speed;
        }

        public double getSwimSpeed() {
            return swimSpeed;
        }

        public int getAttackDamage() {
            return attackDamage;
        }

        public double getWidth() {
            return width;
        }

        public double getHeight() {
            return height;
        }

        public String getColorHex() {
            return colorHex;
        }

        public double getDrownChance() {
            return drownChance;
        }
    }

    @FunctionalInterface
    private interface ZombieCreator {
        Zombie create(double x, double y, int lane, GameBoard board, ZombieSpec spec);
    }

    private static final Map<String, ZombieSpec> SPECS = new HashMap<>();
    private static final Map<String, ZombieCreator> CREATORS = new HashMap<>();

    static {
        loadSpecs();
        initDefaultSpecs();
        registerCreators();
    }

    private final Random random;

    public ZombieFactory() {
        this(new Random());
    }

    public ZombieFactory(Random random) {
        this.random = random != null ? random : new Random();
    }

    /** Instance API for spawn policies, carrying the injected Random. */
    public Zombie create(String type, int lane, GameBoard board) {
        return createZombie(type, lane, board, this.random);
    }

    /**
     * Loads zombie specifications from JSON configuration or applies defaults.
     */
    private static void loadSpecs() {
        try (InputStream is = ZombieFactory.class.getResourceAsStream("/data/zombies_spec.json")) {
            if (is != null) {
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    Type listType = new TypeToken<List<ZombieSpec>>() {}.getType();
                    List<ZombieSpec> specList = new Gson().fromJson(reader, listType);
                    if (specList != null) {
                        for (ZombieSpec spec : specList) {
                            if (spec != null && spec.type != null) {
                                SPECS.put(spec.type.toUpperCase(Locale.ROOT), spec);
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // Fallback to hardcoded defaults
        }
    }

    private static void initDefaultSpecs() {
        SPECS.putIfAbsent("NORMAL", new ZombieSpec("NORMAL", 200, 0, 17.0, 17.0, 25, 50.0, 90.0, "#4A7C59", 0.8));
        SPECS.putIfAbsent("FLAG", new ZombieSpec("FLAG", 200, 0, 22.0, 22.0, 25, 50.0, 90.0, "#5A8C69", 0.7));
        SPECS.putIfAbsent("CONEHEAD", new ZombieSpec("CONEHEAD", 200, 370, 17.0, 17.0, 25, 50.0, 90.0, "#4A7C59", 0.85));
        SPECS.putIfAbsent("BUCKETHEAD", new ZombieSpec("BUCKETHEAD", 200, 1100, 17.0, 17.0, 25, 50.0, 90.0, "#4A7C59", 0.95));
        SPECS.putIfAbsent("POLE_VAULTING", new ZombieSpec("POLE_VAULTING", 500, 0, 31.0, 17.0, 25, 50.0, 90.0, "#3D6647", 0.5));
        SPECS.putIfAbsent("WATER", new ZombieSpec("WATER", 200, 0, 17.0, 22.0, 25, 50.0, 90.0, "#2E5E4E", 0.0));
    }

    private static void registerCreators() {
        register("NORMAL", (x, y, lane, board, spec) -> new NormalZombie(x, y, lane, board));
        register("FLAG", (x, y, lane, board, spec) -> new FlagZombie(x, y, lane, board));
        register("CONEHEAD", (x, y, lane, board, spec) ->
                new ConeheadZombie(x, y, lane, board,
                        spec.armorHp > 0 ? spec.armorHp : ConeheadZombie.DEFAULT_ARMOR_HP));
        register("BUCKETHEAD", (x, y, lane, board, spec) ->
                new BucketheadZombie(x, y, lane, board,
                        spec.armorHp > 0 ? spec.armorHp : BucketheadZombie.DEFAULT_ARMOR_HP));
        register("POLE_VAULTING", (x, y, lane, board, spec) -> new PoleVaultingZombie(x, y, lane, board));
        register("WATER", (x, y, lane, board, spec) -> new WaterZombie(x, y, lane, board));
    }

    private static void register(String type, ZombieCreator creator) {
        CREATORS.put(type, creator);
    }

    /**
     * Spawns a Zombie of the given type at the starting right edge of the board on the specified lane.
     *
     * @param type  Zombie type string (e.g., "NORMAL", "FLAG", "CONEHEAD", "BUCKETHEAD", "POLE_VAULTING", "WATER").
     * @param lane  Lane index (0 to 4).
     * @param board The GameBoard instance, or null in isolated testing.
     * @return Configured Zombie instance.
     * @throws IllegalArgumentException if type is null or unrecognized.
     */
    public static Zombie createZombie(String type, int lane, GameBoard board) {
        return createZombie(type, lane, board, new Random());
    }

    /**
     * Spawns a Zombie using an explicit {@link Random} instance for deterministic drown/swim rolls.
     */
    public static Zombie createZombie(String type, int lane, GameBoard board, Random random) {
        if (type == null) {
            throw new IllegalArgumentException("Zombie type cannot be null");
        }

        String normalizedType = type.trim().toUpperCase(Locale.ROOT);
        ZombieSpec spec = SPECS.get(normalizedType);
        ZombieCreator creator = CREATORS.get(normalizedType);
        if (spec == null || creator == null) {
            throw new IllegalArgumentException("Unknown zombie type: " + type);
        }

        double height = spec.height > 0 ? spec.height : 90.0;
        double x = GameBoard.START_X + GameBoard.COLS * GameBoard.CELL_WIDTH;
        double y = board != null ? board.getCellOriginY(lane) + (GameBoard.CELL_HEIGHT - height)
                : 100.0 + lane * 100.0;

        Zombie zombie = creator.create(x, y, lane, board, spec);
        if (spec.speed > 0) {
            zombie.setSpeed(spec.speed);
        }
        if (spec.attackDamage > 0) {
            zombie.setAttackDamage(spec.attackDamage);
        }
        if (spec.swimSpeed > 0) {
            zombie.setSwimSpeed(spec.swimSpeed);
        }
        if (spec.colorHex != null && !spec.colorHex.isEmpty()) {
            try {
                zombie.setRenderColor(Color.web(spec.colorHex));
            } catch (Exception ignored) {
                // Keep the subclass default colour
            }
        }
        zombie.setBoard(board);
        zombie.setLane(lane);

        // Water zombies always swim and, like before, must not consume a roll from the
        // shared Random (spawn policies depend on that sequence).
        if (zombie.canSwim()) {
            zombie.setCanSwim(true);
        } else {
            Random rng = random != null ? random : new Random();
            zombie.setCanSwim(rng.nextDouble() >= spec.drownChance);
        }

        return zombie;
    }

    public static ZombieSpec getSpec(String type) {
        if (type == null) {
            return null;
        }
        return SPECS.get(type.trim().toUpperCase(Locale.ROOT));
    }
}
