package com.pvz.model.tile;

/**
 * Creates the concrete {@link Tile} for a {@link TileType}.
 * <p>
 * Centralising the mapping means adding a terrain kind (for example ice) is one new
 * class plus one enum constant and one line here, not a change in every map builder.
 */
public final class TileFactory {

    private TileFactory() {
    }

    public static Tile create(TileType type, int row, int col,
                              double x, double y, double width, double height) {
        if (type == null) {
            throw new IllegalArgumentException("Tile type cannot be null");
        }
        return switch (type) {
            case GRASS -> new GrassTile(row, col, x, y, width, height);
            case WATER -> new WaterTile(row, col, x, y, width, height);
            case CRATER -> new CraterTile(row, col, x, y, width, height);
        };
    }
}
