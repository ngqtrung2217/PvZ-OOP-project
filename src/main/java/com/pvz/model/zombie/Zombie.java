package com.pvz.model.zombie;

import com.pvz.model.base.Entity;
import com.pvz.model.board.GameBoard;
import com.pvz.model.board.TerrainQuery;
import com.pvz.model.tile.TileType;
import com.pvz.model.zombie.state.DeadState;
import com.pvz.model.zombie.state.DrowningState;
import com.pvz.model.zombie.state.EatingState;
import com.pvz.model.zombie.state.WalkingState;
import com.pvz.model.zombie.state.ZombieState;
import com.pvz.system.resource.ResourceManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

import java.util.Locale;

/**
 * Abstract base class for all Zombie variants.
 * Managed by a Finite State Machine (FSM) via {@link ZombieState}.
 * <p>
 * State objects ask this class to move, acquire targets, finish a vault or die through
 * small behavioural methods instead of setting fields directly. Configuration that only
 * the factory knows (speed, colour, lane, board) is applied through package-private
 * methods, so gameplay code cannot rewrite a zombie's stats mid-fight.
 */
public abstract class Zombie extends Entity {
    // ★ Nhận xét: FSM uỷ quyền rất khéo — state gọi các hành vi nhỏ (moveBy,
    // finishVault, markDrowned) thay vì sửa field trực tiếp, còn setter cấu hình để
    // package-private cho factory/subclass. Tính đóng gói thể hiện rất chắc tay.
    /** Pixel-art zombies draw a 64 px square centred on the 50x90 hitbox. */
    protected static final double SPRITE_SIZE = 64.0;

    private int lane;
    /** Current speed; a vaulting zombie starts faster and drops to {@link #normalSpeed}. */
    private double speed;
    private double normalSpeed;
    private int attackDamage;
    private ZombieState currentState;
    private Entity currentTarget;
    private boolean readyToRemove;
    private GameBoard board;
    private Color renderColor;

    private final double attackInterval = 1.0;
    private double swimSpeed;
    private boolean hasVaulted = false;
    private boolean canSwim = false;
    private boolean drowned = false;
    private TerrainQuery terrainQuery;
    private LayeredTarget currentCellTarget;
    private double slowMultiplier = 1.0;
    private double slowTimer = 0.0;
    /** Set by the last render(): true when the sprite replaced the fallback body shapes. */
    protected boolean usingSprite;
    /** Advances only while the game updates, so animations pause with the game. */
    protected double animationTime;

    public Zombie(double x, double y, double width, double height, int maxHp,
                  double speed, int attackDamage, int lane, GameBoard board) {
        super(x, y, width, height, maxHp);
        this.speed = speed;
        this.normalSpeed = speed;
        this.attackDamage = attackDamage;
        this.swimSpeed = speed;
        this.lane = lane;
        this.board = board;
        this.terrainQuery = board;
        this.readyToRemove = false;
        this.renderColor = Color.DARKGRAY;
        this.currentState = new WalkingState();
        this.currentState.enter(this);
    }

    /** The spec type used for scoring, e.g. "NORMAL" or "BUCKETHEAD". */
    public abstract String getType();

    /**
     * Transitions this zombie to a new state, invoking exit() on the old
     * state and enter() on the new one.
     *
     * @param newState The incoming ZombieState.
     */
    public void changeState(ZombieState newState) {
        if (newState == null) {
            return;
        }
        if (this.currentState != null) {
            this.currentState.exit(this);
        }
        this.currentState = newState;
        this.currentState.enter(this);
    }

    /**
     * Polymorphic hook called when colliding with an obstacle or plant.
     * Default behavior targets the entity and transitions into EatingState.
     * Subclasses (such as PoleVaultingZombie) may override to vault over obstacles.
     *
     * @param target The collided entity.
     * @param isTallObstacle True if obstacle cannot be vaulted over.
     */
    public void onCollideWithTarget(Entity target, boolean isTallObstacle) {
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!stateAllowsInterruption()) {
            return;
        }
        if (isOnWater() && !canSwim()) {
            changeState(new DrowningState());
            return;
        }
        this.currentTarget = target;
        changeState(new EatingState());
    }

    /**
     * Collision hook for 2-layer cells (TOP and BASE plants).
     * Prioritizes TOP layer before falling back to BASE layer.
     *
     * @param cell           The 2-layer cell target.
     * @param isTallObstacle True if the active target cannot be vaulted over.
     */
    public void onCollideWithCell(LayeredTarget cell, boolean isTallObstacle) {
        if (cell == null) {
            return;
        }
        if (!stateAllowsInterruption()) {
            return;
        }
        if (isOnWater() && !canSwim()) {
            changeState(new DrowningState());
            return;
        }
        Entity target = cell.getTopPlant();
        if (target == null || !target.isAlive()) {
            target = cell.getBasePlant();
        }
        if (target != null && target.isAlive()) {
            this.currentCellTarget = cell;
            onCollideWithTarget(target, isTallObstacle);
        }
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        enterDeathStateIfNeeded();
    }

    /** Damage that ignores armor and always kills, used by mowers and drowning. */
    @Override
    public void kill() {
        this.hp = 0;
        enterDeathStateIfNeeded();
    }

    private void enterDeathStateIfNeeded() {
        if (!isAlive() && (currentState == null || !currentState.isDead())) {
            changeState(new DeadState());
        }
    }

    /** Whether a collision or damage may still change this zombie's state. */
    protected boolean stateAllowsInterruption() {
        return currentState == null || currentState.canBeInterrupted();
    }

    @Override
    public void update(double deltaTime) {
        double effectiveDelta = deltaTime;
        if (slowTimer > 0.0 && deltaTime > 0.0) {
            if (deltaTime <= slowTimer) {
                effectiveDelta = deltaTime * slowMultiplier;
                slowTimer -= deltaTime;
            } else {
                effectiveDelta = slowTimer * slowMultiplier + (deltaTime - slowTimer);
                slowTimer = 0.0;
                slowMultiplier = 1.0;
            }
            if (slowTimer <= 0.0) {
                slowTimer = 0.0;
                slowMultiplier = 1.0;
            }
        }
        animationTime += effectiveDelta;
        if (currentState != null) {
            currentState.update(this, effectiveDelta);
        }
    }

    /**
     * Applies a temporary slow effect (e.g. from SnowPeaProjectile) to this zombie.
     *
     * @param multiplier Speed multiplier in (0.0, 1.0], e.g. 0.5 for 50% slow.
     * @param duration   Duration of the slow effect in seconds.
     */
    public void applySlow(double multiplier, double duration) {
        if (duration <= 0.0 || Double.isNaN(multiplier) || Double.isNaN(duration)) {
            return;
        }
        double clampedMultiplier = Math.max(0.1, Math.min(1.0, multiplier));
        if (slowTimer <= 0.0) {
            this.slowMultiplier = clampedMultiplier;
        } else {
            this.slowMultiplier = Math.min(this.slowMultiplier, clampedMultiplier);
        }
        this.slowTimer = Math.max(this.slowTimer, duration);
    }

    public boolean isSlowed() {
        return slowTimer > 0.0 && slowMultiplier < 1.0;
    }

    public double getSlowMultiplier() {
        return isSlowed() ? slowMultiplier : 1.0;
    }

    public double getSlowTimer() {
        return slowTimer;
    }

    /** Sprite file name without extension; subclasses with armour or pole variants override. */
    protected String spriteName() {
        return getType().toLowerCase(Locale.ROOT);
    }

    protected String spritePath() {
        return "/assets/sprites/zombies/" + spriteName() + ".png";
    }

    /** Walking and eating animate at different frame rates; still states do not animate. */
    protected int spriteFrame() {
        if (currentState == null) {
            return 0;
        }
        double framesPerSecond = currentState.animationFps();
        if (framesPerSecond <= 0.0) {
            return 0;
        }
        return ((int) ((animationTime + lane * 0.17) * framesPerSecond)) % 2;
    }

    protected String spriteFramePath() {
        return "/assets/sprites/zombies/" + spriteName() + "_" + spriteFrame() + ".png";
    }

    /**
     * Draws the sprite over this zombie's hitbox. Walking frames bob a little; an eating
     * zombie leans towards its target.
     *
     * @return true when a sprite was drawn; subclasses use {@link #usingSprite} to skip
     *         their geometric accessory
     */
    protected boolean renderSprite(GraphicsContext gc) {
        Image sprite = ResourceManager.getInstance().getImage(spriteFramePath());
        if (sprite == null) {
            sprite = ResourceManager.getInstance().getImage(spritePath());
        }
        usingSprite = sprite != null;
        if (sprite != null) {
            double drawX = x + (width - SPRITE_SIZE) / 2.0;
            double drawY = y + height - SPRITE_SIZE;
            if (currentState != null && currentState.isEatingPose()) {
                drawX -= 1.5 + Math.sin(animationTime * 10.0 + lane) * 1.5;
            } else if (currentState != null && currentState.isMoving()) {
                drawY += Math.sin(animationTime * 8.0 + lane) * 1.0;
            }
            gc.drawImage(sprite, drawX, drawY, SPRITE_SIZE, SPRITE_SIZE);
        }
        return usingSprite;
    }

    /** Top of the visible art inside the hitbox, used to place the health bar. */
    protected double spriteTop() {
        return usingSprite ? height - SPRITE_SIZE : 0.0;
    }

    @Override
    public void render(GraphicsContext gc) {
        if (gc == null) {
            return;
        }

        if (!renderSprite(gc)) {
            // Draw fallback body rectangle
            gc.setFill(renderColor != null ? renderColor : Color.DARKGRAY);
            gc.fillRect(x, y, width, height);

            // Body outline
            gc.setStroke(Color.BLACK);
            gc.setLineWidth(1.0);
            gc.strokeRect(x, y, width, height);
        }

        // Draw health bar above the visible sprite (pixel art leaves empty space above it)
        double barWidth = width;
        double barHeight = 6.0;
        double barX = x;
        double barY = y + spriteTop() - barHeight - 4.0;

        // Health bar background
        gc.setFill(Color.RED);
        gc.fillRect(barX, barY, barWidth, barHeight);

        // Health bar foreground (current HP)
        if (maxHp > 0 && hp > 0) {
            double hpRatio = Math.max(0.0, Math.min(1.0, (double) hp / maxHp));
            gc.setFill(Color.LIMEGREEN);
            gc.fillRect(barX, barY, barWidth * hpRatio, barHeight);
        }

        // Health bar border
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(1.0);
        gc.strokeRect(barX, barY, barWidth, barHeight);
    }

    /**
     * Queries the terrain under the zombie's front edge (its left edge, because zombies
     * walk towards the house). README 3.3: the water check must trigger when the front of
     * the hitbox enters a water tile, before any plant collision.
     */
    public TileType getCurrentTileType() {
        TerrainQuery query = terrainQuery != null ? terrainQuery : board;
        if (query == null) {
            return null;
        }
        return query.getTileType(lane, x);
    }

    /**
     * Checks whether this zombie's front edge is on a WATER tile.
     */
    public boolean isOnWater() {
        return getCurrentTileType() == TileType.WATER;
    }

    // ---- Movement and state changes, used by the FSM ----

    /** Moves the zombie by a horizontal delta. */
    public void moveBy(double deltaX) {
        this.x += deltaX;
    }

    /** Places the zombie at an absolute x, for tests and setup. */
    public void moveTo(double x) {
        this.x = x;
    }

    /** Vault finished: the boost is spent and speed returns to its normal value. */
    public void finishVault() {
        this.hasVaulted = true;
        this.speed = normalSpeed;
    }

    public void setTarget(Entity target) {
        this.currentTarget = target;
    }

    public void clearTarget() {
        this.currentTarget = null;
    }

    public void setCellTarget(LayeredTarget cell) {
        this.currentCellTarget = cell;
    }

    public void clearCellTarget() {
        this.currentCellTarget = null;
    }

    public void markDrowned() {
        this.drowned = true;
    }

    public void markReadyToRemove() {
        this.readyToRemove = true;
    }

    // ---- Configuration package-private to the zombie package (factory and subclasses) ----

    void setLane(int lane) {
        this.lane = lane;
    }

    void setSpeed(double speed) {
        this.speed = speed;
    }

    /** Speed this variant walks at once its initial boost is spent. */
    void setNormalSpeed(double normalSpeed) {
        this.normalSpeed = normalSpeed;
    }

    /** Gameplay configuration; also used by tests to make one bite clear a layer. */
    public void setAttackDamage(int attackDamage) {
        this.attackDamage = attackDamage;
    }

    void setSwimSpeed(double swimSpeed) {
        this.swimSpeed = swimSpeed;
    }

    void setCanSwim(boolean canSwim) {
        this.canSwim = canSwim;
    }

    void setRenderColor(Color renderColor) {
        this.renderColor = renderColor;
    }

    void setBoard(GameBoard board) {
        this.board = board;
        if (board != null) {
            this.terrainQuery = board;
        }
    }

    // ---- Getters ----

    public int getLane() {
        return lane;
    }

    public double getSpeed() {
        return speed;
    }

    public int getAttackDamage() {
        return attackDamage;
    }

    public ZombieState getCurrentState() {
        return currentState;
    }

    public Entity getCurrentTarget() {
        return currentTarget;
    }

    public boolean isReadyToRemove() {
        return readyToRemove;
    }

    /** Test seam: lets a zombie read terrain from a fake instead of a whole board. */
    public void setTerrainQuery(TerrainQuery terrainQuery) {
        this.terrainQuery = terrainQuery;
    }

    public LayeredTarget getCurrentCellTarget() {
        return currentCellTarget;
    }

    public boolean canSwim() {
        return canSwim;
    }

    public boolean isDrowned() {
        return drowned;
    }

    public double getAttackInterval() {
        return attackInterval;
    }

    public double getSwimSpeed() {
        return swimSpeed;
    }

    public boolean hasVaulted() {
        return hasVaulted;
    }
}
