package game.ui;

import game.board.Board;
import game.board.CellStatus;
import game.player.Computer;
import game.powerup.PowerUp;
import game.session.Difficulty;
import game.session.GameManager;
import game.session.GameStatus;
import game.weapon.Weapon;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;

/** Headless Swing integration tests; also optionally render the actual panel. */
public final class DesktopUITest {
    private static GameManager fixture(int[][] ships) throws Exception {
        GameManager game = new GameManager(Difficulty.MEDIUM);
        Field computerField = GameManager.class.getDeclaredField("computer");
        computerField.setAccessible(true);
        Computer computer = (Computer) computerField.get(game);
        Field boardField = Computer.class.getDeclaredField("computerBoard");
        boardField.setAccessible(true);
        Board board = (Board) boardField.get(computer);
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                board.getCell(row, col).setStatus(CellStatus.EMPTY);
            }
        }
        for (int[] ship : ships) board.getCell(ship[0], ship[1]).setStatus(CellStatus.SHIP);
        return game;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void layout(Component component) {
        if (component instanceof Container) {
            Container container = (Container) component;
            container.doLayout();
            for (Component child : container.getComponents()) layout(child);
        }
    }

    private static void click(GamePanel panel, int row, int col) {
        BoardPanel grid = panel.getBoardPanel();
        Point p = grid.cellCenter(row, col);
        grid.dispatchEvent(new MouseEvent(grid, MouseEvent.MOUSE_MOVED,
            System.currentTimeMillis(), 0, p.x, p.y, 0, false, MouseEvent.NOBUTTON));
        grid.dispatchEvent(new MouseEvent(grid, MouseEvent.MOUSE_PRESSED,
            System.currentTimeMillis(), 0, p.x, p.y, 1, false, MouseEvent.BUTTON1));
    }

    private static void render(JPanel panel, int width, int height, File file) throws Exception {
        panel.setSize(width, height);
        layout(panel);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        panel.printAll(g);
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    private static void test(String[] args) throws Exception {
        GameManager g = fixture(new int[][]{
            {0,0}, {0,1}, {0,2}, {0,3},
            {2,0}, {2,2}, {2,4}, {2,6}, {4,0}, {7,7}
        });
        GamePanel panel = new GamePanel(g, () -> {});
        panel.setSize(1180, 760);
        layout(panel);

        check(panel.getModeButton(AttackMode.STANDARD).isEnabled(), "Regular shot disabled");
        check(!panel.getModeButton(AttackMode.SONAR).isEnabled(), "Unearned sonar enabled");
        click(panel, 0, 0);
        click(panel, 0, 1);
        click(panel, 0, 2);
        check(g.getStepsUsed() == 3 && g.getPowerUpCount(PowerUp.SONAR) == 1,
            "Clickable board or sonar reward");
        check(panel.getModeButton(AttackMode.SONAR).isEnabled(), "Sonar button not unlocked");

        panel.getModeButton(AttackMode.SONAR).doClick(0);
        click(panel, 7, 7);
        check(g.getPowerUpCount(PowerUp.SONAR) == 1 &&
            panel.getFeedback().contains("outside"), "Invalid sonar UI");
        click(panel, 0, 1);
        check(g.getPowerUpCount(PowerUp.SONAR) == 0 &&
            g.getStepsUsed() == 3 &&
            panel.getFeedback().contains("unhit ship cells"), "Sonar UI scan");

        panel.getModeButton(AttackMode.STANDARD).doClick(0);
        click(panel, 0, 3);
        check(g.getPowerUpCount(PowerUp.FREE_SHOT) == 1 &&
            panel.getModeButton(AttackMode.FREE_SHOT).isEnabled(),
            "Free shot button not unlocked");
        int used = g.getStepsUsed();
        panel.getModeButton(AttackMode.FREE_SHOT).doClick(0);
        click(panel, 2, 0);
        check(g.getStepsUsed() == used && g.getFreeShotsUsed() == 1 &&
            !panel.getModeButton(AttackMode.FREE_SHOT).isEnabled(), "Free-shot UI accounting");

        // A row sweep can be selected by clicking anywhere on its row.
        panel.getModeButton(AttackMode.ROW).doClick(0);
        click(panel, 2, 7);
        check(g.getRemainingWeapons(Weapon.Kind.LINE) == 0 &&
            g.getShipsDestroyed() == 5 && g.getPowerUpCount(PowerUp.WEAPON_RELOAD) == 1,
            "Row anchor or reload milestone");
        check(!panel.getModeButton(AttackMode.ROW).isEnabled() &&
            !panel.getModeButton(AttackMode.COLUMN).isEnabled(), "Shared ammo UI");
        check(panel.getReloadButton().isEnabled(), "Reload button not unlocked");
        JPopupMenu reloadMenu = panel.buildReloadMenu();
        ((JMenuItem) reloadMenu.getComponent(0)).doClick(0);
        check(g.getRemainingWeapons(Weapon.Kind.LINE) == 1 &&
            panel.getModeButton(AttackMode.COLUMN).isEnabled() &&
            !panel.getReloadButton().isEnabled(), "Reload UI");

        panel.getModeButton(AttackMode.COLUMN).doClick(0);
        click(panel, 7, 7);
        check(g.getVisibleBoard()[7][7] == 'X', "Column anchor");

        panel.getModeButton(AttackMode.SQUARE_2).doClick(0);
        int before = g.getStepsUsed();
        click(panel, 7, 7);
        check(g.getStepsUsed() == before &&
            g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 1,
            "Invalid area target consumed action");

        panel.getModeButton(AttackMode.STANDARD).doClick(0);
        click(panel, 4, 0);
        check(g.getStatus() == GameStatus.WON &&
            panel.getFeedback().contains("VICTORY") &&
            !panel.getModeButton(AttackMode.STANDARD).isEnabled(), "Victory UI");

        check(panel.getNewGameButton().isEnabled(), "New game unavailable after victory");

        startupAndRestart();
        defeat();

        if (args.length > 0) {
            GameManager preview = fixture(new int[][]{
                {0,0}, {0,1}, {0,2}, {0,3}, {2,0}, {2,2},
                {2,4}, {2,6}, {4,0}, {7,7}
            });
            GamePanel view = new GamePanel(preview, () -> {});
            view.setSize(1180, 760);
            layout(view);
            click(view, 0, 0); click(view, 0, 1); click(view, 0, 2);
            click(view, 0, 3); click(view, 3, 3); click(view, 2, 2);
            view.getModeButton(AttackMode.SONAR).doClick(0);
            Point point = view.getBoardPanel().cellCenter(3, 3);
            view.getBoardPanel().dispatchEvent(new MouseEvent(view.getBoardPanel(),
                MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                point.x, point.y, 0, false, MouseEvent.NOBUTTON));
            render(view, 1180, 760, new File(args[0]));
            if (args.length > 1) {
                render(view, 1000, 680, new File(args[1]));
            }
            if (args.length > 2) {
                SeaBattleAppPanel app = new SeaBattleAppPanel(() -> true);
                render(app, 1180, 760, new File(args[2]));
                if (args.length > 3) {
                    app.getChooser().getChoice(Difficulty.HARD).doClick(0);
                    render(app, 1000, 680, new File(args[3]));
                }
            }
        }
    }

    private static void startupAndRestart() {
        java.util.concurrent.atomic.AtomicBoolean confirm =
            new java.util.concurrent.atomic.AtomicBoolean(false);
        SeaBattleAppPanel app = new SeaBattleAppPanel(confirm::get);
        app.setSize(1180, 760);
        layout(app);

        DifficultySelectionPanel chooser = app.getChooser();

        check(app.isChoosing() && app.getGamePanel() == null,
            "Startup created a game before difficulty selection");
        check(!chooser.getStartButton().isEnabled() &&
              chooser.getSelectedDifficulty() == null &&
              !chooser.getBackButton().isVisible(),
            "Startup must have no selected difficulty or prior game");
        chooser.getStartButton().doClick(0);
        check(app.getGamePanel() == null, "Unselected start not blocked");

        for (Difficulty level : Difficulty.values()) {
            chooser.getChoice(level).doClick(0);
            check(chooser.getSelectedDifficulty() == level &&
                chooser.getStartButton().isEnabled(), "Choice action");
            chooser.getStartButton().doClick(0);
            layout(app);
            GamePanel gamePanel = app.getGamePanel();
            check(!app.isChoosing() &&
                gamePanel.getGame().getDifficulty() == level &&
                gamePanel.getGame().getRemainingSteps() == level.getStartingSteps(),
                "Wrong level or step count at launch: " + level);
            gamePanel.getNewGameButton().doClick(0);
            check(app.isChoosing() && chooser.getSelectedDifficulty() == null &&
                !chooser.getStartButton().isEnabled() &&
                chooser.getBackButton().isVisible(), "Restart selector");
        }

        chooser.getBackButton().doClick(0);
        check(!app.isChoosing(), "Cancel restart");
        GamePanel previous = app.getGamePanel();
        layout(app);

        // Exercise real keyboard actions, paying one step.
        previous.getBoardPanel().getActionMap().get("RIGHT").actionPerformed(null);
        previous.getBoardPanel().getActionMap().get("activate").actionPerformed(null);
        check(previous.getGame().getStepsUsed() == 1, "Keyboard targeting");

        previous.getNewGameButton().doClick(0);
        chooser.getChoice(Difficulty.EASY).doClick(0);
        chooser.getStartButton().doClick(0); // Confirmation denies discard.
        check(app.isChoosing() && app.getGamePanel() == previous &&
            previous.getGame().getStepsUsed() == 1,
            "Declined confirmation destroyed progress");
        chooser.getBackButton().doClick(0);
        check(app.getGamePanel() == previous && !app.isChoosing(),
            "Back did not preserve prior game");

        previous.getNewGameButton().doClick(0);
        confirm.set(true);
        chooser.getChoice(Difficulty.EASY).doClick(0);
        chooser.getStartButton().doClick(0);
        GamePanel fresh = app.getGamePanel();
        check(fresh != previous && fresh.getGame().getRemainingSteps() == 45 &&
            fresh.getGame().getStepsUsed() == 0 && fresh.getGame().getScore() == 0,
            "Confirmed restart did not reset state");
    }

    private static void defeat() throws Exception {
        GameManager game = fixture(new int[][]{{7, 7}});
        GamePanel panel = new GamePanel(game, () -> {});
        panel.setSize(1000, 680);
        layout(panel);

        int limit = game.getRemainingSteps();
        for (int i = 0; i < limit; i++) {
            click(panel, i / 8, i % 8);
        }
        check(game.getStatus() == GameStatus.LOST &&
            panel.getFeedback().contains("DEFEAT") &&
            !panel.getModeButton(AttackMode.STANDARD).isEnabled() &&
            !panel.getModeButton(AttackMode.SQUARE_2).isEnabled() &&
            panel.getNewGameButton().isEnabled(), "Defeat screen and disabled attacks");
        click(panel, 7, 7);
        check(game.getVisibleBoard()[7][7] == '~' &&
            game.getStepsUsed() == limit, "Board accepted shot after defeat");
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try { test(args); }
            catch (Exception e) { throw new RuntimeException(e); }
        });
        System.out.println("All desktop UI integration tests passed.");
    }
}
