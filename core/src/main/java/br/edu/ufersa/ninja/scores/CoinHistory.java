package br.edu.ufersa.ninja.scores;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

import br.edu.ufersa.ninja.entities.MyList.MyList;

public final class CoinHistory {
    public static final int TOP_RECORD_COUNT = 7;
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

    public static int getTopSevenPlacement(int coins) {
        CoinRecord[] sortedRecords = load();
        MyList<CoinRecord> records = new MyList<>();
        for (int i = 0; i < sortedRecords.length; i++) {
            records.add(sortedRecords[i]);
        }

        int placement = 1;
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).coinsCollected >= coins) {
                placement++;
            }
        }
        return placement <= TOP_RECORD_COUNT ? placement : 0;
    }

    public static void save(CoinRecord record) {
        FileHandle file = Gdx.files.local(FILE_PATH);
        file.parent().mkdirs();
        CoinRecord[] previousRecords = load();
        CoinRecord[] records = new CoinRecord[previousRecords.length + 1];
        System.arraycopy(previousRecords, 0, records, 0, previousRecords.length);
        records[previousRecords.length] = record;
        sortDescending(records);

        StringBuilder contents = new StringBuilder();
        for (int i = 0; i < records.length; i++) {
            contents.append(records[i].toFileLine()).append('\n');
        }
        file.writeString(contents.toString(), false, "UTF-8");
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
