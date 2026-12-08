package com.pvz.view;

import com.pvz.model.economy.Sun;
import com.pvz.model.projectile.Projectile;
import com.pvz.state.game.PlayingState;
import com.pvz.system.defense.LawnMower;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Paints one frame of a running game: background, then back to front the tiles, plants,
 * mowers, zombies, projectiles, effects, sun and HUD.
 * <p>
 * Kept out of {@link PlayingState} so the state only runs the fight; it can be changed
 * (or tested with a null canvas) without touching the game rules.
 */
public final class CombatRenderer {
    private final HUDView hud = new HUDView();

    public void render(GraphicsContext gc, PlayingState playing) {
        if (gc == null) {
            return;
        }
        double width = gc.getCanvas().getWidth();
        double height = gc.getCanvas().getHeight();

        // Snowy night behind the lawn
        gc.setFill(Color.web("#0A1828"));
        gc.fillRect(0, 0, width, height);
        Snowfall.render(gc, width, height, playing.getSurvivalTime());

        playing.getGameBoard().render(gc);
        playing.getPlants().render(gc);
        for (LawnMower mower : playing.getMowers()) {
            mower.render(gc);
        }
        playing.getWaveManager().render(gc);
        for (Projectile projectile : playing.getProjectiles()) {
            projectile.render(gc);
        }
        playing.getEffects().render(gc);
        for (Sun sun : playing.getSuns()) {
            sun.render(gc);
        }
        hud.render(gc, playing);
    }
}
