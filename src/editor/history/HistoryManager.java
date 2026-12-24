package editor.history;

import editor.ds.LinkedStack;


public final class HistoryManager {
    private final LinkedStack<EditCommand> undoStack = new LinkedStack<>();
    // Redo cũng dùng LinkedStack: cần removeBottom() để cắt bước Redo xa nhất khi vượt ngân sách.
    private final LinkedStack<EditCommand> redoStack = new LinkedStack<>();
    private final HistoryPolicy policy = new HistoryPolicy();
    private final HistoryBudgetHelper budget = new HistoryBudgetHelper();
    private String lastWarning;

    public HistoryPolicy policy() { return policy; }

    /** Thực thi một lệnh mới và ghi vào lịch sử. */
    public void execute(EditCommand cmd) 
    {
        if(cmd == null)
        {
            throw new IllegalArgumentException("Lệnh không được để trống");
        }

        cmd.execute();
        lastWarning = null;                       // nếu ném lỗi thì lịch sử chưa bị đổi gì

        // Có thao tác mới thì nhánh redo cũ không còn ý nghĩa.
        while (!redoStack.isEmpty()) budget.remove(redoStack.pop());

        EditCommand top = undoStack.isEmpty() ? null : undoStack.peek();
        if (policy.canMerge(top, cmd)) {                       // TV3: gom nhóm
            EditLineCommand merged = (EditLineCommand) top;
            long before = merged.estimatedBytes();
            merged.absorb((EditLineCommand) cmd);
            if (merged.isNoOp()) {
                // Gom A->B rồi B->A: văn bản đã về đúng như trước nhóm, không còn gì để undo.
                // Bỏ hẳn lệnh khỏi undoStack thay vì giữ một bước Undo vô nghĩa, và kết thúc nhóm.
                undoStack.pop();                 // merged đang là đỉnh
                budget.adjust(-before);
                policy.breakGroup();
            } else {
                budget.adjust(merged.estimatedBytes() - before);
                policy.markExecuted(merged);
            }
        } else {
            undoStack.push(cmd);
            budget.add(cmd);
            policy.markExecuted(cmd);
        }
        lastWarning = budget.enforce(undoStack, redoStack, policy.maxBytes(), true); // TV3: ngân sách
    }

    public boolean undo() {
        if (undoStack.isEmpty()){
            return false;
        } 
        EditCommand c = undoStack.peek();
        c.undo();
        undoStack.pop();
        redoStack.push(c);
        policy.breakGroup();
        lastWarning = null;
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty()) return false;
        EditCommand c = redoStack.peek();
        if(c == null) return false;
        c.redo();
        redoStack.pop();
        undoStack.push(c);
        policy.breakGroup();
        lastWarning = null;
        return true;
    }

    /** Xóa sạch lịch sử (gọi sau khi OPEN file thành công). */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
        budget.reset();
        policy.breakGroup();
        lastWarning = null;
    }

    // ---- GROUP / HISTORY ----
    public void setGroupMode(boolean on) { policy.setGroupOn(on); }

    public void setUnlimited() { policy.setUnlimited(); lastWarning = null; }

    public void setLimit(long bytes) {
        if(bytes < 0L)
        {
            throw new IllegalArgumentException("Giới hạn lịch sử không thể là số âm");
        }
        policy.setLimit(bytes);
        lastWarning = budget.enforce(undoStack, redoStack, bytes, false); // TV3: cắt ngay theo giới hạn mới
    }

    // ---- Truy vấn trạng thái ----
    public int undoSize() { return undoStack.size(); }
    public int redoSize() { return redoStack.size(); }
    public long usedBytes() { return budget.used(); }
    public int lastDropped() { return budget.lastDropped(); }
    /** Cảnh báo của lần execute/setLimit gần nhất, hoặc null. */
    public String lastWarning() { return lastWarning; }
}
