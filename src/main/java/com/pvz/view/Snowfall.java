package com.pvz.view;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Shared snowfall for the Christmas-themed screens. Flakes are positioned from a
 * deterministic hash of their index and the caller's animation clock, so the scene is
 * stable between frames and freezes whenever the game clock stops (e.g. on pause).
 */
public final class Snowfall {
    // ★★ Nhận xét: Utility class kín (private constructor) và dùng hash tất định thay
    // vì random — tuyết rơi mượt, không nhấp nháy giữa các frame, lại tự đứng yên khi
    // pause. Một chi tiết nhỏ mà chất lượng cảm giác rất cao. Tuyệt vời!
    private static final int FLAKES = 80;

    private Snowfall() {
    }

    /**
     * Draws a light snow layer over the whole canvas.
     *
     * @param time animation clock in seconds
     */
    public static void render(GraphicsContext gc, double width, double height, double time) {
        if (gc == null || width <= 0 || height <= 0) {
            return;
        }
        gc.setFill(Color.web("#E6F0FA", 0.55));
        for (int i = 0; i < FLAKES; i++) {
            double speed = 12.0 + (i % 7) * 5.0;
            double x = (i * 137.0 + Math.sin(time * 0.6 + i) * 18.0) % width;
            double y = (i * 89.0 + time * speed) % height;
            if (x < 0) {
                x += width;
            }
            double radius = 1.0 + (i % 3);
            gc.fillOval(x, y, radius, radius);
        }
    }
}
