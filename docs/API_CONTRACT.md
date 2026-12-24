# API VÀ QUY ƯỚC TÍCH HỢP — DỰ ÁN undo-redo
---

## 1. Kiến trúc tổng thể & Luồng gọi một chiều

Toàn bộ hệ thống tuân thủ luồng gọi một chiều từ ngoài vào trong; các tầng dưới không được gọi ngược lên tầng giao diện:

`Main` → `CLI` / `ScenarioRunner` → `CommandParser` → `EditorController` → `Models / History / Services` → `Data Structures (LineList, LinkedStack)`

---

## 2. Quy ước chung toàn dự án

### 2.1. Quy ước chỉ số (Indexing)
* **Chỉ số dòng (`line`):** Đánh số **từ 1** (`1 <= position <= size()`). Nếu tài liệu rỗng (`size() == 0`), `currentLineNumber()` trả về `0`. Riêng `insertAt(position, text)` cho phép `1 <= position <= size() + 1`.
* **Chỉ số cột (`column` trong `SearchReplace.Match`):** Đánh số **từ 0** tính theo vị trí ký tự đầu tiên khớp trong dòng.
* **Chỉ số ngoài phạm vi (`<= 0` hoặc `> size()`):** Tầng cấu trúc dữ liệu/model ném `IndexOutOfBoundsException`; `EditorController` bắt lỗi và trả về `"ERROR Invalid line index"`.

### 2.2. Quy ước dữ liệu chuỗi & `null`
* Không cho phép `text == null` trong `LineNode`, `LineList` và các lớp `EditCommand` (ném `IllegalArgumentException`).
* Nội dung một dòng trong `InsertLineCommand`, `EditLineCommand` và chuỗi thay thế của `REPLACE` không được chứa ký tự xuống dòng `\n` hoặc `\r` (ném `IllegalArgumentException`).
* Chuỗi rỗng `""` là nội dung hợp lệ (đại diện cho dòng trống).

### 2.3. Quy ước ngăn xếp rỗng (`MyStack` / `LinkedStack`)
* `push(null)` ném `IllegalArgumentException`.
* Khi ngăn xếp rỗng (`isEmpty() == true`), cả 4 phương thức `pop()`, `peek()`, `peekBottom()`, `removeBottom()` đều trả về **`null`** trong $O(1)$ (không ném ngoại lệ).

### 2.4. Bảy (7) quy tắc cập nhật con trỏ `cursor` trong `TextDocument`
1. **Tài liệu rỗng:** `cursor == null`, `currentLine() == null`, `currentLineNumber() == 0`.
2. **Nạp dòng đầu tiên (`OPEN`):** Đặt `cursor` tại dòng 1 (`firstNode()`).
3. **Sau khi chèn (`INSERT`):** `cursor` trỏ tới chính nút vừa chèn.
4. **Sau khi sửa 1 dòng (`EDIT`):** `cursor` trỏ tới chính dòng vừa sửa. Riêng `REPLACE` hàng loạt giữ nguyên vị trí `cursor` hiện tại.
5. **Xóa chính dòng `cursor` đang đứng (`DELETE`):** Ưu tiên chuyển xuống dòng ngay phía sau; nếu xóa dòng cuối thì lùi lên dòng ngay phía trước; nếu tài liệu rỗng thì `cursor = null`.
6. **Xóa dòng khác với dòng `cursor`:** Giữ nguyên `cursor` trỏ vào `LineNode` cũ (số thứ tự hiển thị tự giảm 1 nếu dòng bị xóa nằm phía trên).
7. **Di chuyển biên (`UP` / `DOWN` / `GOTO`):** `UP` ở dòng 1 hoặc `DOWN` ở dòng cuối giữ nguyên con trỏ và trả về `false`. `GOTO` sai phạm vi ném `IndexOutOfBoundsException`.

### 2.5. Quy ước ước lượng bộ nhớ lịch sử (`HistoryBudgetHelper`)
* `OBJECT_OVERHEAD = 48L` byte cho mỗi đối tượng lệnh (`InsertLineCommand`, `DeleteLineCommand`, `EditLineCommand`, `CompositeCommand`).
* `REFERENCE_SIZE = 8L` byte cho mỗi phần tử tham chiếu trong `CompositeCommand`.
* `bytesOfText(String s) = (s == null) ? 0L : 2L * s.length()` byte.
* `CompositeCommand.estimatedBytes() = OBJECT_OVERHEAD + children.size() * REFERENCE_SIZE + sum(child.estimatedBytes())`.

---

## 3. Hợp đồng API chi tiết từng gói

### 3.1. Gói `editor.ds` — Quang Minh &  Hồ Khoa

#### `LineNode` (Quang Minh)
* `public LineNode(String text)`
* `public String getText()`
* `public LineNode getPrev()`
* `public LineNode getNext()`
* `void setText(String text)` *(package-private)*

#### `LineList` (Quang Minh — Danh sách liên kết kép có 2 nút canh `head` và `tail`)
* `public int size()` / `public boolean isEmpty()`
* `public LineNode headSentinel()` / `public LineNode tailSentinel()`
* `public LineNode firstNode()` / `public LineNode lastNode()`
* `public LineNode nextDataNode(LineNode node)` / `public LineNode prevDataNode(LineNode node)`
* `public LineNode prevNeighbor(LineNode node)` / `public LineNode nextNeighbor(LineNode node)`
* `public boolean containsNode(LineNode node)` / `public boolean isValidAnchor(LineNode node)`
* `public LineNode nodeAt(int position)` *(duyệt từ `head` nếu `position <= size / 2`, ngược lại từ `tail`)*
* `public String get(int position)` / `public void set(int position, String text)` / `public void setNodeText(LineNode node, String newText)`
* `public LineNode insertAt(int position, String text)` / `public String removeAt(int position)`
* `public void detach(LineNode node)` — tháo nút khỏi danh sách trong $O(1)$, đặt `prev = next = owner = null`.
* `public void attachBetween(LineNode node, LineNode left, LineNode right)` — kẹp nút rời vào giữa `left` và `right` trong $O(1)$.
* `public int indexOfNode(LineNode target)` / `public void verifyInvariants()`

#### `MyStack<E>` & `LinkedStack<E>` (Hồ Khoa — Ngăn xếp liên kết 2 chiều `top` và `bottom`)
* `public void push(E item)` — $O(1)$
* `public E pop()` — $O(1)$
* `public E peek()` — $O(1)$
* `public E peekBottom()` — $O(1)$ *(dùng kiểm tra chi phí phần tử cũ nhất khi cắt ngân sách)*
* `public E removeBottom()` — $O(1)$ *(dùng cắt bỏ lịch sử cũ nhất từ đáy ngăn xếp)*
* `public int size()` / `public boolean isEmpty()` / `public void clear()`

---

### 3.2. Gói `editor.model` — Quang Minh

#### `TextDocument` (Minh)
* **Truy vấn trạng thái:** `size()`, `isEmpty()`, `getLineList()`, `getCursorNode()`, `setCursorNode(LineNode node)`, `currentLine()`, `currentLineNumber()`, `getLine(int position)`, `getNodeAt(int position)`, `firstNode()`, `nextNode(LineNode current)`, `toList()`.
* **Di chuyển con trỏ:** `boolean moveUp()`, `boolean moveDown()`, `boolean gotoLine(int position)`.
* **Cổng hỗ trợ Command Pattern (Gia Khải gọi):**
  * `LineNode[] getInsertAnchors(int position)` — trả về cặp `[left, right]` để chèn tại `position`.
  * `LineNode getPrevNeighbor(LineNode node)` / `LineNode getNextNeighbor(LineNode node)`
  * `LineNode computeCursorAfterDelete(LineNode targetToDelete)`
  * `void insertExistingNode(LineNode node, LineNode left, LineNode right, LineNode targetCursor)`
  * `void removeExistingNode(LineNode node, LineNode targetCursor)`
  * `void replaceNodeText(LineNode node, String expectedOldText, String newText)`
* **Cổng hỗ trợ đọc/ghi tệp (Khải & Bảo Lộc gọi):**
  * `void appendLineForLoad(String text)`
  * `void replaceContentFrom(TextDocument source)`
  * `boolean isEndsWithNewline()` / `void setEndsWithNewline(boolean)`
  * `boolean isDirty()` / `void setDirty(boolean)`

---

### 3.3. Gói `editor.history` — Hồ Khoa & Gia Khải

#### `EditCommand` (Khải)
* `void execute()`
* `void undo()`
* `void redo()`
* `long estimatedBytes()`

#### Các lớp Command cụ thể (Khải)
* `InsertLineCommand(TextDocument doc, String text, boolean before)`
* `DeleteLineCommand(TextDocument doc, LineNode node)`
* `EditLineCommand(TextDocument doc, LineNode node, String newText)`
* `EditLineCommand(TextDocument doc, LineNode node, String newText, boolean moveCursor)`
* `CompositeCommand(List<EditCommand> children)` — `execute()`/`redo()` chạy xuôi; `undo()` chạy ngược từ cuối về đầu.

#### `HistoryManager` (Hố Khoa) & `HistoryPolicy` / `HistoryBudgetHelper` (Khải)
* `public void execute(EditCommand command)` — thực thi lệnh, gom nhóm nếu `GROUP ON` (tự hủy bước nếu `A -> B -> A`), xóa `redoStack` khi phát sinh nhánh mới, cắt đáy nếu vượt `maxBytes`.
* `public boolean undo()` — gọi `peek()` và `command.undo()` thành công rồi mới `pop()` sang `redoStack`.
* `public boolean redo()` — gọi `peek()` và `command.redo()` thành công rồi mới `pop()` sang `undoStack`.
* `public void clear()`
* `public int undoSize()` / `public int redoSize()` / `public long usedBytes()`
* `public void setGroupMode(boolean enabled)`
* `public void setLimit(long maxBytes)` / `public void setUnlimited()`
* `public String lastWarning()` / `public int lastDropped()`

---

### 3.4. Gói `editor.service` — Gia Khải

#### `FileHandler` (Khải)
* `public static TextDocument load(Path path) throws IOException` — đọc UTF-8 (loại bỏ BOM `\uFEFF` nếu có) sang `TextDocument` tạm; ném `IOException` nếu lỗi file/mã hóa mà không ảnh hưởng tài liệu đang mở.
* `public static void save(TextDocument doc, Path path) throws IOException` — ghi toàn bộ dòng với ký tự `\n` chuẩn UTF-8 và đặt `doc.setDirty(false)`.

#### `SearchReplace` (Khải)
* `public record Match(int line, int column)`
* `public static List<Match> findAll(TextDocument doc, String keyword)` — tìm phân biệt hoa/thường, không chồng lấn.
* `public static CompositeCommand prepareReplaceAll(TextDocument doc, String target, String replacement)` — đóng gói các `EditLineCommand(..., false)` vào một `CompositeCommand`; trả về `null` nếu không có dòng nào khớp.

---

### 3.5. Gói `editor.ui` & Kiểm thử `editor` — Bảo Lộc

#### `CommandParser` & `EditorController` (Bảo Lộc)
* `CommandParser.parse(String rawLine)` → `ParsedCommand` (`getType()`, `getArgs()`, `getExtraArgs()`).
* `EditorController.handle(ParsedCommand cmd)` → `String` phản hồi chuẩn:
  * Thành công không nội dung: `"OK"` (hoặc `"OK <cảnh báo>"` khi vượt giới hạn 1 bước).
  * Thay thế thành công: `"OK Replaced in <k> line(s)"`.
  * Văn bản/Con trỏ rỗng: `"EMPTY"`.
  * Hiển thị văn bản (`SHOW`): `"<line>: <text>"` trên từng dòng.
  * Hiển thị con trỏ (`CURSOR`): `"CURSOR <line>: <text>"`.
  * Hiển thị lịch sử (`HISTORY`): `"UNDO <u> REDO <r> BYTES <b>"`.
  * Tìm kiếm (`FIND`): `"FOUND <n>:\nLine <l>, Col <c>..."` hoặc `"NOT FOUND"`.
  * Lỗi cú pháp / biên / I/O: `"ERROR <thông báo>"`.

#### Giao diện chạy kiểm thử thống nhất (`test/editor/*`)
* Các lớp `ListTests`, `StackTests`, `HistoryTests`, `EdgeCaseTests`, `ServiceTests`, `ScenarioRunner` đều cung cấp phương thức `public static int[] runAll()` trả về mảng `[soCaDat, soCaTruot]` để `RunAllTests` tổng hợp và xuất ra `results/test_summary.txt`.