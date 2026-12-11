package com.pvz.model.base;

/**
 * Abstract class representing alive game entities that possess hit points (HP).
 * Plants and Zombies extend this class.
 */
public abstract class Entity extends GameObject {
    // ★ Nhận xét: takeDamage kẹp HP về 0, còn kill() mang ngữ nghĩa "loại bỏ" tách
    // riêng khỏi sát thương — hai khái niệm rõ ràng, không lẫn lộn. Kế thừa từ
    // GameObject cũng rất tự nhiên: mọi thứ hiển thị được đều có vị trí và hitbox.
    protected int hp;
    protected int maxHp;

    public Entity(double x, double y, double width, double height, int maxHp) {
        super(x, y, width, height);
        this.maxHp = maxHp;
        this.hp = maxHp;
    }

    /**
     * Applies damage to this entity, decreasing HP down to a minimum of 0.
     * @param amount The damage amount to inflict.
     */
    public void takeDamage(int amount) {
        if (amount <= 0) {
            return;
        }
        this.hp = Math.max(0, this.hp - amount);
    }

    /**
     * Drops this entity's HP to zero immediately.
     * <p>
     * Subclasses that track death (a Zombie changing state, for example) override it.
     * Unlike {@link #takeDamage(int)} this bypasses armor and damage reduction, so it is
     * the explicit way to say "remove this entity" (mowers, drowning).
     */
    public void kill() {
        this.hp = 0;
    }

    /**
     * Checks whether the entity is still alive.
     * @return true if hp > 0, false otherwise.
     */
    public boolean isAlive() {
        return this.hp > 0;
    }

    public int getHp() {
        return hp;
    }
}
