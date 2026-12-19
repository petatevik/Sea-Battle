package game.ui;

import game.session.Difficulty;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A genuine pre-game screen. No difficulty is preselected and a game
 * cannot be started until the player explicitly selects a level.
 */
final class DifficultySelectionPanel extends JPanel {
    private final Map<Difficulty, DifficultyCard> choices =
        new EnumMap<>(Difficulty.class);
    private final ButtonGroup group = new ButtonGroup();
    private final JButton start = Theme.button("Start battle", true);
    private final JButton back = Theme.button("Back to game", false);
    private final JLabel selection = Theme.label("Select a difficulty to continue.", 13, false, Theme.MUTED);
    private Difficulty selected;

    DifficultySelectionPanel(Consumer<Difficulty> onStart, Runnable onBack) {
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(24, 24, 24, 24));
        setLayout(new GridBagLayout());

        JPanel content = Theme.column();

        JLabel title = Theme.label("SEA BATTLE", 42, true, Theme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Theme.gap(10));

        JLabel heading = Theme.label("Choose your difficulty", 22, true, Theme.TEXT);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(heading);
        content.add(Theme.gap(6));

        JLabel subtitle = Theme.label(
            "Choose how many steps you have to destroy the enemy fleet.", 13, false, Theme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(subtitle);
        content.add(Theme.gap(26));

        JPanel options = new JPanel(new GridLayout(1, 3, 12, 0));
        options.setOpaque(false);
        options.setAlignmentX(Component.CENTER_ALIGNMENT);
        options.setPreferredSize(new Dimension(660, 184));
        options.setMaximumSize(new Dimension(720, 184));

        for (Difficulty level : Difficulty.values()) {
            DifficultyCard card = new DifficultyCard(level);
            group.add(card);
            choices.put(level, card);
            card.addActionListener(event -> choose(level));
            options.add(card);
        }
        content.add(options);
        content.add(Theme.gap(17));

        JLabel rules = Theme.label(
            "All levels: 10 ships • 3 starting special weapons • earn power-ups along the way",
            12, false, Theme.MUTED);
        rules.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(rules);
        content.add(Theme.gap(25));

        selection.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(selection);
        content.add(Theme.gap(10));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);

        back.setPreferredSize(new Dimension(150, 42));
        back.addActionListener(event -> onBack.run());
        buttons.add(back);

        start.setPreferredSize(new Dimension(180, 42));
        start.addActionListener(event -> {
            if (selected != null) onStart.accept(selected);
        });
        buttons.add(start);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(buttons);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 10, 0, 10);
        JPanel centered = new JPanel(new GridBagLayout());
        centered.setOpaque(false);
        GridBagConstraints inner = new GridBagConstraints();
        inner.fill = GridBagConstraints.NONE;
        centered.add(content, inner);
        add(centered, constraints);

        reset(false);
    }

    void reset(boolean canReturn) {
        selected = null;
        group.clearSelection();
        selection.setText("Select a difficulty to continue.");
        selection.setForeground(Theme.MUTED);
        start.setEnabled(false);
        start.setBackground(Theme.CONTROL);
        back.setVisible(canReturn);
        revalidate();
        repaint();
    }

    private void choose(Difficulty level) {
        selected = level;
        choices.get(level).setSelected(true);
        selection.setText(level.getStartingSteps() + " starting steps selected.");
        selection.setForeground(Theme.ACCENT);
        start.setEnabled(true);
        start.setBackground(Theme.ACCENT);
    }

    // Actual buttons are exposed to package-level UI tests.
    JToggleButton getChoice(Difficulty level) { return choices.get(level); }
    JButton getStartButton() { return start; }
    JButton getBackButton() { return back; }
    Difficulty getSelectedDifficulty() { return selected; }

    private static final class DifficultyCard extends JToggleButton {
        private final Difficulty level;
        private final String name;
        private final String description;
        private final Color accent;

        DifficultyCard(Difficulty level) {
            this.level = level;
            switch (level) {
                case EASY:
                    name = "Easy";
                    description = "More room to explore";
                    accent = Theme.ACCENT;
                    break;
                case HARD:
                    name = "Hard";
                    description = "Every shot matters";
                    accent = Theme.HIT;
                    break;
                default:
                    name = "Medium";
                    description = "A balanced challenge";
                    accent = Theme.GOLD;
            }
            setText(name + ", " + level.getStartingSteps() + " starting steps");
            setToolTipText(description);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(210, 184));
            getAccessibleContext().setAccessibleName(getText());
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();

                g.setColor(isSelected() ? new Color(20, 56, 67)
                    : getModel().isRollover() ? Theme.CONTROL : Theme.PANEL);
                g.fillRoundRect(1, 1, w-2, h-2, 15, 15);
                g.setColor(isSelected() ? accent : Theme.BORDER);
                g.setStroke(new BasicStroke(isSelected() ? 2.3f : 1f));
                g.drawRoundRect(1, 1, w-3, h-3, 15, 15);

                if (hasFocus()) {
                    g.setColor(Theme.TEXT);
                    g.setStroke(new BasicStroke(1f));
                    g.drawRoundRect(5, 5, w-11, h-11, 11, 11);
                }

                drawCentered(g, name, 18, Font.BOLD, Theme.TEXT, 37);
                drawCentered(g, String.valueOf(level.getStartingSteps()), 42,
                    Font.BOLD, accent, 91);
                drawCentered(g, "starting steps", 12, Font.PLAIN, Theme.MUTED, 112);
                drawCentered(g, description, 12, Font.PLAIN, Theme.TEXT, 146);

                if (isSelected()) {
                    g.setColor(accent);
                    g.fillOval(w-26, 12, 14, 14);
                    g.setColor(Theme.BG);
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawLine(w-23, 19, w-20, 22);
                    g.drawLine(w-20, 22, w-16, 16);
                }
            } finally {
                g.dispose();
            }
        }

        private void drawCentered(Graphics2D g, String text, int size,
                                  int style, Color color, int baseline) {
            g.setFont(Theme.font(style, size));
            g.setColor(color);
            int width = g.getFontMetrics().stringWidth(text);
            g.drawString(text, (getWidth()-width)/2, baseline);
        }
    }
}
