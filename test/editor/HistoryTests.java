package test.editor;

import editor.history.EditCommand;
import editor.history.HistoryManager;

public class HistoryTests {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        if (!runAll()) {
            System.exit(1);
        }
    }

    public static boolean runAll() {
        passed = 0;
        failed = 0;

        testUndoRedoLifo();
        testBranchingClearsRedo();
        testFailedExecuteKeepsRedo();
        testFailedUndoKeepsUndo();
        testFailedRedoKeepsRedo();
        testOversizedSingleCommand();
        testLowerLimitEvictsUndoThenRedoBottom();
        testExactLimitNoDrop();
        testNegativeLimitThrows();
        testClearAndUnlimited();
        testExecuteNullThrows();

        System.out.println("Kiểm thử HistoryTests: " + passed + " đạt, " + failed + " thất bại");
        return failed == 0;
    }

    private static void testUndoRedoLifo() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();

        h.execute(new AppendCommand(state, "A", 10));
        h.execute(new AppendCommand(state, "B", 10));
        h.execute(new AppendCommand(state, "C", 10));
        check("ABC".equals(state.toString()) && h.undoSize() == 3 && h.redoSize() == 0 && h.usedBytes() == 30L, "H01 thực thi 3 lệnh");
        check(h.undo() && "AB".equals(state.toString()) && h.undoSize() == 2 && h.redoSize() == 1,"H01 hoàn tác lần 1");
        check(h.undo() && "A".equals(state.toString()), "H01 hoàn tác lần 2");
        check(h.redo() && "AB".equals(state.toString()), "H01 làm lại lần 1");
        check(h.redo() && "ABC".equals(state.toString()), "H01 làm lại lần 2");
        check(!h.redo(), "H01 làm lại khi rỗng phải trả về false");

        h.undo();
        h.undo();
        h.undo();
        check("".equals(state.toString()) && !h.undo() && h.usedBytes() == 30L,"H01 hoàn tác quá mức vẫn giữ nguyên số byte ở Redo");
    }

    private static void testBranchingClearsRedo() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();

        h.execute(new AppendCommand(state, "A", 10));
        h.execute(new AppendCommand(state, "B", 10));
        h.undo();
        h.execute(new AppendCommand(state, "C", 15));

        check("AC".equals(state.toString()), "H02 trạng thái sau khi rẽ nhánh");
        check(h.redoSize() == 0 && !h.redo(), "H02 xóa sạch Redo sau khi rẽ nhánh");
        check(h.usedBytes() == 25L, "H02 tổng byte không còn tính lệnh Redo đã bỏ");
    }

    private static void testFailedExecuteKeepsRedo() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();

        h.execute(new AppendCommand(state, "A", 10));
        h.execute(new AppendCommand(state, "B", 10));
        h.undo();

        boolean threw = false;
        try {
            h.execute(new FailingCommand(true, false, false, 15));
        } catch (IllegalStateException e) {
            threw = true;
        }
        check(threw && h.undoSize() == 1 && h.redoSize() == 1 && h.usedBytes() == 20L && h.redo() && "AB".equals(state.toString()),"H03 lệnh execute bị lỗi vẫn giữ nguyên nhánh Redo");
    }

    private static void testFailedUndoKeepsUndo() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();

        h.execute(new AppendCommand(state, "A", 10));
        h.execute(new FailingCommand(false, true, false, 20));

        boolean threw = false;
        try {
            h.undo();
        } catch (IllegalStateException e) {
            threw = true;
        }
        check(threw && h.undoSize() == 2 && h.redoSize() == 0 && h.usedBytes() == 30L,"H04 gọi peek trước pop giúp giữ lệnh khi undo lỗi");
    }

    private static void testFailedRedoKeepsRedo() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();

        h.execute(new AppendCommand(state, "A", 10));
        h.execute(new FailingCommand(false, false, true, 20));
        h.undo();

        boolean threw = false;
        try {
            h.redo();
        } catch (IllegalStateException e) {
            threw = true;
        }
        check(threw && h.undoSize() == 1 && h.redoSize() == 1 && h.usedBytes() == 30L,"H05 gọi peek trước pop giúp giữ lệnh khi redo lỗi");
    }

    private static void testOversizedSingleCommand() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();
        h.setLimit(100L);

        h.execute(new AppendCommand(state, "A", 40));
        h.execute(new AppendCommand(state, "B", 40));
        h.execute(new AppendCommand(state, "X", 150));

        check("ABX".equals(state.toString()), "H06 lệnh quá lớn vẫn được thực thi");
        check(h.undoSize() == 1 && h.redoSize() == 0 && h.usedBytes() == 150L && h.lastDropped() == 2, "H06 xóa lịch sử cũ và chỉ giữ bước mới nhất");
        check(h.lastWarning() != null, "H06 có ghi nhận cảnh báo vượt ngân sách");
        check(h.undo() && "AB".equals(state.toString()) && h.undoSize() == 0 && h.lastWarning() == null, "H06 bước quá lớn vẫn hoàn tác được và xóa cảnh báo");
    }

    private static void testLowerLimitEvictsUndoThenRedoBottom() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();
        h.setLimit(500L);

        h.execute(new AppendCommand(state, "A", 60));
        h.execute(new AppendCommand(state, "B", 60));
        h.execute(new AppendCommand(state, "C", 60));
        h.execute(new AppendCommand(state, "D", 60));
        h.undo();
        h.undo();

        h.setLimit(130L);
        check(h.undoSize() == 0 && h.redoSize() == 2 && h.usedBytes() == 120L && h.lastDropped() == 2, "H07 cắt đáy Undo trước");

        h.setLimit(70L);
        check(h.undoSize() == 0 && h.redoSize() == 1 && h.usedBytes() == 60L && h.lastDropped() == 1, "H07 cắt tiếp đáy Redo");
        check(h.redo() && "ABC".equals(state.toString()),"H07 đỉnh Redo vẫn được giữ lại");
    }

    private static void testExactLimitNoDrop() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();
        h.setLimit(100L);

        h.execute(new AppendCommand(state, "A", 50));
        h.execute(new AppendCommand(state, "B", 50));

        check(h.undoSize() == 2 && h.usedBytes() == 100L && h.lastDropped() == 0 && h.lastWarning() == null, "H08 chạm đúng ngưỡng ngân sách thì không cắt");
    }

    private static void testNegativeLimitThrows() {
        HistoryManager h = new HistoryManager();
        h.setLimit(100L);
        boolean threw = false;
        try {
            h.setLimit(-1L);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw && h.policy().maxBytes() == 100L,"H09 từ chối giới hạn âm và giữ nguyên hạn mức cũ");
    }

    private static void testClearAndUnlimited() {
        StringBuilder state = new StringBuilder();
        HistoryManager h = new HistoryManager();
        h.setLimit(100L);
        h.execute(new AppendCommand(state, "A", 50));
        h.clear();
        check(h.undoSize() == 0 && h.redoSize() == 0 && h.usedBytes() == 0L && h.lastWarning() == null, "H10 lệnh clear xóa sạch lịch sử và cảnh báo");
        h.setUnlimited();
        h.execute(new AppendCommand(state, "B", 500));
        check(h.undoSize() == 1 && h.usedBytes() == 500L && h.lastDropped() == 0,"H10 chế độ không giới hạn giữ lệnh lớn mà không cắt");
    }

    private static void testExecuteNullThrows() {
        HistoryManager h = new HistoryManager();
        boolean threw = false;
        try {
            h.execute(null);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw && h.undoSize() == 0, "H11 truyền lệnh null phải ném ngoại lệ");
    }

    private static void check(boolean condition, String label) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("Thất bại: " + label);
        }
    }

    private static final class AppendCommand implements EditCommand {
        private final StringBuilder target;
        private final String chunk;
        private final long bytes;

        AppendCommand(StringBuilder target, String chunk, long bytes) {
            this.target = target;
            this.chunk = chunk;
            this.bytes = bytes;
        }

        @Override
        public void execute() {
            target.append(chunk);
        }

        @Override
        public void undo() {
            target.delete(target.length() - chunk.length(), target.length());
        }

        @Override
        public void redo() {
            execute();
        }

        @Override
        public long estimatedBytes() {
            return bytes;
        }

        @Override
        public String description() {
            return "NỐI " + chunk;
        }
    }

    private static final class FailingCommand implements EditCommand {
        private final boolean failOnExecute;
        private final boolean failOnUndo;
        private final boolean failOnRedo;
        private final long bytes;

        FailingCommand(boolean failOnExecute, boolean failOnUndo, boolean failOnRedo, long bytes) {
            this.failOnExecute = failOnExecute;
            this.failOnUndo = failOnUndo;
            this.failOnRedo = failOnRedo;
            this.bytes = bytes;
        }

        @Override
        public void execute() {
            if (failOnExecute) {
                throw new IllegalStateException("Lỗi khi thực thi");
            }
        }

        @Override
        public void undo() {
            if (failOnUndo) {
                throw new IllegalStateException("Lỗi khi hoàn tác");
            }
        }

        @Override
        public void redo() {
            if (failOnRedo) {
                throw new IllegalStateException("Lỗi khi làm lại");
            }
        }

        @Override
        public long estimatedBytes() {
            return bytes;
        }

        @Override
        public String description() {
            return "LỖI";
        }
    }
}