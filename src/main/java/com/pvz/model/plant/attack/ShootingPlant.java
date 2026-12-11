package com.pvz.model.plant.attack;

import java.util.function.BooleanSupplier;

import com.pvz.model.plant.Plant;
import com.pvz.model.plant.PlantContext;
import com.pvz.model.plant.PlantSpec;
import com.pvz.model.plant.PlantType;
import com.pvz.model.projectile.Projectile;

/**
 * Shared firing logic for plants that shoot peas across their lane.
 * <p>
 * Subclasses only say what projectile they make ({@link #createProjectile()}); the timer,
 * the "wait for a zombie" priming and the shot counter live here once.
 */
public abstract class ShootingPlant extends Plant {
    // ★★ Nhận xét: Đỉnh của DRY! Toàn bộ logic bắn (timer, chờ zombie, đếm phát) nằm
    // đúng một chỗ; mỗi loại cây chỉ cần nói "tôi bắn ra đạn gì". Template Method +
    // Strategy (BooleanSupplier) phối hợp cực khéo — thêm SnowPea chỉ vài dòng.
    private final double attackSpeed;
    private final int damage;
    private double attackTimer = 0.0;
    private int shotsFired = 0;

    private BooleanSupplier zombieInLaneSupplier = () -> false;
    private PlantContext context;

    protected ShootingPlant(PlantType type, int row, int col,
                            double x, double y, double width, double height, PlantSpec spec) {
        super(type, row, col, x, y, width, height, spec);
        this.attackSpeed = spec.getAttackSpeed();
        this.damage = spec.getDamage();
    }

    public double getAttackSpeed() {
        return attackSpeed;
    }

    public int getDamage() {
        return damage;
    }

    public void setZombieInLaneSupplier(BooleanSupplier zombieInLaneSupplier) {
        this.zombieInLaneSupplier = zombieInLaneSupplier != null ? zombieInLaneSupplier : () -> false;
    }

    public int getShotsFired() {
        return shotsFired;
    }

    /** X coordinate of the pea muzzle for projectile spawning. */
    public double getProjectileSpawnX() {
        return x + width * 0.8;
    }

    /** Y coordinate of the pea muzzle for projectile spawning. */
    public double getProjectileSpawnY() {
        return y + height * 0.35;
    }

    @Override
    public void attach(PlantContext context) {
        this.context = context;
        setZombieInLaneSupplier(context != null ? () -> context.isZombieAhead(this) : null);
    }

    /** The projectile this plant fires; the only thing each shooter has to define. */
    protected abstract Projectile createProjectile();

    @Override
    public void update(double deltaTime) {
        if (!isAlive() || deltaTime <= 0 || attackSpeed <= 0) {
            return;
        }
        if (!zombieInLaneSupplier.getAsBoolean()) {
            // Keep ready to fire immediately once a zombie enters the lane.
            attackTimer = Math.min(attackTimer + deltaTime, attackSpeed);
            return;
        }
        attackTimer += deltaTime;
        while (attackTimer >= attackSpeed) {
            attackTimer -= attackSpeed;
            shotsFired++;
            if (context != null) {
                context.spawnProjectile(createProjectile());
            }
        }
    }
}
