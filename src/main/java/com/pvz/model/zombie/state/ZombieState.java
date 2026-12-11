package com.pvz.model.zombie.state;

import com.pvz.model.zombie.Zombie;

/**
 * State interface for the Zombie Finite State Machine (FSM).
 * Handles entering, updating per frame, and exiting each state.
 * <p>
 * States also answer capability questions ({@link #isMoving()},
 * {@link #canBeInterrupted()}) so the rest of the game never has to test concrete state
 * classes with {@code instanceof}.
 */
public interface ZombieState {
    // ★ Nhận xét: Các "câu hỏi năng lực" (isMoving, canBeInterrupted, isEatingPose…)
    // nằm ngay trong state, nhờ vậy nơi khác không bao giờ phải instanceof state cụ
    // thể. Đây là cách đóng gói hành vi rất chuẩn mực của State Pattern.
    void enter(Zombie zombie);
    void update(Zombie zombie, double deltaTime);
    void exit(Zombie zombie);
    String getStateName();

    /** True while the state walks or swims and may therefore hit obstacles. */
    default boolean isMoving() {
        return false;
    }

    /** False for states nothing may interrupt, such as dying or drowning. */
    default boolean canBeInterrupted() {
        return true;
    }

    /** True for the death state, so a dying zombie is not sent to it twice. */
    default boolean isDead() {
        return false;
    }

    /** True while the sprite should lean forward, as when eating. */
    default boolean isEatingPose() {
        return false;
    }

    /** Sprite frames per second; 0 for states that hold a still frame. */
    default double animationFps() {
        return 0.0;
    }
}
