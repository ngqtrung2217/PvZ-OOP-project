package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Frost ring with ice dots when a SnowPea hits. */
final class IceSlowEffect extends ParticleEffect {

    IceSlowEffect(double x, double y, double duration, double radius) {
        super(x, y, duration, radius);
    }

    @Override
    protected void renderBody(GraphicsContext gc, double currentRadius) {
        gc.setStroke(Color.DEEPSKYBLUE);
        gc.setLineWidth(2.5);
        gc.strokeOval(getX() - currentRadius, getY() - currentRadius,
                currentRadius * 2.0, currentRadius * 2.0);
        gc.setFill(Color.LIGHTCYAN);
        drawBurstDots(gc, currentRadius * 0.85, 6, 3.5);
    }

    @Override
    public EffectType getType() {
        return EffectType.ICE_SLOW;
    }
}
