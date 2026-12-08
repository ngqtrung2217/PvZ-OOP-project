package com.pvz.model.plant;

import java.util.Random;

import com.pvz.model.economy.Sun;
import com.pvz.model.plant.instant.CherryBomb;
import com.pvz.model.projectile.Projectile;

/**
 * The part of a running fight a planted plant may interact with.
 * <p>
 * A plant receives this through {@link Plant#attach(PlantContext)} and asks for what it
 * needs (targets, projectiles, sun, explosions). The playing state implements it, so
 * adding a new plant never means editing the state with an {@code instanceof} chain.
 */
public interface PlantContext {

    /** Whether a living zombie is in the plant's row, ahead of it. */
    boolean isZombieAhead(Plant plant);

    /** Adds a projectile fired by the plant to the fight. */
    void spawnProjectile(Projectile projectile);

    /** Adds a sun produced by the plant to the fight. */
    void spawnSun(Sun sun);

    /** Resolves a CherryBomb detonation: damages zombies, publishes the event. */
    void explode(CherryBomb bomb);

    /** The fight's random stream, so plants jitter with the same seeded sequence. */
    Random random();
}
