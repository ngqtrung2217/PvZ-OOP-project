package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Grey puff when a zombie is defeated. */
final class ZombieDeathEffect extends ParticleEffect {

    ZombieDeathEffect(double x, double y, double duration, double radius) {
        super(x, y, duration, radius);
    }

    @Override
    protected void renderBody(GraphicsContext gc, double currentRadius) {
        gc.setFill(Color.SLATEGRAY);
        gc.fillOval(getX() - currentRadius, getY() - currentRadius,
                currentRadius * 2.0, currentRadius * 2.0);
    }

    @Override
    public EffectType getType() {
        return EffectType.ZOMBIE_DEATH;
    }
}
