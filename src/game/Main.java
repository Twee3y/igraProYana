package game;

import javax.swing.*;
import java.awt.*;

/**
 * Точка входа: создаёт окно и разворачивает игру в полноэкранном режиме (FullHD).
 */
public class Main {

    public static void main(String[] args) {
        // D3D-пайплайн на Windows медленнее программного рендера для сотен мелких
        // 2D-примитивов — отключаем ради стабильного FPS.
        System.setProperty("sun.java2d.d3d", "false");
        SwingUtilities.invokeLater(Main::createAndShow);
    }

    private static void createAndShow() {
        GraphicsDevice device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        DisplayMode dm = device.getDisplayMode();

        GamePanel panel = new GamePanel(dm.getWidth(), dm.getHeight());

        JFrame frame = new JFrame("Суар Хасанович: Битва против Гусей и Босса Яна");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setUndecorated(true);
        frame.setResizable(false);
        frame.add(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);

        if (device.isFullScreenSupported()) {
            device.setFullScreenWindow(frame);
        } else {
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        }
    }
}
