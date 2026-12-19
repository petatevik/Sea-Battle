package game.session;

import game.board.Board;
import game.board.CellStatus;
import game.player.AttackReport;
import game.player.Computer;
import game.player.ShotResult;
import game.powerup.PowerUp;
import game.powerup.PowerUpResult;
import game.powerup.SonarReport;
import game.weapon.Weapon;
import game.weapon.Weapon1x8;
import game.weapon.Weapon2x2;
import game.weapon.Weapon3x3;

import java.lang.reflect.Field;
import java.util.Arrays;

public final class PowerUpTest {

    private static GameManager fixture(int[][] ships) throws Exception {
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

        return new GameManager(Difficulty.HARD, computer);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void sonarAndFreeShot() throws Exception {
        GameManager g = fixture(new int[][]{
            {0, 0}, {0, 1}, {0, 2}, {0, 3}, {4, 4}, {7, 7}
        });

        check(g.useSonar(0, 0).getResult() == PowerUpResult.UNAVAILABLE,
            "Sonar not earned");
        check(g.useFreeShot(0, 0).getResult() == ShotResult.POWER_UP_UNAVAILABLE,
            "Free Shot not earned");

        g.takeShot(0, 0);
        g.takeShot(0, 1);

        check(g.getOrdinaryHitStreak() == 2, "Ordinary streak");
        g.takeShot(0, 0);
        g.takeShot(-1, 1);

        check(g.getOrdinaryHitStreak() == 2,
            "Rejected attacks changed streak");

        g.takeShot(0, 2);
        check(g.getPowerUpCount(PowerUp.SONAR) == 1 &&
            g.getOrdinaryHitStreak() == 0 &&
            g.getLastPowerUpsEarned().contains(PowerUp.SONAR),
            "Sonar grant");

        int steps = g.getRemainingSteps();
        int score = g.getScore();
        char[][] before = g.getVisibleBoard();

        check(g.useSonar(7, 7).getResult() == PowerUpResult.INVALID_COORDINATES &&
            g.getPowerUpCount(PowerUp.SONAR) == 1,
            "Invalid sonar scan consumed bonus");

        SonarReport scan = g.useSonar(0, 1);
        check(scan.isSuccessful() && scan.getDetectedCells() == 1,
            "Sonar counts only unhit ship cells");
        check(g.getPowerUpCount(PowerUp.SONAR) == 0 &&
            g.getRemainingSteps() == steps &&
            g.getScore() == score &&
            Arrays.deepEquals(before, g.getVisibleBoard()),
            "Sonar changed board, score or steps");
        check(g.useSonar(0, 1).getDetectedCells() == -1,
            "Rejected scan leaked a count");

        AttackReport sink = g.takeShot(0, 3);
        check(sink.getDestroyedShipSizes().equals(Arrays.asList(4)) &&
            g.getPowerUpCount(PowerUp.FREE_SHOT) == 1,
            "Four-cell ship reward");
        check(g.getLastPowerUpsEarned().contains(PowerUp.FREE_SHOT),
            "Missing Free Shot event");

        int paidSteps = g.getStepsUsed();
        int totalAttacks = g.getTotalAttacks();
        int paidBudget = g.getRemainingSteps();
        int previousScore = g.getScore();

        check(g.useFreeShot(0, 1).getResult() == ShotResult.ALREADY_SHOT,
            "Repeated free shot accepted");
        check(g.useFreeShot(8, 0).getResult() ==
            ShotResult.INVALID_COORDINATES, "Off-board free shot");
        check(g.getPowerUpCount(PowerUp.FREE_SHOT) == 1,
            "Rejected Free Shot consumed bonus");

        check(g.useFreeShot(3, 3).getResult() == ShotResult.MISS,
            "Free shot did not behave like ordinary attack");
        check(g.getStepsUsed() == paidSteps &&
            g.getRemainingSteps() == paidBudget &&
            g.getTotalAttacks() == totalAttacks + 1 &&
            g.getFreeShotsUsed() == 1 &&
            g.getPowerUpCount(PowerUp.FREE_SHOT) == 0 &&
            g.getScore() == previousScore - 2 &&
            g.getOrdinaryHitStreak() == 0,
            "Free Shot accounting or scoring");
    }

    private static void specialWeaponsAndStreaks() throws Exception {
        GameManager g = fixture(new int[][]{
            {0, 0}, {0, 1}, {0, 2}, {0, 3},
            {7, 7}, {4, 4}
        });

        g.takeShot(0, 0);
        g.takeShot(0, 1);

        AttackReport area = g.fireWeapon(new Weapon1x8(), 0, 0);

        check(area.getHitCells() == 2 &&
            area.getDestroyedShips() == 1 &&
            g.getOrdinaryHitStreak() == 0 &&
            g.getPowerUpCount(PowerUp.SONAR) == 0,
            "Special weapon exploits ordinary streak");
        check(g.getPowerUpCount(PowerUp.FREE_SHOT) == 1,
            "Four-cell ship sunk by area attack did not grant reward");

        int paidSteps = g.getStepsUsed();
        AttackReport freeHit = g.useFreeShot(4, 4);

        check(freeHit.getDestroyedShips() == 1 &&
            g.getStepsUsed() == paidSteps &&
            g.getOrdinaryHitStreak() == 1,
            "Valid free hit should behave like ordinary hit");
    }

    private static void reloadChoice() throws Exception {
        GameManager g = fixture(new int[][]{
            {0, 0}, {0, 2}, {2, 0}, {2, 2}, {4, 0}, {7, 7}
        });

        g.fireWeapon(new Weapon3x3(), 0, 0);
        g.takeShot(4, 0);

        check(g.getShipsDestroyed() == 5 &&
            g.getPowerUpCount(PowerUp.WEAPON_RELOAD) == 1 &&
            g.getRemainingWeapons(Weapon.Kind.SQUARE_3) == 0 &&
            g.getLastPowerUpsEarned().contains(PowerUp.WEAPON_RELOAD),
            "Reload milestone");

        int steps = g.getStepsUsed(), score = g.getScore();

        check(g.useWeaponReload(null) == PowerUpResult.INVALID_WEAPON &&
            g.getPowerUpCount(PowerUp.WEAPON_RELOAD) == 1,
            "Invalid reload consumed reward");
        check(g.useWeaponReload(Weapon.Kind.SQUARE_3) == PowerUpResult.SUCCESS &&
            g.getRemainingWeapons(Weapon.Kind.SQUARE_3) == 1,
            "Reload must give chosen weapon one use");
        check(g.useWeaponReload(Weapon.Kind.LINE) == PowerUpResult.UNAVAILABLE &&
            g.getRemainingWeapons(Weapon.Kind.LINE) == 1 &&
            g.getScore() == score && g.getStepsUsed() == steps,
            "Reload duplicated or charged steps or score");
    }

    private static void repeatedStreakAndAfterLoss() throws Exception {
        GameManager g = fixture(new int[][]{
            {0, 0}, {0, 1}, {0, 2}, {0, 3},
            {2, 0}, {2, 1}, {7, 7}
        });

        g.takeShot(0, 0);
        g.takeShot(0, 1);
        g.takeShot(0, 2);
        g.takeShot(0, 3);
        g.takeShot(2, 0);
        g.takeShot(2, 1);

        check(g.getPowerUpCount(PowerUp.SONAR) == 2 &&
            g.getPowerUpCount(PowerUp.FREE_SHOT) == 1,
            "Repeated non-overlapping streak or free shot grant");

        // Use up paid steps without sinking the last ship.
        for (int r = 0; r < 8 && g.getStatus() == GameStatus.IN_PROGRESS; r++) {
            for (int c = 0; c < 8 && g.getStatus() == GameStatus.IN_PROGRESS; c++) {
                if (!(r == 7 && c == 7)) {
                    g.takeShot(r, c);
                }
            }
        }

        check(g.getStatus() == GameStatus.LOST, "Expected defeat");
        check(g.useSonar(0, 0).getResult() == PowerUpResult.GAME_OVER &&
            g.useWeaponReload(Weapon.Kind.LINE) == PowerUpResult.GAME_OVER &&
            g.useFreeShot(7, 7).getResult() == ShotResult.GAME_OVER &&
            g.getPowerUpCount(PowerUp.SONAR) == 2 &&
            g.getPowerUpCount(PowerUp.FREE_SHOT) == 1,
            "Power-up usable after defeat");
    }

    public static void main(String[] args) throws Exception {
        sonarAndFreeShot();
        specialWeaponsAndStreaks();
        reloadChoice();
        repeatedStreakAndAfterLoss();
        System.out.println("All power-up tests passed.");
    }
}
