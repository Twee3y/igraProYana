package game.entity;

import game.GamePanel;

import java.awt.*;

/** Мотоцикл гуся-камикадзе: быстрый, постоянно доворачивает на игрока, не стреляет. */
public class MotoGoose extends Enemy {

    public MotoGoose(double x, double y, double vx, double vy, Color color, int hp) {
        super(x, y, vx, vy, color, hp, 28, 9999, false);
    }

    @Override
    protected void steer(GamePanel game) {
        Player p = game.getPlayer();
        double desired = Math.atan2(p.getY() - y, p.getX() - x);
        double cur = Math.atan2(vy, vx);
        double spd = Math.hypot(vx, vy);
        cur += Math.max(-0.05, Math.min(0.05, normAngle(desired - cur)));
        vx = Math.cos(cur) * spd;
        vy = Math.sin(cur) * spd;
    }

    @Override
    public void update(GamePanel game) {
        baseUpdate(game);
    }

    @Override
    protected void drawBody(GamePanel game, Graphics2D g) {
        // Колёса
        g.setColor(new Color(20, 20, 25));
        g.fillRoundRect(-22, -4, 12, 8, 3, 3);
        g.fillRoundRect(10, -4, 12, 8, 3, 3);
        // Рама
        g.setColor(color);
        g.fillRoundRect(-16, -7, 32, 14, 6, 6);
        drawGooseHead(g, -2, 0);
    }

    @Override
    public int scoreValue() {
        return 120;
    }

    @Override
    public int contactDamage() {
        return 18;
    }

    @Override
    public String contactMessage() {
        return "БАЙКЕР-ГУСЬ ТАРАНИЛ!";
    }
}
