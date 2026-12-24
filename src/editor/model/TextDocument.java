package editor.model;

import editor.ds.LineList;
import editor.ds.LineNode;
import java.util.ArrayList;
import java.util.List;

public final class TextDocument {

    private final LineList lines;
    private LineNode cursor;
    private boolean endsWithNewline;
    private boolean dirty;

    public TextDocument() {
        this.lines = new LineList();
        this.cursor = null;
        this.endsWithNewline = false;
        this.dirty = false;
    }

    public int size() {
        return lines.size();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }


    public LineList getLineList() {
        return lines;
    }

    public LineNode getCursorNode() {
        return cursor;
    }


    public void setCursorNode(LineNode node) {
        if (node == null) {
            if (!isEmpty()) {
                throw new IllegalStateException("Khong the dat con tro null khi van ban van con dong");
            }
            this.cursor = null;
            return;
        }
        if (!lines.containsNode(node)) {
            throw new IllegalStateException("Node con tro khong thuoc tai lieu hien tai");
        }
        this.cursor = node;
    }


    public String currentLine() {
        return (cursor == null) ? null : cursor.getText();
    }

    public int currentLineNumber() {
        if (cursor == null) {
            return 0;
        }
        return lines.indexOfNode(cursor);
    }

    public String getLine(int position) {
        return lines.get(position);
    }

    public LineNode getNodeAt(int position) {
        return lines.nodeAt(position);
    }

    public LineNode firstNode() {
        return lines.firstNode();
    }

    public LineNode nextNode(LineNode current) {
        return lines.nextDataNode(current);
    }

    public List<String> toList() {
        List<String> result = new ArrayList<>(size());
        LineNode current = lines.firstNode();
        while (current != null) {
            result.add(current.getText());
            current = lines.nextDataNode(current);
        }
        return result;
    }


    // NHÓM 1: DI CHUYỂN CON TRỎ (KHÔNG TẠO LỊCH SỬ UNDO/REDO)
    // Lệnh UP: di chuyển con trỏ lên dòng phía trên. Trả về true nếu di chuyển được, false nếu đang ở dòng 1 hoặc rỗng.
    public boolean moveUp() {
        if (cursor == null) {
            return false;
        }
        LineNode prev = lines.prevDataNode(cursor);
        if (prev == null) {
            return false;
        }
        cursor = prev;
        return true;
    }

    // Lệnh DOWN: di chuyển con trỏ xuống dòng phía dưới. Trả về true nếu di chuyển được, false nếu ở dòng cuối hoặc rỗng.
    public boolean moveDown() {
        if (cursor == null) {
            return false;
        }
        LineNode next = lines.nextDataNode(cursor);
        if (next == null) {
            return false;
        }
        cursor = next;
        return true;
    }

    // Lệnh GOTO <position>: nhảy con trỏ thẳng tới dòng thứ position (1 <= position <= size).
    public boolean gotoLine(int position) {
        LineNode target = lines.nodeAt(position);
        cursor = target;
        return true;
    }

    // NHÓM 2: CÁC HÀM HỖ TRỢ CHO COMMAND PATTERN (TV3 GỌI TRỰC TIẾP)
    

    // Tính trước cặp điểm neo [left, right] để chèn một dòng mới tại vị trí position (1 <= position <= size + 1).
    public LineNode[] getInsertAnchors(int position) {
        if (position < 1 || position > size() + 1) {
            throw new IndexOutOfBoundsException("Vi tri chen khong hop le: " + position);
        }
        if (position == size() + 1) {
            LineNode right = lines.tailSentinel();
            LineNode left = isEmpty() ? lines.headSentinel() : lines.lastNode();
            return new LineNode[]{left, right};
        }
        LineNode right = lines.nodeAt(position);
        LineNode left = lines.prevNeighbor(right);
        return new LineNode[]{left, right};
    }

    // Lấy hàng xóm bên trái của một nút (dùng cho DeleteLineCommand lưu lại trước khi xóa).
    public LineNode getPrevNeighbor(LineNode node) {
        return lines.prevNeighbor(node);
    }

    // Lấy hàng xóm bên phải của một nút (dùng cho DeleteLineCommand lưu lại trước khi xóa).
    public LineNode getNextNeighbor(LineNode node) {
        return lines.nextNeighbor(node);
    }

    // Tính toán vị trí con trỏ cursor mới sau khi xóa nút targetToDelete theo đúng Quy tắc 5 & 6.
    public LineNode computeCursorAfterDelete(LineNode targetToDelete) {
        if (!lines.containsNode(targetToDelete)) {
            throw new IllegalStateException("Nut can xoa khong thuoc tai lieu hien tai");
        }
        if (cursor != targetToDelete) {
            return cursor;
        }
        LineNode next = lines.nextDataNode(targetToDelete);
        if (next != null) {
            return next;
        }
        return lines.prevDataNode(targetToDelete);
    }

    // Nối một nút LineNode vào giữa left và right và cập nhật con trỏ.
    public void insertExistingNode(LineNode node, LineNode left, LineNode right, LineNode targetCursor) {
        lines.attachBetween(node, left, right);
        this.cursor = (targetCursor != null) ? targetCursor : node;
        this.dirty = true;
    }

    // Tháo một nút LineNode khỏi danh sách và cập nhật con trỏ.
    public void removeExistingNode(LineNode node, LineNode targetCursor) {
        LineNode fallbackCursor = computeCursorAfterDelete(node);
        lines.detach(node);
        if (isEmpty()) {
            this.cursor = null;
        } else if (targetCursor != null && lines.containsNode(targetCursor)) {
            this.cursor = targetCursor;
        } else {
            this.cursor = fallbackCursor;
        }
        this.dirty = true;
    }

    // Đổi nội dung chữ của một nút đã biết, có kiểm tra khớp nội dung cũ để chống lệch lịch sử.
    public void replaceNodeText(LineNode node, String expectedOldText, String newText) {
        if (!lines.containsNode(node)) {
            throw new IllegalStateException("Nut can sua khong thuoc tai lieu hien tai");
        }
        if (expectedOldText == null || newText == null) {
            throw new IllegalArgumentException("Chuoi van ban khong duoc phep null");
        }
        if (!node.getText().equals(expectedOldText)) {
            throw new IllegalStateException(
                    "Lich su khong nhat quan: ky vong '" + expectedOldText + "' nhung dong dang chua '" + node.getText() + "'"
            );
        }
        lines.setNodeText(node, newText);
        this.cursor = node;
        this.dirty = true;
    }
    // NHÓM 3: HỖ TRỢ ĐỌC/GHI FILE UTF-8 (DÙNG CHO FILEHANDLER CỦA Khải)

    // Nối thêm một dòng vào cuối tài liệu khi đang đọc file bằng lệnh OPEN (không làm bẩn cờ dirty).
    public void appendLineForLoad(String text) {
        LineNode inserted = lines.insertAt(size() + 1, text);
        if (this.cursor == null) {
            this.cursor = inserted;
        }
    }

    public boolean isEndsWithNewline() {
        return endsWithNewline;
    }

    public void setEndsWithNewline(boolean endsWithNewline) {
        this.endsWithNewline = endsWithNewline;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }
}