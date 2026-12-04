package com.pvz.zombie;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pvz.model.board.GameBoard;
import com.pvz.model.tile.WaterTile;
import com.pvz.model.zombie.NormalZombie;
import com.pvz.model.zombie.WaterZombie;
import com.pvz.model.zombie.state.DrowningState;
import com.pvz.model.zombie.state.SwimmingState;

/**
 * README 3.3: the water check uses the front edge of the hitbox. With a water cell at
 * x = 460..540 and a 50 px zombie at x = 530, the front edge is in water while the centre
 * is still on the next grass cell.
 */
class SwimDecisionTest {

    private GameBoard board;

    @BeforeEach
    void setUp() {
        board = new GameBoard();
        board.setTile(0, 3, new WaterTile(0, 3, 460.0, 100.0, 80.0, 100.0));
    }

    @Test
    @DisplayName("A non-swimmer drowns as soon as its front edge enters water")
    void nonSwimmerDrownsAtTheFrontEdge() {
        NormalZombie zombie = new NormalZombie(530.0, 105.0, 0, board);

        assertFalse(zombie.canSwim());
        assertTrue(zombie.isOnWater(), "front edge x=530 is inside the water cell");

        zombie.update(0.01);
        assertInstanceOf(DrowningState.class, zombie.getCurrentState());
    }

    @Test
    @DisplayName("A swimmer enters SwimmingState at the same front-edge position")
    void swimmerSwimsAtTheFrontEdge() {
        WaterZombie zombie = new WaterZombie(530.0, 105.0, 0, board);

        assertTrue(zombie.canSwim());
        assertTrue(zombie.isOnWater());

        zombie.update(0.01);
        assertInstanceOf(SwimmingState.class, zombie.getCurrentState());
    }
}
