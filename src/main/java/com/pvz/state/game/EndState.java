package com.pvz.state.game;

import com.pvz.core.GameManager;
import com.pvz.system.audio.MusicPlayer;
import com.pvz.view.ResultView;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;

/**
 * Shared behaviour of the two end screens (victory and game over).
 * <p>
 * Both show the same stat panel and record table, save the record once on enter, and
 * leave with ESC. Subclasses only say which sound to play, what the hint lines are, and
 * what ENTER/click does.
 */
public abstract class EndState implements GameState {
    // ★ Nhận xét: Gom phần chung của Victory/GameOver vào abstract class, subclass chỉ
    // override 3 hook nhỏ — Template Method đúng nghĩa, không lặp một dòng nào.
    protected final RunResult result;
    /** The editor to go back to after a play-test; null in a normal game. */
    protected final GameState practiceReturn;
    private final ResultView view = new ResultView();
    /** Filled once on enter(); the record is saved only then. */
    private RecordSubmission records;

    protected EndState(RunResult result, GameState practiceReturn) {
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }
        this.result = result;
        this.practiceReturn = practiceReturn;
    }

    /** Sound played when the screen appears. */
    protected abstract void playOutcomeSound();

    /** Hint lines shown under the stats. */
    protected abstract String[] hints();

    /** What ENTER, SPACE or a click does. */
    protected abstract void advance();

    @Override
    public void enter() {
        MusicPlayer.getInstance().playIfNotCurrent(MusicPlayer.BGM_MENU);
        playOutcomeSound();
        if (records == null) {
            records = RecordSubmission.submit(result,
                    GameManager.getInstance().getRecordRepository());
        }
    }

    @Override
    public void update(double deltaTime) {
        // End screens are static.
    }

    @Override
    public void render(GraphicsContext gc) {
        view.render(gc, result, records, hints());
    }

    @Override
    public void handleMouseClick(MouseEvent event) {
        advance();
    }

    @Override
    public void handleKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
            advance();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            GameManager.getInstance().changeState(
                    practiceReturn != null ? practiceReturn : new MenuState());
        }
    }

    @Override
    public void exit() {
        // Nothing to clean up.
    }

    public RunResult getResult() {
        return result;
    }

    /** Rank and top table, or null before the state has been entered. */
    public RecordSubmission getRecords() {
        return records;
    }
}
