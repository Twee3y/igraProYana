package game.fx;

import java.awt.Color;

public class Shockwave {
    public final double x, y, maxRadius;
    public double radius = 8;
    public final Color color;

    public Shockwave(double x, double y, double maxRadius, Color color) {
        this.x = x;
        this.y = y;
        this.maxRadius = maxRadius;
        this.color = color;
    }

    public boolean update() {
        radius += (maxRadius - radius) * 0.16 + 3;
        return radius >= maxRadius - 4;
    }
}
