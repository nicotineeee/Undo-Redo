package editor.history;

import editor.ds.LineNode;
import editor.model.TextDocument;

/*
 * Đổi nội dung một dòng: oldText -> newText. Không thêm/bớt nút nên không đụng tới liên kết.
 *
 * Kiểm tra nhất quán: trước mỗi bước, nội dung hiện tại của dòng phải đúng với điều lệnh mong đợi
 * (execute/redo mong đợi oldText, undo mong đợi newText). Sai nghĩa là thứ tự lịch sử đã lệch -> báo lỗi
 * thay vì âm thầm ghi đè dữ liệu.
 *
 * Gom nhóm: HistoryManager gọi absorb() để nhập một EditLineCommand kế tiếp (cùng dòng) vào lệnh này,
 * khi đó chỉ newText được cập nhật còn oldText giữ nguyên bản gốc -> một undo về thẳng bản gốc.
 */
public final class EditLineCommand implements EditCommand {
    private final TextDocument doc;
    private final LineNode node;
    private final String oldText;
    private String newText;
    private final boolean moveCursor; // false khi nằm trong REPLACE ALL: không kéo con trỏ nhảy lung tung

    private LineNode cursorBefore;

    public EditLineCommand(TextDocument doc, LineNode node, String newText) {
        this(doc, node, newText, true);
    }

    public EditLineCommand(TextDocument doc, LineNode node, String newText, boolean moveCursor) {
        // Mỗi LineNode là đúng một dòng: newText không được null hay chứa ký tự xuống dòng.
        if (node == null || newText == null || newText.indexOf('\n') >= 0 || newText.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("node/newText không hợp lệ");
        }
        this.doc = doc;
        this.node = node;
        this.oldText = node.getText();   // chụp nội dung cũ ngay lúc tạo lệnh
        this.newText = newText;
        this.moveCursor = moveCursor;
    }

    public LineNode node() { return node; }
    public String oldText() { return oldText; }
    public String newText() { return newText; }

    @Override
    public void execute() {
        requireText(oldText, "execute");
        cursorBefore = doc.getCursorNode();
        doc.getLineList().setNodeText(node, newText);        if (moveCursor) doc.setCursorNode(node);
    }

    @Override
    public void undo() {
        requireText(newText, "undo");
        doc.getLineList().setNodeText(node, oldText);
        if (moveCursor) doc.setCursorNode(cursorBefore);
    }

    @Override
    public void redo() {
        requireText(oldText, "redo");
        doc.getLineList().setNodeText(node, newText);
       if (moveCursor) doc.setCursorNode(node);
    }


    public void absorb(EditLineCommand next) {
        if (next.node != node || !next.oldText.equals(newText)) {
            throw new IllegalArgumentException("Không thể gom: khác dòng hoặc nội dung không liền mạch");
        }
        this.newText = next.newText;
    }
    public boolean isNoOp() {
        return oldText.equals(newText);
    }

    @Override
    public long estimatedBytes() {
        return HistoryBudgetHelper.OBJECT_OVERHEAD
                + HistoryBudgetHelper.bytesOfText(oldText)
                + HistoryBudgetHelper.bytesOfText(newText);
    }

    private void requireText(String expected, String phase) {
        if (!expected.equals(node.getText())) {
            throw new IllegalStateException("EditLineCommand." + phase + ": nội dung dòng không khớp lịch sử");
        }
    }
}
