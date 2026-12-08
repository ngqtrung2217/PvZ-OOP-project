package com.pvz.model.zombie;

import com.pvz.model.board.GameBoard;

/**
 * Zombie wearing a destructible piece of armour (a cone, a bucket).
 * <p>
 * Damage drains the armour first and only the excess reaches the zombie's HP. The armour
 * belongs here once, so variants only add their sprite and accessory drawing.
 */
public abstract class ArmoredZombie extends Zombie {
    private int armorHp;

    protected ArmoredZombie(double x, double y, double width, double height, int maxHp,
                            double speed, int attackDamage, int lane, GameBoard board,
                            int armorHp) {
        super(x, y, width, height, maxHp, speed, attackDamage, lane, board);
        this.armorHp = Math.max(0, armorHp);
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0) {
            return;
        }
        if (armorHp > 0) {
            if (armorHp >= amount) {
                armorHp -= amount;
                return;
            }
            int excess = amount - armorHp;
            armorHp = 0;
            super.takeDamage(excess);
            return;
        }
        super.takeDamage(amount);
    }

    /** Instant kills (mower, drowning) destroy the armour too. */
    @Override
    public void kill() {
        armorHp = 0;
        super.kill();
    }

    public int getArmorHp() {
        return armorHp;
    }
}
