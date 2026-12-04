package game.entity;

import game.Config;
import game.GamePanel;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

/** Банка подсолнечного масла, летящая к точке цели. Разбивается — появляется лужа. */
public class OilBottle extends Entity {
    private final double vx, vy;
    private final double targetX, targetY;
    private double rotation;
    public final boolean burning;
    private static final double SPEED = 8.5;

    public OilBottle(double x, double y, double targetX, double targetY, boolean burning) {
        super(x, y);
        this.targetX = targetX;
        this.targetY = targetY;
        this.burning = burning;
        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.max(1, Math.hypot(dx, dy));
        this.vx = (dx / dist) * SPEED;
        this.vy = (dy / dist) * SPEED;
    }

    @Override
    public void update(GamePanel game) {
        x += vx;
        y += vy;
        rotation += 0.25;

        Player p = game.getPlayer();
        boolean hitPlayer = !p.isDashing() && p.getHitInvuln() == 0 && Math.hypot(x - p.getX(), y - p.getY()) < 30;
        boolean reached = Math.hypot(x - targetX, y - targetY) < 16;
        boolean out = x < Config.ARENA_MARGIN + 20 || x > Config.WIDTH - Config.ARENA_MARGIN - 20
                || y < Config.ARENA_TOP + 20 || y > Config.HEIGHT - Config.ARENA_MARGIN - 20;

        if (hitPlayer || reached || out) {
            if (hitPlayer) game.damagePlayer(12, "БАНКА МАСЛА!");
            game.addOilPuddle(new OilPuddle(x, y, 64, burning));
            game.spawnParticles(x, y, 16, new Color(255, 210, 40));
            game.playSound(SoundEngine.SoundType.OIL_BREAK);
            kill();
        }
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(rotation);
        g.scale(1.2, 1.2);
        g.setColor(new Color(255, 215, 30));
        g.fill(new RoundRectangle2D.Double(-8, -12, 16, 24, 6, 6));
        g.setColor(new Color(220, 50, 40));
        g.fillRect(-7, -4, 14, 8);
        g.setColor(Color.GREEN);
        g.fillRect(-5, -15, 10, 4);
        g.setTransform(old);
    }
}
