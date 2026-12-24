package editor.service;

import editor.ds.LineNode;
import editor.history.CompositeCommand;
import editor.history.EditCommand;
import editor.history.EditLineCommand;
import editor.model.TextDocument;

import java.util.ArrayList;
import java.util.List;

/**
 * Tìm và thay thế văn bản. Cả hai đều phân biệt chữ hoa/thường và coi từ khóa là chuỗi thường (không regex).
 * Lớp này KHÔNG tự sửa trực tiếp văn bản: việc thay thế chỉ chuẩn bị một CompositeCommand để
 * EditorController đưa qua HistoryManager.execute(), nhờ đó Undo/Redo hoạt động đồng bộ.
 */
public final class SearchReplace {

    // Lớp tiện ích chỉ chứa phương thức tĩnh nên chặn khởi tạo đối tượng
    private SearchReplace() {
    }

    /** Một vị trí khớp: line tính từ 1, column là chỉ số ký tự tính từ 0 trong dòng. */
    public record Match(int line, int column) {
    }

    /**
     * Tìm mọi vị trí xuất hiện của keyword trong tài liệu. Các kết quả không chồng lấn trên cùng một dòng
     * (ví dụ "aaa" tìm "aa" cho 1 kết quả ở cột 0). Từ khóa rỗng hoặc null -> trả về danh sách rỗng.
     */
    public static List<Match> findAll(TextDocument doc, String keyword) {
        if (doc == null) {
            throw new IllegalArgumentException("Tai lieu khong duoc phep null");
        }
        List<Match> result = new ArrayList<>();
        if (keyword == null || keyword.isEmpty()) {
            return result;
        }

        int lineNumber = 1;
        // Duyệt tuần tự từ dòng 1 đến dòng cuối bằng API công khai của TextDocument
        for (LineNode n = doc.firstNode(); n != null; n = doc.nextNode(n), lineNumber++) {
            String text = n.getText();
            int from = 0;
            int idx;
            while ((idx = text.indexOf(keyword, from)) >= 0) {
                result.add(new Match(lineNumber, idx));
                from = idx + keyword.length(); // Nhảy qua phần vừa khớp để không chồng lấn
            }
        }
        return result;
    }

    /**
     * Chuẩn bị thay mọi chuỗi target bằng replacement. Mỗi dòng có thay đổi tạo thành một EditLineCommand,
     * tất cả gói trong một CompositeCommand -> một lần Undo khôi phục toàn bộ.
     * Trả về null nếu không có dòng nào thay đổi (Controller nên báo "không tìm thấy", không đẩy lịch sử).
     *
     * Lưu ý: Các EditLineCommand con chụp lại nội dung cũ lúc khởi tạo, nên CompositeCommand phải được
     * execute ngay sau khi chuẩn bị, trước khi văn bản bị sửa bởi lệnh khác.
     */
    public static CompositeCommand prepareReplaceAll(TextDocument doc, String target, String replacement) {
        if (doc == null) {
            throw new IllegalArgumentException("Tai lieu khong duoc phep null");
        }
        if (target == null || target.isEmpty()) {
            throw new IllegalArgumentException("Chuoi can thay the khong duoc rong");
        }
        if (replacement == null) {
            replacement = "";
        }
        // Kiểm tra sớm để báo lỗi rõ ràng, tránh EditLineCommand ném lỗi giữa vòng lặp
        if (replacement.indexOf('\n') >= 0 || replacement.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Chuoi thay the khong duoc chua ky tu xuong dong");
        }

        List<EditCommand> children = new ArrayList<>();
        // Duyệt qua từng dòng văn bản bằng API công khai của TextDocument và LineNode
        for (LineNode n = doc.firstNode(); n != null; n = doc.nextNode(n)) {
            String original = n.getText();
            String replaced = original.replace(target, replacement); // Thay literal, một lượt, phân biệt hoa/thường
            if (!replaced.equals(original)) {
                // moveCursor = false: REPLACE ALL không làm con trỏ nhảy lung tung sang dòng khác
                children.add(new EditLineCommand(doc, n, replaced, false));
            }
        }
        return children.isEmpty() ? null : new CompositeCommand(children);
    }
}