package com.pvz.model.zombie.state;

import com.pvz.model.board.GameBoard;
import com.pvz.model.zombie.Zombie;

/**
 * State where a Zombie vaults over an obstacle.
 * Lasts 0.8 seconds, translates the zombie left by GameBoard.CELL_WIDTH (80.0 px),
 * then asks the zombie to finish the vault (spend the pole and return to its normal
 * walking speed) and returns to WalkingState or drowns on a bad landing.
 */
public class VaultingState implements ZombieState {
    public static final double VAULT_DURATION = 0.8;

    private double vaultTimer = 0.0;
    private double startX = 0.0;

    @Override
    public void enter(Zombie zombie) {
        vaultTimer = 0.0;
        startX = zombie.getX();
        zombie.clearTarget();
    }

    @Override
    public void update(Zombie zombie, double deltaTime) {
        vaultTimer += deltaTime;
        if (vaultTimer < VAULT_DURATION) {
            double progress = vaultTimer / VAULT_DURATION;
            zombie.moveTo(startX - progress * GameBoard.CELL_WIDTH);
        } else {
            zombie.moveTo(startX - GameBoard.CELL_WIDTH);
            zombie.finishVault();
            // README 3.3: a non-swimmer is checked at the landing cell too.
            if (zombie.isOnWater() && !zombie.canSwim()) {
                zombie.changeState(new DrowningState());
            } else {
                zombie.changeState(new WalkingState());
            }
        }
    }

    @Override
    public void exit(Zombie zombie) {
        vaultTimer = 0.0;
    }

    @Override
    public String getStateName() {
        return "VAULTING";
    }

    /** A vault plays out; collision checks already skip states that are not moving. */
    @Override
    public boolean canBeInterrupted() {
        return false;
    }

    @Override
    public double animationFps() {
        return 4.0;
    }

    public double getVaultTimer() {
        return vaultTimer;
    }
}
