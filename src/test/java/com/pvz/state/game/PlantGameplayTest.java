package com.pvz.state.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.pvz.builder.CustomMapBuilder;
import com.pvz.builder.GameMap;
import com.pvz.builder.MapBuilder;
import com.pvz.builder.PlantIds;
import com.pvz.builder.SpawnConfig;
import com.pvz.builder.WaveConfig;
import com.pvz.core.GameManager;
import com.pvz.io.RecordRepository;
import com.pvz.model.board.Cell;
import com.pvz.model.economy.Sun;
import com.pvz.model.plant.PlantType;
import com.pvz.model.tile.TileType;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Plants in a real game: planting rules, shooting, CherryBomb, shovel, sun pick-up and
 * custom-map spawning. Runs without a JavaFX toolkit; render is never called.
 */
class PlantGameplayTest {
    private static final double STEP = 0.05;
    private static final int MAX_STEPS = 4000;

    private GameManager manager;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        manager = GameManager.getInstance();
        manager.setRecordRepository(new RecordRepository(tempDir.resolve("records.json")));
        manager.startNewGame(new CustomMapBuilder(java.util.Set.of()).build());
    }

    private static MapBuilder builder() {
        return new CustomMapBuilder(java.util.Set.copyOf(PlantIds.all()))
                .setName("Test")
                .setStartingSun(1000)
                .setAllowedPlants(PlantIds.all());
    }

    private static WaveConfig oneZombie(int lane) {
        return new WaveConfig(List.of(new SpawnConfig("NORMAL", lane, 0.0)), false);
    }

    private PlayingState start(GameMap map) {
        manager.startNewGame(map);
        return (PlayingState) manager.getCurrentState();
    }

    private void runUntilLeaves(PlayingState playing) {
        for (int i = 0; i < MAX_STEPS && manager.getCurrentState() == playing; i++) {
            playing.update(STEP);
        }
    }

    private static KeyEvent key(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    @Test
    @DisplayName("Planting pays the cost once and starts the card's cooldown")
    void testPlantingCostsSunAndCooldown() {
        PlayingState playing = start(builder().build());

        assertTrue(playing.plant(PlantType.PEASHOOTER, 0, 0));
        assertEquals(900, manager.getSun());
        assertFalse(playing.plant(PlantType.PEASHOOTER, 0, 1), "Card is cooling down");
        assertEquals(900, manager.getSun());
        assertEquals(1, playing.getPlants().getPlants().size());
    }

    @Test
    @DisplayName("Cannot plant without enough sun, on a taken cell, or a plant the map leaves out")
    void testPlantingIsRefused() {
        PlayingState poor = start(builder().setStartingSun(50).build());
        assertFalse(poor.plant(PlantType.PEASHOOTER, 0, 0), "Costs 100");

        PlayingState playing = start(builder().setAllowedPlants(List.of("SUNFLOWER", "WALL_NUT")).build());
        assertTrue(playing.plant(PlantType.SUNFLOWER, 0, 0));
        assertFalse(playing.plant(PlantType.WALL_NUT, 0, 0), "Cell already taken");
        assertFalse(playing.plant(PlantType.PEASHOOTER, 1, 0), "Not in this map's seed bar");
    }

    @Test
    @DisplayName("Water takes a LilyPad first, then one plant on top; a crater takes nothing")
    void testWaterAndCraterRules() {
        PlayingState playing = start(builder()
                .setTile(1, 3, TileType.WATER)
                .setTile(2, 3, TileType.CRATER)
                .build());

        assertFalse(playing.plant(PlantType.PEASHOOTER, 1, 3), "Bare water");
        assertFalse(playing.plant(PlantType.LILY_PAD, 1, 2), "LilyPad on grass");
        assertFalse(playing.plant(PlantType.WALL_NUT, 2, 3), "Crater");
        assertTrue(playing.plant(PlantType.LILY_PAD, 1, 3));
        assertTrue(playing.plant(PlantType.PEASHOOTER, 1, 3));

        Cell cell = playing.getPlants().getCell(1, 3);
        assertEquals(PlantType.LILY_PAD, cell.getBasePlant().getType());
        assertEquals(PlantType.PEASHOOTER, cell.getTopPlant().getType());
    }

    @Test
    @DisplayName("A Peashooter kills a zombie in its lane, so the lawn mower is never used")
    void testPeashooterDefendsLane() {
        PlayingState playing = start(builder().addWave(oneZombie(2)).build());
        assertTrue(playing.plant(PlantType.PEASHOOTER, 2, 0));

        runUntilLeaves(playing);

        assertInstanceOf(VictoryState.class, manager.getCurrentState());
        assertEquals(1, playing.getStats().getKillCount());
        assertTrue(playing.getMowers().get(2).isReady());
    }

    @Test
    @DisplayName("A Peashooter does not shoot at an empty lane")
    void testPeashooterWaitsForZombie() {
        PlayingState playing = start(builder().addWave(oneZombie(4)).build());
        assertTrue(playing.plant(PlantType.PEASHOOTER, 0, 0));

        for (int i = 0; i < 100; i++) {
            playing.update(STEP);
        }

        assertTrue(playing.getProjectiles().isEmpty());
    }

    @Test
    @DisplayName("A CherryBomb kills a zombie standing just past its column")
    void testCherryBombExplodes() {
        PlayingState playing = start(builder().addWave(oneZombie(2)).build());
        assertTrue(playing.plant(PlantType.CHERRY_BOMB, 2, 8));

        runUntilLeaves(playing);

        assertInstanceOf(VictoryState.class, manager.getCurrentState());
        assertEquals(1, playing.getStats().getKillCount());
        assertTrue(playing.getPlants().getPlants().isEmpty(), "The bomb is used up");
    }

    @Test
    @DisplayName("The shovel digs up the top plant before the LilyPad under it")
    void testShovelOrder() {
        PlayingState playing = start(builder().setTile(0, 0, TileType.WATER).build());
        playing.plant(PlantType.LILY_PAD, 0, 0);
        playing.plant(PlantType.WALL_NUT, 0, 0);

        assertEquals(PlantType.WALL_NUT, playing.getPlants().removeOuter(0, 0).getType());
        assertEquals(PlantType.LILY_PAD, playing.getPlants().removeOuter(0, 0).getType());
        assertNull(playing.getPlants().removeOuter(0, 0));
    }

    @Test
    @DisplayName("S toggles the shovel and a number key picks a seed card")
    void testKeys() {
        PlayingState playing = start(builder().build());

        playing.handleKeyPressed(key(KeyCode.S));
        assertTrue(playing.isShovelActive());

        playing.handleKeyPressed(key(KeyCode.DIGIT2));
        assertFalse(playing.isShovelActive());
        assertEquals(playing.getDeck().getAllowedPlantTypes().get(1),
                playing.getDeck().getSelectedPlantType());
    }

    @Test
    @DisplayName("Sun falls from the sky and clicking it adds 25")
    void testCollectSkySun() {
        PlayingState playing = start(builder().build());
        for (int i = 0; i < 210; i++) {
            playing.update(STEP);
        }
        List<Sun> suns = playing.getSuns();
        assertEquals(1, suns.size());

        Sun sun = suns.get(0);
        assertTrue(playing.collectSunAt(sun.getX() + 5, sun.getY() + 5));
        assertEquals(1025, manager.getSun());
        assertTrue(playing.getSuns().isEmpty());
    }

    @Test
    @DisplayName("A custom map spawns zombies once the grace period is over")
    void testCustomMapSpawns() {
        PlayingState playing = start(builder().setMaxTurns(2).build());
        for (int i = 0; i < 140; i++) {
            playing.update(STEP);
        }

        assertSame(playing, manager.getCurrentState());
        assertNotNull(playing.getWaveManager().getActiveZombies());
        assertFalse(playing.getWaveManager().getActiveZombies().isEmpty());
    }
}
