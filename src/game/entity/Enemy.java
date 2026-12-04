package game.entity;

import game.Config;
import game.GamePanel;
import game.fx.TireTrack;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/**
 * Базовый класс машины с гусем: движение, отскоки от стен/колонн, дым при повреждении, HP-бар.
 */
public abstract class Enemy extends Entity {
    protected double vx, vy, angle;
    protected final Color color;
    protected final int maxHp;
    protected int hp;
    protected final double radius;
    protected int stun;
    protected int trackTimer;
    protected int shootTimer;
    protected int burstRemaining, burstTimer;
    protected final boolean elite;

    protected Enemy(double x, double y, double vx, double vy, Color color, int hp, double radius, int shootTimer, boolean elite) {
        super(x, y);
        this.vx = vx;
        this.vy = vy;
        this.angle = Math.atan2(vy, vx);
        this.color = color;
        this.hp = hp;
        this.maxHp = hp;
        this.radius = radius;
        this.shootTimer = shootTimer;
        this.elite = elite;
    }

    /** Общая физика: оглушение, движение, отскоки, следы шин, дым. */
    public void baseUpdate(GamePanel game) {
        if (stun > 0) {
            stun--;
            return;
        }
        steer(game);
        x += vx;
        y += vy;
        bounceWalls();
        bounceColumns(game);
        angle = Math.atan2(vy, vx);

        trackTimer++;
        if (trackTimer % 4 == 0) {
            Color trackColor = (this instanceof MotoGoose) ? new Color(60, 65, 85, 110) : new Color(35, 42, 60, 95);
            game.addTrack(new TireTrack(x - vx, y - vy, x, y, trackColor));
        }
        emitDamageFx(game);
    }

    /** Хук для subclasses: доворот на игрока и т.п. */
    protected void steer(GamePanel game) {
    }

    private void bounceWalls() {
        double minX = Config.ARENA_MARGIN + radius;
        double maxX = Config.WIDTH - Config.ARENA_MARGIN - radius;
        double minY = Config.ARENA_TOP + radius;
        double maxY = Config.HEIGHT - Config.ARENA_MARGIN - radius;
        boolean hit = false;
        if (x <= minX) {
            x = minX + 2;
            vx = Math.abs(vx);
            hit = true;
        } else if (x >= maxX) {
            x = maxX - 2;
            vx = -Math.abs(vx);
            hit = true;
        }
        if (y <= minY) {
            y = minY + 2;
            vy = Math.abs(vy);
            hit = true;
        } else if (y >= maxY) {
            y = maxY - 2;
            vy = -Math.abs(vy);
            hit = true;
        }
        if (hit) {
            double toCenter = Math.atan2(Config.HEIGHT / 2.0 - y, Config.WIDTH / 2.0 - x);
            double jitter = (Math.random() - 0.5) * 0.7;
            double spd = Math.hypot(vx, vy);
            vx = Math.cos(toCenter + jitter) * spd;
            vy = Math.sin(toCenter + jitter) * spd;
        }
    }

    private void bounceColumns(GamePanel game) {
        for (Column c : game.getColumns()) {
            if (c.isDead()) continue;
            double dx = x - c.getX(), dy = y - c.getY();
            double d = Math.hypot(dx, dy);
            double min = c.radius + radius;
            if (d < min && d > 0.001) {
                double nx = dx / d, ny = dy / d;
                x = c.getX() + nx * min;
                y = c.getY() + ny * min;
                double dot = vx * nx + vy * ny;
                vx -= 2 * dot * nx;
                vy -= 2 * dot * ny;
            }
        }
    }

    /** Дым и искры из повреждённой машины (<50% HP). */
    private void emitDamageFx(GamePanel game) {
        if (hp >= maxHp / 2 || game.getTick() % 5 != 0) return;
        game.addSmoke(x, y - radius * 0.4);
        if (game.getRnd().nextDouble() < 0.35) {
            game.spawnParticles(x, y - radius * 0.3, 1, new Color(255, 200, 80));
        }
    }

    public double getRadius() {
        return radius;
    }

    public Color getColor() {
        return color;
    }

    public boolean isStunned() {
        return stun > 0;
    }

    /** Отбрасывание + кратковременное оглушение (от «Двойного залпа»). */
    public void knock(double kx, double ky, int stunTicks) {
        if (stun > 0) return;
        vx += kx;
        vy += ky;
        stun = Math.max(stun, stunTicks);
    }

    /** Небольшой толчок вперёд по текущему направлению (после столкновения). */
    public void knockForward(double px) {
        double spd = Math.max(1, Math.hypot(vx, vy));
        x += (vx / spd) * px;
        y += (vy / spd) * px;
    }

    public void takeDamage(GamePanel game, int dmg, double hx, double hy) {
        if (isDead()) return;
        hp -= dmg;
        game.spawnParticles(hx, hy, 7, Color.ORANGE);
        game.playSound(SoundEngine.SoundType.HIT);
        if (hp <= 0) game.killEnemy(this);
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        // Свет фар
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(angle);
        g.setColor(new Color(255, 255, 190, 45));
        g.fillPolygon(new int[]{30, 90, 90}, new int[]{0, -22, 22}, 3);
        g.scale(1.25, 1.25);
        drawBody(game, g);
        if (elite) {
            g.setColor(new Color(255, 215, 60));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(-radius / 1.25 - 4, -radius / 1.25 - 4, (radius + 4) * 2 / 1.25, (radius + 4) * 2 / 1.25));
        }
        g.setTransform(old);
        drawHpBar(g);
    }

    protected abstract void drawBody(GamePanel game, Graphics2D g);

    public abstract int scoreValue();

    public abstract int contactDamage();

    public abstract String contactMessage();

    protected void drawHpBar(Graphics2D g) {
        int barW = (int) (radius * 1.7);
        g.setColor(Color.DARK_GRAY);
        g.fillRect((int) x - barW / 2, (int) (y - radius - 16), barW, 5);
        g.setColor(hp > maxHp / 2 ? Color.GREEN : (hp > maxHp / 4 ? new Color(255, 185, 50) : Color.RED));
        g.fillRect((int) x - barW / 2, (int) (y - radius - 16), (int) (barW * ((double) hp / maxHp)), 5);
    }

    /** Выстрел по игроку, опционально с упреждением по его движению. */
    protected void fireAt(GamePanel game, double speed, int damage, boolean lead) {
        Player p = game.getPlayer();
        double tx = p.getX(), ty = p.getY();
        if (lead) {
            double d = Math.max(1, Math.hypot(p.getX() - x, p.getY() - y));
            double t = d / speed;
            tx += p.getVx() * t * 0.8;
            ty += p.getVy() * t * 0.8;
        }
        double ang = Math.atan2(ty - y, tx - x) + (game.getRnd().nextDouble() - 0.5) * 0.12;
        game.addBullet(new Bullet(x, y, Math.cos(ang) * speed, Math.sin(ang) * speed, false,
                elite ? new Color(255, 170, 40) : new Color(255, 95, 40), damage));
    }

    /** Общая отрисовка головы гуся. */
    protected void drawGooseHead(Graphics2D g, int ox, int oy) {
        g.setColor(new Color(245, 248, 255));
        g.fillOval(ox - 10, oy - 7, 16, 14);
        g.setColor(new Color(215, 225, 238));
        g.fillOval(ox - 8, oy - 8, 11, 5);
        g.fillOval(ox - 8, oy + 3, 11, 5);

        g.setColor(Color.WHITE);
        g.fillRoundRect(ox + 2, oy - 4, 11, 8, 5, 5);

        g.setColor(new Color(65, 95, 55));
        g.fillArc(ox + 3, oy - 5, 10, 10, 90, 180);
        g.setColor(new Color(110, 150, 95));
        g.drawArc(ox + 4, oy - 4, 7, 7, 100, 140);

        g.setColor(new Color(255, 140, 0));
        g.fillPolygon(new int[]{ox + 12, ox + 21, ox + 12}, new int[]{oy - 3, oy, oy + 3}, 3);

        g.setColor(Color.BLACK);
        g.fillOval(ox + 9, oy - 3, 2, 2);
    }
}
