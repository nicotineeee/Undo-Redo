package editor.history;

import editor.model.TextDocument;
import java.util.List;

/*
 * Gói nhiều lệnh con thành MỘT bước lịch sử (ví dụ REPLACE tất cả): một lần Undo hoàn tác toàn bộ.
 * - execute(document): chạy các lệnh con theo thứ tự xuôi (dùng cho cả thực thi mới và Redo).
 * - undo(document): chạy theo thứ tự NGƯỢC, vì lệnh sau có thể phụ thuộc kết quả của lệnh trước.
 */
public final class CompositeCommand implements EditCommand {

    // Danh sách bất biến chứa các lệnh con bên trong nhóm
    private final List<EditCommand> children;

    public CompositeCommand(List<EditCommand> children) {
        // Chặn danh sách null hoặc rỗng để tránh tạo bước Undo vô nghĩa trong lịch sử
        if (children == null || children.isEmpty()) {
            throw new IllegalArgumentException("CompositeCommand phai co it nhat 1 lenh con");
        }
        // Kiểm tra từng lệnh con không được null trước khi sao chép
        for (EditCommand c : children) {
            if (c == null) {
                throw new IllegalArgumentException("Lenh con trong CompositeCommand khong duoc phep null");
            }
        }
        // Tạo bản sao bất biến để bên ngoài không thể tự ý thêm/xóa lệnh con sau khi đóng gói
        this.children = List.copyOf(children);
    }

    // Trả về số lượng lệnh con trong nhóm
    public int size() {
        return children.size();
    }

    // Trả về danh sách lệnh con (chỉ đọc)
    public List<EditCommand> getChildren() {
        return children;
    }

    @Override
        public void execute() {
        int done = 0;
        try {
            // Chạy lần lượt các lệnh con từ đầu đến cuối
            for (EditCommand c : children) {
                c.execute();
                done++;
            }
        } catch (RuntimeException e) {
            // Nếu một lệnh con lỗi giữa chừng: hoàn tác ngược các lệnh đã chạy để văn bản không bị sửa dở dang
            for (int i = done - 1; i >= 0; i--) {
                children.get(i).undo();
            }
            throw e;
        }
    }

    @Override
    public void redo() {
        for (int i = 0; i < children.size(); i++) {
            children.get(i).redo();
        }
    }

    @Override
    public void undo() {
            // Hoàn tác theo thứ tự ngược từ cuối về đầu
        for (int i = children.size() - 1; i >= 0; i--) {
            children.get(i).undo();
        }
    }

    @Override
    public long estimatedBytes() {
        // Chi phí ước lượng = chi phí vỏ đối tượng + chi phí mảng tham chiếu + tổng chi phí các lệnh con
        long total = HistoryBudgetHelper.OBJECT_OVERHEAD
                + (long) children.size() * HistoryBudgetHelper.REFERENCE_SIZE;
        for (EditCommand c : children) {
            total += c.estimatedBytes();
        }
        return total;
    }

    @Override
    public String description() {
        return "CompositeCommand (" + children.size() + " thao tac)";
    }
}