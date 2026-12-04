package game.entity;

import game.GamePanel;

import java.awt.Graphics2D;

/**
 * Базовый класс всех игровых сущностей: позиция, флаг смерти, update()/render().
 */
public abstract class Entity {
    protected double x, y;
    private boolean dead = false;

    protected Entity(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public abstract void update(GamePanel game);

    public abstract void render(GamePanel game, Graphics2D g);

    public boolean isDead() {
        return dead;
    }

    public void kill() {
        dead = true;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    protected static double normAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }
}
