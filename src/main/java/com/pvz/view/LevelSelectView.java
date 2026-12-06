package com.pvz.view;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.pvz.builder.GameMap;
import com.pvz.builder.MapMode;
import com.pvz.core.GameManager;
import com.pvz.io.LevelDataLoader;
import com.pvz.state.game.GameState;
import com.pvz.state.game.MenuState;
import com.pvz.system.audio.MusicPlayer;
import com.pvz.system.audio.SoundManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Lists the campaign levels and the player's saved custom maps; choosing one starts it.
 * <p>
 * Keyboard: UP/DOWN to move, ENTER to play, ESC back to the menu. Clicking a row plays it.
 * The list is reloaded every time this screen is entered, so newly saved maps show up.
 */
public final class LevelSelectView implements GameState {
    static final double LIST_TOP = 150.0;
    static final double ROW_HEIGHT = 48.0;
    static final double ROW_WIDTH = 620.0;
    static final double DELETE_BUTTON_WIDTH = 140.0;
    static final double DELETE_BUTTON_HEIGHT = 40.0;
    static final double DELETE_BUTTON_GAP = 15.0;
    static final int VISIBLE_ROWS = 10;

    private final LevelDataLoader loader;
    /** Drives the snowfall behind the list. */
    private double snowTime;
    private final List<Entry> entries = new ArrayList<>();
    private int selected;
    private int firstVisible;
    private String notice;
    /** Set on the first DELETE; a second DELETE removes the map. */
    private Entry pendingDelete;

    /**
     * One row: a map, its description, and — for custom maps — the file it was loaded from.
     * Campaign maps have a null file and cannot be deleted.
     */
    record Entry(GameMap map, String tag, String detail, Path file) {
        boolean custom() {
            return file != null;
        }
    }

    public LevelSelectView(LevelDataLoader loader) {
        if (loader == null) {
            throw new IllegalArgumentException("Loader cannot be null");
        }
        this.loader = loader;
    }

    @Override
    public void enter() {
        MusicPlayer.getInstance().playIfNotCurrent(MusicPlayer.BGM_MENU);
        entries.clear();
        notice = null;
        pendingDelete = null;
        selected = 0;
        firstVisible = 0;

        try {
            for (GameMap level : loader.loadCampaignLevels()) {
                entries.add(new Entry(level, "Campaign", describe(level), null));
            }
        } catch (IllegalStateException e) {
            notice = "Không nạp được màn Campaign: " + e.getMessage();
        }

        try {
            LevelDataLoader.CustomMaps custom = loader.loadCustomMaps();
            for (LevelDataLoader.SavedMap saved : custom.maps()) {
                entries.add(new Entry(saved.map(), "Tự tạo", describe(saved.map()), saved.file()));
            }
            if (!custom.unreadable().isEmpty() && notice == null) {
                notice = custom.unreadable().size() + " file map bị hỏng nên đã bỏ qua";
            }
        } catch (IOException e) {
            if (notice == null) {
                notice = "Không đọc được thư mục map tự tạo";
            }
        }
    }

    /** "5 wave · 50 Sun" for campaign, "Vô hạn · 150 Sun" or "5 turn · 150 Sun" for custom. */
    static String describe(GameMap map) {
        String length;
        if (map.getMode() == MapMode.CAMPAIGN) {
            length = map.getWaves().size() + " wave";
        } else {
            length = map.isEndless() ? "Vô hạn" : map.getMaxTurns() + " turn";
        }
        return length + " · " + map.getStartingSun() + " Sun";
    }

    @Override
    public void update(double deltaTime) {
        snowTime += Math.max(0.0, deltaTime);
    }

    @Override
    public void render(GraphicsContext gc) {
        double width = gc.getCanvas().getWidth();
        double height = gc.getCanvas().getHeight();
        double listX = (width - ROW_WIDTH) / 2.0;

        gc.setFill(Color.web("#0A1828"));
        gc.fillRect(0, 0, width, height);
        Snowfall.render(gc, width, height, snowTime);

        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 40));
        gc.setFill(Color.web("#7F1D1D"));
        gc.fillText("CHỌN MÀN", width / 2.0 + 2, 102);
        gc.setFill(Color.web("#FDE68A"));
        gc.fillText("CHỌN MÀN", width / 2.0, 100);

        int last = Math.min(entries.size(), firstVisible + VISIBLE_ROWS);
        for (int i = firstVisible; i < last; i++) {
            renderRow(gc, entries.get(i), i == selected, listX, rowTop(i));
        }

        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        if (entries.stream().noneMatch(e -> e.map().getMode() == MapMode.CUSTOM)) {
            gc.setFill(Color.web("#94A3B8"));
            gc.fillText("Chưa có map tự tạo nào", width / 2.0, rowTop(last) + 30);
        }
        if (deleteButtonVisible()) {
            double bx = deleteButtonX(width);
            double by = deleteButtonY();
            gc.setFill(pendingDelete != null ? Color.web("#7F1D1D") : Color.web("#B91C1C"));
            gc.fillRoundRect(bx, by, DELETE_BUTTON_WIDTH, DELETE_BUTTON_HEIGHT, 10, 10);
            gc.setStroke(Color.web("#FCA5A5"));
            gc.setLineWidth(2.0);
            gc.strokeRoundRect(bx, by, DELETE_BUTTON_WIDTH, DELETE_BUTTON_HEIGHT, 10, 10);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            gc.fillText(pendingDelete != null ? "XÁC NHẬN" : "XÓA MAP",
                    bx + DELETE_BUTTON_WIDTH / 2.0, by + 26);
        }
        if (pendingDelete != null) {
            gc.setFill(Color.web("#FCA5A5"));
            gc.fillText("Nhấn DELETE lần nữa để xóa \""
                    + displayName(pendingDelete.map()) + "\"   ·   [ESC] Hủy", width / 2.0, height - 90);
        } else if (notice != null) {
            gc.setFill(Color.web("#FBBF24"));
            gc.fillText(notice, width / 2.0, height - 90);
        }
        gc.setFill(Color.web("#CBD5E1"));
        Entry selectedEntry = selectedEntry();
        String deleteHint = selectedEntry != null && selectedEntry.custom()
                ? "[DELETE] hoặc nút XÓA   ·   " : "";
        gc.fillText(deleteHint
                        + "[↑][↓] Chọn   [ENTER] Chơi   [ESC] Về menu   [M] Tắt tiếng",
                width / 2.0, height - 50);
    }

    private static void renderRow(GraphicsContext gc, Entry entry, boolean isSelected,
            double x, double y) {
        gc.setFill(isSelected ? Color.web("#10B981") : Color.web("#334155"));
        gc.fillRoundRect(x, y, ROW_WIDTH, ROW_HEIGHT - 8, 10, 10);

        boolean campaign = entry.map().getMode() == MapMode.CAMPAIGN;
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        gc.setFill(campaign ? Color.web("#FDE68A") : Color.web("#BAE6FD"));
        gc.fillText(entry.tag().toUpperCase(), x + 16, y + 25);

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        gc.setFill(Color.WHITE);
        gc.fillText(displayName(entry.map()), x + 120, y + 26);

        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 15));
        gc.setFill(Color.web("#E2E8F0"));
        gc.fillText(entry.detail(), x + ROW_WIDTH - 16, y + 25);
    }

    private double rowTop(int index) {
        return LIST_TOP + (index - firstVisible) * ROW_HEIGHT;
    }

    private static String displayName(GameMap map) {
        String name = map.getName();
        return name == null || name.isBlank() ? "(chưa đặt tên)" : name;
    }

    private Entry selectedEntry() {
        return selected >= 0 && selected < entries.size() ? entries.get(selected) : null;
    }

    private boolean deleteButtonVisible() {
        Entry entry = selectedEntry();
        return entry != null && entry.custom();
    }

    private static double deleteButtonX(double canvasWidth) {
        return (canvasWidth - ROW_WIDTH) / 2.0 + ROW_WIDTH + DELETE_BUTTON_GAP;
    }

    private double deleteButtonY() {
        return rowTop(selected) + 4.0;
    }

    boolean isOnDeleteButton(double x, double y) {
        if (!deleteButtonVisible()) {
            return false;
        }
        double bx = deleteButtonX(GameCanvas.DEFAULT_WIDTH);
        double by = deleteButtonY();
        return x >= bx && x <= bx + DELETE_BUTTON_WIDTH
                && y >= by && y <= by + DELETE_BUTTON_HEIGHT;
    }

    /** First DELETE asks for confirmation; the second removes the file and the row. */
    private void requestDelete() {
        Entry entry = selectedEntry();
        if (entry == null) {
            return;
        }
        if (!entry.custom()) {
            pendingDelete = null;
            notice = "Màn Campaign không thể xóa";
            return;
        }
        if (pendingDelete == entry) {
            delete(entry);
        } else {
            pendingDelete = entry;
            notice = null;
            SoundManager.getInstance().playClick();
        }
    }

    private void delete(Entry entry) {
        try {
            loader.deleteCustomMap(entry.file());
            entries.remove(entry);
            pendingDelete = null;
            notice = "Đã xóa \"" + displayName(entry.map()) + "\"";
            if (entries.isEmpty()) {
                selected = 0;
                firstVisible = 0;
            } else {
                select(Math.min(selected, entries.size() - 1));
            }
            SoundManager.getInstance().playClick();
        } catch (IOException e) {
            pendingDelete = null;
            notice = "Không xóa được map: " + e.getMessage();
        }
    }

    @Override
    public void handleMouseClick(MouseEvent event) {
        if (isOnDeleteButton(event.getX(), event.getY())) {
            requestDelete();
            return;
        }
        int index = rowAt(event.getX(), event.getY(), GameCanvas.DEFAULT_WIDTH);
        if (index >= 0) {
            selected = index;
            playSelected();
        }
    }

    /** @return the entry index under the point, or -1 if none */
    int rowAt(double x, double y, double canvasWidth) {
        double listX = (canvasWidth - ROW_WIDTH) / 2.0;
        if (x < listX || x > listX + ROW_WIDTH || y < LIST_TOP) {
            return -1;
        }
        int row = (int) ((y - LIST_TOP) / ROW_HEIGHT);
        int index = firstVisible + row;
        if (row >= VISIBLE_ROWS || index >= entries.size()) {
            return -1;
        }
        return index;
    }

    @Override
    public void handleKeyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code == KeyCode.UP) {
            select(selected - 1);
        } else if (code == KeyCode.DOWN) {
            select(selected + 1);
        } else if (code == KeyCode.DELETE) {
            requestDelete();
        } else if (code == KeyCode.ENTER || code == KeyCode.SPACE) {
            playSelected();
        } else if (code == KeyCode.M) {
            SoundManager.getInstance().toggleMuted();
        } else if (code == KeyCode.ESCAPE) {
            if (pendingDelete != null) {
                pendingDelete = null;
                notice = "Đã hủy xóa";
            } else {
                GameManager.getInstance().changeState(new MenuState());
            }
        }
    }

    /** Moves the selection, clamped to the list, and scrolls so it stays visible. */
    private void select(int index) {
        if (entries.isEmpty()) {
            return;
        }
        pendingDelete = null;
        selected = Math.max(0, Math.min(entries.size() - 1, index));
        if (selected < firstVisible) {
            firstVisible = selected;
        } else if (selected >= firstVisible + VISIBLE_ROWS) {
            firstVisible = selected - VISIBLE_ROWS + 1;
        }
    }

    private void playSelected() {
        if (!entries.isEmpty()) {
            SoundManager.getInstance().playClick();
            GameManager.getInstance().startNewGame(entries.get(selected).map());
        }
    }

    @Override
    public void exit() {
    }

    List<Entry> getEntries() {
        return List.copyOf(entries);
    }

    int getSelected() {
        return selected;
    }

    int getFirstVisible() {
        return firstVisible;
    }

    String getNotice() {
        return notice;
    }
}
