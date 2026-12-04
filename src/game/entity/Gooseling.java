package game.entity;

import game.GamePanel;

import java.awt.*;

/** Мелкий гусёнок: быстрый, слабый, догоняет игрока. Выпускается Мега-Гусем. */
public class Gooseling extends Enemy {

    public Gooseling(double x, double y, double vx, double vy) {
        super(x, y, vx, vy, new Color(250, 235, 200), 15, 16, 9999, false);
    }

    @Override
    protected void steer(GamePanel game) {
        Player p = game.getPlayer();
        double desired = Math.atan2(p.getY() - y, p.getX() - x);
        double cur = Math.atan2(vy, vx);
        double spd = Math.hypot(vx, vy);
        cur += Math.max(-0.12, Math.min(0.12, normAngle(desired - cur)));
        vx = Math.cos(cur) * spd;
        vy = Math.sin(cur) * spd;
    }

    @Override
    public void update(GamePanel game) {
        baseUpdate(game);
    }

    @Override
    protected void drawBody(GamePanel game, Graphics2D g) {
        g.setColor(new Color(240, 200, 90));
        g.fillOval(-10, -7, 20, 14);
        g.setColor(new Color(210, 170, 70));
        g.fillOval(-12, -4, 8, 8);
        g.fillOval(4, -4, 8, 8);
        drawGooseHead(g, 8, -2);
    }

    @Override
    public int scoreValue() {
        return 60;
    }

    @Override
    public int contactDamage() {
        return 10;
    }

    @Override
    public String contactMessage() {
        return "ГУСЁНОК КЛЮНУЛ!";
    }
}
