package com.pvz.model.board;

import com.pvz.model.plant.Plant;
import com.pvz.model.plant.PlantLayer;
import com.pvz.model.zombie.LayeredTarget;

/**
 * The plants on one board cell, in two layers (README 3.4): {@code basePlant} is a
 * LilyPad on water, {@code topPlant} is any other plant. Zombies eat the top plant first,
 * then the base, through {@link LayeredTarget}.
 */
public final class Cell implements LayeredTarget {
    // ★ Nhận xét: Mô hình 2 lớp LilyPad/top plant rõ ràng qua LayeredTarget;
    // getOuterPlant() diễn đạt đúng thứ tự zombie ăn. Thiết kế sát nghiệp vụ.
    private final int row;
    private final int col;
    private Plant basePlant;
    private Plant topPlant;

    public Cell(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    @Override
    public Plant getTopPlant() {
        return topPlant;
    }

    @Override
    public Plant getBasePlant() {
        return basePlant;
    }

    /** @return the plant zombies reach first: the top plant, else the base, else null. */
    public Plant getOuterPlant() {
        return topPlant != null ? topPlant : basePlant;
    }

    public boolean isEmpty() {
        return topPlant == null && basePlant == null;
    }

    /** Puts a plant in the layer it belongs to, replacing nothing: the slot must be free. */
    void put(Plant plant) {
        if (plant.getLayer() == PlantLayer.BASE) {
            basePlant = plant;
        } else {
            topPlant = plant;
        }
    }

    /** Removes a plant if it is in this cell. */
    void remove(Plant plant) {
        if (topPlant == plant) {
            topPlant = null;
        }
        if (basePlant == plant) {
            basePlant = null;
        }
    }
}
