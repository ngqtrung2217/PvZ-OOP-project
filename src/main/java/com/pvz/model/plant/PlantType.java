package com.pvz.model.plant;

/**
 * Enumeration of all playable plant types.
 * Enum names match keys in plants_spec.json and allowedPlants in map JSON files; the
 * display name keeps UI labels out of view-side switch statements.
 */
public enum PlantType {
    SUNFLOWER("Sunflower"),
    PEASHOOTER("Peashooter"),
    SNOW_PEA("Snow Pea"),
    WALL_NUT("Wall Nut"),
    CHERRY_BOMB("Cherry Bomb"),
    LILY_PAD("Lily Pad");

    private final String displayName;

    PlantType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
