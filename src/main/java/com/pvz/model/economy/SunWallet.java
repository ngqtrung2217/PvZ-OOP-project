package com.pvz.model.economy;

/**
 * The sun balance a seed card can be paid from.
 * <p>
 * The deck depends on this small abstraction instead of the global {@code GameManager},
 * so the economy model stays testable and independent of session bookkeeping.
 */
public interface SunWallet {
    int getSun();

    boolean spendSun(int amount);
}
