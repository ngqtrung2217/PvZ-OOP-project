package com.pvz.core;

import com.pvz.state.game.GameState;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;

import java.util.function.Consumer;

/**
 * Attaches mouse and keyboard listeners to JavaFX Canvas and Scene,
 * forwarding events to the active GameState.
 */
public class InputManager {

    // ★★ Nhận xét: Toàn bộ input được "định tuyến" qua GameState bằng Consumer, không
    // một if/switch nào ở đây. Thêm màn hình mới không phải sửa InputManager — đúng
    // tinh thần OCP. Gọn gàng và thanh lịch hết mức!
    public void registerInputHandlers(Canvas canvas, Scene scene) {
        canvas.setOnMouseClicked(event -> withCurrentState(state -> state.handleMouseClick(event)));
        canvas.setOnMousePressed(event -> withCurrentState(state -> state.handleMousePressed(event)));
        canvas.setOnMouseDragged(event -> withCurrentState(state -> state.handleMouseDragged(event)));
        canvas.setOnMouseReleased(event -> withCurrentState(state -> state.handleMouseReleased(event)));
        scene.setOnKeyPressed(event -> withCurrentState(state -> state.handleKeyPressed(event)));
        scene.setOnKeyTyped(event -> withCurrentState(state -> state.handleKeyTyped(event)));
    }

    /** Runs an event against the active state, if there is one. */
    private static void withCurrentState(Consumer<GameState> action) {
        GameState current = GameManager.getInstance().getCurrentState();
        if (current != null) {
            action.accept(current);
        }
    }
}
