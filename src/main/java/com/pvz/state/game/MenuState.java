package com.pvz.state.game;

import com.pvz.core.GameManager;
import com.pvz.io.LevelDataLoader;
import com.pvz.system.audio.MusicPlayer;
import com.pvz.system.audio.SoundManager;
import com.pvz.view.GameCanvas;
import com.pvz.view.LevelSelectView;
import com.pvz.view.MapEditorController;
import com.pvz.view.MapEditorView;
import com.pvz.view.Snowfall;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Main menu state displayed on game launch.
 */
public class MenuState implements GameState {
    // ★ Nhận xét: Snowfall dùng chung mà mỗi màn tự giữ clock riêng — vào menu là tuyết
    // rơi đúng nhịp, không phụ thuộc màn trước. Chi tiết nhỏ mà tinh.
    private static final double BUTTON_WIDTH = 260.0;
    private static final double BUTTON_HEIGHT = 55.0;
    private static final double BUTTON_TOP_OFFSET = 30.0;
    /** Distance from the top of START to the top of MAP EDITOR. */
    private static final double EDITOR_BUTTON_GAP = 75.0;

    /** Drives the snowfall behind the menu. */
    private double snowTime;

    /** Screen Y of the button's top edge; both render and hit-testing share it. */
    private static double buttonY(double canvasHeight) {
        return canvasHeight / 2.0 + BUTTON_TOP_OFFSET;
    }

    @Override
    public void enter() {
        MusicPlayer.getInstance().playIfNotCurrent(MusicPlayer.BGM_MENU);
    }

    @Override
    public void update(double deltaTime) {
        snowTime += Math.max(0.0, deltaTime);
    }

    @Override
    public void render(GraphicsContext gc) {
        double width = gc.getCanvas().getWidth();
        double height = gc.getCanvas().getHeight();

        // Snowy Christmas night
        gc.setFill(Color.web("#0A1828"));
        gc.fillRect(0, 0, width, height);
        Snowfall.render(gc, width, height, snowTime);

        // Title with a warm shadow, then a gold face
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 46));
        gc.setFill(Color.web("#7F1D1D"));
        gc.fillText("PLANTS VS. ZOMBIES", width / 2.0 + 3, height / 3.0 + 3);
        gc.setFill(Color.web("#FDE68A"));
        gc.fillText("PLANTS VS. ZOMBIES", width / 2.0, height / 3.0);

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        gc.setFill(Color.web("#FCA5A5"));
        gc.fillText("CHRISTMAS EDITION · MAP BUILDER", width / 2.0, height / 3.0 + 38);

        // Start prompt button area
        double btnX = (width - BUTTON_WIDTH) / 2.0;
        double btnY = buttonY(height);
        gc.setFill(Color.web("#B91C1C"));
        gc.fillRoundRect(btnX, btnY, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
        gc.setStroke(Color.web("#FDE68A"));
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(btnX, btnY, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        gc.fillText("START GAME", width / 2.0, btnY + 35);

        // Map editor button, below START
        double editorY = btnY + EDITOR_BUTTON_GAP;
        gc.setFill(Color.web("#14532D"));
        gc.fillRoundRect(btnX, editorY, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
        gc.setStroke(Color.web("#86EFAC"));
        gc.strokeRoundRect(btnX, editorY, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
        gc.setFill(Color.WHITE);
        gc.fillText("MAP EDITOR", width / 2.0, editorY + 35);

        // Hint text
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        gc.setFill(Color.web("#CBD5E1"));
        gc.fillText("[ENTER] Play   ·   [E] Map Editor   ·   [M] Mute", width / 2.0, height - 60);
    }

    @Override
    public void handleMouseClick(MouseEvent event) {
        double mx = event.getX();
        double my = event.getY();
        double canvasW = GameCanvas.DEFAULT_WIDTH;
        double canvasH = GameCanvas.DEFAULT_HEIGHT;

        double btnX = (canvasW - BUTTON_WIDTH) / 2.0;
        double btnY = buttonY(canvasH);
        boolean insideX = mx >= btnX && mx <= btnX + BUTTON_WIDTH;

        if (insideX && my >= btnY && my <= btnY + BUTTON_HEIGHT) {
            SoundManager.getInstance().playClick();
            openLevelSelect();
        } else if (insideX && my >= btnY + EDITOR_BUTTON_GAP
                && my <= btnY + EDITOR_BUTTON_GAP + BUTTON_HEIGHT) {
            SoundManager.getInstance().playClick();
            openMapEditor();
        }
    }

    @Override
    public void handleKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
            SoundManager.getInstance().playClick();
            openLevelSelect();
        } else if (event.getCode() == KeyCode.E) {
            SoundManager.getInstance().playClick();
            openMapEditor();
        } else if (event.getCode() == KeyCode.M) {
            SoundManager.getInstance().toggleMuted();
        }
    }

    private static void openMapEditor() {
        GameManager.getInstance().changeState(
                new MapEditorView(MapEditorController.createDefault()));
    }

    /** START opens the level-select screen. */
    private static void openLevelSelect() {
        GameManager.getInstance().changeState(new LevelSelectView(LevelDataLoader.createDefault()));
    }

    @Override
    public void exit() {
        // Clean up menu resources
    }
}
