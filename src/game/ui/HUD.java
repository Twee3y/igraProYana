package game.ui;

import game.Config;
import game.Difficulty;
import game.GamePanel;
import game.UpgradeType;
import game.entity.Boss;
import game.entity.Player;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Отрисовка интерфейса: полоски, счёт, комбо, меню и карточки прокачки. */
public final class HUD {

    private HUD() {
    }

    public static void drawHud(GamePanel game, Graphics2D g2) {
        Player p = game.getPlayer();

        // ----- HP -----
        g2.setFont(Fonts.get(Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        g2.drawString("HP:", 30, 36);
        g2.setColor(Color.DARK_GRAY);
        g2.fillRoundRect(72, 20, 240, 20, 8, 8);
        g2.setColor(p.getHp() > p.getMaxHp() * 0.35 ? new Color(50, 235, 110) : Color.RED);
        g2.fillRoundRect(72, 20, (int) (240 * ((double) p.getHp() / p.getMaxHp())), 20, 8, 8);
        g2.setColor(Color.WHITE);
        g2.drawString(p.getHp() + " / " + p.getMaxHp(), 155, 36);

        // ----- DASH -----
        g2.setFont(Fonts.get(Font.BOLD, 11));
        g2.setColor(Color.WHITE);
        g2.drawString("DASH", 30, 62);
        g2.setColor(Color.DARK_GRAY);
        g2.fillRoundRect(72, 50, 240, 12, 6, 6);
        double dashReady = p.getDashCooldown() == 0 ? 1.0 : 1.0 - (double) p.getDashCooldown() / p.getDashCooldownMax();
        g2.setColor(p.getDashCooldown() == 0 ? new Color(0, 240, 255) : new Color(90, 130, 160));
        g2.fillRoundRect(72, 50, (int) (240 * dashReady), 12, 6, 6);

        // ----- Двойной залп -----
        g2.setColor(Color.WHITE);
        g2.drawString("RMB", 30, 80);
        g2.setColor(Color.DARK_GRAY);
        g2.fillRoundRect(72, 70, 240, 10, 5, 5);
        double dsReady = 1.0 - (double) p.getDoubleShotCooldown() / Config.DOUBLE_SHOT_COOLDOWN;
        g2.setColor(p.getDoubleShotCooldown() == 0 ? new Color(255, 240, 120) : new Color(120, 115, 80));
        g2.fillRoundRect(72, 70, (int) (240 * Math.max(0, dsReady)), 10, 5, 5);

        // ----- Ульта -----
        g2.setColor(Color.WHITE);
        g2.drawString("Q", 30, 98);
        g2.setColor(Color.DARK_GRAY);
        g2.fillRoundRect(72, 88, 240, 10, 5, 5);
        if (p.getUltTimer() > 0) {
            g2.setColor(new Color(255, 230, 80));
            g2.fillRoundRect(72, 88, 240, 10, 5, 5);
        } else {
            g2.setColor(p.isUltReady() ? new Color(255, 230, 80) : new Color(150, 130, 60));
            g2.fillRoundRect(72, 88, (int) (240 * ((double) p.getUltCharge() / Config.ULT_MAX_CHARGE)), 10, 5, 5);
        }

        // ----- Счёт и комбо -----
        g2.setFont(Fonts.get(Font.BOLD, 17));
        g2.setColor(new Color(255, 225, 70));
        g2.drawString("SCORE: " + game.getScore() + "   BEST: " + game.getHighScore(), 360, 36);
        if (game.getComboKills() >= 3) {
            g2.setColor(new Color(255, 140, 40));
            g2.setFont(Fonts.get(Font.BOLD, 20));
            g2.drawString("КОМБО x" + game.comboMultiplier(), 360, 64);
            g2.setColor(Color.DARK_GRAY);
            g2.fillRect(470, 48, 120, 8);
            g2.setColor(new Color(255, 140, 40));
            g2.fillRect(470, 48, (int) (120 * (game.getComboTimer() / 160.0)), 8);
        }

        // ----- Волна / босс -----
        g2.setFont(Fonts.get(Font.BOLD, 15));
        g2.setColor(new Color(0, 240, 255));
        int needed = game.getCarsNeededForBoss();
        Boss boss = game.getBoss();
        String waveInfo = (boss != null)
                ? "ВОЛНА " + game.getWave() + "  |  БОСС НА АРЕНЕ!"
                : "ВОЛНА " + game.getWave() + "  |  ДО БОССА: "
                + Math.min(needed, game.getCarsDestroyed()) + " / " + needed;
        g2.drawString(waveInfo, 560, 92);

        // ----- Бонусы -----
        int bx = 880;
        g2.setFont(Fonts.get(Font.BOLD, 12));
        if (p.getShieldHits() > 0) {
            bx = drawBuffTag(g2, bx, 92, "ЩИТ x" + p.getShieldHits(), new Color(0, 230, 255)) + 14;
        }
        if (p.getRapidFireTimer() > 0) {
            bx = drawBuffTag(g2, bx, 92, "СКОРОСТР " + (p.getRapidFireTimer() / 60 + 1) + "с", new Color(255, 175, 40)) + 14;
        }
        if (p.getShotgunTimer() > 0) {
            bx = drawBuffTag(g2, bx, 92, "3x ВЫСТРЕЛ " + (p.getShotgunTimer() / 60 + 1) + "с", new Color(255, 80, 180)) + 14;
        }
        if (p.getMagnetTimer() > 0) {
            bx = drawBuffTag(g2, bx, 92, "МАГНИТ " + (p.getMagnetTimer() / 60 + 1) + "с", new Color(175, 100, 255)) + 14;
        }

        // ----- Полоска HP босса -----
        if (boss != null) {
            g2.setFont(Fonts.get(Font.BOLD, 16));
            g2.setColor(boss.isPhaseTwo() ? new Color(255, 95, 50) : new Color(255, 215, 0));
            g2.drawString(boss.isPhaseTwo() ? "БОСС (ФАЗА 2):" : "БОСС:", 940, 36);
            g2.setColor(Color.DARK_GRAY);
            g2.fillRoundRect(1060, 18, 480, 22, 10, 10);
            g2.setColor(boss.isPhaseTwo() ? new Color(255, 45, 30) : new Color(255, 85, 50));
            g2.fillRoundRect(1060, 18, (int) (480 * ((double) boss.getHp() / boss.getMaxHp())), 22, 10, 10);
            g2.setColor(Color.WHITE);
            g2.drawString(boss.getHp() + " / " + boss.getMaxHp(), 1260, 36);
        }

        // ----- Звук / сложность -----
        g2.setFont(Fonts.get(Font.BOLD, 13));
        boolean muted = game.getSound().isMuted();
        g2.setColor(muted ? new Color(255, 100, 100) : new Color(150, 235, 180));
        g2.drawString("[M] ЗВУК: " + (muted ? "ВЫКЛ" : "ВКЛ") + "  |  " + game.getDifficulty().label, 1250, 92);

        // ----- FPS (внизу экрана, под ареной) -----
        g2.setFont(Fonts.get(Font.BOLD, 13));
        String fpsText = "FPS: " + game.getFps();
        int fw = g2.getFontMetrics().stringWidth(fpsText);
        g2.setColor(game.getFps() >= 45 ? new Color(150, 235, 180) : new Color(255, 140, 90));
        g2.drawString(fpsText, Config.WIDTH - fw - 16, Config.HEIGHT - 14);
    }

    private static int drawBuffTag(Graphics2D g2, int x, int y, String text, Color color) {
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 45));
        int w = g2.getFontMetrics().stringWidth(text) + 12;
        g2.fillRoundRect(x, y - 11, w, 16, 6, 6);
        g2.setColor(color);
        g2.drawString(text, x + 6, y + 1);
        return x + w;
    }

    public static void drawMenu(GamePanel game, Graphics2D g2) {
        g2.setColor(new Color(10, 12, 22, 215));
        g2.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        g2.setColor(new Color(0, 245, 255));
        g2.setFont(Fonts.get(Font.BOLD, 40));
        String title = "СУАР ХАСАНОВИЧ vs ГУСИ И БОСС ЯН";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (Config.WIDTH - fm.stringWidth(title)) / 2, Config.HEIGHT / 2 - 120);

        g2.setColor(Color.WHITE);
        g2.setFont(Fonts.get(Font.PLAIN, 17));
        String c1 = "WASD — движение  |  ЛКМ/F — диглы (14 патронов, R — перезарядка)  |  ПКМ — Двойной залп  |  Q — Ульта «Шквал Диглов»";
        fm = g2.getFontMetrics();
        g2.drawString(c1, (Config.WIDTH - fm.stringWidth(c1)) / 2, Config.HEIGHT / 2 - 66);
        String c2 = "Shift/Space — рывок  |  P — пауза  |  M — звук и музыка  |  ESC в меню — выход из игры";
        fm = g2.getFontMetrics();
        g2.drawString(c2, (Config.WIDTH - fm.stringWidth(c2)) / 2, Config.HEIGHT / 2 - 36);

        g2.setFont(Fonts.get(Font.BOLD, 19));
        g2.setColor(new Color(255, 220, 70));
        String diffHeader = "СЛОЖНОСТЬ (клавиши 1, 2, 3):";
        fm = g2.getFontMetrics();
        g2.drawString(diffHeader, (Config.WIDTH - fm.stringWidth(diffHeader)) / 2, Config.HEIGHT / 2 + 14);

        String[] diffNames = {"[1] ЛЕГКО", "[2] НОРМАЛЬНО", "[3] ХАРДКОР"};
        Difficulty[] diffs = Difficulty.values();
        int startX = Config.WIDTH / 2 - 260;
        for (int i = 0; i < 3; i++) {
            boolean sel = (game.getDifficulty() == diffs[i]);
            g2.setColor(sel ? new Color(0, 240, 255) : new Color(130, 145, 170));
            g2.setFont(Fonts.get(sel ? Font.BOLD : Font.PLAIN, 18));
            g2.drawString(diffNames[i], startX + i * 180, Config.HEIGHT / 2 + 54);
        }

        g2.setColor(new Color(80, 255, 140));
        g2.setFont(Fonts.get(Font.BOLD, 26));
        String startText = "НАЖМИ ENTER ДЛЯ СТАРТА";
        fm = g2.getFontMetrics();
        g2.drawString(startText, (Config.WIDTH - fm.stringWidth(startText)) / 2, Config.HEIGHT / 2 + 120);
    }

    public static void drawOverlay(GamePanel game, Graphics2D g2, String title, String subtitle) {
        g2.setColor(new Color(10, 12, 22, 200));
        g2.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);
        g2.setColor(new Color(0, 245, 255));
        g2.setFont(Fonts.get(Font.BOLD, 36));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (Config.WIDTH - fm.stringWidth(title)) / 2, Config.HEIGHT / 2 - 24);

        g2.setColor(Color.WHITE);
        g2.setFont(Fonts.get(Font.PLAIN, 19));
        fm = g2.getFontMetrics();
        g2.drawString(subtitle, (Config.WIDTH - fm.stringWidth(subtitle)) / 2, Config.HEIGHT / 2 + 28);
    }

    /** Экран прокачки: 3 случайные карточки, выбор клавишами 1/2/3 или мышкой. */
    public static void drawUpgradeScreen(GamePanel game, Graphics2D g2) {
        g2.setColor(new Color(8, 10, 18, 220));
        g2.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        g2.setColor(new Color(255, 220, 70));
        g2.setFont(Fonts.get(Font.BOLD, 32));
        String title = "ВОЛНА " + (game.getWave() - 1) + " ПРОЙДЕНА! ВЫБЕРИ УЛУЧШЕНИЕ:";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (Config.WIDTH - fm.stringWidth(title)) / 2, 200);

        g2.setColor(Color.WHITE);
        g2.setFont(Fonts.get(Font.PLAIN, 16));
        String hint = "Клавиши 1 / 2 / 3 или клик мышкой по карточке";
        fm = g2.getFontMetrics();
        g2.drawString(hint, (Config.WIDTH - fm.stringWidth(hint)) / 2, 236);

        UpgradeType[] choices = game.getUpgradeChoices();
        int cw = 340, ch = 300, gap = 40;
        int startX = (Config.WIDTH - (cw * 3 + gap * 2)) / 2;
        int y = 300;

        for (int i = 0; i < 3; i++) {
            UpgradeType u = choices[i];
            if (u == null) continue;
            int x = startX + i * (cw + gap);
            Rectangle rect = new Rectangle(x, y, cw, ch);
            game.setUpgradeCardRect(i, rect);

            boolean hover = rect.contains(game.getMouseX(), game.getMouseY());

            g2.setColor(new Color(24, 30, 48));
            g2.fill(new RoundRectangle2D.Double(x, y, cw, ch, 18, 18));
            g2.setColor(u.color);
            g2.setStroke(new BasicStroke(hover ? 4f : 2.5f));
            g2.draw(new RoundRectangle2D.Double(x, y, cw, ch, 18, 18));

            // Номер клавиши
            g2.setColor(u.color);
            g2.setFont(Fonts.get(Font.BOLD, 44));
            String num = "[" + (i + 1) + "]";
            g2.drawString(num, x + 24, y + 66);

            // Название
            g2.setFont(Fonts.get(Font.BOLD, 22));
            int lw = g2.getFontMetrics().stringWidth(u.label);
            g2.drawString(u.label, x + (cw - lw) / 2, y + 150);

            // Описание (перенос по словам)
            g2.setColor(Color.WHITE);
            g2.setFont(Fonts.get(Font.PLAIN, 16));
            int ly = y + 190;
            for (String line : wrapText(u.description, g2, cw - 50)) {
                int dlw = g2.getFontMetrics().stringWidth(line);
                g2.drawString(line, x + (cw - dlw) / 2, ly);
                ly += 24;
            }
        }
    }

    private static String[] wrapText(String text, Graphics2D g2, int maxWidth) {
        String[] words = text.split(" ");
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            String candidate = cur.length() == 0 ? w : cur + " " + w;
            if (g2.getFontMetrics().stringWidth(candidate) > maxWidth && cur.length() > 0) {
                lines.add(cur.toString());
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(candidate);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines.toArray(new String[0]);
    }
}
