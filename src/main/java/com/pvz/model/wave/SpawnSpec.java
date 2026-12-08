package com.pvz.model.wave;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Configuration for the Custom/Survival spawner, loaded from
 * {@code /data/spawn_spec.json}.
 * <p>
 * A turn lasts {@link #turnDuration} seconds. The n-th regular spawn waits
 * {@code max(T_min, T0 * decay^n)} seconds. The zombie type is drawn from
 * {@link #turnWeights}, one weight table per turn; later turns reuse the last table.
 */
public class SpawnSpec {
    public static final double DEFAULT_TURN_DURATION = 30.0;
    public static final int DEFAULT_MAX_ALIVE = 20;

    private double gracePeriod = 5.0;
    private double turnDuration = DEFAULT_TURN_DURATION;
    private double T0 = 6.0;
    private double T_min = 1.2;
    private double decay = 0.92;

    /** The README name is maxAliveZombies; the alternate keeps older files working. */
    @SerializedName(value = "maxAliveZombies", alternate = {"maxActiveZombies"})
    private int maxAliveZombies = DEFAULT_MAX_ALIVE;

    private List<Map<String, Double>> turnWeights = defaultTurnWeights();

    public SpawnSpec() {
    }

    public SpawnSpec(double gracePeriod, double turnDuration, double t0, double tMin, double decay,
                     int maxAliveZombies, List<Map<String, Double>> turnWeights) {
        this.gracePeriod = gracePeriod;
        this.turnDuration = turnDuration;
        this.T0 = t0;
        this.T_min = tMin;
        this.decay = decay;
        this.maxAliveZombies = maxAliveZombies;
        if (turnWeights != null && !turnWeights.isEmpty()) {
            this.turnWeights = copyWeights(turnWeights);
        }
    }

    public static SpawnSpec load() {
        try (InputStream is = SpawnSpec.class.getResourceAsStream("/data/spawn_spec.json")) {
            if (is != null) {
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    SpawnSpec loaded = new Gson().fromJson(reader, SpawnSpec.class);
                    if (loaded != null) {
                        return loaded.validated();
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall back to default values
        }
        return new SpawnSpec().validated();
    }

    private SpawnSpec validated() {
        gracePeriod = Math.max(0.0, gracePeriod);
        turnDuration = turnDuration > 0.0 ? turnDuration : DEFAULT_TURN_DURATION;
        T0 = T0 > 0.0 ? T0 : 6.0;
        T_min = T_min > 0.0 ? T_min : 1.2;
        decay = decay > 0.0 && decay < 1.0 ? decay : 0.92;
        maxAliveZombies = maxAliveZombies > 0 ? maxAliveZombies : DEFAULT_MAX_ALIVE;
        turnWeights = sanitizeWeights(turnWeights);
        if (turnWeights.isEmpty()) {
            turnWeights = defaultTurnWeights();
        }
        return this;
    }

    /**
     * Picks a zombie type for the given 0-based turn index. Turn indexes past the table
     * use the last table, so early turns stay mostly Normal while later turns open up.
     */
    public String pickZombieType(int turnIndex, Random random) {
        if (turnWeights == null || turnWeights.isEmpty()) {
            return "NORMAL";
        }
        int index = Math.min(Math.max(0, turnIndex), turnWeights.size() - 1);
        Map<String, Double> table = turnWeights.get(index);
        double total = 0.0;
        for (double weight : table.values()) {
            total += weight;
        }
        if (total <= 0.0) {
            return "NORMAL";
        }

        Random rng = random != null ? random : new Random();
        double roll = rng.nextDouble() * total;
        String last = "NORMAL";
        for (Map.Entry<String, Double> entry : table.entrySet()) {
            roll -= entry.getValue();
            last = entry.getKey();
            if (roll < 0.0) {
                return entry.getKey();
            }
        }
        return last;
    }

    private static List<Map<String, Double>> sanitizeWeights(List<Map<String, Double>> tables) {
        List<Map<String, Double>> cleanTables = new ArrayList<>();
        if (tables == null) {
            return cleanTables;
        }
        for (Map<String, Double> table : tables) {
            if (table == null) {
                continue;
            }
            Map<String, Double> clean = new LinkedHashMap<>();
            for (Map.Entry<String, Double> entry : table.entrySet()) {
                String type = entry.getKey();
                Double weight = entry.getValue();
                if (type != null && !type.isBlank() && weight != null && weight > 0.0) {
                    clean.put(type.trim().toUpperCase(Locale.ROOT), weight);
                }
            }
            if (!clean.isEmpty()) {
                cleanTables.add(clean);
            }
        }
        return cleanTables;
    }

    private static List<Map<String, Double>> copyWeights(List<Map<String, Double>> tables) {
        List<Map<String, Double>> copy = new ArrayList<>();
        for (Map<String, Double> table : tables) {
            copy.add(new LinkedHashMap<>(table));
        }
        return copy;
    }

    private static List<Map<String, Double>> defaultTurnWeights() {
        return List.of(
                weights("NORMAL", 10.0, "CONEHEAD", 0.5),
                weights("NORMAL", 8.0, "CONEHEAD", 2.0, "WATER", 1.0),
                weights("NORMAL", 6.0, "CONEHEAD", 2.0, "WATER", 1.0, "POLE_VAULTING", 1.0),
                weights("NORMAL", 4.0, "CONEHEAD", 2.0, "WATER", 1.0,
                        "POLE_VAULTING", 1.5, "BUCKETHEAD", 0.5),
                weights("NORMAL", 3.0, "CONEHEAD", 2.0, "WATER", 1.5,
                        "POLE_VAULTING", 1.5, "BUCKETHEAD", 1.0)
        );
    }

    /** Builds a weight table from alternating type/weight arguments. */
    private static Map<String, Double> weights(Object... typeAndWeight) {
        Map<String, Double> table = new LinkedHashMap<>();
        for (int i = 0; i + 1 < typeAndWeight.length; i += 2) {
            table.put((String) typeAndWeight[i], ((Number) typeAndWeight[i + 1]).doubleValue());
        }
        return table;
    }

    public double getGracePeriod() {
        return gracePeriod;
    }

    public double getTurnDuration() {
        return turnDuration;
    }

    public double getT0() {
        return T0;
    }

    public double getT_min() {
        return T_min;
    }

    public double getDecay() {
        return decay;
    }

    public int getMaxAliveZombies() {
        return maxAliveZombies;
    }

    public List<Map<String, Double>> getTurnWeights() {
        List<Map<String, Double>> copy = new ArrayList<>();
        for (Map<String, Double> table : turnWeights) {
            copy.add(Collections.unmodifiableMap(new LinkedHashMap<>(table)));
        }
        return Collections.unmodifiableList(copy);
    }
}
