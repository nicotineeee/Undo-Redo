
package editor.history;

/*
 * Các luật của lịch sử: bật/tắt gom nhóm EDIT và giới hạn dung lượng.
 * Lớp này chỉ giữ cấu hình và quyết định "có gom được không"; việc đẩy/cắt ngăn xếp do
 * HistoryManager và HistoryBudgetHelper làm.
 */
public final class HistoryPolicy {
    public static final long UNLIMITED = -1;

    private boolean groupOn = false;
    private long maxBytes = UNLIMITED;

    /**
     * Lệnh duy nhất đang "mở" để nhận gom nhóm: lệnh vừa execute lúc GROUP ON.
     * Bị xóa (null) khi GROUP OFF, undo, redo hay clear -> mỗi lần ngắt quãng như vậy
     * đều bắt đầu một nhóm mới, và không bao giờ gom vào lệnh cũ được tạo từ trước lúc bật GROUP.
     */
    private EditCommand openGroup = null;

    // ---- GROUP ON / OFF ----
    public boolean isGroupOn() { return groupOn; }

    public void setGroupOn(boolean on) {
        this.groupOn = on;
        this.openGroup = null; // đổi chế độ luôn kết thúc nhóm hiện tại
    }

    // ---- HISTORY UNLIMITED / LIMIT <bytes> ----
    public boolean isUnlimited() { return maxBytes == UNLIMITED; }
    public long maxBytes() { return maxBytes; }

    public void setUnlimited() { this.maxBytes = UNLIMITED; }

    public void setLimit(long bytes) {
        if (bytes <= 0) throw new IllegalArgumentException("Giới hạn phải > 0 byte");
        this.maxBytes = bytes;
    }

    // ---- Quyết định gom nhóm ----

    /**
     * Gom được khi: đang GROUP ON, top là nhóm đang mở, cả hai đều là EDIT, và cùng một LineNode.
     * (Không có BEGIN/END lồng nhau: nhóm chỉ là chuỗi EDIT liên tiếp trên cùng một dòng.)
     */
    public boolean canMerge(EditCommand top, EditCommand incoming) {
        return groupOn
                && top != null
                && top == openGroup
                && top instanceof EditLineCommand a
                && incoming instanceof EditLineCommand b
                && a.node() == b.node();
    }

    /** Gọi sau mỗi lần execute: lệnh vừa xong trở thành nhóm đang mở nếu GROUP ON. */
    public void markExecuted(EditCommand c) { openGroup = groupOn ? c : null; }

    /** Gọi khi undo/redo/clear: kết thúc nhóm đang mở. */
    public void breakGroup() { openGroup = null; }
}
