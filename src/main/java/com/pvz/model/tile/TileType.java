package com.pvz.model.tile;

/**
 * Terrain of one board cell, together with the sprite that represents it.
 * Keeping the path on the type means the editor and the board draw the same file without
 * either owning a switch over tile kinds.
 */
public enum TileType {
    GRASS(GrassTile.SPRITE_PATH),
    WATER(WaterTile.SPRITE_PATH),
    CRATER(CraterTile.SPRITE_PATH);

    private final String spritePath;

    TileType(String spritePath) {
        this.spritePath = spritePath;
    }

    public String getSpritePath() {
        return spritePath;
    }
}
