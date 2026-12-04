package com.pvz.model.tile;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Normal lawn tile suitable for planting ground plants.
 */
public class GrassTile extends Tile {
    public static final String SPRITE_PATH = "/assets/sprites/tiles/lawn_tile.png";

    public GrassTile(int row, int col, double x, double y, double width, double height) {
        super(row, col, x, y, width, height, TileType.GRASS, true);
    }

    @Override
    public void update(double deltaTime) {
        // Static tile logic
    }

    @Override
    public void render(GraphicsContext gc) {
        boolean isEven = (row + col) % 2 == 0;
        if (renderSprite(gc, SPRITE_PATH)) {
            // Keep the checkerboard readable over the shared tile texture
            if (!isEven) {
                gc.setFill(Color.rgb(0, 0, 0, 0.07));
                gc.fillRect(x, y, width, height);
            }
            return;
        }

        // Alternating green checkerboard pattern
        gc.setFill(isEven ? Color.web("#4CAF50") : Color.web("#43A047"));
        gc.fillRect(x, y, width, height);

        // Subtle grid border
        gc.setStroke(Color.web("#388E3C"));
        gc.setLineWidth(1.0);
        gc.strokeRect(x, y, width, height);
    }
}
