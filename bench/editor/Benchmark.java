package bench.editor;

import editor.history.HistoryManager;
import editor.model.TextDocument;
import editor.ui.CommandParser;
import editor.ui.EditorController;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.function.Supplier;

public class Benchmark {

    private static final int WARMUP_RUNS = 5;
    private static final int MEASURED_RUNS = 7;

    public static void main(String[] args) {
        int[] sizes = {1000, 10000, 100000};
        System.out.println("=== BAT DAU DO HIEU NANG (BENCHMARK) ===");

        File dir = new File("results");
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter("results/benchmark.csv"))) {
            writer.println("Size,Experiment,MedianTimeNs,TimeMs");

            for (int n : sizes) {
                System.out.println("--- DANG THU NGHIEM VOI SO DONG N = " + n + " ---");
                runDoublyLinkedListExp(n, writer);
                runUndoRedoExp(n, writer);
                runBatchingExp(n);
                runMemoryBudgetExp(n);
                runBaselineExp(n, writer);
            }

            if (writer.checkError()) {
                System.out.println("Loi Benchmark: khong ghi duoc file CSV");
            } else {
                System.out.println("Hoan thanh Benchmark! Ket qua luu tai results/benchmark.csv");
            }
        } catch (Exception e) {
            System.out.println("Loi Benchmark: " + e);
        }
    }

    private static long median(Supplier<Runnable> setup) {
        for (int w = 0; w < WARMUP_RUNS; w++) {
            setup.get().run();
        }

        long[] times = new long[MEASURED_RUNS];
        for (int r = 0; r < MEASURED_RUNS; r++) {
            Runnable task = setup.get();
            long start = System.nanoTime();
            task.run();
            times[r] = System.nanoTime() - start;
        }

        Arrays.sort(times);
        return times[MEASURED_RUNS / 2];
    }

    private static void writeRow(PrintWriter writer, int n, String name, long medianNs) {
        writer.println(n + "," + name + "," + medianNs + "," + medianNs / 1_000_000.0);
    }

    private static EditorController newController() {
        return new EditorController(new TextDocument(), new HistoryManager());
    }

    private static CommandParser.ParsedCommand[] insertCommands(int n) {
        CommandParser.ParsedCommand[] commands = new CommandParser.ParsedCommand[n];
        for (int i = 0; i < n; i++) {
            commands[i] = CommandParser.parse("INSERT Line " + i);
        }
        return commands;
    }

    private static void runDoublyLinkedListExp(int n, PrintWriter writer) {
        CommandParser.ParsedCommand[] inserts = insertCommands(n);

        long result = median(() -> {
            EditorController controller = newController(); // tài liệu rỗng cho mỗi lượt
            return () -> {
                for (CommandParser.ParsedCommand cmd : inserts) {
                    controller.handle(cmd);
                }
            };
        });
        writeRow(writer, n, "DoublyLinkedList", result);
    }

    private static void runUndoRedoExp(int n, PrintWriter writer) {
        CommandParser.ParsedCommand[] inserts = insertCommands(n);
        CommandParser.ParsedCommand undo = CommandParser.parse("UNDO");
        CommandParser.ParsedCommand redo = CommandParser.parse("REDO");

        long result = median(() -> {
            EditorController controller = newController();
            for (CommandParser.ParsedCommand cmd : inserts) {
                controller.handle(cmd);
            }
            return () -> {
                for (int i = 0; i < n; i++) {
                    controller.handle(undo);
                }
                for (int i = 0; i < n; i++) {
                    controller.handle(redo);
                }
            };
        });
        writeRow(writer, n, "UndoRedo", result);
    }

    private static void runBatchingExp(int n) {
        System.out.println("[BO QUA] Batching (N = " + n + "): chua cai dat");
    }

    private static void runMemoryBudgetExp(int n) {
        System.out.println("[BO QUA] MemoryBudget (N = " + n + "): chua cai dat");
    }

    private static void runBaselineExp(int n, PrintWriter writer) {
        String[] sampleDoc = new String[n];
        for (int i = 0; i < n; i++) {
            sampleDoc[i] = "Sample text line " + i;
        }

        long snapshot = median(() -> {
            SnapshotBaseline baseline = new SnapshotBaseline(1);
            return () -> baseline.saveSnapshot(sampleDoc);
        });
        writeRow(writer, n, "Baseline_Snapshot", snapshot);

        long arrayStack = median(() -> {
            ArrayStackBaseline stack = new ArrayStackBaseline(16);
            return () -> {
                for (int i = 0; i < n; i++) {
                    stack.push("Sample command");
                }
            };
        });
        writeRow(writer, n, "Baseline_ArrayStack", arrayStack);
    }
}