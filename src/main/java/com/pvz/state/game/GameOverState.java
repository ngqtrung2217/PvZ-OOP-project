package com.pvz.state.game;

import com.pvz.core.GameManager;
import com.pvz.system.audio.SoundManager;

/**
 * State shown when zombies breach the lawn and enter the player's house.
 */
public class GameOverState extends EndState {

    public GameOverState(RunResult result) {
        this(result, null);
    }

    public GameOverState(RunResult result, GameState practiceReturn) {
        super(result, practiceReturn);
    }

    @Override
    protected void playOutcomeSound() {
        SoundManager.getInstance().playDefeat();
    }

    @Override
    protected String[] hints() {
        return new String[]{
                "[ENTER] Chơi lại",
                practiceReturn != null ? "[ESC] Về editor" : "[ESC] Về menu"
        };
    }

    /** Plays the lost map again on a fresh board with its starting sun. */
    @Override
    protected void advance() {
        if (practiceReturn != null) {
            GameManager.getInstance().startPracticeGame(result.map(), practiceReturn);
        } else {
            GameManager.getInstance().startNewGame(result.map());
        }
    }
}
