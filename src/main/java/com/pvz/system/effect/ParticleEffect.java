package com.pvz.system.effect;

import javafx.scene.canvas.GraphicsContext;

/**
 * A short-lived visual effect rendered on the game canvas.
 * <p>
 * The lifetime and fade math live here once; each concrete effect only draws its own
 * shape. Adding an effect means adding a subclass and one line in {@link #create}, not
 * editing a switch over every drawing rule.
 */
public abstract class ParticleEffect {

    public enum EffectType {
        EXPLOSION,
        PEA_SPLAT,
        ICE_SLOW,
        ZOMBIE_DEATH,
        WATER_SPLASH
    }

    private final double x;
    private final double y;
    private final double duration;
    private final double radius;
    private double elapsedTime;

    protected ParticleEffect(double x, double y, double duration, double radius) {
        this.x = x;
        this.y = y;
        this.duration = Math.max(0.01, duration);
        this.radius = Math.max(1.0, radius);
        this.elapsedTime = 0.0;
    }

    /** Builds the effect matching a type, for callers that keep types in data. */
    public static ParticleEffect create(double x, double y, double duration, double radius,
                                        EffectType type) {
        EffectType effective = type != null ? type : EffectType.PEA_SPLAT;
        return switch (effective) {
            case EXPLOSION -> new ExplosionEffect(x, y, duration, radius);
            case PEA_SPLAT -> new PeaSplatEffect(x, y, duration, radius);
            case ICE_SLOW -> new IceSlowEffect(x, y, duration, radius);
            case ZOMBIE_DEATH -> new ZombieDeathEffect(x, y, duration, radius);
            case WATER_SPLASH -> new WaterSplashEffect(x, y, duration, radius);
        };
    }

    /**
     * Advances the effect's lifetime by {@code deltaTime} seconds.
     */
    public void update(double deltaTime) {
        if (deltaTime > 0.0) {
            elapsedTime += deltaTime;
        }
    }

    /**
     * Renders the fading effect. Handles null contexts, finished effects and the shared
     * fade/expand animation, then delegates the shape to {@link #renderBody}.
     */
    public void render(GraphicsContext gc) {
        if (gc == null || isFinished()) {
            return;
        }

        double progress = Math.min(1.0, elapsedTime / duration);
        double alpha = Math.max(0.0, 1.0 - progress);
        double currentRadius = radius * (0.35 + 0.65 * progress);

        gc.save();
        gc.setGlobalAlpha(alpha);
        renderBody(gc, currentRadius);
        gc.restore();
    }

    /** Draws this effect's shape; the caller has set alpha and saved the context. */
    protected abstract void renderBody(GraphicsContext gc, double currentRadius);

    protected void drawBurstDots(GraphicsContext gc, double distance, int count, double dotRadius) {
        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i) / count;
            double dx = x + Math.cos(angle) * distance;
            double dy = y + Math.sin(angle) * distance;
            gc.fillOval(dx - dotRadius, dy - dotRadius, dotRadius * 2.0, dotRadius * 2.0);
        }
    }

    public boolean isFinished() {
        return elapsedTime >= duration;
    }

    public abstract EffectType getType();

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getDuration() {
        return duration;
    }

    public double getElapsedTime() {
        return elapsedTime;
    }

    public double getRadius() {
        return radius;
    }
}
