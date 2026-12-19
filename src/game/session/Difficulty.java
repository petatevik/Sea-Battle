package game.session;

public enum Difficulty {
    EASY(45),
    MEDIUM(35),
    HARD(28);

    private final int startingSteps;

    Difficulty(int startingSteps) {
        this.startingSteps = startingSteps;
    }

    public int getStartingSteps() {
        return startingSteps;
    }
}
