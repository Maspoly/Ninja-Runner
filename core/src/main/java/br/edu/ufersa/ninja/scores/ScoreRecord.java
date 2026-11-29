package br.edu.ufersa.ninja.scores;

public final class ScoreRecord {
    public final String playerName;
    public final int score;
    public final int distance;
    public final int enemiesDefeated;
    public final int coinsCollected;

    public ScoreRecord(String playerName, int score, int distance, int enemiesDefeated, int coinsCollected) {
        this.playerName = playerName;
        this.score = score;
        this.distance = distance;
        this.enemiesDefeated = enemiesDefeated;
        this.coinsCollected = coinsCollected;
    }

    String toFileLine() {
        return sanitize(playerName) + "|"
                + score + "|"
                + distance + "|"
                + enemiesDefeated + "|"
                + coinsCollected;
    }

    private static String sanitize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Ninja";
        }
        return value.trim()
                .replace('|', ' ')
                .replace('\n', ' ')
                .replace('\r', ' ');
    }
}
