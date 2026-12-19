package game.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class ModeButton extends JButton {
    private String quantity = "";
    private boolean selectedMode;

    ModeButton(String title) {
        super(title);
        setFont(Theme.font(Font.BOLD, 13));
        setForeground(Theme.TEXT);
        setBorder(new EmptyBorder(0, 10, 0, 10));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setOpaque(false);
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setPreferredSize(new Dimension(195, 34));
        setMinimumSize(new Dimension(140, 34));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    void setState(String quantity, boolean selectedMode) {
        this.quantity = quantity;
        this.selectedMode = selectedMode;
        getAccessibleContext().setAccessibleDescription(
            (selectedMode ? "Selected. " : "") +
            (quantity.isEmpty() ? "" : "Available: " + quantity)
        );
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean enabled = isEnabled();
            Color fill = selectedMode ? new Color(24, 75, 80)
                : getModel().isRollover() && enabled ? new Color(31, 63, 79)
                : Theme.CONTROL;

            if (!enabled) fill = new Color(15, 37, 49);
            g.setColor(fill);
            g.fillRoundRect(1, 1, getWidth()-2, getHeight()-2, 9, 9);

            g.setColor(selectedMode ? Theme.ACCENT : Theme.BORDER);
            g.setStroke(new BasicStroke(selectedMode ? 1.8f : 1f));
            g.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 9, 9);

            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(enabled ? Theme.TEXT : Theme.MUTED);
            g.drawString(getText(), 10, baseline);

            if (!quantity.isEmpty()) {
                int textWidth = fm.stringWidth(quantity);
                int pillWidth = Math.max(26, textWidth+12);
                int x = getWidth() - pillWidth - 8;
                g.setColor(selectedMode ? Theme.ACCENT : new Color(38, 72, 86));
                g.fillRoundRect(x, 8, pillWidth, getHeight()-16, 8, 8);
                g.setColor(selectedMode ? Theme.BG : enabled ? Theme.TEXT : Theme.MUTED);
                g.drawString(quantity, x + (pillWidth-textWidth)/2, baseline);
            }

            if (isFocusOwner()) {
                g.setColor(Theme.TEXT);
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(4, 4, getWidth()-9, getHeight()-9, 7, 7);
            }
        } finally {
            g.dispose();
        }
    }
}
