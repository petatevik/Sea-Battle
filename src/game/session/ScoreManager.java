package game.session;

import game.player.AttackReport;

public final class ScoreManager {

    private static final int HIT_POINTS = 10;
    private static final int MISS_PENALTY = 2;
    private static final int SUNK_SHIP_POINTS = 50;
    private static final int REMAINING_STEP_POINTS = 5;

    private int score;
    private boolean victoryBonusAwarded;

    public void recordAttack(AttackReport report) {
        if (!report.isAccepted()) {
            return;
        }

        score += report.getHitCells() * HIT_POINTS;
        score -= report.getMissedCells() * MISS_PENALTY;
        score += report.getDestroyedShips() * SUNK_SHIP_POINTS;
    }

    public void awardVictoryBonus(int remainingSteps) {
        if (!victoryBonusAwarded) {
            score += Math.max(0, remainingSteps) * REMAINING_STEP_POINTS;
            victoryBonusAwarded = true;
        }
    }

    public int getScore() {
        return score;
    }
}
