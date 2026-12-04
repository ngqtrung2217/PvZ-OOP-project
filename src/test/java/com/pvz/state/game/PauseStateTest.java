package com.pvz.state.game;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pvz.builder.CustomMapBuilder;
import com.pvz.builder.GameMap;
import com.pvz.core.GameManager;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/** Pause keeps the player's current screen, including the editor during a play-test. */
class PauseStateTest {

    private GameManager manager;
    private GameMap map;

    @BeforeEach
    void setUp() {
        manager = GameManager.getInstance();
        map = new CustomMapBuilder(Set.of()).setName("Pause test").setMaxTurns(3).build();
    }

    private static KeyEvent key(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    @Test
    @DisplayName("ESC from a practice pause returns to the editor that started it")
    void practicePauseReturnsToEditor() {
        GameState editorStub = new GameState() {
            @Override public void enter() { }
            @Override public void update(double deltaTime) { }
            @Override public void render(javafx.scene.canvas.GraphicsContext gc) { }
            @Override public void handleMouseClick(javafx.scene.input.MouseEvent event) { }
            @Override public void handleKeyPressed(javafx.scene.input.KeyEvent event) { }
            @Override public void exit() { }
        };
        manager.startPracticeGame(map, editorStub);
        PlayingState playing = (PlayingState) manager.getCurrentState();

        PauseState pause = new PauseState(playing);
        pause.handleKeyPressed(key(KeyCode.ESCAPE));

        assertSame(editorStub, manager.getCurrentState());
    }

    @Test
    @DisplayName("ESC from a normal pause returns to the main menu")
    void normalPauseReturnsToMenu() {
        manager.startNewGame(map);
        PlayingState playing = (PlayingState) manager.getCurrentState();

        PauseState pause = new PauseState(playing);
        pause.handleKeyPressed(key(KeyCode.ESCAPE));

        assertInstanceOf(MenuState.class, manager.getCurrentState());
    }
}
