package com.pvz.zombie;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pvz.model.board.GameBoard;
import com.pvz.model.board.PlantGrid;
import com.pvz.model.plant.Plant;
import com.pvz.model.plant.PlantFactory;
import com.pvz.model.plant.PlantType;
import com.pvz.model.tile.WaterTile;
import com.pvz.model.zombie.NormalZombie;
import com.pvz.model.zombie.WaterZombie;
import com.pvz.model.zombie.state.DrowningState;
import com.pvz.model.zombie.state.EatingState;
import com.pvz.model.zombie.state.SwimmingState;
import com.pvz.system.collision.CollisionSystem;

/**
 * README 3.4: a non-swimmer can never eat a plant standing on water, while a swimmer
 * eats the top plant before the LilyPad and returns to SwimmingState afterwards.
 */
class EatingOnWaterTest {

    private GameBoard board;
    private PlantGrid plants;
    private Plant lilyPad;
    private Plant peashooter;

    @BeforeEach
    void setUp() {
        board = new GameBoard();
        board.setTile(0, 3, new WaterTile(0, 3, 460.0, 100.0, 80.0, 100.0));
        plants = new PlantGrid(board);
        PlantFactory factory = new PlantFactory();
        lilyPad = factory.createPlant(PlantType.LILY_PAD, 0, 3, 460.0, 100.0);
        peashooter = factory.createPlant(PlantType.PEASHOOTER, 0, 3, 460.0, 100.0);
        plants.place(lilyPad);
        plants.place(peashooter);
    }

    @Test
    @DisplayName("A non-swimmer drowns instead of eating the plants on a water cell")
    void nonSwimmerCannotEatWaterPlants() {
        NormalZombie zombie = new NormalZombie(530.0, 105.0, 0, board);
        assertTrue(zombie.isOnWater());
        assertFalse(zombie.canSwim());

        new CollisionSystem().checkZombieCellCollisions(
                List.of(zombie), plants.getOccupiedCellsByLane());

        assertInstanceOf(DrowningState.class, zombie.getCurrentState());
        assertNull(zombie.getCurrentTarget());
        assertTrue(peashooter.isAlive());
        assertTrue(lilyPad.isAlive());
    }

    @Test
    @DisplayName("A swimmer eats TOP before LilyPad and returns to SwimmingState")
    void swimmerEatsTopThenBase() {
        WaterZombie zombie = new WaterZombie(530.0, 105.0, 0, board);
        zombie.setAttackDamage(300); // one bite clears each plant layer
        assertTrue(zombie.canSwim());

        new CollisionSystem().checkZombieCellCollisions(
                List.of(zombie), plants.getOccupiedCellsByLane());

        assertInstanceOf(EatingState.class, zombie.getCurrentState());
        assertSame(peashooter, zombie.getCurrentTarget());

        zombie.update(1.0);
        assertFalse(peashooter.isAlive());
        assertSame(lilyPad, zombie.getCurrentTarget());

        zombie.update(1.0);
        assertFalse(lilyPad.isAlive());
        assertNull(zombie.getCurrentTarget());
        assertInstanceOf(SwimmingState.class, zombie.getCurrentState());
    }
}
