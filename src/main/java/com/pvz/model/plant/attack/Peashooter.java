package com.pvz.model.plant.attack;

import com.pvz.model.plant.PlantSpec;
import com.pvz.model.plant.PlantType;
import com.pvz.model.projectile.PeaProjectile;
import com.pvz.model.projectile.Projectile;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Basic ranged attacker that fires a pea whenever a zombie is detected in its lane.
 */
public class Peashooter extends ShootingPlant {

    public Peashooter(int row, int col, double x, double y, double width, double height, PlantSpec spec) {
        super(PlantType.PEASHOOTER, row, col, x, y, width, height, spec);
    }

    @Override
    protected Projectile createProjectile() {
        return new PeaProjectile(getProjectileSpawnX(), getProjectileSpawnY(), getRow(),
                PeaProjectile.DEFAULT_SPEED, getDamage());
    }

    @Override
    public void render(GraphicsContext gc) {
        if (renderSprite(gc)) {
            return;
        }
        gc.setFill(Color.web("#2E7D32"));
        gc.fillRect(x + width * 0.44, y + height * 0.48, width * 0.12, height * 0.36);

        // Head
        gc.setFill(Color.web("#7CB342"));
        gc.fillOval(x + width * 0.22, y + height * 0.18, width * 0.48, height * 0.38);

        // Snout
        gc.setFill(Color.web("#558B2F"));
        gc.fillOval(x + width * 0.58, y + height * 0.26, width * 0.24, height * 0.20);

        // Eye
        gc.setFill(Color.BLACK);
        gc.fillOval(x + width * 0.48, y + height * 0.27, width * 0.08, height * 0.08);
    }
}
