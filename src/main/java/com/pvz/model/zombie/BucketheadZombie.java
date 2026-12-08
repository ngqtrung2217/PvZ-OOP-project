package com.pvz.model.zombie;

import com.pvz.model.board.GameBoard;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * BucketheadZombie wears a sturdy metal bucket providing 1100 armor HP.
 * Extremely durable frontline zombie.
 */
public class BucketheadZombie extends ArmoredZombie {
    public static final double WIDTH = 50.0;
    public static final double HEIGHT = 90.0;
    public static final int MAX_HP = 200;
    public static final int DEFAULT_ARMOR_HP = 1100;
    public static final double SPEED = 17.0;
    public static final int ATTACK_DAMAGE = 25;

    public BucketheadZombie(double x, double y, int lane, GameBoard board) {
        this(x, y, lane, board, DEFAULT_ARMOR_HP);
    }

    public BucketheadZombie(double x, double y, int lane, GameBoard board, int armorHp) {
        super(x, y, WIDTH, HEIGHT, MAX_HP, SPEED, ATTACK_DAMAGE, lane, board, armorHp);
        setRenderColor(Color.web("#4A7C59"));
    }

    @Override
    public String getType() {
        return "BUCKETHEAD";
    }

    @Override
    protected String spriteName() {
        return getArmorHp() > 0 ? "buckethead" : "buckethead_broken";
    }

    @Override
    public void render(GraphicsContext gc) {
        super.render(gc);
        if (gc == null || usingSprite) {
            return;
        }

        // Render silver metal bucket on head if armor remains
        if (getArmorHp() > 0) {
            double bucketWidth = 28.0;
            double bucketHeight = 22.0;
            double bucketX = x + (width - bucketWidth) / 2.0;
            double bucketY = y - 18.0;

            gc.setFill(Color.SILVER);
            gc.fillRect(bucketX, bucketY, bucketWidth, bucketHeight);
            gc.setStroke(Color.DARKGRAY);
            gc.setLineWidth(1.5);
            gc.strokeRect(bucketX, bucketY, bucketWidth, bucketHeight);

            // Bucket handle / rim accent
            gc.setStroke(Color.GRAY);
            gc.strokeLine(bucketX - 2.0, bucketY + bucketHeight, bucketX + bucketWidth + 2.0, bucketY + bucketHeight);
        }
    }
}
