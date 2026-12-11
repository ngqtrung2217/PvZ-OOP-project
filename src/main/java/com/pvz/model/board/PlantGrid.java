package com.pvz.model.board;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.pvz.model.plant.Plant;
import com.pvz.model.plant.PlantLayer;
import com.pvz.model.tile.Tile;
import com.pvz.model.tile.TileType;
import javafx.scene.canvas.GraphicsContext;

/**
 * The plants on a {@link GameBoard}, one {@link Cell} per grid square, and the planting
 * rules of README section 3.2:
 * <ul>
 * <li>grass takes any plant except a LilyPad;</li>
 * <li>water takes only a LilyPad, then one plant on top of it;</li>
 * <li>a crater takes nothing.</li>
 * </ul>
 */
public final class PlantGrid {
    // ★★ Nhận xét: Quy tắc đặt cây 3 loại đất được gói gọn trong canPlace(), render
    // còn biết vẽ LilyPad trước để cây trên nó nổi lên trên. Logic nghiệp vụ nằm đúng
    // tầng model, view chỉ việc gọi — phân tầng đỉnh cao!
    private final GameBoard board;
    private final Cell[][] cells = new Cell[GameBoard.ROWS][GameBoard.COLS];
    private final List<Plant> plants = new ArrayList<>();

    public PlantGrid(GameBoard board) {
        if (board == null) {
            throw new IllegalArgumentException("Board cannot be null");
        }
        this.board = board;
        for (int r = 0; r < GameBoard.ROWS; r++) {
            for (int c = 0; c < GameBoard.COLS; c++) {
                cells[r][c] = new Cell(r, c);
            }
        }
    }

    /** @return the cell, or null outside the grid. */
    public Cell getCell(int row, int col) {
        return board.isValidCoordinate(row, col) ? cells[row][col] : null;
    }

    /** Whether a plant of this layer may go on the cell now. */
    public boolean canPlace(PlantLayer layer, int row, int col) {
        Cell cell = getCell(row, col);
        Tile tile = board.getTile(row, col);
        if (cell == null || tile == null || layer == null) {
            return false;
        }
        boolean water = tile.getType() == TileType.WATER;
        if (layer == PlantLayer.BASE) {
            return water && cell.getBasePlant() == null;
        }
        if (cell.getTopPlant() != null) {
            return false;
        }
        return water ? cell.getBasePlant() != null : tile.canPlant();
    }

    /**
     * Puts a plant on its own row and column.
     * @throws IllegalArgumentException if {@link #canPlace} says no
     */
    public void place(Plant plant) {
        if (plant == null || !canPlace(plant.getLayer(), plant.getRow(), plant.getCol())) {
            throw new IllegalArgumentException("Cannot plant here");
        }
        cells[plant.getRow()][plant.getCol()].put(plant);
        plants.add(plant);
    }

    /**
     * Shovel: digs up the top plant, or the LilyPad when nothing stands on it.
     * @return the plant removed, or null if the cell was empty
     */
    public Plant removeOuter(int row, int col) {
        Cell cell = getCell(row, col);
        if (cell == null || cell.isEmpty()) {
            return null;
        }
        Plant removed = cell.getOuterPlant();
        cell.remove(removed);
        plants.remove(removed);
        return removed;
    }

    /**
     * Updates every plant, then takes dead ones off the board.
     * @return the plants removed this frame, e.g. eaten or exploded
     */
    public List<Plant> update(double deltaTime) {
        for (Plant plant : new ArrayList<>(plants)) {
            plant.advanceAnimation(deltaTime);
            plant.update(deltaTime);
        }
        List<Plant> dead = new ArrayList<>();
        for (Plant plant : plants) {
            if (!plant.isAlive()) {
                dead.add(plant);
            }
        }
        for (Plant plant : dead) {
            cells[plant.getRow()][plant.getCol()].remove(plant);
            plants.remove(plant);
        }
        return dead;
    }

    /** Draws LilyPads first so the plants standing on them are drawn on top. */
    public void render(GraphicsContext gc) {
        for (Plant plant : plants) {
            if (plant.getLayer() == PlantLayer.BASE) {
                plant.render(gc);
            }
        }
        for (Plant plant : plants) {
            if (plant.getLayer() != PlantLayer.BASE) {
                plant.render(gc);
            }
        }
    }

    public List<Plant> getPlants() {
        return Collections.unmodifiableList(plants);
    }

    /** Cells holding at least one plant, grouped by row, for zombie collisions. */
    public Map<Integer, List<Cell>> getOccupiedCellsByLane() {
        Map<Integer, List<Cell>> byLane = new HashMap<>();
        for (int r = 0; r < GameBoard.ROWS; r++) {
            for (int c = 0; c < GameBoard.COLS; c++) {
                if (!cells[r][c].isEmpty()) {
                    byLane.computeIfAbsent(r, key -> new ArrayList<>()).add(cells[r][c]);
                }
            }
        }
        return byLane;
    }
}
