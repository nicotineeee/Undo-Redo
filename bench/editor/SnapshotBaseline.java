package bench.editor;

public class SnapshotBaseline {

    private String[][] historySnapshots;
    private int size;

    public SnapshotBaseline(int capacity) {
        historySnapshots = new String[Math.max(1, capacity)][];
        size = 0;
    }

    public void saveSnapshot(String[] currentDoc) {
        if (currentDoc == null) {
            return;
        }

        if (size >= historySnapshots.length) {
            String[][] newHistory = new String[historySnapshots.length * 2][];
            for (int i = 0; i < historySnapshots.length; i++) {
                newHistory[i] = historySnapshots[i];
            }
            historySnapshots = newHistory;
        }

        String[] snapshot = new String[currentDoc.length];
        for (int i = 0; i < currentDoc.length; i++) {
            snapshot[i] = currentDoc[i];
        }

        historySnapshots[size] = snapshot;
        size++;
    }

    public String[] restoreLatestSnapshot() {
        if (size == 0) {
            return null;
        }

        size--;
        String[] snapshot = historySnapshots[size];
        historySnapshots[size] = null; 
        return snapshot;
    }
}