package game.entity;

import game.GamePanel;

import java.awt.*;

/** Броневик гусей: толстая броня — обычные пули отскакивают с искрами. Стреляет очередями по 3. */
public class ArmoredTruckGoose extends Enemy {

    public ArmoredTruckGoose(double x, double y, double vx, double vy, int hp, int shootTimer) {
        super(x, y, vx, vy, new Color(85, 110, 75), hp, 42, shootTimer, false);
    }

    @Override
    public void update(GamePanel game) {
        baseUpdate(game);
        if (isDead() || stun > 0) return;

        double spd = 10.0 * game.getDifficulty().speedMult;
        if (burstRemaining > 0) {
            burstTimer--;
            if (burstTimer <= 0) {
                fireAt(game, spd, 9, false);
                burstRemaining--;
                burstTimer = 9;
            }
        } else {
            shootTimer--;
            if (shootTimer <= 0) {
                burstRemaining = 3;
                burstTimer = 0;
                shootTimer = 150 + game.getRnd().nextInt(50);
            }
        }
    }

    @Override
    protected void drawBody(GamePanel game, Graphics2D g) {
        // Колёса
        g.setColor(new Color(20, 20, 25));
        g.fillRoundRect(-26, -21, 14, 6, 2, 2);
        g.fillRoundRect(12, -21, 14, 6, 2, 2);
        g.fillRoundRect(-26, 15, 14, 6, 2, 2);
        g.fillRoundRect(12, 15, 14, 6, 2, 2);

        // Бронекорпус
        g.setColor(color);
        g.fillRoundRect(-30, -18, 60, 36, 8, 8);
        g.setColor(new Color(45, 58, 42));
        g.fillRoundRect(-18, -14, 34, 28, 5, 5);
        // Башенка и дуло
        g.setColor(new Color(30, 38, 30));
        g.fillRect(10, -3, 18, 6);
        drawGooseHead(g, -4, 0);
    }

    @Override
    public int scoreValue() {
        return 200;
    }

    @Override
    public int contactDamage() {
        return 25;
    }

    @Override
    public String contactMessage() {
        return "БРОНЕВИК ПРИДАВИЛ!";
    }
}
