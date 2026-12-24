package editor.history;

import editor.ds.LineList;
import editor.ds.LineNode;
import editor.model.TextDocument;
    
/*
- Chèn một dòng mới ngay trước hoặc ngay sau dòng hiện tại (hoặc làm dòng duy nhất nếu văn bản rỗng).
- Con trỏ sau khi chèn nằm ở dòng mới.
 *
- Mấu chốt O(1): nút mới được tạo MỘT LẦN và dùng lại cho mọi lần undo/redo.
- Hai hàng xóm left/right được ghi lại lúc execute; vì undo/redo luôn theo thứ tự LIFO nên
- lúc undo/redo hai hàng xóm này chắc chắn đang liền kề nhau đúng như lúc chèn.
 */
public final class InsertLineCommand implements EditCommand {
    private final TextDocument doc;
    private final String text;
    private final boolean before; // true: chèn trước dòng hiện tại, false: chèn sau

    private LineNode insertedNode;// nút đã chèn (tạo ở execute)
    private LineNode left;
    private LineNode right;  // hàng xóm lúc chèn; có thể là nút canh HEAD/TAIL
    private LineNode cursorBefore; // con trỏ trước khi chèn (null nếu văn bản rỗng)

    public InsertLineCommand(TextDocument doc, String text, boolean before) {
        if (doc == null) {
            throw new IllegalArgumentException("Tai lieu khong duoc phep null");
        }
        // Mỗi LineNode là đúng một dòng: không được null (sẽ giống nút canh HEAD/TAIL có text = null)
        // và không được chứa ký tự xuống dòng (sẽ biến một nút thành nhiều dòng khi lưu file).
        if (text == null || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Nội dung dòng không được null hoặc chứa ký tự xuống dòng");
        }
        this.doc = doc;
        this.text = text;
        this.before = before;
    }

    @Override
    public void execute() {
        LineList list = doc.getLineList();
        cursorBefore = doc.getCursorNode();
        if (cursorBefore == null) {
            // Văn bản rỗng: dòng mới nằm giữa HEAD và TAIL.
            left = list.headSentinel();
            right = list.tailSentinel();
        } else if (before) {
            left = doc.getPrevNeighbor(cursorBefore);   // có thể là HEAD nếu con trỏ ở dòng đầu
            right = cursorBefore;
        } else {
            left = cursorBefore;
            right = doc.getNextNeighbor(cursorBefore);  // có thể là TAIL nếu con trỏ ở dòng cuối
        }
        insertedNode = new LineNode(text);
        doc.getLineList().attachBetween(insertedNode, left, right); // cùng nút, cùng vị trí cũ
        doc.setCursorNode(insertedNode);
    }

    @Override
    public void undo() {
        doc.getLineList().detach(insertedNode);
        doc.setCursorNode(cursorBefore);
    }

    @Override
    public void redo() {
        doc.getLineList().attachBetween(insertedNode, left, right); // cùng nút, cùng vị trí cũ
        doc.setCursorNode(insertedNode);    
    }

    @Override
    public long estimatedBytes() {
        return HistoryBudgetHelper.OBJECT_OVERHEAD + HistoryBudgetHelper.bytesOfText(text);
    }
}
