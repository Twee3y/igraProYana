package game.entity;

import game.ui.Fonts;
import game.EnemyType;
import game.GamePanel;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/**
 * Босс ЯН: рывки с телеграфом, банки подсолнечного масла, после рывка бьёт по земле
 * кольцом масляных брызг. Во 2-й фазе ускоряется, а его лужи «кипят».
 * Элитный вариант (волны, кратные 3) зовёт элитных гусей.
 */
public class BossYan extends Boss {
    private int throwCooldown = 85;
    private int dashCooldown = 160;
    private int dashTelegraph = 0;
    private int dashTimer = 0;
    private double dashTargetX, dashTargetY, dashDirX, dashDirY;
    private int summonCooldown = 260;
    private final boolean elite;

    public BossYan(double x, double y, int maxHp, boolean elite) {
        super(x, y, maxHp, 46);
        this.elite = elite;
    }

    public boolean isElite() {
        return elite;
    }

    @Override
    public void update(GamePanel game) {
        if (!phaseTwo && hp <= maxHp / 2) {
            phaseTwo = true;
            game.shake(26);
            game.addShockwave(x, y, 320, new Color(255, 70, 30));
            game.addFloatingText(x - 90, y - 60, "ЯН В ЯРОСТИ! ФАЗА 2!", new Color(255, 90, 40));
            game.playSound(SoundEngine.SoundType.BOSS_SPAWN);
        }

        Player p = game.getPlayer();
        double dx = p.getX() - x, dy = p.getY() - y;
        double dist = Math.max(1, Math.hypot(dx, dy));

        if (dashTimer > 0) {
            dashTimer--;
            double dashSpd = phaseTwo ? 17.0 : 15.0;
            x += dashDirX * dashSpd;
            y += dashDirY * dashSpd;
            if (game.getTick() % 2 == 0) {
                game.spawnParticles(x, y, 6, phaseTwo ? new Color(255, 80, 30) : new Color(255, 215, 50));
            }
            if (dashTimer == 0) {
                // Удар по земле: кольцо масляных брызг во все стороны
                game.shake(20);
                game.addShockwave(x, y, 260, new Color(255, 160, 40));
                game.playSound(SoundEngine.SoundType.EXPLOSION);
                for (int k = 0; k < 8; k++) {
                    double ang = k * Math.PI / 4.0;
                    game.addOilBottle(new OilBottle(x, y, x + Math.cos(ang) * 250, y + Math.sin(ang) * 250, phaseTwo));
                }
                game.addFloatingText(x - 70, y - 70, "ЯН БЬЁТ ПО ЗЕМЛЕ!", Color.ORANGE);
            }
        } else if (dashTelegraph > 0) {
            dashTelegraph--;
            if (dashTelegraph == 0) {
                double tdx = dashTargetX - x, tdy = dashTargetY - y;
                double tdist = Math.max(1, Math.hypot(tdx, tdy));
                dashDirX = tdx / tdist;
                dashDirY = tdy / tdist;
                dashTimer = 16;
                dashCooldown = phaseTwo ? 130 : 185;
                game.addShockwave(x, y, 95, Color.RED);
            }
        } else {
            double bossSpeed = (phaseTwo ? 3.5 : 2.9) * game.getDifficulty().speedMult;
            vx = (dx / dist) * bossSpeed;
            vy = (dy / dist) * bossSpeed;
            x += vx;
            y += vy;

            dashCooldown--;
            if (dashCooldown <= 0) {
                dashTelegraph = 40;
                dashTargetX = p.getX();
                dashTargetY = p.getY();
                game.playSound(SoundEngine.SoundType.BOSS_DASH);
            }
        }

        clampToArena();

        // Броски банок масла
        throwCooldown--;
        if (throwCooldown <= 0 && dashTimer == 0) {
            if (phaseTwo) {
                double baseAng = Math.atan2(p.getY() - y, p.getX() - x);
                for (double off : new double[]{-0.32, 0.0, 0.32}) {
                    double tx = x + Math.cos(baseAng + off) * dist;
                    double ty = y + Math.sin(baseAng + off) * dist;
                    game.addOilBottle(new OilBottle(x, y, tx, ty, true));
                }
                throwCooldown = 95;
            } else {
                game.addOilBottle(new OilBottle(x, y, p.getX(), p.getY(), false));
                throwCooldown = 80;
            }
        }

        // Призыв подкрепления
        summonCooldown--;
        if (summonCooldown <= 0) {
            if (elite) {
                if (game.getEnemies().size() < 4) {
                    game.spawnEliteCabriolet();
                    game.addFloatingText(x, y - 60, "ЯН ВЫЗВАЛ ЭЛИТНОГО ГУСЯ!", Color.ORANGE);
                }
            } else if (phaseTwo) {
                if (game.getEnemies().size() < 3) {
                    game.spawnGoose(EnemyType.MOTO_BIKE, false);
                    game.addFloatingText(x, y - 60, "ЯН ВЫЗВАЛ ГУСЯ!", Color.ORANGE);
                }
            }
            summonCooldown = 300;
        }

        tryContact(game, 15, "ЯН СХВАТИЛ ТЕБЯ!", 7);
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        double bx = x, by = y;

        // Предупреждение перед рывком
        if (dashTelegraph > 0) {
            float pulse = (dashTelegraph % 8 < 4) ? 0.9f : 0.45f;
            g.setColor(new Color(255, 60, 40, (int) (pulse * 220)));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{10f, 8f}, 0f));
            g.drawLine((int) bx, (int) by, (int) dashTargetX, (int) dashTargetY);
            g.drawOval((int) dashTargetX - 18, (int) dashTargetY - 18, 36, 36);
        }

        AffineTransform old = g.getTransform();
        g.translate(bx, by);
        g.scale(1.35, 1.35);

        // Аура
        Color aura = phaseTwo ? new Color(255, 70, 20, 65) : new Color(255, 200, 0, 45);
        g.setColor(aura);
        g.fill(new Ellipse2D.Double(-40, -40, 80, 80));

        // Торс
        Color skin = phaseTwo ? new Color(248, 175, 145) : new Color(242, 198, 165);
        g.setColor(skin);
        g.fill(new Ellipse2D.Double(-27, -21, 54, 46));

        // Грудные мышцы и «пеперони»
        g.setColor(new Color(205, 155, 120));
        g.setStroke(new BasicStroke(2f));
        g.drawArc(-19, -7, 18, 15, 190, 160);
        g.drawArc(2, -7, 18, 15, 190, 160);
        g.setColor(new Color(175, 85, 75));
        g.fillOval(-16, -1, 9, 9);
        g.fillOval(7, -1, 9, 9);

        // Голова
        g.setColor(skin);
        g.fillOval(-13, -34, 27, 26);

        // Волосы
        g.setColor(new Color(250, 225, 115));
        g.fillArc(-15, -39, 30, 18, 0, 180);
        g.fillOval(-14, -33, 8, 9);
        g.fillOval(7, -33, 8, 9);
        g.setColor(new Color(255, 245, 175));
        g.fillArc(-9, -37, 18, 9, 15, 150);

        if (elite) {
            // Золотая корона элитного ЯНа
            g.setColor(new Color(255, 215, 0));
            g.fillPolygon(new int[]{-14, -9, -5, 0, 5, 9, 14}, new int[]{-38, -46, -38, -46, -38, -46, -38}, 7);
        }

        // Глаза и брови
        g.setColor(phaseTwo ? Color.RED : Color.BLACK);
        g.fillOval(-6, -24, 4, 4);
        g.fillOval(3, -24, 4, 4);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine(-8, -27, -2, -25);
        g.drawLine(8, -27, 2, -25);

        g.setTransform(old);

        g.setFont(Fonts.get(Font.BOLD, 20));
        String title = phaseTwo ? "ЯН [ЯРОСТЬ]" : (elite ? "ЯН [ЭЛИТА]" : "ЯН");
        g.setColor(phaseTwo ? new Color(255, 95, 50) : new Color(255, 230, 50));
        int w = g.getFontMetrics().stringWidth(title);
        g.drawString(title, (int) bx - w / 2, (int) by - 64);
    }
}
