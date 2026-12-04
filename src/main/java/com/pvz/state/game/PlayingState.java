package com.pvz.state.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.pvz.builder.GameMap;
import com.pvz.builder.MapMode;
import com.pvz.builder.PlantIds;
import com.pvz.core.GameManager;
import com.pvz.model.board.GameBoard;
import com.pvz.model.board.PlantGrid;
import com.pvz.model.economy.DeckManager;
import com.pvz.model.economy.Sun;
import com.pvz.model.economy.SunSpawner;
import com.pvz.model.plant.Plant;
import com.pvz.model.plant.PlantFactory;
import com.pvz.model.plant.PlantType;
import com.pvz.model.plant.attack.Peashooter;
import com.pvz.model.plant.attack.SnowPea;
import com.pvz.model.plant.instant.CherryBomb;
import com.pvz.model.plant.producer.Sunflower;
import com.pvz.model.projectile.PeaProjectile;
import com.pvz.model.projectile.Projectile;
import com.pvz.model.projectile.SnowPeaProjectile;
import com.pvz.model.wave.EscalatingRandomSpawnPolicy;
import com.pvz.model.wave.ScriptedSpawnPolicy;
import com.pvz.model.wave.SpawnPolicy;
import com.pvz.model.wave.WaveManager;
import com.pvz.model.zombie.Zombie;
import com.pvz.system.audio.MusicPlayer;
import com.pvz.system.audio.SoundManager;
import com.pvz.system.collision.CollisionSystem;
import com.pvz.system.defense.LawnMower;
import com.pvz.system.defense.ShovelTool;
import com.pvz.system.effect.EffectManager;
import com.pvz.system.event.BombExplosionEvent;
import com.pvz.system.event.CombatEventBus;
import com.pvz.system.event.PlantEatenEvent;
import com.pvz.system.event.SunCollectedEvent;
import com.pvz.system.event.ZombieDeathEvent;
import com.pvz.system.score.RunStats;
import com.pvz.system.score.ScoreCalculator;
import com.pvz.system.score.ScoreTracker;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * State active during active combat / lawn defense gameplay.
 * <p>
 * Runs one frame of the fight in a fixed order: seed cards and sky sun, zombies, plants
 * (which shoot, make sun or explode), projectiles, zombies reaching plants, lawn mowers,
 * then checks how the game ends (README 3.6): a living zombie reaching the house loses; a
 * map with an end is won once its last wave or turn is cleared. An endless map is never
 * won.
 * <p>
 * Kills reach the score only through events: {@link CollisionSystem} publishes
 * {@code ZombieDeathEvent}s and a {@link ScoreTracker} counts them. The tracker, sound and
 * effects listen while this state is active, so nothing is counted during a pause.
 */
public class PlayingState implements GameState {
    /** A living zombie whose left edge passes this x has reached the house. */
    public static final double HOUSE_X = GameBoard.START_X - GameBoard.CELL_WIDTH / 2.0;
    /** Right edge of the lawn, where zombies appear; plants only shoot at what is on it. */
    static final double LAWN_RIGHT = GameBoard.START_X + GameBoard.COLS * GameBoard.CELL_WIDTH;

    // Shovel button, right of the seed bar (which starts at DeckManager.DEFAULT_START_X)
    static final double SHOVEL_X = 700;
    static final double SHOVEL_Y = DeckManager.DEFAULT_START_Y;
    static final double SHOVEL_W = 72;
    static final double SHOVEL_H = DeckManager.DEFAULT_CARD_HEIGHT;

    private final GameMap map;
    /** The editor to go back to after a play-test; null in a normal game. */
    private final GameState practiceReturn;
    private final Random random = new Random();
    private final GameBoard gameBoard;
    private final WaveManager waveManager;
    private final List<LawnMower> mowers = new ArrayList<>();
    private final CollisionSystem collisions;
    private final RunStats stats = new RunStats();
    private final ScoreTracker scoreTracker = new ScoreTracker(stats);
    private final ScoreCalculator scoreCalculator = ScoreCalculator.createDefault();

    private final PlantFactory plantFactory = new PlantFactory();
    private final PlantGrid plants;
    private final DeckManager deck;
    private final ShovelTool shovel = new ShovelTool();
    private final SunSpawner sunSpawner = new SunSpawner(SunSpawner.DEFAULT_SPAWN_INTERVAL, random);
    private final List<Sun> suns = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final EffectManager effects = new EffectManager();
    private boolean finished;

    /**
     * Use {@link GameManager#startNewGame(GameMap)} rather than creating this directly, so
     * the session's sun is set from the same map.
     */
    public PlayingState(GameMap map) {
        this(map, null);
    }

    /**
     * @param practiceReturn screen to return to after an editor play-test, or null for a
     *                       normal game
     */
    public PlayingState(GameMap map, GameState practiceReturn) {
        if (map == null) {
            throw new IllegalArgumentException("Map cannot be null");
        }
        this.map = map;
        this.practiceReturn = practiceReturn;
        this.gameBoard = map.createBoard();
        this.waveManager = new WaveManager(gameBoard, createSpawnPolicy(map, random), random);
        this.collisions = new CollisionSystem(CombatEventBus.getInstance());
        this.plants = new PlantGrid(gameBoard);
        this.deck = new DeckManager(plantTypes(map.getAllowedPlants()), plantFactory);
        for (int lane = 0; lane < GameBoard.ROWS; lane++) {
            mowers.add(new LawnMower(lane, gameBoard));
        }
    }

    /**
     * A campaign level plays its scripted waves; a custom map spawns from spawn_spec.json
     * with ever shorter gaps, for its number of turns or forever.
     */
    private static SpawnPolicy createSpawnPolicy(GameMap map, Random random) {
        if (map.getMode() == MapMode.CAMPAIGN) {
            return new ScriptedSpawnPolicy(map.createWaves());
        }
        return new EscalatingRandomSpawnPolicy(map.getMaxTurns(), random);
    }

    /** The map's plants that the game has; tests may build maps with made-up IDs. */
    private static List<PlantType> plantTypes(List<String> ids) {
        List<PlantType> types = new ArrayList<>();
        for (String id : ids) {
            if (PlantIds.all().contains(id)) {
                types.add(PlantIds.toType(id));
            }
        }
        return types;
    }

    @Override
    public void enter() {
        // Lifecycle only: the session is reset by GameManager.startNewGame().
        // PauseState resumes by re-entering this same instance, so resetting here
        // would silently wipe the player's sun on every pause/resume cycle.
        // Subscribing again on resume is harmless: the bus ignores duplicates.
        MusicPlayer.getInstance().playIfNotCurrent(MusicPlayer.BGM_DAY_THEME);
        CombatEventBus bus = CombatEventBus.getInstance();
        scoreTracker.attach(bus);
        effects.registerListeners(bus);
        SoundManager.getInstance().registerListeners(bus);
    }

    @Override
    public void update(double deltaTime) {
        if (finished) {
            return;
        }
        // Only counted here, so time spent paused never adds up (README rule 6)
        stats.addTime(deltaTime);
        gameBoard.update(deltaTime);
        deck.update(deltaTime);
        suns.addAll(sunSpawner.update(deltaTime));

        waveManager.update(deltaTime);
        List<Zombie> zombies = waveManager.getActiveZombies();

        // Plants act (shoot, make sun, explode) and the dead ones leave the board
        for (Plant gone : plants.update(deltaTime)) {
            if (!(gone instanceof CherryBomb)) {
                CombatEventBus.getInstance().publish(
                        new PlantEatenEvent(gone, gone.getRow(), gone.getCol()));
            }
        }

        updateProjectiles(deltaTime, zombies);
        collisions.checkZombieCellCollisions(zombies, plants.getOccupiedCellsByLane());
        collisions.checkLawnMowerZombieCollisions(mowers, zombies);
        for (LawnMower mower : mowers) {
            mower.update(deltaTime);
        }
        updateSuns(deltaTime);
        effects.update(deltaTime);

        if (zombieReachedHouse()) {
            finish(RunResult.Outcome.LOST);
        } else if (isWon()) {
            finish(RunResult.Outcome.WON);
        }
    }

    private void updateProjectiles(double deltaTime, List<Zombie> zombies) {
        for (Projectile projectile : projectiles) {
            projectile.update(deltaTime);
        }
        collisions.checkProjectileZombieCollisions(projectiles, zombies);
        projectiles.removeIf(Projectile::isReadyToRemove);
    }

    private void updateSuns(double deltaTime) {
        for (Sun sun : suns) {
            sun.update(deltaTime);
        }
        suns.removeIf(sun -> !sun.isActive());
    }

    private boolean zombieReachedHouse() {
        for (Zombie zombie : waveManager.getActiveZombies()) {
            if (zombie.isAlive() && zombie.getX() < HOUSE_X) {
                return true;
            }
        }
        return false;
    }

    /**
     * A campaign is won after its last wave, a custom map after its last turn, each once
     * no zombie is left. The endless spawn policy never reports itself cleared.
     */
    private boolean isWon() {
        return !map.isEndless() && waveManager.isAllWavesCleared();
    }

    private void finish(RunResult.Outcome outcome) {
        finished = true;
        stats.setTurnsCleared(waveManager.getCurrentWaveIndex());
        stats.setMowersLeft(mowersLeft());
        stats.setWon(outcome == RunResult.Outcome.WON);
        RunResult result = new RunResult(map, outcome, stats.getSurvivalSeconds(),
                stats.getTurnsCleared(), isPractice(), stats.getKillCount(),
                stats.getDrownedCount(), stats.getMowersLeft(), currentScore());
        GameState next = outcome == RunResult.Outcome.WON
                ? new VictoryState(result, practiceReturn)
                : new GameOverState(result, practiceReturn);
        GameManager.getInstance().changeState(next);
    }

    // ---- Planting ----

    /**
     * Plants the selected seed card on a cell, paying its sun and starting its cooldown.
     * @return true if the plant went in
     */
    public boolean plant(PlantType type, int row, int col) {
        if (finished || type == null) {
            return false;
        }
        GameManager manager = GameManager.getInstance();
        if (deck.getSelectedPlantType() != type && !deck.selectPlant(type, manager.getSun())) {
            return false;
        }
        if (!plants.canPlace(plantFactory.getSpec(type).getLayer(), row, col)) {
            return false;
        }
        if (deck.consumeSelectedPlant(manager) == null) {
            return false;
        }
        Plant plant = plantFactory.createPlant(type, row, col,
                gameBoard.getCellOriginX(col), gameBoard.getCellOriginY(row));
        connect(plant);
        plants.place(plant);
        return true;
    }

    /**
     * Gives a new plant what it needs from the fight: who to shoot at and where its peas,
     * sun and explosion go.
     */
    private void connect(Plant plant) {
        if (plant instanceof Peashooter shooter) {
            shooter.setZombieInLaneSupplier(() -> zombieAhead(shooter));
            shooter.setOnShoot(p -> {
                SoundManager.getInstance().playShoot();
                projectiles.add(new PeaProjectile(p.getProjectileSpawnX(),
                        p.getProjectileSpawnY(), p.getRow(), PeaProjectile.DEFAULT_SPEED, p.getDamage()));
            });
        } else if (plant instanceof SnowPea shooter) {
            shooter.setZombieInLaneSupplier(() -> zombieAhead(shooter));
            shooter.setOnShoot(p -> {
                SoundManager.getInstance().playShoot();
                projectiles.add(new SnowPeaProjectile(p.getProjectileSpawnX(),
                        p.getProjectileSpawnY(), p.getRow(), SnowPeaProjectile.DEFAULT_SPEED,
                        p.getDamage(), p.getSlowFactor(), SnowPeaProjectile.DEFAULT_SLOW_DURATION));
            });
        } else if (plant instanceof Sunflower sunflower) {
            sunflower.setRandom(random);
            sunflower.setOnSunProduced(suns::add);
        } else if (plant instanceof CherryBomb bomb) {
            bomb.setOnExplode(this::explode);
        }
    }

    /** A living zombie in the plant's row, on the lawn and not behind the plant. */
    private boolean zombieAhead(Plant plant) {
        for (Zombie zombie : waveManager.getActiveZombies()) {
            if (zombie.isAlive() && zombie.getLane() == plant.getRow()
                    && zombie.getX() + zombie.getWidth() > plant.getX()
                    && zombie.getX() <= LAWN_RIGHT) {
                return true;
            }
        }
        return false;
    }

    /** CherryBomb: damages every zombie in the 3x3 around it, swimming ones too (README 3.5). */
    private void explode(CherryBomb bomb) {
        CombatEventBus bus = CombatEventBus.getInstance();
        for (Zombie zombie : waveManager.getActiveZombies()) {
            if (!zombie.isAlive()) {
                continue;
            }
            // Not clamped: a zombie just right of the lawn counts as column COLS
            int col = (int) Math.floor((zombie.getX() + zombie.getWidth() / 2.0 - GameBoard.START_X)
                    / GameBoard.CELL_WIDTH);
            if (bomb.isInExplosionRange(zombie.getLane(), col)) {
                zombie.takeDamage(bomb.getDamage());
                if (!zombie.isAlive()) {
                    bus.publish(new ZombieDeathEvent(zombie, ZombieDeathEvent.DeathCause.KILLED));
                }
            }
        }
        bus.publish(new BombExplosionEvent(bomb.getX() + bomb.getWidth() / 2.0,
                bomb.getY() + bomb.getHeight() / 2.0, GameBoard.CELL_WIDTH * 1.5, bomb.getDamage()));
    }

    /** Picks up the topmost sun under the point. @return true if one was collected */
    public boolean collectSunAt(double x, double y) {
        for (int i = suns.size() - 1; i >= 0; i--) {
            Sun sun = suns.get(i);
            if (sun.contains(x, y)) {
                int amount = sun.collect();
                suns.remove(i);
                GameManager.getInstance().addSun(amount);
                CombatEventBus.getInstance().publish(new SunCollectedEvent(amount, sun.getX(), sun.getY()));
                return true;
            }
        }
        return false;
    }

    // ---- Rendering ----

    @Override
    public void render(GraphicsContext gc) {
        double width = gc.getCanvas().getWidth();
        double height = gc.getCanvas().getHeight();

        // Clear canvas with lawn-surround background
        gc.setFill(Color.web("#1E3A1E"));
        gc.fillRect(0, 0, width, height);

        // Back to front: tiles, plants, mowers, zombies, projectiles, effects, sun, HUD
        gameBoard.render(gc);
        plants.render(gc);
        for (LawnMower mower : mowers) {
            mower.render(gc);
        }
        waveManager.render(gc);
        for (Projectile projectile : projectiles) {
            projectile.render(gc);
        }
        effects.render(gc);
        for (Sun sun : suns) {
            sun.render(gc);
        }
        renderHUD(gc);
    }

    private void renderHUD(GraphicsContext gc) {
        double width = gc.getCanvas().getWidth();
        int sun = GameManager.getInstance().getSun();

        // Sun counter panel
        gc.setFill(Color.web("#795548"));
        gc.fillRoundRect(20, 20, 160, 50, 10, 10);
        gc.setStroke(Color.web("#5D4037"));
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(20, 20, 160, 50, 10, 10);
        gc.setFill(Color.web("#FDD835"));
        gc.fillOval(30, 28, 34, 34);
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        gc.fillText(String.valueOf(sun), 75, 53);

        deck.render(gc, sun);
        renderShovelButton(gc);

        // Map name, progress, time and score under the lawn, clear of the seed bar
        double infoY = GameBoard.START_Y + GameBoard.ROWS * GameBoard.CELL_HEIGHT + 36;
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        gc.fillText(map.getName(), width / 2.0, infoY);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        gc.setFill(Color.web("#D1D5DB"));
        gc.fillText(progressText() + "   ·   " + formatTime(stats.getSurvivalSeconds())
                + "   ·   Điểm: " + currentScore(), width / 2.0, infoY + 24);

        if (waveManager.isHugeWaveApproaching()) {
            gc.setFill(Color.web("#F87171"));
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            gc.fillText("Đợt lớn!", width / 2.0, infoY + 48);
        }

        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        gc.setFill(Color.web("#D1D5DB"));
        gc.fillText(isPractice() ? "[P] Tạm dừng | [ESC] Về editor" : "[P] Tạm dừng | [ESC] Menu",
                width - 20, 40);
        gc.fillText("[1-9] Chọn cây | [S] Xẻng | Chuột phải: bỏ chọn", width - 20, 62);
        if (isPractice()) {
            gc.setFill(Color.web("#FBBF24"));
            gc.fillText("Chơi thử – không lưu kỷ lục", width - 20, 84);
        }
    }

    private void renderShovelButton(GraphicsContext gc) {
        gc.setFill(shovel.isActive() ? Color.web("#A1887F") : Color.web("#D7CCC8"));
        gc.fillRoundRect(SHOVEL_X, SHOVEL_Y, SHOVEL_W, SHOVEL_H, 8, 8);
        gc.setStroke(shovel.isActive() ? Color.web("#FFEB3B") : Color.web("#5D4037"));
        gc.setLineWidth(shovel.isActive() ? 3.0 : 2.0);
        gc.strokeRoundRect(SHOVEL_X, SHOVEL_Y, SHOVEL_W, SHOVEL_H, 8, 8);
        // Blade and handle
        gc.setFill(Color.web("#90A4AE"));
        gc.fillRoundRect(SHOVEL_X + 24, SHOVEL_Y + 34, 24, 26, 6, 6);
        gc.setFill(Color.web("#6D4C41"));
        gc.fillRect(SHOVEL_X + 33, SHOVEL_Y + 10, 6, 26);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.web("#212121"));
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        gc.fillText("Xẻng", SHOVEL_X + SHOVEL_W / 2.0, SHOVEL_Y + SHOVEL_H - 6);
    }

    private String progressText() {
        int done = waveManager.getCurrentWaveIndex();
        if (map.getMode() == MapMode.CAMPAIGN) {
            int total = waveManager.getTotalWaves();
            return "Wave " + Math.min(done + 1, total) + "/" + total;
        }
        if (map.isEndless()) {
            return "Vô hạn · Turn " + (done + 1);
        }
        return "Turn " + Math.min(done + 1, map.getMaxTurns()) + "/" + map.getMaxTurns();
    }

    /** Formats seconds as m:ss. */
    public static String formatTime(double seconds) {
        int total = (int) seconds;
        return String.format("%d:%02d", total / 60, total % 60);
    }

    // ---- Input ----

    /**
     * Left click, in priority order: a sun, the shovel button, a seed card, then the lawn
     * (dig with the shovel or plant the selected card). Right click cancels both.
     */
    @Override
    public void handleMouseClick(MouseEvent event) {
        if (finished) {
            return;
        }
        if (event.getButton() == MouseButton.SECONDARY) {
            cancelTools();
            return;
        }
        double x = event.getX();
        double y = event.getY();
        if (collectSunAt(x, y)) {
            return;
        }
        if (x >= SHOVEL_X && x <= SHOVEL_X + SHOVEL_W && y >= SHOVEL_Y && y <= SHOVEL_Y + SHOVEL_H) {
            toggleShovel();
            return;
        }
        if (deck.handleMouseClick(x, y, GameManager.getInstance().getSun())) {
            shovel.deactivate();
            return;
        }
        int row = gameBoard.getRowAt(y);
        int col = gameBoard.getColAt(x);
        if (row == -1 || col == -1) {
            return;
        }
        if (shovel.isActive()) {
            shovel.useAt(gameBoard, row, col, (r, c) -> plants.removeOuter(r, c) != null);
        } else if (deck.getSelectedPlantType() != null) {
            plant(deck.getSelectedPlantType(), row, col);
        }
    }

    @Override
    public void handleKeyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code == KeyCode.P) {
            GameManager.getInstance().changeState(new PauseState(this));
        } else if (code == KeyCode.ESCAPE) {
            GameManager.getInstance().changeState(isPractice() ? practiceReturn : new MenuState());
        } else if (code == KeyCode.S) {
            toggleShovel();
        } else if (code.compareTo(KeyCode.DIGIT1) >= 0 && code.compareTo(KeyCode.DIGIT9) <= 0) {
            selectCard(code.ordinal() - KeyCode.DIGIT1.ordinal());
        } else if (code.compareTo(KeyCode.NUMPAD1) >= 0 && code.compareTo(KeyCode.NUMPAD9) <= 0) {
            selectCard(code.ordinal() - KeyCode.NUMPAD1.ordinal());
        }
    }

    private void selectCard(int index) {
        List<PlantType> types = deck.getAllowedPlantTypes();
        if (index >= 0 && index < types.size()) {
            shovel.deactivate();
            deck.selectPlant(types.get(index), GameManager.getInstance().getSun());
        }
    }

    private void toggleShovel() {
        shovel.toggle();
        deck.clearSelection();
    }

    private void cancelTools() {
        shovel.deactivate();
        deck.clearSelection();
    }

    @Override
    public void exit() {
        // Stop listening while paused or after the game ends
        CombatEventBus bus = CombatEventBus.getInstance();
        scoreTracker.detach(bus);
        effects.unregisterListeners(bus);
        SoundManager.getInstance().unregisterListeners(bus);
    }

    // ---- Queries ----

    private int mowersLeft() {
        int ready = 0;
        for (LawnMower mower : mowers) {
            if (mower.isReady()) {
                ready++;
            }
        }
        return ready;
    }

    /** Score so far, using the turns cleared up to now. */
    public int currentScore() {
        if (!finished) {
            stats.setTurnsCleared(waveManager.getCurrentWaveIndex());
            stats.setMowersLeft(mowersLeft());
        }
        return scoreCalculator.score(stats, map.getStartingSun(), !map.isEndless());
    }

    public List<LawnMower> getMowers() {
        return List.copyOf(mowers);
    }

    public RunStats getStats() {
        return stats;
    }

    /** True for an editor play-test. */
    public boolean isPractice() {
        return practiceReturn != null;
    }

    public GameBoard getGameBoard() {
        return gameBoard;
    }

    public GameMap getMap() {
        return map;
    }

    public WaveManager getWaveManager() {
        return waveManager;
    }

    public PlantGrid getPlants() {
        return plants;
    }

    public DeckManager getDeck() {
        return deck;
    }

    public List<Projectile> getProjectiles() {
        return List.copyOf(projectiles);
    }

    public List<Sun> getSuns() {
        return List.copyOf(suns);
    }

    public boolean isShovelActive() {
        return shovel.isActive();
    }

    /** Seconds played so far, not counting pauses. */
    public double getSurvivalTime() {
        return stats.getSurvivalSeconds();
    }
}
