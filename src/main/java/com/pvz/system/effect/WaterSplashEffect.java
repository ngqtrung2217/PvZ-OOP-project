package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Water ring and droplets when a non-swimmer drowns. */
final class WaterSplashEffect extends ParticleEffect {

    WaterSplashEffect(double x, double y, double duration, double radius) {
        super(x, y, duration, radius);
    }

    @Override
    protected void renderBody(GraphicsContext gc, double currentRadius) {
        gc.setStroke(Color.web("#4FC3F7"));
        gc.setLineWidth(3.0);
        gc.strokeOval(getX() - currentRadius, getY() - currentRadius,
                currentRadius * 2.0, currentRadius * 2.0);
        gc.setFill(Color.web("#B3E5FC"));
        drawBurstDots(gc, currentRadius * 0.9, 7, 3.0);
    }

    @Override
    public EffectType getType() {
        return EffectType.WATER_SPLASH;
    }
}
