package game.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class Theme {
    static final Color BG = new Color(8, 22, 33);
    static final Color PANEL = new Color(13, 32, 46);
    static final Color CONTROL = new Color(20, 47, 62);
    static final Color BORDER = new Color(39, 69, 84);
    static final Color TEXT = new Color(230, 241, 246);
    static final Color MUTED = new Color(144, 174, 190);
    static final Color ACCENT = new Color(61, 213, 193);
    static final Color HIT = new Color(255, 133, 112);
    static final Color GOLD = new Color(240, 190, 110);
    static final Color WATER = new Color(104, 160, 184);

    private Theme() {}

    static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    static JPanel column() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static JPanel card(int padding) {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(padding, padding, padding, padding)
        ));
        return p;
    }

    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(font(Font.BOLD, 13));
        button.setForeground(primary ? BG : TEXT);
        button.setBackground(primary ? ACCENT : CONTROL);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(primary ? ACCENT : BORDER),
            new EmptyBorder(9, 14, 9, 14)
        ));
        button.setFocusPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    static Component gap(int height) {
        return Box.createVerticalStrut(height);
    }
}
