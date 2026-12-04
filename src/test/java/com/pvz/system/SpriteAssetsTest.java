package com.pvz.system;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.pvz.model.economy.Sun;
import com.pvz.model.projectile.PeaProjectile;
import com.pvz.model.projectile.SnowPeaProjectile;
import com.pvz.model.tile.CraterTile;
import com.pvz.model.tile.GrassTile;
import com.pvz.model.tile.WaterTile;
import com.pvz.system.defense.LawnMower;

/**
 * Guards the sprite sheet the renderers fall back from: every path used by a plant,
 * zombie, projectile, tile or the lawn mower must ship on the classpath.
 */
class SpriteAssetsTest {

    /** Every zombie variant ships a fallback still plus two walking frames. */
    private static final List<String> ZOMBIE_NAMES = List.of(
            "normal",
            "flag",
            "conehead",
            "conehead_broken",
            "buckethead",
            "buckethead_broken",
            "pole_vaulting",
            "pole_vaulting_spent",
            "water"
    );

    private static final List<String> SPRITES = buildSprites();

    private static List<String> buildSprites() {
        List<String> paths = new ArrayList<>(List.of(
                // Plants
                "/assets/sprites/plants/sunflower.png",
                "/assets/sprites/plants/peashooter.png",
                "/assets/sprites/plants/snow_pea.png",
                "/assets/sprites/plants/wall_nut.png",
                "/assets/sprites/plants/wall_nut_cracked.png",
                "/assets/sprites/plants/wall_nut_broken.png",
                "/assets/sprites/plants/cherry_bomb.png",
                "/assets/sprites/plants/lily_pad.png"
        ));
        for (String name : ZOMBIE_NAMES) {
            paths.add("/assets/sprites/zombies/" + name + ".png");
            paths.add("/assets/sprites/zombies/" + name + "_0.png");
            paths.add("/assets/sprites/zombies/" + name + "_1.png");
        }
        // Projectiles, tiles and UI
        paths.add(PeaProjectile.SPRITE_PATH);
        paths.add(SnowPeaProjectile.SPRITE_PATH);
        paths.add(GrassTile.SPRITE_PATH);
        paths.add(WaterTile.SPRITE_PATH);
        paths.add(CraterTile.SPRITE_PATH);
        paths.add(LawnMower.SPRITE_PATH);
        paths.add(Sun.SPRITE_PATH);
        return List.copyOf(paths);
    }

    @Test
    @DisplayName("Every renderer sprite exists on the classpath as a valid PNG")
    void testAllSpritesExist() throws IOException {
        for (String path : SPRITES) {
            URL url = getClass().getResource(path);
            assertNotNull(url, "Sprite should exist on classpath: " + path);
            try (InputStream in = url.openStream()) {
                byte[] bytes = in.readAllBytes();
                assertTrue(bytes.length > 8, "Sprite should not be empty: " + path);
                // PNG signature: 89 50 4E 47 0D 0A 1A 0A
                assertTrue((bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N'
                                && bytes[3] == 'G',
                        "Sprite should be a PNG: " + path);
            }
        }
    }
}
