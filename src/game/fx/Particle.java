package game.fx;

import java.awt.Color;

public class Particle {
    public double x, y, vx, vy, size, life, maxLife;
    public final Color color;
    private final double drag;

    public Particle(double x, double y, double vx, double vy, double size, double life, Color color) {
        this(x, y, vx, vy, size, life, color, 0.93);
    }

    public Particle(double x, double y, double vx, double vy, double size, double life, Color color, double drag) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.life = life;
        this.maxLife = life;
        this.color = color;
        this.drag = drag;
    }

    public boolean update() {
        x += vx;
        y += vy;
        vx *= drag;
        vy *= drag;
        life--;
        return life <= 0;
    }
}
