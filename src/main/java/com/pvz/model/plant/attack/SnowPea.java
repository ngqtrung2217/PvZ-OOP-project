package com.pvz.model.plant.attack;

import com.pvz.model.plant.PlantSpec;
import com.pvz.model.plant.PlantType;
import com.pvz.model.projectile.Projectile;
import com.pvz.model.projectile.SnowPeaProjectile;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Frost ranged attacker that fires chilling peas (50% slow effect).
 */
public class SnowPea extends ShootingPlant {
    public static final double SLOW_FACTOR = 0.5;

    public SnowPea(int row, int col, double x, double y, double width, double height, PlantSpec spec) {
        super(PlantType.SNOW_PEA, row, col, x, y, width, height, spec);
    }

    public double getSlowFactor() {
        return SLOW_FACTOR;
    }

    @Override
    protected Projectile createProjectile() {
        return new SnowPeaProjectile(getProjectileSpawnX(), getProjectileSpawnY(), getRow(),
                SnowPeaProjectile.DEFAULT_SPEED, getDamage(), getSlowFactor(),
                SnowPeaProjectile.DEFAULT_SLOW_DURATION);
    }

    @Override
    public void render(GraphicsContext gc) {
        if (renderSprite(gc)) {
            return;
        }
        // Stem
        gc.setFill(Color.web("#0277BD"));
        gc.fillRect(x + width * 0.44, y + height * 0.48, width * 0.12, height * 0.36);

        // Ice head
        gc.setFill(Color.web("#4FC3F7"));
        gc.fillOval(x + width * 0.22, y + height * 0.18, width * 0.48, height * 0.38);

        // Ice snout
        gc.setFill(Color.web("#29B6F6"));
        gc.fillOval(x + width * 0.58, y + height * 0.26, width * 0.24, height * 0.20);

        // Eye
        gc.setFill(Color.web("#01579B"));
        gc.fillOval(x + width * 0.48, y + height * 0.27, width * 0.08, height * 0.08);
    }
}
