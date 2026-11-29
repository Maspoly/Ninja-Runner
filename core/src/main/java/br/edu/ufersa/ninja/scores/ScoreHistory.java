package br.edu.ufersa.ninja.scores;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

public final class ScoreHistory {
    private static final String FILE_PATH = "scores/ninja-runner-scores.txt";

    private ScoreHistory() {
    }

    public static ScoreRecord[] load() {
        FileHandle file = Gdx.files.local(FILE_PATH);
        if (!file.exists()) {
            return new ScoreRecord[0];
        }

        String contents = file.readString("UTF-8");
        String[] lines = contents.split("\\r?\\n");
        ScoreRecord[] records = new ScoreRecord[lines.length];
        int recordCount = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            records[recordCount++] = parseLine(lines[i], i + 1);
        }

        ScoreRecord[] result = new ScoreRecord[recordCount];
        System.arraycopy(records, 0, result, 0, recordCount);
        sortDescending(result);
        return result;
    }

    private static void sortDescending(ScoreRecord[] records) {
        for (int end = records.length - 1; end > 0; end--) {
            boolean swapped = false;
            for (int j = 0; j < end; j++) {
                if (records[j].score < records[j + 1].score) {
                    ScoreRecord temporary = records[j];
                    records[j] = records[j + 1];
                    records[j + 1] = temporary;
                    swapped = true;
                }
            }
            if (!swapped) {
                break;
            }
        }
    }

    public static int getHighestScore() {
        ScoreRecord[] records = load();
        int highestScore = -1;
        for (int i = 0; i < records.length; i++) {
            highestScore = Math.max(highestScore, records[i].score);
        }
        return highestScore;
    }

    public static void save(ScoreRecord record) {
        FileHandle file = Gdx.files.local(FILE_PATH);
        file.parent().mkdirs();
        file.writeString(record.toFileLine() + "\n", true, "UTF-8");
    }

    private static ScoreRecord parseLine(String line, int lineNumber) {
        int separator = line.lastIndexOf(": ");
        if (separator >= 0) {
            try {
                return new ScoreRecord(
                        line.substring(0, separator).trim(),
                        Integer.parseInt(line.substring(separator + 2).trim()),
                        0,
                        0,
                        0);
            } catch (NumberFormatException exception) {
                throw new IllegalStateException("Invalid score values at line " + lineNumber + ".", exception);
            }
        }

        // Read records written by the previous five-field format.
        String[] fields = line.split("\\|", -1);
        if (fields.length != 5) {
            throw new IllegalStateException("Invalid score record at line " + lineNumber + ".");
        }
        try {
            return new ScoreRecord(
                    fields[0],
                    Integer.parseInt(fields[1]),
                    Integer.parseInt(fields[2]),
                    Integer.parseInt(fields[3]),
                    Integer.parseInt(fields[4]));
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Invalid score values at line " + lineNumber + ".", exception);
        }
    }
}
