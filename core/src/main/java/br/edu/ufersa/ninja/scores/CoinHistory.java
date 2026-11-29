package br.edu.ufersa.ninja.scores;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

public final class CoinHistory {
    private static final String FILE_PATH = "scores/ninja-runner-coins.txt";

    private CoinHistory() {
    }

    public static CoinRecord[] load() {
        FileHandle file = Gdx.files.local(FILE_PATH);
        if (!file.exists()) {
            return new CoinRecord[0];
        }

        String contents = file.readString("UTF-8");
        String[] lines = contents.split("\\r?\\n");
        CoinRecord[] records = new CoinRecord[lines.length];
        int recordCount = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            records[recordCount++] = parseLine(lines[i], i + 1);
        }

        CoinRecord[] result = new CoinRecord[recordCount];
        System.arraycopy(records, 0, result, 0, recordCount);
        sortDescending(result);
        return result;
    }

    public static int getHighestCoinCount() {
        CoinRecord[] records = load();
        return records.length == 0 ? -1 : records[0].coinsCollected;
    }

    public static void save(CoinRecord record) {
        FileHandle file = Gdx.files.local(FILE_PATH);
        file.parent().mkdirs();
        file.writeString(record.toFileLine() + "\n", true, "UTF-8");
    }

    private static void sortDescending(CoinRecord[] records) {
        for (int end = records.length - 1; end > 0; end--) {
            boolean swapped = false;
            for (int i = 0; i < end; i++) {
                if (records[i].coinsCollected < records[i + 1].coinsCollected) {
                    CoinRecord temporary = records[i];
                    records[i] = records[i + 1];
                    records[i + 1] = temporary;
                    swapped = true;
                }
            }
            if (!swapped) {
                break;
            }
        }
    }

    private static CoinRecord parseLine(String line, int lineNumber) {
        int separator = line.lastIndexOf(": ");
        if (separator < 0) {
            throw new IllegalStateException("Invalid coin record at line " + lineNumber + ".");
        }
        try {
            return new CoinRecord(
                    line.substring(0, separator).trim(),
                    Integer.parseInt(line.substring(separator + 2).trim()));
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Invalid coin count at line " + lineNumber + ".", exception);
        }
    }
}
