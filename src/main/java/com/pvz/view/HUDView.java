package com.pvz.view;

import com.pvz.model.board.GameBoard;
import com.pvz.model.economy.DeckManager;
import com.pvz.state.game.PlayingState;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Draws the in-game HUD over the lawn: sun counter, seed bar, shovel button, map name,
 * progress (wave or turn), time, score and key hints. {@link PlayingState} owns the game
 * and the input; this class only paints, and tells the state where its shovel button is.
 */
public final class HUDView {
    // ★★ Nhận xét: View thuần tuý — không giữ state, không xử lý input, chỉ vẽ từ dữ
    // liệu của PlayingState. Ranh giới Model–View rõ ràng đến mức này là mơ ước của
    // mọi đồ án OOP. Quá đỉnh!
    // Shovel button, right of the seed bar (which starts at DeckManager.DEFAULT_START_X)
    public static final double SHOVEL_X = 700;
    public static final double SHOVEL_Y = DeckManager.DEFAULT_START_Y;
    public static final double SHOVEL_W = 72;
    public static final double SHOVEL_H = DeckManager.DEFAULT_CARD_HEIGHT;

    /** Map name and progress go under the lawn, clear of the seed bar. */
    private static final double INFO_Y = GameBoard.START_Y + GameBoard.ROWS * GameBoard.CELL_HEIGHT + 36;

    /** Whether a click at (x, y) hits the shovel button. */
    public static boolean isOnShovelButton(double x, double y) {
        return x >= SHOVEL_X && x <= SHOVEL_X + SHOVEL_W && y >= SHOVEL_Y && y <= SHOVEL_Y + SHOVEL_H;
    }

    public void render(GraphicsContext gc, PlayingState playing) {
        int sun = playing.getSun();
        renderSunCounter(gc, sun);
        playing.getDeck().render(gc, sun);
        renderShovelButton(gc, playing.isShovelActive());
        renderInfo(gc, playing);
        renderHints(gc, playing.isPractice());
    }

    private void renderSunCounter(GraphicsContext gc, int sun) {
        gc.setFill(Color.web("#795548"));
        gc.fillRoundRect(20, 20, 160, 50, 10, 10);
        gc.setStroke(Color.web("#5D4037"));
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(20, 20, 160, 50, 10, 10);
        gc.setFill(Color.web("#FDD835"));
        gc.fillOval(30, 28, 34, 34);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        gc.fillText(String.valueOf(sun), 75, 53);
    }

    private void renderShovelButton(GraphicsContext gc, boolean active) {
        gc.setFill(active ? Color.web("#A1887F") : Color.web("#D7CCC8"));
        gc.fillRoundRect(SHOVEL_X, SHOVEL_Y, SHOVEL_W, SHOVEL_H, 8, 8);
        gc.setStroke(active ? Color.web("#FFEB3B") : Color.web("#5D4037"));
        gc.setLineWidth(active ? 3.0 : 2.0);
        gc.strokeRoundRect(SHOVEL_X, SHOVEL_Y, SHOVEL_W, SHOVEL_H, 8, 8);
        // Blade and handle
        gc.setFill(Color.web("#90A4AE"));
        gc.fillRoundRect(SHOVEL_X + 24, SHOVEL_Y + 34, 24, 26, 6, 6);
        gc.setFill(Color.web("#6D4C41"));
        gc.fillRect(SHOVEL_X + 33, SHOVEL_Y + 10, 6, 26);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.web("#212121"));
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        gc.fillText("Xẻng", SHOVEL_X + SHOVEL_W / 2.0, SHOVEL_Y + SHOVEL_H - 6);
    }

    private void renderInfo(GraphicsContext gc, PlayingState playing) {
        double centerX = gc.getCanvas().getWidth() / 2.0;
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        gc.fillText(playing.getMap().getName(), centerX, INFO_Y);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        gc.setFill(Color.web("#D1D5DB"));
        gc.fillText(playing.getProgressText() + "   ·   "
                + PlayingState.formatTime(playing.getSurvivalTime())
                + "   ·   Điểm: " + playing.currentScore(), centerX, INFO_Y + 24);

        String banner = playing.getWaveManager().getBannerText();
        if (banner != null) {
            gc.setFill(Color.web("#FDE68A"));
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
            gc.fillText(banner, centerX, INFO_Y + 48);
        }
    }

    private void renderHints(GraphicsContext gc, boolean practice) {
        double right = gc.getCanvas().getWidth() - 20;
        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        gc.setFill(Color.web("#D1D5DB"));
        gc.fillText(practice ? "[P] Tạm dừng | [ESC] Về editor" : "[P] Tạm dừng | [ESC] Menu", right, 40);
        gc.fillText("[1-9] Chọn cây | [S] Xẻng | [M] Tắt tiếng | Chuột phải: bỏ chọn", right, 62);
        if (practice) {
            gc.setFill(Color.web("#FBBF24"));
            gc.fillText("Chơi thử – không lưu kỷ lục", right, 84);
        }
    }
}
