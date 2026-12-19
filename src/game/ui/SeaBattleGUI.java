package game.ui;

import javax.swing.*;
import java.awt.*;

public final class SeaBattleGUI {
    private SeaBattleGUI() {}

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("The graphical game requires a desktop display. Run Main.java for console mode.");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            // The cross-platform look and feel respects the custom dark palette.
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Swing's default look and feel is also usable.
            }

            JFrame frame = new JFrame("Sea Battle — Fleet Hunt");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new SeaBattleAppPanel());
            Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
            frame.setMinimumSize(new Dimension(
                Math.min(1000, usable.width), Math.min(720, usable.height)
            ));
            frame.setSize(Math.min(1200, usable.width), Math.min(820, usable.height));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
