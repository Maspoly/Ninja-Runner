package br.edu.ufersa.ninja.scores;

public final class CoinRecord {
    public final String playerName;
    public final int coinsCollected;

    public CoinRecord(String playerName, int coinsCollected) {
        this.playerName = playerName;
        this.coinsCollected = coinsCollected;
    }

    String toFileLine() {
        return sanitize(playerName) + ": " + coinsCollected;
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
