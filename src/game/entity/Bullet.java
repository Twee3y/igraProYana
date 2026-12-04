package game.entity;

import game.Config;
import game.GamePanel;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Пуля. Поддерживает пробивание (перки), рикошет от стен и вражеские самонаводящиеся ракеты.
 */
public class Bullet extends Entity {
    public double vx, vy;
    public int damage;
    public int life;
    public final boolean fromPlayer;
    public final Color color;
    public final double size;
    public boolean pierce;
    public int bounces;
    public boolean hitBoss;
    public final boolean rocket;
    public final int explodeRadius;
    public final double knockback;

    private final Set<Enemy> pierced = Collections.newSetFromMap(new IdentityHashMap<>());

    public Bullet(double x, double y, double vx, double vy, boolean fromPlayer, Color color, int damage) {
        this(x, y, vx, vy, fromPlayer, color, damage, 9, 110, false, 0, 0, 0);
    }

    public Bullet(double x, double y, double vx, double vy, boolean fromPlayer, Color color, int damage,
                  double size, int life, boolean rocket, int explodeRadius, double knockback, int bounces) {
        super(x, y);
        this.vx = vx;
        this.vy = vy;
        this.fromPlayer = fromPlayer;
        this.color = color;
        this.damage = damage;
        this.size = size;
        this.life = life;
        this.rocket = rocket;
        this.explodeRadius = explodeRadius;
        this.knockback = knockback;
        this.bounces = bounces;
    }

    public void markPierced(Enemy e) {
        pierced.add(e);
    }

    /** Флюент-сетчик пробивания (для пуль игрока с перком «Длинные стволы»). */
    public Bullet withPierce(boolean value) {
        this.pierce = value;
        return this;
    }

    public boolean hasPierced(Enemy e) {
        return pierced.contains(e);
    }

    @Override
    public void update(GamePanel game) {
        // Ракеты слегка доводят курс на игрока
        if (rocket && !fromPlayer) {
            Player p = game.getPlayer();
            double want = Math.atan2(p.getY() - y, p.getX() - x);
            double cur = Math.atan2(vy, vx);
            cur += Math.max(-0.035, Math.min(0.035, normAngle(want - cur)));
            double spd = Math.hypot(vx, vy);
            vx = Math.cos(cur) * spd;
            vy = Math.sin(cur) * spd;
            if (game.getTick() % 3 == 0) game.spawnParticles(x, y, 1, new Color(255, 150, 60));
        }

        x += vx;
        y += vy;
        life--;
        if (life <= 0) {
            kill();
            return;
        }

        double minX = Config.ARENA_MARGIN, maxX = Config.WIDTH - Config.ARENA_MARGIN;
        double minY = Config.ARENA_TOP, maxY = Config.HEIGHT - Config.ARENA_MARGIN;
        if (x <= minX || x >= maxX || y <= minY || y >= maxY) {
            if (fromPlayer && bounces > 0) {
                // Рикошет от стен арены (перк «Рикошет»)
                bounces--;
                if (x <= minX) {
                    x = minX + 2;
                    vx = Math.abs(vx);
                } else if (x >= maxX) {
                    x = maxX - 2;
                    vx = -Math.abs(vx);
                }
                if (y <= minY) {
                    y = minY + 2;
                    vy = Math.abs(vy);
                } else if (y >= maxY) {
                    y = maxY - 2;
                    vy = -Math.abs(vy);
                }
                game.spawnParticles(x, y, 4, color);
            } else {
                kill();
            }
        }
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        if (rocket) {
            AffineTransform old = g.getTransform();
            g.translate(x, y);
            g.rotate(Math.atan2(vy, vx));
            g.setColor(new Color(255, 140, 40, 170));
            g.fillRect(-20, -2, 12, 4);
            g.setColor(new Color(235, 235, 240));
            g.fillRoundRect(-10, -4, 24, 8, 4, 4);
            g.setColor(new Color(200, 60, 40));
            g.fillPolygon(new int[]{12, 22, 12}, new int[]{-4, 0, 4}, 3);
            g.setTransform(old);
        } else {
            g.setColor(color);
            g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
        }
    }
}
