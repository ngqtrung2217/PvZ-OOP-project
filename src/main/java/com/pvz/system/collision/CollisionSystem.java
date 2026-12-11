package com.pvz.system.collision;

import com.pvz.model.base.Entity;
import com.pvz.model.projectile.Projectile;
import com.pvz.model.zombie.LayeredTarget;
import com.pvz.model.zombie.Zombie;
import com.pvz.model.zombie.state.ZombieState;
import com.pvz.system.defense.LawnMower;
import com.pvz.system.event.BulletHitEvent;
import com.pvz.system.event.CombatEventBus;
import com.pvz.system.event.ZombieDeathEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lane-based AABB collision detection and combat resolution system.
 * <p>
 * Scans only entities sharing the same lane to maintain performance even during
 * high-density endless waves. Publishes combat events through {@link CombatEventBus}.
 */
public class CollisionSystem {

    // ★ Nhận xét: Gom zombie theo lane (computeIfAbsent) trước khi quét — tối ưu đơn
    // giản mà hiệu quả, tránh O(n*m) khi màn vô hạn đông zombie.
    private final CombatEventBus eventBus;

    public CollisionSystem() {
        this(CombatEventBus.getInstance());
    }

    public CollisionSystem(CombatEventBus eventBus) {
        this.eventBus = eventBus != null ? eventBus : CombatEventBus.getInstance();
    }

    /**
     * Checks projectile-to-zombie collisions restricted to matching lanes.
     * On impact, applies projectile effects, deactivates the projectile, publishes
     * {@link BulletHitEvent}, and publishes {@link ZombieDeathEvent} (KILLED) once
     * if the zombie dies from the hit.
     */
    public void checkProjectileZombieCollisions(List<Projectile> projectiles, List<Zombie> zombies) {
        if (projectiles == null || projectiles.isEmpty() || zombies == null || zombies.isEmpty()) {
            return;
        }

        Map<Integer, List<Zombie>> livingZombiesByLane = groupLivingZombiesByLane(zombies);
        if (livingZombiesByLane.isEmpty()) {
            return;
        }

        List<Projectile> projectileSnapshot = new ArrayList<>(projectiles);
        for (Projectile projectile : projectileSnapshot) {
            if (projectile == null || !projectile.isActive()) {
                continue;
            }

            List<Zombie> laneZombies = livingZombiesByLane.get(projectile.getLane());
            if (laneZombies == null || laneZombies.isEmpty()) {
                continue;
            }

            for (Zombie zombie : laneZombies) {
                if (zombie == null || !zombie.isAlive()) {
                    continue;
                }
                if (Hitbox.intersects(projectile, zombie)) {
                    boolean wasAlive = zombie.isAlive();
                    projectile.onHit(zombie);
                    projectile.deactivate();

                    eventBus.publish(new BulletHitEvent(
                            projectile,
                            zombie,
                            projectile.getDamage(),
                            projectile.hasSlowEffect(),
                            projectile.getX(),
                            projectile.getY()
                    ));

                    if (wasAlive && !zombie.isAlive()) {
                        eventBus.publish(new ZombieDeathEvent(zombie, ZombieDeathEvent.DeathCause.KILLED));
                    }
                    break;
                }
            }
        }
    }

    /**
     * Checks moving zombies against 2-layer plant cells in their lane. A zombie touching
     * the cell's outer plant (top, else base) is handed the whole cell through
     * {@link Zombie#onCollideWithCell}, so it eats the top plant before the LilyPad.
     */
    public void checkZombieCellCollisions(
            List<Zombie> zombies,
            Map<Integer, ? extends List<? extends LayeredTarget>> cellsByLane) {
        if (zombies == null || zombies.isEmpty() || cellsByLane == null || cellsByLane.isEmpty()) {
            return;
        }
        for (Zombie zombie : new ArrayList<>(zombies)) {
            if (!isMovingZombie(zombie)) {
                continue;
            }
            List<? extends LayeredTarget> laneCells = cellsByLane.get(zombie.getLane());
            if (laneCells == null) {
                continue;
            }
            for (LayeredTarget cell : laneCells) {
                Entity outer = outerLivingPlant(cell);
                if (outer != null && Hitbox.intersects(zombie, outer)) {
                    zombie.onCollideWithCell(cell, false);
                    break;
                }
            }
        }
    }

    private static Entity outerLivingPlant(LayeredTarget cell) {
        if (cell == null) {
            return null;
        }
        Entity top = cell.getTopPlant();
        if (top != null && top.isAlive()) {
            return top;
        }
        Entity base = cell.getBasePlant();
        return base != null && base.isAlive() ? base : null;
    }

    /**
     * Checks collisions between moving zombies and targets within a single lane.
     */
    public void checkZombieEntityCollisionsInLane(
            List<Zombie> zombies,
            List<? extends Entity> targets,
            int lane,
            boolean isTallObstacle) {
        if (zombies == null || zombies.isEmpty() || targets == null || targets.isEmpty()) {
            return;
        }
        for (Zombie zombie : new ArrayList<>(zombies)) {
            if (!isMovingZombie(zombie) || zombie.getLane() != lane) {
                continue;
            }
            for (Entity target : targets) {
                if (target == null || !target.isAlive()) {
                    continue;
                }
                if (Hitbox.intersects(zombie, target)) {
                    zombie.onCollideWithTarget(target, isTallObstacle);
                    break;
                }
            }
        }
    }

    /**
     * Checks collisions between {@link LawnMower}s and {@link Zombie}s sharing the same lane.
     * <p>
     * When a living zombie intersects a {@code READY} mower, the mower activates immediately.
     * Any living zombie intersecting an {@code ACTIVE} mower is instantly eliminated with
     * {@link Zombie#kill()} (which bypasses armor) and triggers a single
     * {@link ZombieDeathEvent} with {@link ZombieDeathEvent.DeathCause#MOWED}.
     */
    public void checkLawnMowerZombieCollisions(List<LawnMower> mowers, List<Zombie> zombies) {
        if (mowers == null || mowers.isEmpty() || zombies == null || zombies.isEmpty()) {
            return;
        }

        Map<Integer, List<Zombie>> livingZombiesByLane = groupLivingZombiesByLane(zombies);
        if (livingZombiesByLane.isEmpty()) {
            return;
        }

        List<LawnMower> mowerSnapshot = new ArrayList<>(mowers);
        for (LawnMower mower : mowerSnapshot) {
            if (mower == null || mower.isUsed()) {
                continue;
            }

            List<Zombie> laneZombies = livingZombiesByLane.get(mower.getLane());
            if (laneZombies == null || laneZombies.isEmpty()) {
                continue;
            }

            for (Zombie zombie : laneZombies) {
                if (zombie == null || !zombie.isAlive()) {
                    continue;
                }
                if (Hitbox.intersects(mower, zombie)) {
                    if (mower.isReady()) {
                        mower.activate();
                    }
                    if (mower.isActive()) {
                        boolean wasAlive = zombie.isAlive();
                        zombie.kill();
                        if (wasAlive && !zombie.isAlive()) {
                            eventBus.publish(new ZombieDeathEvent(zombie, ZombieDeathEvent.DeathCause.MOWED));
                        }
                    }
                }
            }
        }
    }

    private Map<Integer, List<Zombie>> groupLivingZombiesByLane(List<Zombie> zombies) {
        Map<Integer, List<Zombie>> byLane = new HashMap<>();
        for (Zombie zombie : zombies) {
            if (zombie != null && zombie.isAlive()) {
                byLane.computeIfAbsent(zombie.getLane(), key -> new ArrayList<>()).add(zombie);
            }
        }
        return byLane;
    }

    private boolean isMovingZombie(Zombie zombie) {
        if (zombie == null || !zombie.isAlive()) {
            return false;
        }
        ZombieState state = zombie.getCurrentState();
        return state != null && state.isMoving();
    }
}
