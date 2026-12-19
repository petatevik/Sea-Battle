package game.session;

import game.board.Board;
import game.board.CellStatus;
import game.player.AttackReport;
import game.player.Computer;
import game.player.ShotResult;
import game.weapon.Weapon;
import game.powerup.PowerUp;
import game.powerup.PowerUpResult;
import game.weapon.Weapon2x2;
import game.weapon.Weapon3x3;
import java.lang.reflect.Field;
import java.util.List;

public final class GameSessionTest {

    private static GameManager fixture(Difficulty difficulty, int[][] ships)
            throws Exception {
        Computer computer = new Computer();
        Field boardField = Computer.class.getDeclaredField("computerBoard");
        boardField.setAccessible(true);
        Board board = (Board) boardField.get(computer);

        for (int r = 0; r < Board.getBoardSize(); r++) {
            for (int c = 0; c < Board.getBoardSize(); c++) {
                board.getCell(r, c).setStatus(CellStatus.EMPTY);
            }
        }

        for (int[] ship : ships) {
            board.getCell(ship[0], ship[1]).setStatus(CellStatus.SHIP);
        }

        return new GameManager(difficulty, computer);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void difficultyAndRejectedAttacks() {
        check(new GameManager(Difficulty.EASY).getRemainingSteps() == 45,
            "Easy limit");
        check(new GameManager().getRemainingSteps() == 35, "Medium default");
        GameManager g = new GameManager(Difficulty.HARD);
        check(g.getRemainingSteps() == 28, "Hard limit");
        check(g.getStatus() == GameStatus.IN_PROGRESS, "Starting state");

        check(g.takeShot(-1, 0).getResult()
            == ShotResult.INVALID_COORDINATES, "Invalid shot result");
        check(g.fireWeapon(new Weapon2x2(), 7, 7).getResult()
            == ShotResult.INVALID_COORDINATES, "Invalid weapon target");
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 1,
            "Invalid weapon consumed");
        check(g.getScore() == 0 && g.getStepsUsed() == 0 &&
            g.getRemainingSteps() == 28, "Rejected attack counted");
    }

    private static void milestoneAndScoreTests() throws Exception {
        GameManager g = fixture(Difficulty.HARD, new int[][]{
            {0, 0}, {0, 2}, {2, 0}, {2, 2},
            {0, 4}, {0, 6}, {2, 4}, {2, 6}, {4, 0}, {4, 2}
        });

        g.takeShot(4, 0);
        g.takeShot(4, 2);

        check(g.getScore() == 120, "Single ship scoring");

        AttackReport report = g.fireWeapon(new Weapon3x3(), 0, 0);

        check(report.getHitCells() == 4 && report.getMissedCells() == 5,
            "Multi-ship attack counts");
        check(report.getDestroyedShips() == 4 &&
            g.getShipsDestroyed() == 6, "Multi-ship destruction count");
        check(g.getScore() == 350, "Per-cell scoring for multi-ship attack");
        check(g.getStepsUsed() == 3 && g.getRemainingSteps() == 28,
            "Step bonus after area attack");
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 1 &&
            g.getPowerUpCount(PowerUp.WEAPON_RELOAD) == 1,
            "Five-ship milestone must grant a reload instead of fixed ammo");
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_3) == 0,
            "Used 3x3 inventory");

        List<BonusManager.Bonus> unlocked = g.getLastBonuses();
        check(unlocked.size() == 2 &&
            unlocked.contains(BonusManager.Bonus.THREE_SHIPS) &&
            unlocked.contains(BonusManager.Bonus.FIVE_SHIPS),
            "Multiple crossed milestones");
        try {
            unlocked.clear();
            throw new AssertionError("Bonus list mutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }

        check(g.takeShot(0, 0).getResult() == ShotResult.ALREADY_SHOT &&
            g.getLastBonuses().isEmpty(), "Repeated shot granted bonus");
        check(g.getScore() == 350 && g.getStepsUsed() == 3,
            "Repeated shot changed score or steps");
        check(g.useWeaponReload(Weapon.Kind.SQUARE_2) == PowerUpResult.SUCCESS &&
            g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 2 &&
            g.getPowerUpCount(PowerUp.WEAPON_RELOAD) == 0,
            "Reload stacked one chosen use");

        g.takeShot(0, 4);
        check(g.getBonusSteps() == 6 &&
            g.getLastBonuses().contains(BonusManager.Bonus.SEVEN_SHIPS),
            "Seven-ship step reward");

        g.takeShot(0, 6);
        g.takeShot(2, 4);
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_3) == 1,
            "Nine-ship ammunition reward");
        g.takeShot(2, 6);

        check(g.getStatus() == GameStatus.WON, "Victory");
        check(g.getShipsDestroyed() == 10 && g.getStepsUsed() == 7,
            "Final progress");
        check(g.getRemainingSteps() == 27 && g.getScore() == 725,
            "Final score includes remaining-step bonus");
        check(g.getNextBonus() == null, "Completed milestones");

        check(g.takeShot(7, 7).getResult() == ShotResult.GAME_OVER &&
            g.getScore() == 725 && g.getStepsUsed() == 7,
            "Post-win attack changed game");
    }

    private static void sameShipCountedOnce() throws Exception {
        GameManager g = fixture(Difficulty.MEDIUM,
            new int[][]{{0, 0}, {0, 1}, {0, 2}, {7, 7}});

        AttackReport report = g.fireWeapon(new Weapon3x3(), 0, 0);
        check(report.getHitCells() == 3 && report.getMissedCells() == 6 &&
            report.getDestroyedShips() == 1, "Same ship counted more than once");
        check(g.getScore() == 68, "Incorrect score on multi-cell hit");
        check(g.getShipsDestroyed() == 1, "Incorrect ship count");
    }

    private static void finalStepAndDefeat() throws Exception {
        GameManager loss = fixture(Difficulty.HARD, new int[][]{{7, 7}});

        for (int i = 0; i < 28; i++) {
            check(loss.takeShot(i / 8, i % 8).isAccepted(), "Water shot");
        }

        check(loss.getStatus() == GameStatus.LOST &&
            loss.getRemainingSteps() == 0 && loss.getScore() == -56,
            "Loss or score incorrect");

        check(loss.fireWeapon(new Weapon3x3(), 5, 5).getResult()
            == ShotResult.GAME_OVER &&
            loss.getRemainingWeapons(Weapon.Kind.SQUARE_3) == 1 &&
            loss.getVisibleBoard()[7][7] == '~', "Attack after loss");

        GameManager win = fixture(Difficulty.HARD, new int[][]{{7, 7}});

        for (int i = 0; i < 27; i++) {
            win.takeShot(i / 8, i % 8);
        }

        win.takeShot(7, 7);
        check(win.getStatus() == GameStatus.WON &&
            win.getRemainingSteps() == 0 && win.getScore() == 6,
            "Final-step victory must override defeat");

        GameManager rescued = fixture(Difficulty.HARD,
            new int[][]{{7, 0}, {7, 2}, {7, 4}, {7, 6}});

        rescued.takeShot(7, 0);
        rescued.takeShot(7, 2);

        for (int i = 0; i < 25; i++) {
            rescued.takeShot(i / 8, i % 8);
        }

        check(rescued.getRemainingSteps() == 1, "Expected one step left");
        rescued.takeShot(7, 4);
        check(rescued.getRemainingSteps() == 3 &&
            rescued.getStatus() == GameStatus.IN_PROGRESS &&
            rescued.getLastBonuses().contains(BonusManager.Bonus.THREE_SHIPS),
            "Milestone earned on final step must prevent defeat");
    }

    private static void bonusManagerTests() {
        BonusManager manager = new BonusManager();
        check(manager.unlock(0).isEmpty(), "Premature bonus");
        check(manager.unlock(9).size() == 4, "Skipped milestone rewards");
        check(manager.unlock(10).isEmpty(), "Duplicate reward");
    }

    public static void main(String[] args) throws Exception {
        difficultyAndRejectedAttacks();
        milestoneAndScoreTests();
        sameShipCountedOnce();
        finalStepAndDefeat();
        bonusManagerTests();
        System.out.println("All game-session tests passed.");
    }
}
