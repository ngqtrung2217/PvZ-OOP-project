package com.pvz.state.game;

import com.pvz.core.GameManager;
import com.pvz.io.LevelDataLoader;
import com.pvz.system.audio.SoundManager;
import com.pvz.view.LevelSelectView;

/**
 * State displayed when player defeats all waves and wins the level.
 */
public class VictoryState extends EndState {

    public VictoryState(RunResult result) {
        this(result, null);
    }

    public VictoryState(RunResult result, GameState practiceReturn) {
        super(result, practiceReturn);
    }

    @Override
    protected void playOutcomeSound() {
        SoundManager.getInstance().playVictory();
    }

    @Override
    protected String[] hints() {
        return practiceReturn != null
                ? new String[]{"[ENTER] / [ESC] Về editor"}
                : new String[]{"[ENTER] Chọn màn khác", "[ESC] Về menu"};
    }

    /** Back to the editor after a play-test, otherwise on to the level list. */
    @Override
    protected void advance() {
        GameManager.getInstance().changeState(practiceReturn != null
                ? practiceReturn
                : new LevelSelectView(LevelDataLoader.createDefault()));
    }
}
