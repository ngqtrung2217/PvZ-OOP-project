package com.pvz.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.pvz.builder.CustomMapBuilder;
import com.pvz.builder.SpawnConfig;
import com.pvz.builder.WaveConfig;
import com.pvz.core.GameManager;
import com.pvz.io.RecordRepository;
import com.pvz.state.game.PlayingState;

/** What the HUD shows and where its shovel button is; nothing is drawn. */
class HUDViewTest {
    private GameManager manager;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        manager = GameManager.getInstance();
        manager.setRecordRepository(new RecordRepository(tempDir.resolve("records.json")));
        manager.startNewGame(new CustomMapBuilder(Set.of()).build());
    }

    @Test
    void shovelButtonHitTest() {
        assertTrue(HUDView.isOnShovelButton(HUDView.SHOVEL_X + 1, HUDView.SHOVEL_Y + 1));
        assertFalse(HUDView.isOnShovelButton(HUDView.SHOVEL_X - 1, HUDView.SHOVEL_Y + 1));
        assertFalse(HUDView.isOnShovelButton(HUDView.SHOVEL_X + 1,
                HUDView.SHOVEL_Y + HUDView.SHOVEL_H + 1));
    }

    @Test
    void progressTextPerMode() {
        WaveConfig wave = new WaveConfig(List.of(new SpawnConfig("NORMAL", 0, 0.0)), false);
        manager.startNewGame(new CustomMapBuilder(Set.of()).addWave(wave).addWave(wave).build());
        assertEquals("Wave 1/2", current().getProgressText());

        manager.startNewGame(new CustomMapBuilder(Set.of()).setMaxTurns(5).build());
        assertEquals("Turn 1/5", current().getProgressText());

        manager.startNewGame(new CustomMapBuilder(Set.of()).build());
        assertEquals("Vô hạn · Turn 1", current().getProgressText());
    }

    private PlayingState current() {
        return (PlayingState) manager.getCurrentState();
    }
}
