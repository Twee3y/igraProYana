package game.entity;

import game.GamePanel;

import java.awt.*;

/** Кабриолет с гусем: стреляет очередями по 2 пули с упреждением по движению игрока. */
public class CabrioletGoose extends Enemy {

    public CabrioletGoose(double x, double y, double vx, double vy, Color color, int hp, int shootTimer, boolean elite) {
        super(x, y, vx, vy, color, hp, 34, shootTimer, elite);
    }

    @Override
    public void update(GamePanel game) {
        baseUpdate(game);
        if (isDead() || stun > 0) return;

        double spd = 10.0 * game.getDifficulty().speedMult * (elite ? 1.15 : 1);
        if (burstRemaining > 0) {
            burstTimer--;
            if (burstTimer <= 0) {
                fireAt(game, spd, elite ? 11 : 10, true);
                burstRemaining--;
                burstTimer = 10;
            }
        } else {
            shootTimer--;
            if (shootTimer <= 0) {
                burstRemaining = 2;
                burstTimer = 0;
                shootTimer = Math.max(70, (120 + game.getRnd().nextInt(70)) - (game.getWave() - 1) * 6);
            }
        }
    }

    @Override
    protected void drawBody(GamePanel game, Graphics2D g) {
        // Колёса
        g.setColor(new Color(20, 20, 25));
        g.fillRoundRect(-22, -17, 12, 5, 2, 2);
        g.fillRoundRect(10, -17, 12, 5, 2, 2);
        g.fillRoundRect(-22, 12, 12, 5, 2, 2);
        g.fillRoundRect(10, 12, 12, 5, 2, 2);

        // Корпус и салон
        g.setColor(color);
        g.fillRoundRect(-26, -14, 52, 28, 10, 10);
        g.setColor(new Color(25, 30, 42));
        g.fillRoundRect(-12, -10, 24, 20, 6, 6);
        drawGooseHead(g, 0, 0);
    }

    @Override
    public int scoreValue() {
        return elite ? 220 : 100;
    }

    @Override
    public int contactDamage() {
        return 15;
    }

    @Override
    public String contactMessage() {
        return "СБИТ ГУСЕМ!";
    }
}
