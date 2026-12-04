package game.fx;

import java.awt.Color;

public class FloatingText {
    public double x, y;
    public final String text;
    public final Color color;
    public final boolean centered;
    public int life = 70;
    private final double vy = -1.1;

    public FloatingText(double x, double y, String text, Color color) {
        this(x, y, text, color, false);
    }

    /** Баннер по центру экрана (например, выход босса). */
    public FloatingText(double x, double y, String text, Color color, boolean centered) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
        this.centered = centered;
        if (centered) this.life = 140;
    }

    public boolean update() {
        y += vy;
        life--;
        return life <= 0;
    }
}
