package game.ui;

import game.board.Board;
import game.player.AttackReport;
import game.powerup.PowerUp;
import game.powerup.PowerUpResult;
import game.powerup.SonarReport;
import game.session.BonusManager;
import game.session.GameManager;
import game.session.GameStatus;
import game.ship.ShipOrientation;
import game.weapon.Weapon;
import game.weapon.Weapon1x8;
import game.weapon.Weapon2x2;
import game.weapon.Weapon3x3;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;

/**
 * Swing presentation layer. All rules, validation, score and rewards are
 * still managed by GameManager; no hidden board data is stored here.
 */
public final class GamePanel extends JPanel {
    private final GameManager game;
    private AttackMode mode = AttackMode.STANDARD;
    private final Map<AttackMode, ModeButton> modeButtons =
        new EnumMap<>(AttackMode.class);
    private final Deque<String> history = new ArrayDeque<>();

    private final BoardPanel board;
    private final Runnable onNewGame;
    private final JButton newGameButton = Theme.button("New game", true);
    private final ModeButton reloadButton = new ModeButton("Weapon reload");

    private final JLabel stepsValue = Theme.label("35", 30, true, Theme.ACCENT);
    private final JLabel shipsValue = Theme.label("0 / 10", 30, true, Theme.TEXT);
    private final JLabel scoreValue = Theme.label("0", 30, true, Theme.TEXT);
    private final JLabel streakValue = Theme.label("0 / 3", 30, true, Theme.GOLD);

    private final JLabel stateLabel = Theme.label("", 12, true, Theme.MUTED);
    private final JTextArea feedback = area(13, Theme.TEXT);
    private final JTextArea nextBonus = area(13, Theme.TEXT);
    private final JTextArea logArea = area(12, Theme.MUTED);
    private final JLabel fleetLabel = Theme.label("", 13, true, Theme.TEXT);
    private final JProgressBar fleetProgress = new JProgressBar(0, 10);

    GamePanel(GameManager game, Runnable onNewGame) {
        this.game = java.util.Objects.requireNonNull(game);
        this.onNewGame = java.util.Objects.requireNonNull(onNewGame);
        board = new BoardPanel(this::fireAt);

        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 18, 12, 18));
        setLayout(new BorderLayout(0, 10));

        JPanel top = new JPanel(new BorderLayout(0, 9));
        top.setOpaque(false);
        top.add(buildHeader(), BorderLayout.NORTH);
        top.add(buildMetrics(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(12, 0));
        content.setOpaque(false);
        content.add(buildControls(), BorderLayout.WEST);
        content.add(buildBattlefield(), BorderLayout.CENTER);
        content.add(buildMissionPanel(), BorderLayout.EAST);
        add(content, BorderLayout.CENTER);

        JLabel footer = Theme.label(
            "Click a cell to target, or use arrow keys + Enter.",
            11, false, Theme.MUTED
        );
        add(footer, BorderLayout.SOUTH);

        history.add("Fleet deployed. Awaiting your first attack.");
        setFeedback("Choose an attack, then select a target.", Theme.ACCENT);
        refresh();
    }

    private static JTextArea area(int size, Color color) {
        JTextArea area = new JTextArea();
        area.setFont(Theme.font(Font.PLAIN, size));
        area.setForeground(color);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(0, 0, 0, 0));
        return area;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(800, 52));

        JLabel identity = Theme.label("SEA BATTLE", 30, true, Theme.TEXT);
        header.add(identity, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.setOpaque(false);
        actions.add(Theme.label(
            "Change difficulty or restart", 12, false, Theme.MUTED
        ));
        newGameButton.setToolTipText("Choose a difficulty for a new game.");
        newGameButton.addActionListener(event -> onNewGame.run());
        actions.add(newGameButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildMetrics() {
        JPanel metrics = new JPanel(new GridLayout(1, 4, 10, 0));
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(800, 74));
        metrics.add(metric("STEPS LEFT", stepsValue));
        metrics.add(metric("SHIPS SUNK", shipsValue));
        metrics.add(metric("SCORE", scoreValue));
        metrics.add(metric("HIT STREAK", streakValue));
        return metrics;
    }

    private JPanel metric(String title, JLabel value) {
        JPanel p = Theme.card(8);
        p.setLayout(new BorderLayout(0, 3));
        p.add(Theme.label(title, 11, true, Theme.MUTED), BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildControls() {
        JPanel card = Theme.card(13);
        card.setPreferredSize(new Dimension(218, 470));
        card.setLayout(new BorderLayout());

        JPanel controls = Theme.column();
        controls.add(Theme.label("Attack controls", 16, true, Theme.TEXT));
        controls.add(Theme.gap(7));
        controls.add(Theme.label("ATTACKS", 10, true, Theme.MUTED));
        controls.add(Theme.gap(4));

        addMode(controls, AttackMode.STANDARD, "Single shot");
        addMode(controls, AttackMode.ROW, "Row sweep");
        addMode(controls, AttackMode.COLUMN, "Column sweep");
        addMode(controls, AttackMode.SQUARE_2, "2 × 2 strike");
        addMode(controls, AttackMode.SQUARE_3, "3 × 3 strike");

        controls.add(Theme.gap(7));
        controls.add(Theme.label("POWER-UPS", 10, true, Theme.MUTED));
        controls.add(Theme.gap(4));
        addMode(controls, AttackMode.SONAR, "Sonar scan");
        addMode(controls, AttackMode.FREE_SHOT, "Free shot");

        reloadButton.setToolTipText("Earn by sinking five ships; select a weapon to reload.");
        reloadButton.addActionListener(event -> showReloadMenu());
        controls.add(reloadButton);
        controls.add(Theme.gap(4));
        controls.add(Theme.label("Row + column share ammo.", 11, false, Theme.MUTED));
        controls.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(controls);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        styleScrollBar(scroll);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void addMode(JPanel controls, AttackMode attackMode, String label) {
        ModeButton button = new ModeButton(label);
        button.setToolTipText(attackMode.hint);
        button.addActionListener(event -> selectMode(attackMode));
        modeButtons.put(attackMode, button);
        controls.add(button);
        controls.add(Theme.gap(4));
    }

    private JPanel buildBattlefield() {
        JPanel card = Theme.card(14);
        card.setLayout(new BorderLayout(0, 8));

        JPanel title = new JPanel(new BorderLayout());
        title.setOpaque(false);
        title.add(Theme.label("Target waters", 17, true, Theme.TEXT), BorderLayout.WEST);
        title.add(stateLabel, BorderLayout.EAST);
        card.add(title, BorderLayout.NORTH);
        card.add(board, BorderLayout.CENTER);

        JPanel bottom = Theme.column();
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        legend.setOpaque(false);
        legend.add(legendItem("+", "Unknown", Theme.MUTED));
        legend.add(legendItem("×", "Hit", Theme.HIT));
        legend.add(legendItem("●", "Revealed water", Theme.WATER));
        legend.setAlignmentX(Component.CENTER_ALIGNMENT);
        bottom.add(legend);
        bottom.add(Theme.gap(7));

        JPanel message = new JPanel(new BorderLayout());
        message.setBackground(new Color(10, 26, 38));
        message.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, Theme.ACCENT),
            new EmptyBorder(8, 11, 8, 11)
        ));
        feedback.setRows(2);
        feedback.setFont(Theme.font(Font.BOLD, 12));
        message.add(feedback, BorderLayout.CENTER);
        message.setMinimumSize(new Dimension(100, 46));
        message.setPreferredSize(new Dimension(300, 48));
        message.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        bottom.add(message);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JPanel legendItem(String symbol, String description, Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        p.setOpaque(false);
        p.add(Theme.label(symbol, 16, true, color));
        p.add(Theme.label(description, 11, false, Theme.MUTED));
        return p;
    }

    private JPanel buildMissionPanel() {
        JPanel card = Theme.card(13);
        card.setPreferredSize(new Dimension(237, 500));
        card.setLayout(new BorderLayout(0, 12));

        JPanel summary = Theme.column();
        summary.add(Theme.label("Fleet progress", 16, true, Theme.TEXT));
        summary.add(Theme.gap(8));
        summary.add(fleetLabel);
        summary.add(Theme.gap(7));
        fleetProgress.setMinimumSize(new Dimension(100, 9));
        fleetProgress.setPreferredSize(new Dimension(180, 10));
        fleetProgress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        fleetProgress.setForeground(Theme.ACCENT);
        fleetProgress.setBackground(Theme.CONTROL);
        fleetProgress.setBorderPainted(false);
        fleetProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.add(fleetProgress);
        summary.add(Theme.gap(12));
        summary.add(Theme.label("NEXT MILESTONE", 10, true, Theme.MUTED));
        summary.add(Theme.gap(5));
        nextBonus.setRows(2);
        nextBonus.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextBonus.setPreferredSize(new Dimension(190, 49));
        nextBonus.setMinimumSize(new Dimension(150, 49));
        nextBonus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 49));
        summary.add(nextBonus);
        summary.add(Theme.gap(10));
        JSeparator separator = new JSeparator();
        separator.setForeground(Theme.BORDER);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        summary.add(separator);
        summary.add(Theme.gap(8));
        summary.add(Theme.label("Earn power-ups", 13, true, Theme.TEXT));
        summary.add(Theme.gap(5));
        JTextArea rules = area(11, Theme.MUTED);
        rules.setText("3 ordinary hits in a row → Sonar\nSink the four-cell ship → Free shot\nSink 5 ships → Reload");
        rules.setRows(4);
        rules.setPreferredSize(new Dimension(190, 58));
        rules.setMinimumSize(new Dimension(150, 58));
        rules.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        rules.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.add(rules);
        card.add(summary, BorderLayout.NORTH);

        JPanel historyCard = new JPanel(new BorderLayout(0, 8));
        historyCard.setOpaque(false);
        historyCard.add(Theme.label("Mission log", 14, true, Theme.TEXT), BorderLayout.NORTH);
        logArea.setFont(Theme.font(Font.PLAIN, 12));
        logArea.setMargin(new Insets(4, 4, 4, 4));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.setBackground(new Color(10, 26, 38));
        scroll.getViewport().setBackground(new Color(10, 26, 38));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        styleScrollBar(scroll);
        historyCard.add(scroll, BorderLayout.CENTER);
        card.add(historyCard, BorderLayout.CENTER);
        return card;
    }

    private void styleScrollBar(JScrollPane scroll) {
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setUnitIncrement(14);
        bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = Theme.BORDER;
                trackColor = Theme.PANEL;
            }
            private JButton emptyButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                button.setMinimumSize(new Dimension(0, 0));
                button.setMaximumSize(new Dimension(0, 0));
                return button;
            }
            @Override protected JButton createDecreaseButton(int orientation) {
                return emptyButton();
            }
            @Override protected JButton createIncreaseButton(int orientation) {
                return emptyButton();
            }
        });
    }

    private int available(AttackMode attackMode) {
        switch (attackMode) {
            case ROW:
            case COLUMN: return game.getRemainingWeapons(Weapon.Kind.LINE);
            case SQUARE_2: return game.getRemainingWeapons(Weapon.Kind.SQUARE_2);
            case SQUARE_3: return game.getRemainingWeapons(Weapon.Kind.SQUARE_3);
            case SONAR: return game.getPowerUpCount(PowerUp.SONAR);
            case FREE_SHOT: return game.getPowerUpCount(PowerUp.FREE_SHOT);
            default: return Integer.MAX_VALUE;
        }
    }

    void selectMode(AttackMode selected) {
        if (game.getStatus() != GameStatus.IN_PROGRESS || available(selected) <= 0) return;
        mode = selected;
        setFeedback(selected.title + " selected. " + selected.hint, Theme.ACCENT);
        refresh();
        board.requestFocusInWindow();
    }

    void fireAt(int row, int col) {
        if (game.getStatus() != GameStatus.IN_PROGRESS) return;

        int size = Board.getBoardSize();
        if (row < 0 || col < 0 || row >= size || col >= size) {
            setFeedback("Select a cell inside the board.", Theme.HIT);
            return;
        }

        AttackMode usedMode = mode;
        int r = mode.anchorRow(row), c = mode.anchorCol(col);
        String target = coordinate(r, c);
        if (mode == AttackMode.SONAR) {
            SonarReport report = game.useSonar(r, c);
            if (report.isSuccessful()) {
                String message = "Sonar " + target + ": " + report.getDetectedCells() +
                    " unhit ship cells in the 3 × 3 area.";
                setFeedback(message, Theme.GOLD);
                addLog(message);
            } else {
                setFeedback(powerUpMessage(report.getResult()), Theme.HIT);
            }
            refresh();
            return;
        }

        AttackReport report;
        switch (mode) {
            case ROW:
                report = game.fireWeapon(new Weapon1x8(ShipOrientation.HORIZONTAL), r, c);
                break;
            case COLUMN:
                report = game.fireWeapon(new Weapon1x8(ShipOrientation.VERTICAL), r, c);
                break;
            case SQUARE_2:
                report = game.fireWeapon(new Weapon2x2(), r, c);
                break;
            case SQUARE_3:
                report = game.fireWeapon(new Weapon3x3(), r, c);
                break;
            case FREE_SHOT:
                report = game.useFreeShot(r, c);
                break;
            default:
                report = game.takeShot(r, c);
        }

        if (report.isAccepted()) {
            String result = report.getDestroyedShips() > 0
                ? report.getDestroyedShips() + (report.getDestroyedShips() == 1 ? " ship sunk!" : " ships sunk!")
                : report.getHitCells() > 0 ? "Hit confirmed!" : "Miss — water revealed.";
            String detail = usedMode.title + " " + target + ": " + result;
            setFeedback(detail, report.getHitCells() > 0 ? Theme.ACCENT : Theme.MUTED);
            addLog(detail + " [" + report.getHitCells() + " hit / " + report.getMissedCells() + " water]");

            List<String> rewards = new ArrayList<>();
            for (BonusManager.Bonus bonus : game.getLastBonuses()) {
                addLog("Bonus: " + bonus.getDescription());
                rewards.add(bonus.getDescription());
            }
            for (PowerUp powerUp : game.getLastPowerUpsEarned()) {
                if (powerUp != PowerUp.WEAPON_RELOAD) {
                    addLog("Power-up earned: " + powerUp.getDisplayName());
                    rewards.add(powerUp.getDisplayName());
                }
            }
            if (!rewards.isEmpty()) {
                setFeedback(result + " Reward: " + String.join(" • ", rewards), Theme.GOLD);
            }
            if (game.getStatus() == GameStatus.WON) {
                setFeedback("VICTORY! Fleet destroyed. Final score: " + game.getScore(), Theme.ACCENT);
                addLog("Victory — all ships destroyed.");
            } else if (game.getStatus() == GameStatus.LOST) {
                setFeedback("DEFEAT — no steps remain. Final score: " + game.getScore(), Theme.HIT);
                addLog("Defeat — step budget exhausted.");
            }
        } else {
            switch (report.getResult()) {
                case ALREADY_SHOT:
                    setFeedback("That target is already revealed. No step spent.", Theme.GOLD);
                    break;
                case INVALID_COORDINATES:
                    setFeedback("The selected attack area extends outside the board.", Theme.HIT);
                    break;
                case WEAPON_UNAVAILABLE:
                case POWER_UP_UNAVAILABLE:
                    setFeedback("No uses remaining for this attack.", Theme.HIT);
                    break;
                default:
                    setFeedback("Attack unavailable.", Theme.HIT);
            }
        }
        refresh();
    }

    private void showReloadMenu() {
        if (game.getStatus() != GameStatus.IN_PROGRESS ||
            game.getPowerUpCount(PowerUp.WEAPON_RELOAD) <= 0) return;

        buildReloadMenu().show(reloadButton, 0, reloadButton.getHeight());
    }

    JPopupMenu buildReloadMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Theme.PANEL);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        addReloadChoice(menu, "Line weapon", Weapon.Kind.LINE);
        addReloadChoice(menu, "2 × 2 strike", Weapon.Kind.SQUARE_2);
        addReloadChoice(menu, "3 × 3 strike", Weapon.Kind.SQUARE_3);
        return menu;
    }

    private void addReloadChoice(JPopupMenu menu, String title, Weapon.Kind kind) {
        JMenuItem item = new JMenuItem(title + " (available: " + game.getRemainingWeapons(kind) + ")");
        item.setFont(Theme.font(Font.PLAIN, 13));
        item.setForeground(Theme.TEXT);
        item.setBackground(Theme.CONTROL);
        item.setEnabled(game.getStatus() == GameStatus.IN_PROGRESS &&
            game.getPowerUpCount(PowerUp.WEAPON_RELOAD) > 0);
        item.addActionListener(event -> reloadWeapon(kind));
        menu.add(item);
    }

    void reloadWeapon(Weapon.Kind kind) {
        PowerUpResult result = game.useWeaponReload(kind);
        if (result == PowerUpResult.SUCCESS) {
            String name = kind == Weapon.Kind.LINE ? "Line weapon"
                : kind == Weapon.Kind.SQUARE_2 ? "2 × 2 strike" : "3 × 3 strike";
            setFeedback(name + " reloaded. +1 use.", Theme.ACCENT);
            addLog("Reloaded " + name + ".");
        } else {
            setFeedback(powerUpMessage(result), Theme.HIT);
        }
        refresh();
    }

    private String powerUpMessage(PowerUpResult result) {
        switch (result) {
            case INVALID_COORDINATES:
                return "The scan area extends outside the board.";
            case INVALID_WEAPON:
                return "Choose a valid weapon to reload.";
            case GAME_OVER:
                return "This game has ended.";
            default:
                return "No power-ups remaining.";
        }
    }

    private String coordinate(int row, int col) {
        return String.valueOf((char) ('A' + row)) + (col + 1);
    }

    private void addLog(String message) {
        history.addFirst(message);
        while (history.size() > 16) history.removeLast();
    }

    private void setFeedback(String message, Color color) {
        feedback.setText(message);
        feedback.setForeground(color);
    }

    private void refresh() {
        boolean playable = game.getStatus() == GameStatus.IN_PROGRESS;

        if (available(mode) <= 0) mode = AttackMode.STANDARD;

        stepsValue.setText(String.valueOf(game.getRemainingSteps()));
        stepsValue.setForeground(game.getRemainingSteps() <= 5 ? Theme.HIT : Theme.ACCENT);
        shipsValue.setText(game.getShipsDestroyed() + " / " + game.getTotalShips());
        scoreValue.setText(String.valueOf(game.getScore()));
        streakValue.setText(game.getOrdinaryHitStreak() + " / 3");

        String status = game.getStatus() == GameStatus.WON ? "VICTORY"
            : game.getStatus() == GameStatus.LOST ? "DEFEAT" : "IN PROGRESS";

        stateLabel.setText(game.getDifficulty().name() + "  •  " + status);
        stateLabel.setForeground(playable ? Theme.MUTED
            : game.getStatus() == GameStatus.WON ? Theme.ACCENT : Theme.HIT);

        for (Map.Entry<AttackMode, ModeButton> entry : modeButtons.entrySet()) {
            AttackMode candidate = entry.getKey();
            ModeButton button = entry.getValue();
            int amount = available(candidate);

            button.setState(candidate == AttackMode.STANDARD ? "∞" : String.valueOf(amount),
                playable && candidate == mode);
            button.setEnabled(playable && amount > 0);
        }
        int reloads = game.getPowerUpCount(PowerUp.WEAPON_RELOAD);
        reloadButton.setState(String.valueOf(reloads), false);
        reloadButton.setEnabled(playable && reloads > 0);

        board.setState(game.getVisibleBoard(), mode, playable);

        fleetLabel.setText(game.getShipsDestroyed() + " sunk  /  " +
            (game.getTotalShips() - game.getShipsDestroyed()) + " remaining");
        fleetProgress.setMaximum(game.getTotalShips());
        fleetProgress.setValue(game.getShipsDestroyed());
        BonusManager.Bonus bonus = game.getNextBonus();
        int remainingForBonus = bonus == null ? 0 : bonus.getMilestone() - game.getShipsDestroyed();
        nextBonus.setText(bonus != null && playable
            ? bonus.getDescription() + "\nSink " + remainingForBonus +
                (remainingForBonus == 1 ? " more ship." : " more ships.")
            : playable ? "All milestones reached." : "Mission ended.");

        logArea.setText(String.join("\n\n", history));
        logArea.setCaretPosition(0);
        revalidate();
        repaint();
    }

    // Package-visible accessors support UI integration tests.
    BoardPanel getBoardPanel() { return board; }
    ModeButton getModeButton(AttackMode attackMode) { return modeButtons.get(attackMode); }
    JButton getNewGameButton() { return newGameButton; }
    ModeButton getReloadButton() { return reloadButton; }
    GameManager getGame() { return game; }
    String getFeedback() { return feedback.getText(); }
}
