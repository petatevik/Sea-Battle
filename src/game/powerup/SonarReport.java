package game.powerup;

public final class SonarReport {

    private final PowerUpResult result;
    private final int detectedCells;

    private SonarReport(PowerUpResult result, int detectedCells) {
        this.result = result;
        this.detectedCells = detectedCells;
    }

    public static SonarReport success(int detectedCells) {
        if (detectedCells < 0 || detectedCells > 9) {
            throw new IllegalArgumentException("Invalid sonar count.");
        }
        return new SonarReport(PowerUpResult.SUCCESS, detectedCells);
    }

    public static SonarReport rejected(PowerUpResult result) {
        if (result == null || result == PowerUpResult.SUCCESS) {
            throw new IllegalArgumentException("Expected a rejection.");
        }
        return new SonarReport(result, -1);
    }

    public PowerUpResult getResult() {
        return result;
    }

    // Returns -1 for rejected scans.
    public int getDetectedCells() {
        return detectedCells;
    }

    public boolean isSuccessful() {
        return result == PowerUpResult.SUCCESS;
    }
}
