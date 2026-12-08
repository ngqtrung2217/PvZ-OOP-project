package com.pvz.model.zombie;

import com.pvz.model.board.GameBoard;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * ConeheadZombie wears a traffic cone granting 370 additional armor HP.
 * Damage is absorbed by the armor before affecting base health.
 */
public class ConeheadZombie extends ArmoredZombie {
    public static final double WIDTH = 50.0;
    public static final double HEIGHT = 90.0;
    public static final int MAX_HP = 200;
    public static final int DEFAULT_ARMOR_HP = 370;
    public static final double SPEED = 17.0;
    public static final int ATTACK_DAMAGE = 25;

    public ConeheadZombie(double x, double y, int lane, GameBoard board) {
        this(x, y, lane, board, DEFAULT_ARMOR_HP);
    }

    public ConeheadZombie(double x, double y, int lane, GameBoard board, int armorHp) {
        super(x, y, WIDTH, HEIGHT, MAX_HP, SPEED, ATTACK_DAMAGE, lane, board, armorHp);
        setRenderColor(Color.web("#4A7C59"));
    }

    @Override
    public String getType() {
        return "CONEHEAD";
    }

    @Override
    protected String spriteName() {
        return getArmorHp() > 0 ? "conehead" : "conehead_broken";
    }

    @Override
    public void render(GraphicsContext gc) {
        super.render(gc);
        if (gc == null || usingSprite) {
            return;
        }

        // Render orange cone on head if armor remains
        if (getArmorHp() > 0) {
            double coneBaseY = y;
            double conePeakY = y - 24.0;
            double coneCenterX = x + width / 2.0;

            gc.setFill(Color.ORANGE);
            gc.fillPolygon(
                    new double[]{coneCenterX - 14.0, coneCenterX, coneCenterX + 14.0},
                    new double[]{coneBaseY, conePeakY, coneBaseY},
                    3
            );
            gc.setStroke(Color.DARKORANGE);
            gc.setLineWidth(1.5);
            gc.strokePolygon(
                    new double[]{coneCenterX - 14.0, coneCenterX, coneCenterX + 14.0},
                    new double[]{coneBaseY, conePeakY, coneBaseY},
                    3
            );
        }
    }
}
