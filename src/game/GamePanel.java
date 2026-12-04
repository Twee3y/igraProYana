package game;

import game.entity.*;
import game.fx.FloatingText;
import game.fx.Particle;
import game.fx.ShellCasing;
import game.fx.Shockwave;
import game.fx.TireTrack;
import game.sound.SoundEngine;
import game.ui.Fonts;
import game.ui.HUD;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Ядро игры: игровой цикл, состояние, коллизии, спавн, прокачка между волнами.
 */
public class GamePanel extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener, FocusListener {

    private static final String HIGH_SCORE_KEY = "suar_game_high_score";

    private GameState state = GameState.MENU;
    private Difficulty difficulty = Difficulty.NORMAL;

    private final javax.swing.Timer timer;
    private long tick = 0;

    private final SoundEngine sound = new SoundEngine();
    private final Preferences prefs;
    private int score, highScore;
    private int wave = 1;
    private int carsDestroyed, totalCarsDestroyed;
    private boolean bossSpawned;
    private Boss boss = null;

    private double shakeIntensity;
    private final Random rnd = new Random();

    // Сущности
    private Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<OilBottle> oilBottles = new ArrayList<>();
    private final List<OilPuddle> oilPuddles = new ArrayList<>();
    private final List<HealPack> heals = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final List<Barrel> barrels = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();

    // Эффекты
    private final List<Particle> particles = new ArrayList<>();
    private final List<ShellCasing> shells = new ArrayList<>();
    private final List<TireTrack> tracks = new ArrayList<>();
    private final List<Shockwave> shockwaves = new ArrayList<>();
    private final List<FloatingText> texts = new ArrayList<>();

    // Таймеры спавна
    private int healSpawnTimer = 720;
    private int powerUpSpawnTimer = 420;
    private int barrelSpawnTimer = 480;

    // Комбо
    private int comboKills, comboTimer;

    // Прокачка между волнами
    private UpgradeType[] upgradeChoices = new UpgradeType[3];
    private final Rectangle[] upgradeCardRects = new Rectangle[3];

    // Позиция мыши в мировых координатах
    private double mouseX = Config.WIDTH / 2.0, mouseY = Config.HEIGHT / 2.0;

    // Производительность: оффскрин-буфер мира + FPS-счётчик
    private static final AffineTransform IDENTITY = new AffineTransform();
    private static final int MAX_PARTICLES = 700;
    private static final int MAX_BULLETS = 600;
    private static final int MAX_TRACKS = 500;
    private static final int MAX_SHELLS = 80;
    private static final int MAX_TEXTS = 50;
    private BufferedImage worldImage;
    private Graphics2D worldG;
    private final Ellipse2D.Double tmpEllipse = new Ellipse2D.Double();
    private int fps, framesInSecond;
    private long fpsWindowStart = System.nanoTime();

    public GamePanel(int screenW, int screenH) {
        setPreferredSize(new Dimension(screenW, screenH));
        setBackground(new Color(10, 12, 20));
        setFocusable(true);
        setIgnoreRepaint(true); // repaint() идёт только из игрового таймера, лишние системные repaint не нужны
        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);
        addFocusListener(this);

        Preferences p = null;
        try {
            p = Preferences.userNodeForPackage(GamePanel.class);
            highScore = p.getInt(HIGH_SCORE_KEY, 0);
        } catch (Exception ignored) {
        }
        this.prefs = p;

        resetGame();
        timer = new javax.swing.Timer(16, this);
        timer.start();
    }

    private void saveHighScore() {
        if (prefs != null) {
            try {
                prefs.putInt(HIGH_SCORE_KEY, highScore);
            } catch (Exception ignored) {
            }
        }
    }

    // ==================== Инициализация ====================

    private void resetGame() {
        clearInputs();
        player = new Player(Config.WIDTH / 2.0, Config.HEIGHT / 2.0);
        score = 0;
        wave = 1;
        carsDestroyed = 0;
        totalCarsDestroyed = 0;
        bossSpawned = false;
        boss = null;
        shakeIntensity = 0;
        comboKills = 0;
        comboTimer = 0;
        healSpawnTimer = 720;
        powerUpSpawnTimer = 420;
        barrelSpawnTimer = 480;

        bullets.clear();
        enemies.clear();
        oilBottles.clear();
        oilPuddles.clear();
        heals.clear();
        powerUps.clear();
        barrels.clear();
        columns.clear();
        particles.clear();
        shells.clear();
        tracks.clear();
        shockwaves.clear();
        texts.clear();

        spawnColumns();
        for (int i = 0; i < 5; i++) spawnGoose(null, false);
        spawnHealPack();
        spawnBarrel();
    }

    private void spawnColumns() {
        int attempts = 0;
        while (columns.size() < 3 && attempts++ < 200) {
            double x = Config.ARENA_MARGIN + 140 + rnd.nextDouble() * (Config.WIDTH - Config.ARENA_MARGIN * 2 - 280);
            double y = Config.ARENA_TOP + 120 + rnd.nextDouble() * (Config.HEIGHT - Config.ARENA_TOP - Config.ARENA_MARGIN - 240);
            boolean ok = Math.hypot(x - player.getX(), y - player.getY()) > 200;
            for (Column c : columns) {
                if (Math.hypot(x - c.getX(), y - c.getY()) < 220) ok = false;
            }
            if (ok) columns.add(new Column(x, y));
        }
    }

    private void spawnBarrel() {
        for (int attempt = 0; attempt < 40; attempt++) {
            double x = Config.ARENA_MARGIN + 70 + rnd.nextDouble() * (Config.WIDTH - Config.ARENA_MARGIN * 2 - 140);
            double y = Config.ARENA_TOP + 70 + rnd.nextDouble() * (Config.HEIGHT - Config.ARENA_TOP - Config.ARENA_MARGIN - 140);
            if (Math.hypot(x - player.getX(), y - player.getY()) < 220) continue;
            boolean overlaps = false;
            for (Column c : columns) {
                if (!c.isDead() && Math.hypot(x - c.getX(), y - c.getY()) < 90) overlaps = true;
            }
            for (Barrel b : barrels) {
                if (!b.isDead() && Math.hypot(x - b.getX(), y - b.getY()) < 90) overlaps = true;
            }
            if (!overlaps) {
                barrels.add(new Barrel(x, y));
                return;
            }
        }
    }

    private EnemyType randomGooseType() {
        double r = rnd.nextDouble();
        if (wave >= 2 && r < 0.25) return EnemyType.ARMORED_TRUCK;
        if (r < 0.48 && (carsDestroyed >= 2 || wave > 1)) return EnemyType.MOTO_BIKE;
        if (r < 0.18) return EnemyType.ARMORED_TRUCK;
        return EnemyType.CABRIOLET;
    }

    /** Спавн машины с гусем (null type = случайный). */
    public void spawnGoose(EnemyType type, boolean elite) {
        EnemyType t = (type != null) ? type : randomGooseType();

        Color[] palette = {
                new Color(235, 65, 65),
                new Color(55, 175, 255),
                new Color(255, 165, 35),
                new Color(175, 75, 255)
        };
        Color color = palette[rnd.nextInt(palette.length)];

        double minX = Config.ARENA_MARGIN + 70;
        double maxX = Config.WIDTH - Config.ARENA_MARGIN - 70;
        double minY = Config.ARENA_TOP + 70;
        double maxY = Config.HEIGHT - Config.ARENA_MARGIN - 70;
        double x = minX + rnd.nextDouble() * (maxX - minX);
        double y = minY + rnd.nextDouble() * (maxY - minY);
        if (Math.hypot(x - player.getX(), y - player.getY()) < 260) {
            x = (player.getX() < Config.WIDTH / 2.0) ? maxX - 40 : minX + 40;
        }

        double ang = rnd.nextDouble() * Math.PI * 2;
        double waveBoost = 1.0 + Math.min(0.5, (wave - 1) * 0.08);
        double spd, hp;
        int shootTimer;

        switch (t) {
            case MOTO_BIKE:
                spd = (4.4 + rnd.nextDouble() * 1.3) * waveBoost * difficulty.speedMult;
                hp = 45 + (wave - 1) * 8;
                shootTimer = 9999;
                color = new Color(255, 100, 35);
                enemies.add(new MotoGoose(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, color, (int) hp));
                return;
            case ARMORED_TRUCK:
                spd = (2.0 + rnd.nextDouble() * 0.6) * waveBoost * difficulty.speedMult;
                hp = 180 + (wave - 1) * 25;
                shootTimer = 140 + rnd.nextInt(60);
                enemies.add(new ArmoredTruckGoose(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, (int) hp, shootTimer));
                return;
            default:
                spd = (3.0 + rnd.nextDouble() * 1.5) * waveBoost * difficulty.speedMult;
                hp = 75 + (wave - 1) * 12;
                if (elite) {
                    hp *= 2;
                    spd *= 1.1;
                    color = new Color(255, 205, 60);
                }
                shootTimer = 90 + rnd.nextInt(80);
                enemies.add(new CabrioletGoose(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, color, (int) hp, shootTimer, elite));
        }
    }

    public void spawnEliteCabriolet() {
        spawnGoose(EnemyType.CABRIOLET, true);
    }

    public void spawnGooseling(double x, double y) {
        x = Math.max(Config.ARENA_MARGIN + 40, Math.min(Config.WIDTH - Config.ARENA_MARGIN - 40, x));
        y = Math.max(Config.ARENA_TOP + 40, Math.min(Config.HEIGHT - Config.ARENA_MARGIN - 40, y));
        double ang = rnd.nextDouble() * Math.PI * 2;
        enemies.add(new Gooseling(x, y, Math.cos(ang) * 7.2, Math.sin(ang) * 7.2));
    }

    private void spawnHealPack() {
        double minX = Config.ARENA_MARGIN + 60;
        double maxX = Config.WIDTH - Config.ARENA_MARGIN - 60;
        double minY = Config.ARENA_TOP + 60;
        double maxY = Config.HEIGHT - Config.ARENA_MARGIN - 60;
        heals.add(new HealPack(minX + rnd.nextDouble() * (maxX - minX), minY + rnd.nextDouble() * (maxY - minY)));
    }

    private void spawnHealPackAt(double x, double y) {
        x = Math.max(Config.ARENA_MARGIN + 40, Math.min(Config.WIDTH - Config.ARENA_MARGIN - 40, x));
        y = Math.max(Config.ARENA_TOP + 40, Math.min(Config.HEIGHT - Config.ARENA_MARGIN - 40, y));
        heals.add(new HealPack(x, y));
    }

    private void spawnPowerUpAt(double x, double y) {
        PowerUpType[] types = PowerUpType.values();
        powerUps.add(new PowerUp(x, y, types[rnd.nextInt(types.length)]));
    }

    public int getCarsNeededForBoss() {
        return 10 + (wave - 1) * 2;
    }

    // ==================== Игровой цикл ====================

    @Override
    public void actionPerformed(ActionEvent e) {
        tick++;
        if (state == GameState.PLAYING) {
            updateGame();
        }
        updateVisualEffects();
        sound.setMusic(state == GameState.PLAYING, boss != null);
        repaint();
    }

    private void updateGame() {
        player.update(this);
        updateEnemies();
        if (boss != null) boss.update(this);
        updateBullets();
        updateOil();
        updatePickupsAndProps();
        updateCombo();
        maintenance();
    }

    private void updateEnemies() {
        for (Enemy en : enemies) {
            en.update(this);
        }

        // Контактный урон и отскок
        for (Enemy en : enemies) {
            if (en.isDead()) continue;
            double d = Math.hypot(player.getX() - en.getX(), player.getY() - en.getY());
            if (d < en.getRadius() + 16) {
                damagePlayer(en.contactDamage(), en.contactMessage());
                double pushAng = Math.atan2(en.getY() - player.getY(), en.getX() - player.getX());
                en.knock(Math.cos(pushAng) * 6, Math.sin(pushAng) * 6, 0);
                en.knockForward(4);
            }
        }

        enemies.removeIf(Enemy::isDead);
    }

    private void updateBullets() {
        Iterator<Bullet> it = bullets.iterator();
        while (it.hasNext()) {
            Bullet b = it.next();
            b.update(this);
            if (b.isDead()) {
                if (b.rocket) rocketExplosion(b);
                it.remove();
                continue;
            }
            if (b.fromPlayer) {
                if (playerBulletHit(b)) it.remove();
            } else {
                if (enemyBulletHit(b)) it.remove();
            }
        }
    }

    /** Возвращает true, если пуля игрока поглощена. */
    private boolean playerBulletHit(Bullet b) {
        // Колонны-укрытия
        for (Column c : columns) {
            if (!c.isDead() && circleHit(b, c.getX(), c.getY(), c.radius)) {
                c.takeDamage(this, b.damage);
                spawnParticles(b.getX(), b.getY(), 6, new Color(180, 180, 190));
                if (!b.pierce) return true;
            }
        }
        // Взрывные бочки
        for (Barrel bar : barrels) {
            if (!bar.isDead() && circleHit(b, bar.getX(), bar.getY(), 22)) {
                explodeBarrel(bar);
                if (!b.pierce) return true;
            }
        }
        // Гуси
        for (Enemy en : enemies) {
            if (en.isDead()) continue;
            if (!circleHit(b, en.getX(), en.getY(), en.getRadius())) continue;
            if (b.hasPierced(en)) continue;

            if (en instanceof ArmoredTruckGoose && !b.pierce) {
                // Толстая броня: пуля отскакивает с искрами
                ricochetOffArmor(en, b);
            } else {
                b.markPierced(en);
                en.takeDamage(this, b.damage, b.getX(), b.getY());
                if (b.knockback > 0) {
                    double spd = Math.max(1, Math.hypot(b.vx, b.vy));
                    en.knock(b.vx / spd * b.knockback, b.vy / spd * b.knockback, 25);
                }
            }
            if (!b.pierce) return true;
        }
        // Босс
        if (boss != null && !boss.isDead() && !b.hitBoss
                && circleHit(b, boss.getX(), boss.getY(), boss.getRadius())) {
            b.hitBoss = true;
            boss.takeDamage(this, Math.max(10, b.damage - 3));
            spawnParticles(b.getX(), b.getY(), 9, new Color(255, 220, 80));
            sound.play(SoundEngine.SoundType.HIT);
            if (!b.pierce) return true;
        }
        return false;
    }

    private void ricochetOffArmor(Enemy en, Bullet b) {
        double nx = b.getX() - en.getX(), ny = b.getY() - en.getY();
        double d = Math.max(1, Math.hypot(nx, ny));
        nx /= d;
        ny /= d;
        double dot = b.vx * nx + b.vy * ny;
        b.vx = b.vx - 2 * dot * nx + (rnd.nextDouble() - 0.5) * 1.6;
        b.vy = b.vy - 2 * dot * ny + (rnd.nextDouble() - 0.5) * 1.6;
        // Вынести пулю за границу брони
        b.setPosition(en.getX() + nx * (en.getRadius() + 8), en.getY() + ny * (en.getRadius() + 8));
        // Броня гасит урон
        b.damage = Math.max(4, (int) (b.damage * 0.35));
        en.takeDamage(this, 6, b.getX(), b.getY());
        spawnParticles(b.getX(), b.getY(), 10, new Color(255, 250, 160));
        spawnParticles(b.getX(), b.getY(), 5, Color.WHITE);
        sound.play(SoundEngine.SoundType.HIT);
        addFloatingText(b.getX(), b.getY() - 12, "РИКОШЕТ!", new Color(255, 250, 160));
    }

    /** Возвращает true, если пуля гуся поглощена. */
    private boolean enemyBulletHit(Bullet b) {
        for (Column c : columns) {
            if (!c.isDead() && circleHit(b, c.getX(), c.getY(), c.radius)) {
                c.takeDamage(this, b.damage);
                return true;
            }
        }
        for (Barrel bar : barrels) {
            if (!bar.isDead() && circleHit(b, bar.getX(), bar.getY(), 22)) {
                explodeBarrel(bar);
                return true;
            }
        }
        if (!player.isDashing() && player.getHitInvuln() == 0
                && circleHit(b, player.getX(), player.getY(), 20)) {
            if (b.rocket) {
                rocketExplosion(b);
            } else {
                damagePlayer(b.damage, "ПОПАДАНИЕ ГУСЯ!");
            }
            return true;
        }
        return false;
    }

    private boolean circleHit(Bullet b, double x, double y, double radius) {
        return Math.hypot(b.getX() - x, b.getY() - y) < radius + b.size / 2;
    }

    private void rocketExplosion(Bullet b) {
        addShockwave(b.getX(), b.getY(), b.explodeRadius, new Color(255, 140, 50));
        spawnParticles(b.getX(), b.getY(), 30, new Color(255, 120, 40));
        spawnParticles(b.getX(), b.getY(), 14, Color.YELLOW);
        sound.play(SoundEngine.SoundType.EXPLOSION);
        shake(14);
        double d = Math.hypot(player.getX() - b.getX(), player.getY() - b.getY());
        if (d < b.explodeRadius) {
            damagePlayer(24, "РАКЕТА ГУСЯ!");
        }
        for (Column c : columns) {
            if (!c.isDead() && Math.hypot(c.getX() - b.getX(), c.getY() - b.getY()) < b.explodeRadius) {
                c.takeDamage(this, 60);
            }
        }
    }

    private void explodeBarrel(Barrel bar) {
        if (bar.isDead()) return;
        bar.kill();
        double bx = bar.getX(), by = bar.getY();
        triggerExplosion(bx, by, 60, new Color(255, 120, 40));
        addShockwave(bx, by, 190, new Color(255, 160, 40));
        sound.play(SoundEngine.SoundType.EXPLOSION);
        shake(16);
        addFloatingText(bx, by - 30, "БУМ!", new Color(255, 160, 40));

        for (Enemy en : enemies) {
            if (!en.isDead() && Math.hypot(en.getX() - bx, en.getY() - by) < 180) {
                en.takeDamage(this, 130, en.getX(), en.getY());
            }
        }
        if (boss != null && !boss.isDead() && Math.hypot(boss.getX() - bx, boss.getY() - by) < 200) {
            boss.takeDamage(this, 120);
            addFloatingText(boss.getX(), boss.getY() - 70, "БУМ ПО ЯНУ!", new Color(255, 160, 40));
        }
        if (!player.isDashing() && player.getHitInvuln() == 0
                && Math.hypot(player.getX() - bx, player.getY() - by) < 170) {
            damagePlayer(35, "ВЗРЫВ БОЧКИ!");
        }
        for (Column c : columns) {
            if (!c.isDead() && Math.hypot(c.getX() - bx, c.getY() - by) < 190) {
                c.takeDamage(this, 200);
            }
        }
        // Цепная детонация
        for (Barrel other : new ArrayList<>(barrels)) {
            if (!other.isDead() && Math.hypot(other.getX() - bx, other.getY() - by) < 180) {
                explodeBarrel(other);
            }
        }
    }

    private void updateOil() {
        for (OilBottle ob : oilBottles) ob.update(this);
        oilBottles.removeIf(Entity::isDead);

        for (OilPuddle pd : oilPuddles) {
            pd.update(this);
            if (pd.burning && tick % 20 == 0
                    && !player.isDashing() && player.getHitInvuln() == 0
                    && Math.hypot(player.getX() - pd.getX(), player.getY() - pd.getY()) < pd.radius * 0.95) {
                damagePlayer(1, "КИПЯЩЕЕ МАСЛО!");
            }
        }
        oilPuddles.removeIf(Entity::isDead);
    }

    private void updatePickupsAndProps() {
        // Аптечки: раз в 12-14 секунд + редко падают с броневиков
        healSpawnTimer--;
        if (healSpawnTimer <= 0 && heals.size() < 2) {
            spawnHealPack();
            healSpawnTimer = 720 + rnd.nextInt(120);
        }
        Iterator<HealPack> hit = heals.iterator();
        while (hit.hasNext()) {
            HealPack h = hit.next();
            h.life--;
            double d = Math.hypot(player.getX() - h.getX(), player.getY() - h.getY());
            if (player.getMagnetTimer() > 0 && d < 420 && d > 1) {
                double nx = (player.getX() - h.getX()) / d, ny = (player.getY() - h.getY()) / d;
                h.setPosition(h.getX() + nx * 5.0, h.getY() + ny * 5.0);
            }
            if (h.life <= 0) {
                hit.remove();
            } else if (d < 32) {
                player.heal(HealPack.HEAL_AMOUNT);
                hit.remove();
                spawnParticles(h.getX(), h.getY(), 18, new Color(60, 255, 120));
                sound.play(SoundEngine.SoundType.HEAL);
                addFloatingText(h.getX(), h.getY() - 12, "+" + HealPack.HEAL_AMOUNT + " HP", new Color(80, 255, 130));
            }
        }

        // Бонусы
        powerUpSpawnTimer--;
        if (powerUpSpawnTimer <= 0 && powerUps.size() < 2) {
            double minX = Config.ARENA_MARGIN + 60, maxX = Config.WIDTH - Config.ARENA_MARGIN - 60;
            double minY = Config.ARENA_TOP + 60, maxY = Config.HEIGHT - Config.ARENA_MARGIN - 60;
            spawnPowerUpAt(minX + rnd.nextDouble() * (maxX - minX), minY + rnd.nextDouble() * (maxY - minY));
            powerUpSpawnTimer = 520;
        }
        Iterator<PowerUp> pit = powerUps.iterator();
        while (pit.hasNext()) {
            PowerUp p = pit.next();
            p.life--;
            double d = Math.hypot(player.getX() - p.getX(), player.getY() - p.getY());
            if (player.getMagnetTimer() > 0 && d < 420 && d > 1) {
                double nx = (player.getX() - p.getX()) / d, ny = (player.getY() - p.getY()) / d;
                p.setPosition(p.getX() + nx * 5.0, p.getY() + ny * 5.0);
            }
            if (p.life <= 0) {
                pit.remove();
            } else if (d < 32) {
                player.applyPowerUp(p.type);
                spawnParticles(p.getX(), p.getY(), 20, p.type.color);
                sound.play(SoundEngine.SoundType.POWERUP);
                addFloatingText(p.getX() - 20, p.getY() - 12, p.type.label + "!", p.type.color);
                pit.remove();
            }
        }

        // Взрывные бочки
        barrelSpawnTimer--;
        if (barrelSpawnTimer <= 0 && barrels.size() < 3) {
            spawnBarrel();
            barrelSpawnTimer = 540;
        }
        barrels.removeIf(Barrel::isDead);
        columns.removeIf(Column::isDead);
    }

    private void updateCombo() {
        if (comboTimer > 0) {
            comboTimer--;
            if (comboTimer == 0) comboKills = 0;
        }
    }

    public int comboMultiplier() {
        return comboKills >= 10 ? 5 : comboKills >= 6 ? 3 : comboKills >= 3 ? 2 : 1;
    }

    private void maintenance() {
        int target = (boss != null) ? 3 : Math.min(7, 5 + (wave - 1) / 2);
        int regular = 0;
        for (Enemy en : enemies) {
            if (!(en instanceof Gooseling)) regular++;
        }
        while (regular < target) {
            spawnGoose(null, false);
            regular++;
        }

        if (carsDestroyed >= getCarsNeededForBoss() && !bossSpawned && boss == null) {
            spawnBoss();
        }
    }

    private void spawnBoss() {
        bossSpawned = true;
        int kind = wave % 3;
        if (kind == 2) {
            boss = new MegaGooseLimo(Config.WIDTH / 2.0, Config.ARENA_TOP + 150, 1600 + (wave - 1) * 300);
            addFloatingText(Config.WIDTH / 2.0, Config.HEIGHT / 2.0 - 140,
                    "ГУСЬ: ГАК-ГАК! ЛИМУЗИН РАЗГОНЯЕТСЯ!", new Color(255, 120, 180), true);
        } else {
            boolean elite = (kind == 0);
            int hp = (int) ((1500 + (wave - 1) * 300) * (elite ? 1.15 : 1));
            boss = new BossYan(Config.WIDTH / 2.0, Config.ARENA_TOP + 120, hp, elite);
            addFloatingText(Config.WIDTH / 2.0, Config.HEIGHT / 2.0 - 140,
                    elite ? "ЯН: Я ВЕРНУЛСЯ... С ЭЛИТОЙ!" : "ЯН: ПОПРОБУЙ ПОДСОЛНЕЧНОГО!",
                    new Color(255, 220, 50), true);
            if (elite) {
                spawnEliteCabriolet();
                spawnEliteCabriolet();
            }
        }
        shake(24);
        addShockwave(boss.getX(), boss.getY(), 360, new Color(255, 215, 0));
        addFloatingText(Config.WIDTH / 2.0, Config.HEIGHT / 2.0 - 190, "⚠ ВОЛНА " + wave + ": БОСС! ⚠",
                new Color(255, 220, 50), true);
        sound.play(SoundEngine.SoundType.BOSS_SPAWN);
    }

    // ==================== Награды, урон, прокачка ====================

    public void killEnemy(Enemy en) {
        if (en.isDead()) return;
        en.kill();
        if (!(en instanceof Gooseling)) carsDestroyed++;
        totalCarsDestroyed++;

        comboKills++;
        comboTimer = 160;
        int mult = comboMultiplier();
        int pts = (int) Math.round(en.scoreValue() * difficulty.scoreMult) * mult;
        addScore(pts);

        triggerExplosion(en.getX(), en.getY(), 48, en.getColor());
        sound.play(SoundEngine.SoundType.EXPLOSION);
        String msg = "ГУСЬ УНИЧТОЖЕН! +" + pts + (mult > 1 ? " (x" + mult + ")" : "");
        addFloatingText(en.getX(), en.getY(), msg, Color.YELLOW);

        player.addUltCharge(en instanceof Gooseling ? 6 : 12);

        double dropChance = (en instanceof ArmoredTruckGoose) ? 0.5 : 0.22;
        if (rnd.nextDouble() < dropChance) spawnPowerUpAt(en.getX(), en.getY());
        if (en instanceof ArmoredTruckGoose && rnd.nextDouble() < 0.15) spawnHealPackAt(en.getX(), en.getY());
    }

    public void onBossDefeated(Boss b) {
        triggerExplosion(b.getX(), b.getY(), 150, new Color(255, 215, 0));
        addShockwave(b.getX(), b.getY(), 480, Color.WHITE);
        sound.play(SoundEngine.SoundType.VICTORY);

        int bonus = (int) Math.round((2500 + (wave - 1) * 500) * difficulty.scoreMult);
        addScore(bonus);
        addFloatingText(Config.WIDTH / 2.0, Config.HEIGHT / 2.0 - 20,
                "🏆 БОСС ПОБЕЖДЕН! +" + bonus + " 🏆", new Color(255, 240, 80), true);

        player.heal(25);
        boss = null;
        wave++;
        carsDestroyed = 0;
        bossSpawned = false;
        rollUpgrades();
        clearInputs();
        state = GameState.UPGRADE;
    }

    private void rollUpgrades() {
        List<UpgradeType> pool = new ArrayList<>();
        for (UpgradeType u : UpgradeType.values()) {
            if (u.canPick(player)) pool.add(u);
        }
        Collections.shuffle(pool, rnd);
        while (pool.size() < 3) pool.add(UpgradeType.ARMOR_VEST);
        upgradeChoices = pool.subList(0, 3).toArray(new UpgradeType[0]);
        Arrays.fill(upgradeCardRects, null);
    }

    public void pickUpgrade(int idx) {
        if (state != GameState.UPGRADE || idx < 0 || idx >= upgradeChoices.length) return;
        UpgradeType u = upgradeChoices[idx];
        if (u == null) return;
        u.applyTo(player);
        player.grantUpgrade(u);
        sound.play(SoundEngine.SoundType.POWERUP);

        // Восстановить укрытия и патроны к новой волне
        columns.removeIf(Column::isDead);
        spawnColumns();
        player.refillAmmo();
        clearInputs();
        state = GameState.PLAYING;
        addFloatingText(Config.WIDTH / 2.0, Config.HEIGHT / 2.0 - 60,
                "НАЧИНАЕТСЯ ВОЛНА " + wave + "!", new Color(0, 245, 255), true);
    }

    public void addScore(int pts) {
        score += pts;
        if (score > highScore) {
            highScore = score;
            saveHighScore();
        }
    }

    public void damagePlayer(int baseDmg, String msg) {
        if (state != GameState.PLAYING) return;
        if (player.isDashing() || player.getHitInvuln() > 0) return;

        if (player.absorbWithShield()) {
            addShockwave(player.getX(), player.getY(), 70, new Color(0, 230, 255));
            spawnParticles(player.getX(), player.getY(), 8, new Color(0, 230, 255));
            sound.play(SoundEngine.SoundType.HIT);
            addFloatingText(player.getX(), player.getY() - 28, "БЛОК ЩИТОМ!", new Color(0, 235, 255));
            player.setHitInvuln(15);
            return;
        }

        int dmg = Math.max(1, (int) Math.round(baseDmg * difficulty.dmgMult));
        player.damage(dmg);
        shakeIntensity = Math.min(24, shakeIntensity + 11);
        spawnParticles(player.getX(), player.getY(), 15, Color.RED);
        sound.play(SoundEngine.SoundType.PLAYER_HURT);
        addFloatingText(player.getX(), player.getY() - 28, msg + " -" + dmg + " HP", new Color(255, 80, 80));
        comboKills = 0;
        comboTimer = 0;
        player.setHitInvuln(30);

        if (player.getHp() <= 0) {
            triggerExplosion(player.getX(), player.getY(), 90, Color.RED);
            sound.play(SoundEngine.SoundType.EXPLOSION);
            state = GameState.GAME_OVER;
            saveHighScore();
            clearInputs();
        }
    }

    // ==================== Эффекты ====================

    public void shake(double intensity) {
        shakeIntensity = Math.min(26, shakeIntensity + intensity);
    }

    public void triggerExplosion(double x, double y, int count, Color color) {
        shake(11);
        addShockwave(x, y, 150, color);
        spawnParticles(x, y, count, color);
        spawnParticles(x, y, count / 2, Color.YELLOW);
    }

    public void spawnParticles(double x, double y, int count, Color color) {
        if (particles.size() >= MAX_PARTICLES) return;
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            double spd = 1.4 + rnd.nextDouble() * 6.5;
            particles.add(new Particle(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd,
                    3 + rnd.nextDouble() * 5, 22 + rnd.nextInt(25), color));
        }
    }

    public void addSmoke(double x, double y) {
        particles.add(new Particle(x, y, (rnd.nextDouble() - 0.5) * 0.7, -0.9 - rnd.nextDouble() * 0.9,
                7 + rnd.nextDouble() * 7, 30 + rnd.nextInt(22), new Color(45, 45, 52, 170), 0.985));
    }

    public void addFloatingText(double x, double y, String text, Color color) {
        if (texts.size() >= MAX_TEXTS) texts.remove(0);
        texts.add(new FloatingText(x, y, text, color));
    }

    public void addFloatingText(double x, double y, String text, Color color, boolean centered) {
        if (texts.size() >= MAX_TEXTS) texts.remove(0);
        texts.add(new FloatingText(x, y, text, color, centered));
    }

    public void addShockwave(double x, double y, double maxRadius, Color color) {
        shockwaves.add(new Shockwave(x, y, maxRadius, color));
    }

    public void addBullet(Bullet b) {
        if (bullets.size() >= MAX_BULLETS) return;
        bullets.add(b);
    }

    public void playSound(SoundEngine.SoundType type) {
        sound.play(type);
    }

    public void addOilBottle(OilBottle b) {
        oilBottles.add(b);
    }

    public void addOilPuddle(OilPuddle p) {
        oilPuddles.add(p);
    }

    public void addTrack(TireTrack t) {
        if (tracks.size() >= MAX_TRACKS) tracks.remove(0);
        tracks.add(t);
    }

    public void addShell(ShellCasing s) {
        if (shells.size() >= MAX_SHELLS) shells.remove(0);
        shells.add(s);
    }

    public boolean isPlayerInOil(double x, double y) {
        for (OilPuddle p : oilPuddles) {
            if (Math.hypot(x - p.getX(), y - p.getY()) < p.radius) return true;
        }
        return false;
    }

    private void updateVisualEffects() {
        if (shakeIntensity > 0.3) shakeIntensity *= 0.86;
        particles.removeIf(Particle::update);
        shells.removeIf(ShellCasing::update);
        tracks.removeIf(TireTrack::update);
        shockwaves.removeIf(Shockwave::update);
        texts.removeIf(FloatingText::update);
    }

    // ==================== Отрисовка ====================

    private double viewScale() {
        double s = Math.min(getWidth() / (double) Config.WIDTH, getHeight() / (double) Config.HEIGHT);
        return s > 0 ? s : 1;
    }

    private double viewOffX() {
        return (getWidth() - Config.WIDTH * viewScale()) / 2.0;
    }

    private double viewOffY() {
        return (getHeight() - Config.HEIGHT * viewScale()) / 2.0;
    }

    private void ensureWorldImage() {
        if (worldImage == null) {
            worldImage = new BufferedImage(Config.WIDTH, Config.HEIGHT, BufferedImage.TYPE_INT_RGB);
            worldG = worldImage.createGraphics();
            worldG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            worldG.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
    }

    /**
     * Весь мир рисуется один раз в буфер 1600x900, затем на экран уходит
     * ОДИН масштабированный drawImage. Раньше каждый примитив масштабировался
     * на лету через g2.scale() — это вынуждало Swing рендерить всё программно
     * и сильно роняло FPS.
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        ensureWorldImage();

        renderWorld(worldG);

        Graphics2D g2 = (Graphics2D) g;
        g2.drawImage(worldImage, (int) viewOffX(), (int) viewOffY(),
                (int) (Config.WIDTH * viewScale()), (int) (Config.HEIGHT * viewScale()), null);

        long now = System.nanoTime();
        framesInSecond++;
        if (now - fpsWindowStart >= 1_000_000_000L) {
            fps = framesInSecond;
            framesInSecond = 0;
            fpsWindowStart = now;
        }
    }

    private void renderWorld(Graphics2D g2) {
        g2.setTransform(IDENTITY);
        g2.setClip(0, 0, Config.WIDTH, Config.HEIGHT);
        g2.setColor(new Color(10, 12, 20));
        g2.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        if (shakeIntensity > 0.4) {
            g2.translate((rnd.nextDouble() - 0.5) * shakeIntensity, (rnd.nextDouble() - 0.5) * shakeIntensity);
        }

        drawArena(g2);
        drawTracksAndShells(g2);

        for (OilPuddle p : oilPuddles) p.render(this, g2);
        for (HealPack h : heals) h.render(this, g2);
        for (PowerUp p : powerUps) p.render(this, g2);
        for (Barrel b : barrels) {
            if (!b.isDead()) b.render(this, g2);
        }
        for (Column c : columns) {
            if (!c.isDead()) c.render(this, g2);
        }
        for (Enemy en : enemies) en.render(this, g2);
        if (boss != null) boss.render(this, g2);
        player.render(this, g2);
        for (Bullet b : bullets) b.render(this, g2);
        for (OilBottle ob : oilBottles) ob.render(this, g2);

        drawEffects(g2);
        drawCrosshair(g2);
        HUD.drawHud(this, g2);

        if (state == GameState.MENU) {
            HUD.drawMenu(this, g2);
        } else if (state == GameState.PAUSED) {
            HUD.drawOverlay(this, g2, "ПАУЗА", "P или ESC — продолжить  |  M — вкл/выкл звук и музыку");
        } else if (state == GameState.UPGRADE) {
            HUD.drawUpgradeScreen(this, g2);
        } else if (state == GameState.GAME_OVER) {
            HUD.drawOverlay(this, g2, "ПОРАЖЕНИЕ — СЧЕТ: " + score,
                    "Волна: " + wave + "  |  Уничтожено гусей: " + totalCarsDestroyed
                            + "  |  ENTER — реванш  |  ESC — выход из игры");
        }
    }

    private void drawArena(Graphics2D g2) {
        g2.setColor(new Color(18, 22, 36));
        g2.fillRect(0, 0, Config.WIDTH, Config.ARENA_TOP);

        g2.setColor(new Color(24, 32, 52));
        g2.setStroke(new BasicStroke(1f));
        for (int x = Config.ARENA_MARGIN; x <= Config.WIDTH - Config.ARENA_MARGIN; x += 55) {
            g2.drawLine(x, Config.ARENA_TOP, x, Config.HEIGHT - Config.ARENA_MARGIN);
        }
        for (int y = Config.ARENA_TOP; y <= Config.HEIGHT - Config.ARENA_MARGIN; y += 55) {
            g2.drawLine(Config.ARENA_MARGIN, y, Config.WIDTH - Config.ARENA_MARGIN, y);
        }

        g2.setColor(new Color(0, 235, 255));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRect(Config.ARENA_MARGIN, Config.ARENA_TOP,
                Config.WIDTH - Config.ARENA_MARGIN * 2, Config.HEIGHT - Config.ARENA_TOP - Config.ARENA_MARGIN);
    }

    private void drawTracksAndShells(Graphics2D g2) {
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (TireTrack t : tracks) {
            float alpha = Math.min(1f, t.life / 160f);
            g2.setColor(new Color(t.color.getRed(), t.color.getGreen(), t.color.getBlue(),
                    (int) (t.color.getAlpha() * alpha)));
            g2.drawLine((int) t.x1, (int) t.y1, (int) t.x2, (int) t.y2);
        }

        for (ShellCasing s : shells) {
            float alpha = Math.min(1f, s.life / 20f);
            AffineTransform old = g2.getTransform();
            g2.translate(s.x, s.y);
            g2.rotate(s.angle);
            g2.setColor(new Color(245, 195, 50, (int) (alpha * 230)));
            g2.fillRect(-3, -1, 6, 3);
            g2.setTransform(old);
        }
    }

    private void drawEffects(Graphics2D g2) {
        for (Shockwave s : shockwaves) {
            float alpha = (float) Math.max(0, 1.0 - s.radius / s.maxRadius);
            g2.setColor(new Color(s.color.getRed() / 255f, s.color.getGreen() / 255f, s.color.getBlue() / 255f, alpha));
            g2.setStroke(new BasicStroke(3.5f));
            tmpEllipse.setFrame(s.x - s.radius, s.y - s.radius, s.radius * 2, s.radius * 2);
            g2.draw(tmpEllipse);
        }
        for (Particle p : particles) {
            float alpha = (float) Math.max(0, p.life / p.maxLife);
            g2.setColor(new Color(p.color.getRed() / 255f, p.color.getGreen() / 255f, p.color.getBlue() / 255f, alpha));
            tmpEllipse.setFrame(p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
            g2.fill(tmpEllipse);
        }
        for (FloatingText t : texts) {
            if (t.centered) {
                g2.setFont(Fonts.get(Font.BOLD, 26));
                int w = g2.getFontMetrics().stringWidth(t.text);
                g2.setColor(t.color);
                g2.drawString(t.text, (int) t.x - w / 2, (int) t.y);
            } else {
                g2.setFont(Fonts.get(Font.BOLD, 14));
                g2.setColor(t.color);
                g2.drawString(t.text, (int) t.x - 30, (int) t.y);
            }
        }
    }

    private void drawCrosshair(Graphics2D g2) {
        int mx = (int) mouseX, my = (int) mouseY;
        g2.setColor(new Color(255, 220, 50, 210));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(mx - 12, my - 12, 24, 24);
        g2.drawLine(mx - 17, my, mx + 17, my);
        g2.drawLine(mx, my - 17, mx, my + 17);
    }

    // ==================== Ввод ====================

    private void exitGame() {
        timer.stop();
        sound.setMusic(false, false);
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispose();
        }
        System.exit(0);
    }

    private void clearInputs() {
        if (player != null) {
            player.up = player.down = player.left = player.right = false;
            player.shootHeld = false;
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_M) {
            sound.toggleMute();
            return;
        }
        // Выход из игры: в меню или на экране поражения
        if (k == KeyEvent.VK_ESCAPE && (state == GameState.MENU || state == GameState.GAME_OVER)) {
            exitGame();
            return;
        }
        if (state == GameState.MENU) {
            if (k == KeyEvent.VK_1) difficulty = Difficulty.EASY;
            else if (k == KeyEvent.VK_2) difficulty = Difficulty.NORMAL;
            else if (k == KeyEvent.VK_3) difficulty = Difficulty.HARD;
        }
        if (state == GameState.UPGRADE) {
            if (k == KeyEvent.VK_1) pickUpgrade(0);
            else if (k == KeyEvent.VK_2) pickUpgrade(1);
            else if (k == KeyEvent.VK_3) pickUpgrade(2);
            return;
        }
        if (k == KeyEvent.VK_ENTER && (state == GameState.MENU || state == GameState.GAME_OVER)) {
            resetGame();
            state = GameState.PLAYING;
        } else if ((k == KeyEvent.VK_P || k == KeyEvent.VK_ESCAPE)
                && (state == GameState.PLAYING || state == GameState.PAUSED)) {
            state = (state == GameState.PLAYING) ? GameState.PAUSED : GameState.PLAYING;
            clearInputs();
        } else if (k == KeyEvent.VK_W || k == KeyEvent.VK_UP) player.up = true;
        else if (k == KeyEvent.VK_S || k == KeyEvent.VK_DOWN) player.down = true;
        else if (k == KeyEvent.VK_A || k == KeyEvent.VK_LEFT) player.left = true;
        else if (k == KeyEvent.VK_D || k == KeyEvent.VK_RIGHT) player.right = true;
        else if (k == KeyEvent.VK_F) player.shootHeld = true;
        else if (k == KeyEvent.VK_R && state == GameState.PLAYING) player.requestReload();
        else if (k == KeyEvent.VK_Q && state == GameState.PLAYING) player.activateUlt(this);
        else if ((k == KeyEvent.VK_SHIFT || k == KeyEvent.VK_SPACE) && state == GameState.PLAYING) {
            player.triggerDash(this);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_W || k == KeyEvent.VK_UP) player.up = false;
        else if (k == KeyEvent.VK_S || k == KeyEvent.VK_DOWN) player.down = false;
        else if (k == KeyEvent.VK_A || k == KeyEvent.VK_LEFT) player.left = false;
        else if (k == KeyEvent.VK_D || k == KeyEvent.VK_RIGHT) player.right = false;
        else if (k == KeyEvent.VK_F) player.shootHeld = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void mousePressed(MouseEvent e) {
        updateMouse(e);
        if (state == GameState.UPGRADE && e.getButton() == MouseEvent.BUTTON1) {
            for (int i = 0; i < upgradeCardRects.length; i++) {
                Rectangle r = upgradeCardRects[i];
                if (r != null && r.contains(mouseX, mouseY)) {
                    pickUpgrade(i);
                    return;
                }
            }
            return;
        }
        if (e.getButton() == MouseEvent.BUTTON1) {
            player.shootHeld = true;
        } else if (e.getButton() == MouseEvent.BUTTON3 && state == GameState.PLAYING) {
            player.requestDoubleShot();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) player.shootHeld = false;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        updateMouse(e);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        updateMouse(e);
    }

    private void updateMouse(MouseEvent e) {
        mouseX = (e.getX() - viewOffX()) / viewScale();
        mouseY = (e.getY() - viewOffY()) / viewScale();
    }

    @Override
    public void focusGained(FocusEvent e) {
    }

    @Override
    public void focusLost(FocusEvent e) {
        clearInputs();
    }

    // ==================== Доступ для сущностей и HUD ====================

    public Player getPlayer() {
        return player;
    }

    public Random getRnd() {
        return rnd;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getWave() {
        return wave;
    }

    public long getTick() {
        return tick;
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<Column> getColumns() {
        return columns;
    }

    public Boss getBoss() {
        return boss;
    }

    public SoundEngine getSound() {
        return sound;
    }

    public GameState getState() {
        return state;
    }

    public int getScore() {
        return score;
    }

    public int getHighScore() {
        return highScore;
    }

    public int getComboKills() {
        return comboKills;
    }

    public int getComboTimer() {
        return comboTimer;
    }

    public int getCarsDestroyed() {
        return carsDestroyed;
    }

    public int getTotalCarsDestroyed() {
        return totalCarsDestroyed;
    }

    public double getMouseX() {
        return mouseX;
    }

    public double getMouseY() {
        return mouseY;
    }

    public int getFps() {
        return fps;
    }

    public UpgradeType[] getUpgradeChoices() {
        return upgradeChoices;
    }

    public Rectangle getUpgradeCardRect(int i) {
        return upgradeCardRects[i];
    }

    public void setUpgradeCardRect(int i, Rectangle r) {
        upgradeCardRects[i] = r;
    }
}
