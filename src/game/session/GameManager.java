package game.session;

import game.board.Board;
import game.player.AttackReport;
import game.player.Computer;
import game.player.ShotResult;
import game.powerup.PowerUp;
import game.powerup.PowerUpInventory;
import game.powerup.PowerUpResult;
import game.powerup.SonarReport;
import game.weapon.Weapon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Public session API for the console and future graphical frontend.
 * Construct a new GameManager to start a new game.
 */
public final class GameManager {

    private final Computer computer;
    private final Difficulty difficulty;
    private final BonusManager bonusManager = new BonusManager();
    private final ScoreManager scoreManager = new ScoreManager();
    private final PowerUpInventory powerUps = new PowerUpInventory();

    private int bonusSteps;
    private int shipsDestroyed;
    private int ordinaryHitStreak;
    private int freeShotsUsed;
    private boolean fourCellRewardClaimed;
    private GameStatus status = GameStatus.IN_PROGRESS;

    private List<BonusManager.Bonus> lastBonuses = Collections.emptyList();
    private List<PowerUp> lastPowerUpsEarned = Collections.emptyList();

    public GameManager() {
        this(Difficulty.MEDIUM);
    }

    public GameManager(Difficulty difficulty) {
        this(difficulty, new Computer());
    }

    // Package-private constructor for deterministic testing.
    GameManager(Difficulty difficulty, Computer computer) {
        this.difficulty = Objects.requireNonNull(difficulty);
        this.computer = Objects.requireNonNull(computer);
    }

    private void clearEvents() {
        lastBonuses = Collections.emptyList();
        lastPowerUpsEarned = Collections.emptyList();
    }

    public AttackReport takeShot(int row, int col) {
        clearEvents();

        if (status != GameStatus.IN_PROGRESS) {
            return AttackReport.rejected(ShotResult.GAME_OVER);
        }

        return processAttack(computer.takeShotReport(row, col), true);
    }

    public AttackReport fireWeapon(Weapon weapon, int row, int col) {
        clearEvents();

        if (status != GameStatus.IN_PROGRESS) {
            return AttackReport.rejected(ShotResult.GAME_OVER);
        }

        return processAttack(
            computer.fireWeaponReport(weapon, row, col), false
        );
    }

    // Performs a normal scored shot without charging a paid step.
    // Rejected shots retain the power-up.
    public AttackReport useFreeShot(int row, int col) {
        clearEvents();

        if (status != GameStatus.IN_PROGRESS) {
            return AttackReport.rejected(ShotResult.GAME_OVER);
        }

        if (powerUps.getQuantity(PowerUp.FREE_SHOT) == 0) {
            return AttackReport.rejected(ShotResult.POWER_UP_UNAVAILABLE);
        }

        AttackReport report = computer.takeShotReport(row, col);

        if (report.isAccepted()) {
            powerUps.consume(PowerUp.FREE_SHOT);
            freeShotsUsed++;
        }

        return processAttack(report, true);
    }

    // Sonar scans a 3x3 square from its upper-left cell.
    // It reports just a count of unhit ship cells, not their locations.
    public SonarReport useSonar(int row, int col) {
        clearEvents();

        if (status != GameStatus.IN_PROGRESS) {
            return SonarReport.rejected(PowerUpResult.GAME_OVER);
        }

        int n = Board.getBoardSize();

        if (row < 0 || col < 0 || row > n - 3 || col > n - 3) {
            return SonarReport.rejected(PowerUpResult.INVALID_COORDINATES);
        }

        if (powerUps.getQuantity(PowerUp.SONAR) == 0) {
            return SonarReport.rejected(PowerUpResult.UNAVAILABLE);
        }

        int count = computer.scanSonar(row, col);
        powerUps.consume(PowerUp.SONAR);

        return SonarReport.success(count);
    }

    // Reloads the selected weapon by one use without charging a step.
    public PowerUpResult useWeaponReload(Weapon.Kind kind) {
        clearEvents();

        if (status != GameStatus.IN_PROGRESS) {
            return PowerUpResult.GAME_OVER;
        }

        if (kind == null) {
            return PowerUpResult.INVALID_WEAPON;
        }

        if (!powerUps.consume(PowerUp.WEAPON_RELOAD)) {
            return PowerUpResult.UNAVAILABLE;
        }

        computer.addWeaponUse(kind);
        return PowerUpResult.SUCCESS;
    }

    private AttackReport processAttack(
        AttackReport report, boolean ordinaryAttack
    ) {
        if (!report.isAccepted()) {
            return report;
        }

        scoreManager.recordAttack(report);
        shipsDestroyed += report.getDestroyedShips();

        List<PowerUp> earned = new ArrayList<>();

        // Three consecutive accepted ordinary hits earn one Sonar.
        // Misses and accepted special attacks break the streak.
        // Invalid commands, scans and reloads do not affect it.
        if (ordinaryAttack && report.getHitCells() == 1) {
            ordinaryHitStreak++;

            if (ordinaryHitStreak == 3) {
                grantPowerUp(PowerUp.SONAR, earned);
                ordinaryHitStreak = 0;
            }
        } else {
            ordinaryHitStreak = 0;
        }

        // The fleet has one four-cell ship, so this reward is one-time.
        if (!fourCellRewardClaimed &&
            report.getDestroyedShipSizes().contains(4)) {
            grantPowerUp(PowerUp.FREE_SHOT, earned);
            fourCellRewardClaimed = true;
        }

        // Grant all crossed milestones before checking defeat.
        lastBonuses = bonusManager.unlock(shipsDestroyed);

        for (BonusManager.Bonus bonus : lastBonuses) {
            bonusSteps += bonus.getExtraSteps();

            if (bonus.getWeaponKind() != null) {
                computer.addWeaponUse(bonus.getWeaponKind());
            }

            if (bonus.getPowerUp() != null) {
                grantPowerUp(bonus.getPowerUp(), earned);
            }
        }

        lastPowerUpsEarned = Collections.unmodifiableList(earned);

        // Victory has priority, even when the final paid step was used.
        if (computer.allShipsDestroyed()) {
            status = GameStatus.WON;
            scoreManager.awardVictoryBonus(getRemainingSteps());
        } else if (getRemainingSteps() == 0) {
            status = GameStatus.LOST;
        }

        return report;
    }

    private void grantPowerUp(PowerUp powerUp, List<PowerUp> earned) {
        powerUps.add(powerUp);
        earned.add(powerUp);
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public GameStatus getStatus() {
        return status;
    }

    // Computer counts all accepted attacks; free shots are not paid steps.
    public int getStepsUsed() {
        return computer.getSteps() - freeShotsUsed;
    }

    public int getTotalAttacks() {
        return computer.getSteps();
    }

    public int getFreeShotsUsed() {
        return freeShotsUsed;
    }

    public int getRemainingSteps() {
        return Math.max(
            0, difficulty.getStartingSteps() + bonusSteps - getStepsUsed()
        );
    }

    public int getBonusSteps() {
        return bonusSteps;
    }

    public int getShipsDestroyed() {
        return shipsDestroyed;
    }

    public int getTotalShips() {
        return computer.getTotalShips();
    }

    public int getScore() {
        return scoreManager.getScore();
    }

    public int getRemainingWeapons(Weapon.Kind kind) {
        return computer.getRemainingWeapons(kind);
    }

    public int getPowerUpCount(PowerUp powerUp) {
        return powerUps.getQuantity(powerUp);
    }

    public int getOrdinaryHitStreak() {
        return ordinaryHitStreak;
    }

    public char[][] getVisibleBoard() {
        return computer.getVisibleBoard();
    }

    // Milestone rewards and all newly earned inventory items.
    public List<BonusManager.Bonus> getLastBonuses() {
        return lastBonuses;
    }

    public List<PowerUp> getLastPowerUpsEarned() {
        return lastPowerUpsEarned;
    }

    public BonusManager.Bonus getNextBonus() {
        return bonusManager.getNextBonus();
    }
}
