package com.pvz.wave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pvz.model.board.GameBoard;
import com.pvz.model.wave.EscalatingRandomSpawnPolicy;
import com.pvz.model.wave.SpawnSpec;
import com.pvz.model.wave.WaveManager;
import com.pvz.model.zombie.ConeheadZombie;
import com.pvz.model.zombie.FlagZombie;
import com.pvz.model.zombie.NormalZombie;
import com.pvz.model.zombie.Zombie;

/**
 * Custom spawn rules from README 3.2: time-based turns, a FlagZombie leading every turn,
 * per-turn weight tables, the interval formula and the alive-zombie cap.
 */
class EscalatingSpawnTest {

    private static Map<String, Double> weights(Object... typeAndWeight) {
        Map<String, Double> table = new LinkedHashMap<>();
        for (int i = 0; i + 1 < typeAndWeight.length; i += 2) {
            table.put((String) typeAndWeight[i], ((Number) typeAndWeight[i + 1]).doubleValue());
        }
        return table;
    }

    private static SpawnSpec spec(double grace, double turnDuration, double t0, double tMin,
            double decay, int maxAlive, List<Map<String, Double>> turnWeights) {
        return new SpawnSpec(grace, turnDuration, t0, tMin, decay, maxAlive, turnWeights);
    }

    @Test
    @DisplayName("interval(n) never drops below T_min")
    void intervalNeverDropsBelowMin() {
        SpawnSpec spec = spec(0, 10, 4.0, 1.0, 0.5, 20,
                List.of(weights("NORMAL", 1.0)));
        EscalatingRandomSpawnPolicy policy =
                new EscalatingRandomSpawnPolicy(spec, null, new Random(1L));

        assertEquals(4.0, policy.computeInterval(0), 0.001);
        assertEquals(2.0, policy.computeInterval(1), 0.001);
        assertEquals(1.0, policy.computeInterval(2), 0.001);
        assertEquals(1.0, policy.computeInterval(20), 0.001);
    }

    @Test
    @DisplayName("Turns last turnDuration seconds; each turn starts with a FlagZombie and its banner")
    void turnsAreTimedAndLedByAFlag() {
        SpawnSpec spec = spec(2.0, 2.0, 10.0, 1.0, 0.5, 10,
                List.of(weights("NORMAL", 1.0), weights("CONEHEAD", 1.0)));
        EscalatingRandomSpawnPolicy policy = new EscalatingRandomSpawnPolicy(spec, null, new Random(7L));
        WaveManager manager = new WaveManager(new GameBoard(), policy, new Random(7L));

        manager.update(1.5);
        assertEquals(0, manager.getActiveZombies().size(), "grace period must stay empty");
        assertEquals(0, manager.getCurrentWaveIndex());

        manager.update(0.5);
        assertEquals(1, manager.getActiveZombies().size());
        assertInstanceOf(FlagZombie.class, manager.getActiveZombies().get(0));
        assertEquals("Turn 1", manager.getBannerText());

        manager.update(1.9);
        assertEquals(1, manager.getActiveZombies().size(), "T0 = 10 s keeps regular spawns away");
        assertEquals(0, manager.getCurrentWaveIndex());

        manager.update(0.1);
        assertEquals(2, manager.getActiveZombies().size());
        assertInstanceOf(FlagZombie.class, manager.getActiveZombies().get(1));
        assertEquals(1, manager.getCurrentWaveIndex());
        assertEquals("Turn 2", manager.getBannerText());
    }

    @Test
    @DisplayName("Regular spawns use the weight table of the current turn")
    void zombieWeightsChangeByTurn() {
        SpawnSpec spec = spec(0, 1.0, 0.5, 0.1, 0.5, 100,
                List.of(weights("NORMAL", 1.0), weights("CONEHEAD", 100.0)));
        EscalatingRandomSpawnPolicy policy =
                new EscalatingRandomSpawnPolicy(spec, null, new Random(3L));
        WaveManager manager = new WaveManager(new GameBoard(), policy, new Random(3L));

        manager.update(0.01);          // turn 1 flag
        manager.update(0.49);          // first regular spawn, turn 1 -> NORMAL
        manager.update(0.50);          // turn 2 boundary: flag + regular -> CONEHEAD

        List<Zombie> zombies = manager.getActiveZombies();
        assertEquals(4, zombies.size());
        assertInstanceOf(FlagZombie.class, zombies.get(0));
        assertInstanceOf(NormalZombie.class, zombies.get(1));
        assertInstanceOf(FlagZombie.class, zombies.get(2));
        assertInstanceOf(ConeheadZombie.class, zombies.get(3));
    }

    @Test
    @DisplayName("maxAliveZombies caps the board even across turn boundaries")
    void aliveCapIsRespected() {
        SpawnSpec spec = spec(0, 0.5, 0.1, 0.1, 0.5, 1,
                List.of(weights("NORMAL", 1.0)));
        EscalatingRandomSpawnPolicy policy =
                new EscalatingRandomSpawnPolicy(spec, 5, new Random(11L));
        WaveManager manager = new WaveManager(new GameBoard(), policy, new Random(11L));

        manager.update(0.01);   // turn 1 flag fills the single slot
        manager.update(2.0);    // crosses several turns; still capped at one zombie
        assertEquals(1, manager.getActiveZombies().size());
    }

    @Test
    @DisplayName("A finite map stops spawning after maxTurns and clears once the lawn is empty")
    void finiteTurnsFinishAndClear() {
        SpawnSpec spec = spec(0, 1.0, 10.0, 1.0, 0.5, 10,
                List.of(weights("NORMAL", 1.0)));
        EscalatingRandomSpawnPolicy policy =
                new EscalatingRandomSpawnPolicy(spec, 1, new Random(5L));
        WaveManager manager = new WaveManager(new GameBoard(), policy, new Random(5L));

        manager.update(0.01);
        assertEquals(1, manager.getActiveZombies().size());
        manager.update(1.0);
        assertEquals(1, manager.getCurrentWaveIndex());
        assertEquals(1, manager.getActiveZombies().size(), "no spawns after the last turn");

        manager.getActiveZombies().get(0).takeDamage(1000);
        manager.update(1.1);
        assertTrue(manager.getActiveZombies().isEmpty());
        assertTrue(manager.isAllWavesCleared());
        assertEquals(1.0, manager.getProgressRatio(), 0.001);
    }

    @Test
    @DisplayName("An endless map never reports itself cleared")
    void endlessNeverClears() {
        SpawnSpec spec = spec(0, 1.0, 0.2, 0.1, 0.5, 10,
                List.of(weights("NORMAL", 1.0)));
        EscalatingRandomSpawnPolicy policy =
                new EscalatingRandomSpawnPolicy(spec, null, new Random(9L));

        assertFalse(policy.isAllWavesCleared(List.of()));
        assertFalse(policy.isAllWavesCleared(null));
    }

    @Test
    @DisplayName("The shipped spawn_spec.json exposes turnDuration, maxAliveZombies and turn weights")
    void shippedSpecIsValid() {
        SpawnSpec spec = SpawnSpec.load();
        assertTrue(spec.getTurnDuration() > 0);
        assertTrue(spec.getMaxAliveZombies() > 0);
        assertTrue(spec.getTurnWeights().size() >= 2);
        assertNotNull(spec.pickZombieType(0, new Random(1L)));
        assertNotNull(spec.pickZombieType(999, new Random(1L)));
    }
}
