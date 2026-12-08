package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Green pea splat: a burst of dots. */
final class PeaSplatEffect extends ParticleEffect {

    PeaSplatEffect(double x, double y, double duration, double radius) {
        super(x, y, duration, radius);
    }

    @Override
    protected void renderBody(GraphicsContext gc, double currentRadius) {
        gc.setFill(Color.LIMEGREEN);
        drawBurstDots(gc, currentRadius, 5, 4.0);
    }

    @Override
    public EffectType getType() {
        return EffectType.PEA_SPLAT;
    }
}
