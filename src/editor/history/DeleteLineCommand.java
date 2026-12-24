package editor.history;

import editor.ds.LineNode;
import editor.model.TextDocument;

/*
 * Lệnh xóa một dòng văn bản (thường là dòng hiện tại hoặc dòng tại vị trí chỉ định).
 * - Trước khi tháo nút, ghi lại hai hàng xóm left/right: sau khi detach(), nút bị tháo có
 *   prev = next = null nên không tự biết vị trí cũ. undo() dùng left/right để nối lại đúng chỗ.
 * - Quy tắc cập nhật con trỏ cursor được ủy quyền chuẩn xác cho TextDocument.
 */
public final class DeleteLineCommand implements EditCommand {

    // Tài liệu gắn kèm (có thể null nếu dùng constructor 1 tham số và truyền doc lúc execute)
    private final TextDocument boundDoc;

    // Nút dòng cần xóa (giữ lại tham chiếu trong Command để phục vụ Undo)
    private final LineNode node;

    // Hai hàng xóm liền kề trước khi tháo nút (có thể là cột mốc head/tail)
    private LineNode left;
    private LineNode right;

    // Vị trí con trỏ trước và sau khi xóa để khôi phục chính xác khi Undo/Redo
    private LineNode cursorBefore;
    private LineNode cursorAfter;

    // Constructor 1 tham số (chuẩn theo chữ ký execute(TextDocument document))
    public DeleteLineCommand(LineNode node) {
        if (node == null) {
            throw new IllegalArgumentException("Khong co dong de xoa (node null)");
        }
        this.boundDoc = null;
        this.node = node;
    }

    // Constructor 2 tham số (giữ tương thích nếu EditorController truyền sẵn TextDocument)
    public DeleteLineCommand(TextDocument doc, LineNode node) {
        if (doc == null) {
            throw new IllegalArgumentException("Tai lieu khong duoc phep null");
        }
        if (node == null) {
            throw new IllegalArgumentException("Khong co dong de xoa (node null)");
        }
        this.boundDoc = doc;
        this.node = node;
    }

    @Override
    public void execute() {
        TextDocument doc = boundDoc;
        // Ưu tiên tài liệu truyền vào execute(); nếu null thì dùng tài liệu đã gắn trong constructor
        // Lưu hai hàng xóm bên trái và bên phải trước khi tháo nút (dùng hàm công khai của TextDocument)
        this.left = doc.getPrevNeighbor(node);
        this.right = doc.getNextNeighbor(node);

        // Lưu vị trí con trỏ hiện tại trước khi xóa và tính vị trí con trỏ mới theo đúng Quy tắc 5 & 6
        this.cursorBefore = doc.getCursorNode();
        this.cursorAfter = doc.computeCursorAfterDelete(node);

        // Tháo nút khỏi danh sách, cập nhật con trỏ cursorAfter và bật cờ dirty = true
        doc.removeExistingNode(node, cursorAfter);
    }

    @Override
    public void undo() {
        TextDocument doc = boundDoc;
        if (left == null || right == null) {
            throw new IllegalStateException("Khong the undo DeleteLineCommand khi chua execute");
        }

        // Nối lại đúng nút cũ vào giữa left và right, đồng thời trả con trỏ về cursorBefore
        doc.insertExistingNode(node, left, right, cursorBefore);
    }
    @Override
    public void redo() {
        TextDocument doc = boundDoc;
        doc.removeExistingNode(node, cursorAfter);
    }

    @Override
    public long estimatedBytes() {
        // Nút bị xóa vẫn nằm trong bộ nhớ nhờ lệnh này nên tính cả chi phí đối tượng và nội dung chuỗi
        return HistoryBudgetHelper.OBJECT_OVERHEAD
                + HistoryBudgetHelper.bytesOfText(node.getText());
    }

    @Override
    public String description() {
        return "DeleteLine(\"" + node.getText() + "\")";
    }
}