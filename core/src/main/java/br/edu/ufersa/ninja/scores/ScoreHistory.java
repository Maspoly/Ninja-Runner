package br.edu.ufersa.ninja.scores;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

import br.edu.ufersa.ninja.entities.MyList.MyList;

public final class ScoreHistory {
    public static final int TOP_RECORD_COUNT = 7;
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
                if (comesBefore(records[j + 1], records[j])) {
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

    public static int getTopSevenPlacement(int score, int coins) {
        ScoreRecord[] sortedRecords = load();
        MyList<ScoreRecord> records = new MyList<>();
        for (int i = 0; i < sortedRecords.length; i++) {
            records.add(sortedRecords[i]);
        }

        int placement = 1;
        for (int i = 0; i < records.size(); i++) {
            ScoreRecord existing = records.get(i);
            if (existing.score > score
                    || existing.score == score && existing.coinsCollected >= coins) {
                placement++;
            }
        }
        return placement <= TOP_RECORD_COUNT ? placement : 0;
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
        ScoreRecord[] previousRecords = load();
        ScoreRecord[] records = new ScoreRecord[previousRecords.length + 1];
        System.arraycopy(previousRecords, 0, records, 0, previousRecords.length);
        records[previousRecords.length] = record;
        sortDescending(records);

        StringBuilder contents = new StringBuilder();
        for (int i = 0; i < records.length; i++) {
            contents.append(records[i].toFileLine()).append('\n');
        }
        file.writeString(contents.toString(), false, "UTF-8");
    }

    private static boolean comesBefore(ScoreRecord first, ScoreRecord second) {
        return first.score > second.score
                || first.score == second.score && first.coinsCollected > second.coinsCollected;
    }

    private static ScoreRecord parseLine(String line, int lineNumber) {
        if (line.indexOf('|') >= 0) {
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
        throw new IllegalStateException("Invalid score record at line " + lineNumber + ".");
    }
}
