package editor.service;

import editor.ds.LineNode;
import editor.model.TextDocument;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Đọc/ghi file văn bản UTF-8 bằng Java NIO (hỗ trợ đầy đủ tiếng Việt).
 * FileHandler không phụ thuộc vào HistoryManager: việc thay tài liệu hiện tại và gọi
 * history.clear() thuộc về EditorController, và chỉ thực hiện SAU KHI load() thành công.
 */
public final class FileHandler {

    // Lớp tiện ích chỉ chứa phương thức tĩnh nên chặn khởi tạo đối tượng
    private FileHandler() {
    }

    /**
     * Đọc file văn bản UTF-8 vào một TextDocument TẠM rồi mới trả về.
     * - Nếu file không tồn tại, là thư mục, hoặc chứa byte UTF-8 lỗi thì ném IOException.
     *   Lúc đó tài liệu và lịch sử đang mở của người dùng vẫn an toàn nguyên vẹn.
     * - Con trỏ của tài liệu trả về nằm ở dòng 1 (hoặc null nếu file rỗng).
     */
    public static TextDocument load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Duong dan file khong duoc phep null");
        }

        TextDocument temp = new TextDocument();

        // Decoder mặc định của newBufferedReader ở chế độ REPORT: gặp byte sai sẽ ném MalformedInputException
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                // Một số trình soạn thảo trên Windows thêm ký tự BOM (U+FEFF) ở đầu file: loại bỏ đi
                if (firstLine && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1);
                }
                firstLine = false;
                // Nạp dòng vào tài liệu tạm (tự động đặt con trỏ tại dòng 1 và giữ dirty = false)
                temp.appendLineForLoad(line);
            }
        }

        // Ghi nhận trạng thái xuống dòng cuối file và đảm bảo tài liệu mới mở ở trạng thái sạch
        temp.setEndsWithNewline(!temp.isEmpty());
        temp.setDirty(false);
        return temp;
    }

    /**
     * Duyệt tuần tự từ dòng đầu đến dòng cuối và ghi từng dòng kèm ký tự '\n' chuẩn UTF-8.
     * Dùng '\n' cố định thay vì System.lineSeparator() để file đồng nhất trên mọi hệ điều hành.
     */
    public static void save(TextDocument doc, Path path) throws IOException {
        if (doc == null) {
            throw new IllegalArgumentException("Tai lieu can luu khong duoc phep null");
        }
        if (path == null) {
            throw new IllegalArgumentException("Duong dan file khong duoc phep null");
        }

        // Tạo sẵn thư mục cha nếu đường dẫn lưu nằm trong thư mục chưa tồn tại
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            // Duyệt qua các nút dữ liệu bằng API công khai của TextDocument và LineNode
            for (LineNode n = doc.firstNode(); n != null; n = doc.nextNode(n)) {
                writer.write(n.getText());
                writer.write('\n');
            }
        }

        // Đánh dấu tài liệu đã được lưu an toàn (xóa cảnh báo chưa lưu khi EXIT)
        doc.setEndsWithNewline(!doc.isEmpty());
        doc.setDirty(false);
    }
}