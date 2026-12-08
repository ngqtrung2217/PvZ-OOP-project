package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Orange fireball with a gold core. */
final class ExplosionEffect extends ParticleEffect {

    ExplosionEffect(double x, double y, double duration, double radius) {
        super(x, y, duration, radius);
    }

    @Override
    protected void renderBody(GraphicsContext gc, double currentRadius) {
        gc.setFill(Color.ORANGERED);
        gc.fillOval(getX() - currentRadius, getY() - currentRadius,
                currentRadius * 2.0, currentRadius * 2.0);
        double innerRadius = currentRadius * 0.6;
        gc.setFill(Color.GOLD);
        gc.fillOval(getX() - innerRadius, getY() - innerRadius,
                innerRadius * 2.0, innerRadius * 2.0);
    }

    @Override
    public EffectType getType() {
        return EffectType.EXPLOSION;
    }
}
