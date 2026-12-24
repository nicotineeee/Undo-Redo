package editor.history;

import editor.ds.LinkedStack;

/**
 * Theo dõi tổng dung lượng ước lượng của undoStack + redoStack và cắt lịch sử cũ khi vượt ngân sách.
 *
 * Tổng được cộng/trừ dần (O(1) mỗi lần) thay vì duyệt lại cả hai ngăn xếp mỗi lần thực thi lệnh.
 * Quy ước: HistoryManager gọi add() khi đẩy lệnh vào undo, remove() khi lệnh rời lịch sử,
 * adjust() khi một lệnh được gom nhóm làm thay đổi kích thước. Undo/redo chỉ chuyển lệnh giữa
 * hai ngăn xếp nên không đổi tổng.
 */
public final class HistoryBudgetHelper {
    /** Phí cố định ước lượng cho mỗi đối tượng lệnh (header, các trường tham chiếu...). */
    public static final long OBJECT_OVERHEAD = 48;
    /** Mỗi tham chiếu trong danh sách của CompositeCommand. */
    public static final long REFERENCE_SIZE = 8;

    /** Java lưu String bằng UTF-16 trong mô hình ước lượng này: 2 byte mỗi ký tự. */
    public static long bytesOfText(String s) {
        return s == null ? 0 : 2L * s.length();
    }

    private long used = 0;
    private int lastDropped = 0;

    public long used() { return used; }
    /** Số lệnh cũ bị cắt ở lần enforce() gần nhất (để UI báo cho người dùng, và để kiểm thử). */
    public int lastDropped() { return lastDropped; }

    public void add(EditCommand c) { used += c.estimatedBytes(); }
    public void remove(EditCommand c) { used -= c.estimatedBytes(); }
    public void adjust(long delta) { used += delta; }
    public void reset() { used = 0; lastDropped = 0; }

    /**
     * Đưa tổng dung lượng về ≤ maxBytes bằng cách cắt từ ĐÁY undoStack (lệnh cũ nhất) lên.
     * Mỗi phần tử của undoStack là một bước lịch sử trọn vẹn, nên gặp CompositeCommand ở đáy thì
     * bỏ nguyên cả composite - không bao giờ giữ lại nửa chừng một REPLACE ALL.
     *
     * @param keepNewest true khi vừa execute một lệnh: bước vừa làm phải được giữ lại dù có to cỡ nào.
     *                   false khi người dùng đổi HISTORY LIMIT: có thể cắt đến hết undoStack.
     * @return lời cảnh báo cho người dùng, hoặc null nếu không có gì đáng cảnh báo.
     */
    public String enforce(LinkedStack<EditCommand> undo, LinkedStack<EditCommand> redo,
                          long maxBytes, boolean keepNewest) {
        lastDropped = 0;
        if (maxBytes < 0 || used <= maxBytes) return null; // không giới hạn, hoặc còn trong ngân sách

        int minKeep = keepNewest ? 1 : 0;
        while (used > maxBytes && undo.size() > minKeep) {
            used -= undo.removeBottom().estimatedBytes();
            lastDropped++;
        }
        if (used <= maxBytes) return null;

        if (keepNewest) {
            // Trường hợp biên: chỉ còn đúng bước vừa làm mà vẫn vượt ngân sách.
            // Lịch sử cũ đã bị xóa sạch ở vòng lặp trên; ta vẫn giữ bước này để người dùng undo được.
            return "Cảnh báo: bước vừa thực hiện (~" + used + " byte) lớn hơn giới hạn lịch sử (" + maxBytes
                    + " byte). Đã xóa toàn bộ lịch sử cũ và chỉ giữ lại bước này.";
        }

        // undoStack đã hết mà vẫn vượt ngân sách (đổi HISTORY LIMIT nhỏ): cắt tiếp redoStack,
        // cũng từ ĐÁY (bước Redo xa nhất), từng bước một cho tới khi vừa ngân sách.
        // Nhờ vậy các bước Redo gần nhất (gần đỉnh) được giữ lại, thay vì xóa sạch redo.
        while (used > maxBytes && !redo.isEmpty()) {
            used -= redo.removeBottom().estimatedBytes();
            lastDropped++;
        }
        return "Cảnh báo: giới hạn lịch sử nhỏ, đã cắt bớt lịch sử cũ (kể cả Redo).";
    }
}
