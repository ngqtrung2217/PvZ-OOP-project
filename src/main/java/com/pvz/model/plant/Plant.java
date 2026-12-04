package com.pvz.model.plant;

import com.pvz.model.base.Entity;
import com.pvz.system.resource.ResourceManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

import java.util.Locale;

/**
 * Abstract base class for all plants in the game.
 * Extends Entity (TV1) and encapsulates shared stats loaded from plants_spec.json.
 */
public abstract class Plant extends Entity {
    protected final PlantType type;
    protected final int cost;
    protected final double cooldown;
    protected final double attackSpeed;
    protected final int damage;
    protected final PlantLayer layer;

    protected final int row;
    protected final int col;
    /** Advances only while the game updates, so idle motion pauses with the game. */
    protected double animationTime;

    protected Plant(PlantType type, int row, int col,
                    double x, double y, double width, double height,
                    PlantSpec spec) {
        super(x, y, width, height, spec.getHp());
        this.type = type;
        this.row = row;
        this.col = col;
        this.cost = spec.getCost();
        this.cooldown = spec.getCooldown();
        this.attackSpeed = spec.getAttackSpeed();
        this.damage = spec.getDamage();
        this.layer = spec.getLayer();
    }

    public PlantType getType() {
        return type;
    }

    public int getCost() {
        return cost;
    }

    public double getCooldown() {
        return cooldown;
    }

    public double getAttackSpeed() {
        return attackSpeed;
    }

    public int getDamage() {
        return damage;
    }

    public PlantLayer getLayer() {
        return layer;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getMaxHp() {
        return maxHp;
    }

    /** Advances the idle animation clock; called from {@code PlantGrid.update}. */
    public void advanceAnimation(double deltaTime) {
        if (deltaTime > 0.0) {
            animationTime += deltaTime;
        }
    }

    /** Classpath of this plant's sprite; subclasses with damage variants override it. */
    protected String spritePath() {
        return "/assets/sprites/plants/" + type.name().toLowerCase(Locale.ROOT) + ".png";
    }

    /**
     * Draws the sprite over the plant's cell with a small idle sway. Each plant has its
     * own phase so a lawn does not move in lockstep; CherryBomb also pulses.
     *
     * @return true when the sprite exists and was drawn; false tells the caller to use
     *         its geometric fallback
     */
    protected boolean renderSprite(GraphicsContext gc) {
        Image sprite = ResourceManager.getInstance().getImage(spritePath());
        if (sprite == null) {
            return false;
        }
        double phase = row * 0.9 + col * 0.6;
        double bob = Math.sin(animationTime * 2.1 + phase) * idleBob();
        double sway = Math.sin(animationTime * 1.7 + phase) * idleSway();
        if (type == PlantType.CHERRY_BOMB) {
            double pulse = 1.0 + 0.035 * Math.sin(animationTime * 8.0 + phase);
            double scaledW = width * pulse;
            double scaledH = height * pulse;
            gc.drawImage(sprite, x + (width - scaledW) / 2.0 + sway,
                    y + (height - scaledH) / 2.0 + bob, scaledW, scaledH);
        } else {
            gc.drawImage(sprite, x + sway, y + bob, width, height);
        }
        return true;
    }

    protected double idleBob() {
        return type == PlantType.LILY_PAD ? 0.45 : 1.1;
    }

    protected double idleSway() {
        return type == PlantType.WALL_NUT || type == PlantType.LILY_PAD ? 0.25 : 0.7;
    }
}
