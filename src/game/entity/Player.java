package game.entity;

import game.ui.Fonts;
import game.Config;
import game.GamePanel;
import game.PowerUpType;
import game.UpgradeType;
import game.fx.ShellCasing;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.EnumSet;
import java.util.Set;

/**
 * Игрок — Суар Хасанович. Два золотых дигла с магазином и перезарядкой,
 * рывок, бонусы, перки прокачки, ульта «Шквал Диглов» и «Двойной залп» на ПКМ.
 */
public class Player extends Entity {
    private int hp = 100;
    private int maxHp = 100;
    private double vx, vy;
    private double aimAngle;
    private int hitInvuln;

    // Рывок
    private int dashTimer, dashCooldown;
    private int dashCooldownMax = Config.DASH_COOLDOWN;
    private double dashDx = 1, dashDy = 0;

    // Бонусы
    private int shieldHits;
    private int rapidFireTimer, shotgunTimer, magnetTimer;

    // Магазин и перезарядка
    private int mag = Config.MAG_SIZE;
    private boolean reloading;
    private int reloadTimer;
    private int shootCooldown, muzzleFlash;

    // «Двойной залп» (ПКМ) и ульта (Q)
    private int doubleShotCooldown;
    private int ultCharge;
    private int ultTimer;
    private double ultAngle;

    // Перки
    private final Set<UpgradeType> upgrades = EnumSet.noneOf(UpgradeType.class);
    private double speedMult = 1.0;
    private boolean oilImmune, piercing, ricochet;
    private int fastLegsStacks;

    // Ввод (устанавливается GamePanel)
    public boolean up, down, left, right, shootHeld;
    private boolean doubleShotQueued, reloadQueued;

    public Player(double x, double y) {
        super(x, y);
    }

    public void requestDoubleShot() {
        doubleShotQueued = true;
    }

    public void requestReload() {
        reloadQueued = true;
    }

    public void triggerDash(GamePanel game) {
        if (dashCooldown > 0 || dashTimer > 0) return;
        double mx = (right ? 1 : 0) - (left ? 1 : 0);
        double my = (down ? 1 : 0) - (up ? 1 : 0);
        double len = Math.hypot(mx, my);
        if (len > 0) {
            dashDx = mx / len;
            dashDy = my / len;
        } else {
            dashDx = Math.cos(aimAngle);
            dashDy = Math.sin(aimAngle);
        }
        dashTimer = Config.DASH_DURATION;
        dashCooldown = dashCooldownMax;
        game.addShockwave(x, y, 90, new Color(0, 240, 255));
        game.spawnParticles(x, y, 14, new Color(0, 240, 255));
        game.playSound(SoundEngine.SoundType.DASH);
    }

    public void activateUlt(GamePanel game) {
        if (ultCharge < Config.ULT_MAX_CHARGE || ultTimer > 0) return;
        ultCharge = 0;
        ultTimer = Config.ULT_DURATION;
        game.playSound(SoundEngine.SoundType.ULTIMATE);
        game.addFloatingText(x, y - 45, "ШКВАЛ ДИГЛОВ!", new Color(255, 240, 90), true);
        game.addShockwave(x, y, 160, new Color(255, 230, 80));
    }

    public void applyPowerUp(PowerUpType type) {
        switch (type) {
            case SHIELD:
                shieldHits = 3;
                break;
            case RAPID_FIRE:
                rapidFireTimer = 480;
                break;
            case SHOTGUN:
                shotgunTimer = 480;
                break;
            case MAGNET:
                magnetTimer = 600;
                break;
        }
    }

    // ----- Перки прокачки -----

    public void addMaxHp(int amount) {
        maxHp += amount;
    }

    public void fullHeal() {
        hp = maxHp;
    }

    public void setPiercing(boolean value) {
        this.piercing = value;
    }

    public void addSpeedMult(double amount) {
        speedMult += amount;
    }

    public void setOilImmune(boolean value) {
        this.oilImmune = value;
    }

    public void setRicochet(boolean value) {
        this.ricochet = value;
    }

    public void multiplyDashCooldown(double factor) {
        fastLegsStacks++;
        dashCooldownMax = (int) Math.round(Config.DASH_COOLDOWN * Math.pow(factor, fastLegsStacks));
    }

    public boolean hasUpgrade(UpgradeType u) {
        return upgrades.contains(u);
    }

    public void grantUpgrade(UpgradeType u) {
        upgrades.add(u);
    }

    public void refillAmmo() {
        mag = Config.MAG_SIZE;
        reloading = false;
    }

    // ----- Обновление -----

    @Override
    public void update(GamePanel game) {
        aimAngle = Math.atan2(game.getMouseY() - y, game.getMouseX() - x);

        if (rapidFireTimer > 0) rapidFireTimer--;
        if (shotgunTimer > 0) shotgunTimer--;
        if (magnetTimer > 0) magnetTimer--;
        if (muzzleFlash > 0) muzzleFlash--;
        if (shootCooldown > 0) shootCooldown--;
        if (doubleShotCooldown > 0) doubleShotCooldown--;
        if (hitInvuln > 0) hitInvuln--;
        if (dashCooldown > 0) dashCooldown--;

        boolean inOil = !oilImmune && game.isPlayerInOil(x, y);

        if (dashTimer > 0) {
            dashTimer--;
            x += dashDx * Config.DASH_SPEED;
            y += dashDy * Config.DASH_SPEED;
            if (game.getTick() % 2 == 0) {
                game.spawnParticles(x, y, 5, new Color(0, 240, 255));
            }
        } else {
            double mx = (right ? 1 : 0) - (left ? 1 : 0);
            double my = (down ? 1 : 0) - (up ? 1 : 0);
            double len = Math.hypot(mx, my);
            if (len > 0) {
                mx /= len;
                my /= len;
            }
            double maxSpeed = (inOil ? 3.4 : 6.4) * speedMult;
            double accel = inOil ? 0.18 : 0.85;
            double friction = inOil ? 0.96 : 0.82;
            vx = vx * friction + mx * accel;
            vy = vy * friction + my * accel;
            double spd = Math.hypot(vx, vy);
            if (spd > maxSpeed) {
                vx = (vx / spd) * maxSpeed;
                vy = (vy / spd) * maxSpeed;
            }
            x += vx;
            y += vy;
        }
        x = Math.max(Config.ARENA_MARGIN + 22, Math.min(Config.WIDTH - Config.ARENA_MARGIN - 22, x));
        y = Math.max(Config.ARENA_TOP + 22, Math.min(Config.HEIGHT - Config.ARENA_MARGIN - 22, y));

        // Перезарядка
        if (reloadQueued) {
            reloadQueued = false;
            if (!reloading && mag < Config.MAG_SIZE) startReload(game);
        }
        if (mag <= 0 && !reloading) startReload(game);
        if (reloading) {
            reloadTimer--;
            if (reloadTimer <= 0) {
                reloading = false;
                mag = Config.MAG_SIZE;
            }
        }

        // Основная стрельба
        if (shootHeld && !reloading && shootCooldown == 0 && mag > 0) {
            fireVolley(game);
        }

        // «Двойной залп»
        if (doubleShotQueued) {
            doubleShotQueued = false;
            if (doubleShotCooldown == 0 && !reloading && mag >= 2) fireDoubleShot(game);
        }

        // Ульта: град пуль во все стороны
        if (ultTimer > 0) {
            fireUltVolley(game);
            ultTimer--;
        }
    }

    private void startReload(GamePanel game) {
        reloading = true;
        reloadTimer = Config.RELOAD_TICKS;
        game.playSound(SoundEngine.SoundType.RELOAD);
    }

    private void fireVolley(GamePanel game) {
        double perpX = -Math.sin(aimAngle), perpY = Math.cos(aimAngle);
        double bulletSpeed = 20.0;
        muzzleFlash = 4;
        game.playSound(SoundEngine.SoundType.SHOOT);

        double[] offsets = (shotgunTimer > 0) ? new double[]{-0.14, 0.0, 0.14} : new double[]{0.0};

        for (int side : new int[]{-1, 1}) {
            double gunX = x + Math.cos(aimAngle) * 24 + perpX * (side * 16);
            double gunY = y + Math.sin(aimAngle) * 24 + perpY * (side * 16);

            for (double off : offsets) {
                double spread = (game.getRnd().nextDouble() - 0.5) * 0.045 + off;
                double ang = aimAngle + spread;
                Color col = (shotgunTimer > 0) ? new Color(255, 130, 220) : new Color(255, 215, 40);
                game.addBullet(new Bullet(gunX, gunY, Math.cos(ang) * bulletSpeed, Math.sin(ang) * bulletSpeed,
                        true, col, 15, 9, 110, false, 0, 0, ricochet ? 1 : 0)
                        .withPierce(piercing));
            }

            // Выброс гильзы вбок
            double ejectAng = aimAngle + side * (Math.PI / 2.0) + (game.getRnd().nextDouble() - 0.5) * 0.4;
            double ejectSpd = 2.4 + game.getRnd().nextDouble() * 1.8;
            game.addShell(new ShellCasing(
                    x + perpX * (side * 14), y + perpY * (side * 14),
                    Math.cos(ejectAng) * ejectSpd, Math.sin(ejectAng) * ejectSpd,
                    (game.getRnd().nextDouble() - 0.5) * 0.6));
            game.spawnParticles(gunX, gunY, 3, Color.YELLOW);
        }

        mag -= 2;
        shootCooldown = (rapidFireTimer > 0) ? 5 : 11;
        if (mag <= 0) startReload(game);
    }

    /** ПКМ: синхронный тяжёлый выстрел с отбрасыванием. */
    private void fireDoubleShot(GamePanel game) {
        double perpX = -Math.sin(aimAngle), perpY = Math.cos(aimAngle);
        muzzleFlash = 7;
        doubleShotCooldown = Config.DOUBLE_SHOT_COOLDOWN;
        game.playSound(SoundEngine.SoundType.DOUBLE_SHOT);
        game.addShockwave(x + Math.cos(aimAngle) * 30, y + Math.sin(aimAngle) * 30, 70, new Color(255, 240, 120));
        game.shake(7);

        for (int side : new int[]{-1, 1}) {
            double gunX = x + Math.cos(aimAngle) * 24 + perpX * (side * 16);
            double gunY = y + Math.sin(aimAngle) * 24 + perpY * (side * 16);
            game.addBullet(new Bullet(gunX, gunY,
                    Math.cos(aimAngle) * 24, Math.sin(aimAngle) * 24,
                    true, new Color(255, 245, 120), 38, 15, 90, false, 0, 10, ricochet ? 1 : 0)
                    .withPierce(piercing));
            game.spawnParticles(gunX, gunY, 6, new Color(255, 240, 140));
        }
    }

    private void fireUltVolley(GamePanel game) {
        ultAngle += 0.26;
        if (game.getTick() % 3 != 0) return;
        for (int k = 0; k < 9; k++) {
            double ang = ultAngle + k * Math.PI * 2 / 9.0;
            game.addBullet(new Bullet(x + Math.cos(ang) * 20, y + Math.sin(ang) * 20,
                    Math.cos(ang) * 15, Math.sin(ang) * 15,
                    true, new Color(255, 245, 130), 12, 8, 80, false, 0, 0, ricochet ? 1 : 0)
                    .withPierce(piercing));
        }
    }

    public void addKnock(double kx, double ky) {
        vx += kx;
        vy += ky;
    }

    // ----- Геттеры для GamePanel / HUD -----

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void heal(int amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    public void damage(int dmg) {
        hp = Math.max(0, hp - dmg);
    }

    /** Щит поглощает удар (до 3 поглощений). Возвращает true, если удар заблокирован. */
    public boolean absorbWithShield() {
        if (shieldHits <= 0) return false;
        shieldHits--;
        return true;
    }

    public double getVx() {
        return vx;
    }

    public double getVy() {
        return vy;
    }

    public boolean isDashing() {
        return dashTimer > 0;
    }

    public int getHitInvuln() {
        return hitInvuln;
    }

    public void setHitInvuln(int ticks) {
        this.hitInvuln = ticks;
    }

    public int getShieldHits() {
        return shieldHits;
    }

    public int getRapidFireTimer() {
        return rapidFireTimer;
    }

    public int getShotgunTimer() {
        return shotgunTimer;
    }

    public int getMagnetTimer() {
        return magnetTimer;
    }

    public int getMag() {
        return mag;
    }

    public boolean isReloading() {
        return reloading;
    }

    public double getReloadFraction() {
        return 1.0 - (double) reloadTimer / Config.RELOAD_TICKS;
    }

    public int getDashCooldown() {
        return dashCooldown;
    }

    public int getDashCooldownMax() {
        return dashCooldownMax;
    }

    public int getDoubleShotCooldown() {
        return doubleShotCooldown;
    }

    public int getUltCharge() {
        return ultCharge;
    }

    public void addUltCharge(int amount) {
        ultCharge = Math.min(Config.ULT_MAX_CHARGE, ultCharge + amount);
    }

    public boolean isUltReady() {
        return ultCharge >= Config.ULT_MAX_CHARGE && ultTimer == 0;
    }

    public int getUltTimer() {
        return ultTimer;
    }

    public boolean isOilImmune() {
        return oilImmune;
    }

    public boolean isPiercing() {
        return piercing;
    }

    public boolean hasRicochet() {
        return ricochet;
    }

    public double getSpeedMult() {
        return speedMult;
    }

    // ----- Отрисовка -----

    @Override
    public void render(GamePanel game, Graphics2D g) {
        // След рывка
        if (dashTimer > 0) {
            g.setColor(new Color(0, 240, 255, 90));
            g.fill(new Ellipse2D.Double(x - 26, y - 26, 52, 52));
        }

        // Щит: поглощает 3 удара
        if (shieldHits > 0) {
            double r = 30 + Math.sin(game.getTick() * 0.25) * 2;
            g.setColor(new Color(0, 235, 255, 65));
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
            g.setColor(new Color(0, 245, 255, 210));
            g.setStroke(new BasicStroke(2.2f));
            g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }

        // Готовая ульта — пульсирующее золотое кольцо
        if (isUltReady()) {
            double r = 34 + Math.sin(game.getTick() * 0.2) * 4;
            g.setColor(new Color(255, 230, 80, 130));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }

        AffineTransform old = g.getTransform();
        boolean moving = Math.hypot(vx, vy) > 0.8 && dashTimer == 0;
        double bob = moving ? Math.sin(game.getTick() * 0.35) * 2.5 : 0;
        g.translate(x, y + bob);
        g.scale(1.2, 1.2);

        Color swarthySkin = new Color(156, 104, 68);
        g.setColor(new Color(30, 35, 50));
        g.fill(new Ellipse2D.Double(-17, -15, 34, 30));

        g.setColor(swarthySkin);
        g.fillOval(-13, -15, 26, 26);

        // Кудрявые тёмные волосы
        g.setColor(new Color(24, 18, 16));
        int[][] curls = {{-13, -15}, {-7, -19}, {0, -20}, {7, -19}, {12, -15}, {-15, -9}, {13, -9}};
        for (int[] c : curls) {
            g.fillOval(c[0] - 4, c[1] - 4, 10, 10);
        }

        // Руки с двумя золотыми диглами
        g.rotate(aimAngle);
        for (int side : new int[]{-1, 1}) {
            int handY = side * 14;
            g.setColor(swarthySkin);
            g.fillRoundRect(2, handY - 3, 12, 6, 4, 4);

            g.setColor(new Color(255, 205, 35));
            g.fillRect(11, handY - 3, 16, 6);
            g.setColor(new Color(255, 245, 150));
            g.fillRect(13, handY - 2, 12, 2);
            g.setColor(new Color(45, 35, 25));
            g.fillRect(10, handY + (side > 0 ? 1 : -5), 5, 4);

            if (muzzleFlash > 0) {
                g.setColor(new Color(255, 240, 110, 210));
                g.fillOval(26, handY - 4, 9, 8);
            }
        }

        g.setTransform(old);

        // Имя
        g.setFont(Fonts.get(Font.BOLD, 14));
        String name = "Суар Хасанович";
        int w = g.getFontMetrics().stringWidth(name);
        int textX = (int) (x - w / 2.0);
        int textY = (int) (y - 34);
        g.setColor(new Color(0, 0, 0, 170));
        g.drawString(name, textX + 1, textY + 1);
        g.setColor(new Color(0, 245, 255));
        g.drawString(name, textX, textY);

        // Полоска патронов под Суаром: 7 пипсов (залпов)
        int pips = 7;
        int pipW = 9, pipH = 6, gap = 3;
        int totalW = pips * pipW + (pips - 1) * gap;
        int px = (int) (x - totalW / 2.0);
        int py = (int) (y + 36);
        int filled = (mag + 1) / 2;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(px - 3, py - 3, totalW + 6, pipH + 6, 5, 5);
        for (int i = 0; i < pips; i++) {
            g.setColor(i < filled ? new Color(255, 205, 35) : new Color(70, 74, 92));
            g.fillRoundRect(px + i * (pipW + gap), py, pipW, pipH, 2, 2);
        }
        if (reloading) {
            g.setColor(new Color(0, 235, 255));
            g.fillRoundRect(px, py + pipH + 3, (int) (totalW * getReloadFraction()), 4, 2, 2);
            g.setFont(Fonts.get(Font.BOLD, 11));
            g.setColor(new Color(0, 235, 255));
            String t = "ПЕРЕЗАРЯДКА...";
            g.drawString(t, (int) (x - g.getFontMetrics().stringWidth(t) / 2.0), py + pipH + 18);
        }
    }
}
