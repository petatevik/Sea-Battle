package game.ui;

import game.session.Difficulty;
import game.session.GameManager;
import game.session.GameStatus;

import javax.swing.*;
import java.awt.*;
import java.util.function.BooleanSupplier;

/** Owns the startup selection screen and transitions into a game session. */
final class SeaBattleAppPanel extends JPanel {
    private static final String CHOOSE = "choose";
    private static final String GAME = "game";

    private final CardLayout cards = new CardLayout();
    private final DifficultySelectionPanel chooser;
    private final BooleanSupplier confirmDiscard;
    private GamePanel gamePanel;
    private boolean choosing = true;

    SeaBattleAppPanel() {
        this(null);
    }

    // A confirmation callback is injectable for headless UI tests.
    SeaBattleAppPanel(BooleanSupplier confirmation) {
        confirmDiscard = confirmation != null ? confirmation : () ->
            JOptionPane.showConfirmDialog(this,
                "Start a new game and discard current progress?",
                "New game", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;

        setBackground(Theme.BG);
        setLayout(cards);
        chooser = new DifficultySelectionPanel(this::startGame, this::returnToGame);
        add(chooser, CHOOSE);
        cards.show(this, CHOOSE);
    }

    private void startGame(Difficulty level) {
        if (level == null || !choosing) return;

        // Do not discard the old game until the new level is confirmed.
        if (gamePanel != null
            && gamePanel.getGame().getStatus() == GameStatus.IN_PROGRESS
            && gamePanel.getGame().getTotalAttacks() > 0
            && !confirmDiscard.getAsBoolean()) {
            return;
        }

        GamePanel next = new GamePanel(new GameManager(level), this::showDifficulty);
        if (gamePanel != null) remove(gamePanel);
        gamePanel = next;
        add(gamePanel, GAME);
        choosing = false;
        cards.show(this, GAME);
        revalidate();
        repaint();
    }

    void showDifficulty() {
        chooser.reset(gamePanel != null);
        choosing = true;
        cards.show(this, CHOOSE);
        revalidate();
        repaint();
    }

    private void returnToGame() {
        if (gamePanel == null) return;
        choosing = false;
        cards.show(this, GAME);
        revalidate();
        repaint();
    }

    DifficultySelectionPanel getChooser() { return chooser; }
    GamePanel getGamePanel() { return gamePanel; }
    boolean isChoosing() { return choosing; }
}
