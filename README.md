Trình soạn thảo văn bản dòng lệnh (Console/CLI) bằng Java, hỗ trợ **Undo–Redo nhiều bước** dựa trên **danh sách liên kết kép** và **hai ngăn xếp tự cài đặt**.

- **Học phần:** Cấu trúc dữ liệu và giải thuật (`CTDL&GT CT6-ST7`) — HK01, năm học 2026–2027
- **Giảng viên hướng dẫn:** Lê Quang Thái
- **Nhóm:** Nhóm 14 — Đề tài 6: *Trình soạn thảo văn bản có Undo/Redo*

---

## 1. Tính năng chính

### Chức năng bắt buộc
- Lưu trữ văn bản theo từng dòng bằng **Doubly Linked List** tự cài (`LineNode`, `LineList`) với hai nút canh `HEAD` / `TAIL`.
- Chèn dòng (`INSERT`), xóa dòng (`DELETE`), sửa dòng (`EDIT`) ở đầu, giữa và cuối văn bản.
- Di chuyển và xem con trỏ dòng (`UP`, `DOWN`, `GOTO`, `CURSOR`); hiển thị toàn bộ văn bản (`SHOW`).
- Hoàn tác (`UNDO`) và làm lại (`REDO`) nhiều bước bằng **hai ngăn xếp tự cài độc lập** (`MyStack<T>`, `LinkedStack<T>`); tự động xóa nhánh Redo khi có chỉnh sửa mới.
- Mặc định không giới hạn cứng số bước lịch sử (`HISTORY UNLIMITED`).
- Tìm kiếm (`FIND`) và thay thế tất cả (`REPLACE`) — phân biệt hoa/thường; một lệnh `REPLACE` được gom thành một bước Undo qua `CompositeCommand`.
- Mở (`OPEN`) và lưu (`SAVE`) file văn bản chuẩn **UTF-8** qua Java NIO. Đọc vào tài liệu tạm trước khi thay thế để không mất dữ liệu cũ nếu mở file lỗi; xóa lịch sử cũ sau khi `OPEN` thành công.

### Chức năng nâng cao
- **Gom nhóm chỉnh sửa (`GROUP ON` / `GROUP OFF`):** Gộp các lệnh `EDIT` liên tiếp trên cùng một dòng thành một bước Undo duy nhất.
- **Giới hạn ngân sách lịch sử (`HISTORY LIMIT <bytes>`):** Ước lượng dung lượng dữ liệu lịch sử trên **cả Undo Stack lẫn Redo Stack**, tự động loại bản ghi cũ nhất ở đáy (`removeBottom()` — O(1)) khi vượt ngưỡng mà vẫn giữ nguyên khối `CompositeCommand`. Nếu một lệnh đơn lẻ vượt ngân sách, hệ thống vẫn thực thi lệnh, xóa lịch sử cũ và giữ lại đúng 1 bước đó kèm cảnh báo.

### Phạm vi kỹ thuật
- Không sử dụng `java.util.LinkedList`, `java.util.Stack` hay `java.util.ArrayDeque` cho cấu trúc dữ liệu chính (`ArrayList` chỉ dùng cho dữ liệu phụ như kết quả `FIND`, danh sách lệnh con hoặc mô hình đối chiếu trong test).
- Kiến trúc luồng gọi một chiều: `Main → CLI → CommandParser → EditorController → (TextDocument, HistoryManager, SearchReplace, FileHandler)`. Mọi thao tác chỉnh sửa văn bản thông thường đều đi qua `HistoryManager`.

---

## 2. Yêu cầu môi trường

- **JDK 17 trở lên** (`java` và `javac` đã cấu hình trong `PATH`).
- **Mã hóa:** UTF-8 (khuyến nghị đặt terminal hỗ trợ UTF-8 để hiển thị tiếng Việt chính xác).
- **Thư viện ngoài:** Không cần (kiểm thử tự viết bằng Java, đo thời gian bằng `System.nanoTime()`).

---

## 3. Cấu trúc thư mục

Tổng cộng 30 file Java theo thiết kế (19 file ứng dụng, 8 file kiểm thử, 3 file benchmark):

```text
undo-redo/
├── .idea/
│   ├── .gitignore
│   ├── misc.xml
│   ├── modules.xml
│   ├── undo-redo.iml
│   └── workspace.xml
├── bench/
│   └── editor/
│       ├── ArrayStackBaseline.java
│       ├── Benchmark.java
│       └── SnapshotBaseline.java
├── data/
│   ├── samples/
│   │   ├── sample_1000.txt
│   │   ├── sample_100000.txt
│   │   └── sample_small.txt
│   └── scenarios/
│       ├── basic_commands.expected
│       ├── basic_commands.txt
│       ├── grouping_commands.txt
│       ├── grouping_commands.txt
│       ├── history_limit_commands.txt
│       ├── history_limit_commands.txt
│       ├── search_replace_commands.txt
│       ├── search_replace_commands.txt
│       ├── undo_redo_commands.txt
│       └── undo_redo_command.txt
├── docs/
│   ├── API_CONTRACT.md
│   ├── BaoCao.docx
│   ├── Khai_bao_AI.md
│   ├── PHAN_CONG.md
│   ├── QA_PREP.md
│   └── Slide.pptx
├── out/
├── results/
│   ├── benchmark_chart.png
│   ├── benchmark.csv
│   └── test_summary.txt
├── src/
│   └── editor/
│       ├── ds/
│       │   ├── LineList.java
│       │   ├── LineNode.java
│       │   ├── LinkedStack.java
│       │   └── MyStack.java
│       ├── history/
│       │   ├── CompositeCommand.java
│       │   ├── DeleteLineCommand.java
│       │   ├── EditCommand.java
│       │   ├── EditLineCommand.java
│       │   ├── HistoryBudgetHelper.java
│       │   ├── HistoryManager.java
│       │   └── HistoryPolicy.java
│       ├── model/
│       │   └── TextDocument.java
│       ├── service/
│       │   ├── FileHandler.java
│       │   └── SearchReplace.java
│       ├── ui/
│       │   ├── CLI.java
│       │   ├── CommandParser.java
│       │   └── EditorController.java
│       └── Main.java
└── test/
    └── editor/
        ├── EdgeCaseTests.java
        ├── HistoryTests.java
        ├── ListTests.java
        ├── RunAllTests.java
        ├── ScenarioRunner.java
        ├── ServiceTests.java
        ├── StackTests.java
        └── TestUtil.java
```

## 4. Hướng dẫn biên dịch và chạy

### Biên dịch và chạy bằng `Main` (Windows - CMD)

```cmd
if not exist out mkdir out
javac -encoding UTF-8 -d out (dir /s /b src\*.java)
java -cp out editor.Main
```

### Biên dịch và chạy bằng `Main` (Windows - PowerShell)

```powershell
New-Item -ItemType Directory -Force out | Out-Null
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -d out $sources
java -cp out editor.Main
```

### Biên dịch và chạy bằng `Main` (Linux / macOS)

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out editor.Main
```

### Chạy Test và Benchmark (tùy chọn)

- **Chạy toàn bộ test (`editor.RunAllTests`):**
  ```cmd
  javac -encoding UTF-8 -d out -cp out (dir /s /b test\*.java)
  java -cp out editor.RunAllTests
  ```
- **Chạy benchmark (`editor.Benchmark`):**
  ```cmd
  javac -encoding UTF-8 -d out -cp out (dir /s /b bench\*.java)
  java -cp out editor.Benchmark
  ```

---

## 5. Danh sách lệnh CLI

Chỉ số dòng bắt đầu từ **1**. Với văn bản có `n` dòng: `INSERT` chấp nhận `1 ≤ position ≤ n + 1`; `DELETE`, `EDIT`, `GOTO` chấp nhận `1 ≤ position ≤ n`.

| Lệnh | Cú pháp / Ví dụ | Chức năng |
|---|---|---|
| `INSERT` | `INSERT 1 Hello` | Chèn dòng mới và đưa con trỏ tới dòng vừa chèn |
| `DELETE` | `DELETE 2` | Xóa dòng tại vị trí chỉ định |
| `EDIT` | `EDIT 2 Java` | Thay nội dung dòng và đưa con trỏ tới dòng đó |
| `UP` | `UP` | Di chuyển con trỏ lên 1 dòng |
| `DOWN` | `DOWN` | Di chuyển con trỏ xuống 1 dòng |
| `GOTO` | `GOTO 3` | Chuyển con trỏ đến dòng số 3 |
| `CURSOR` | `CURSOR` | Xem vị trí và nội dung dòng con trỏ |
| `SHOW` | `SHOW` | Hiển thị toàn bộ văn bản kèm số dòng |
| `UNDO` | `UNDO` | Hoàn tác bước chỉnh sửa gần nhất |
| `REDO` | `REDO` | Làm lại bước vừa hoàn tác |
| `FIND` | `FIND Java` | Liệt kê các dòng chứa chuỗi con (phân biệt hoa/thường) |
| `REPLACE` | `REPLACE Java \| Python` | Thay tất cả lần xuất hiện (1 bước Undo) |
| `OPEN` | `OPEN data/samples/sample_small.txt` | Mở file UTF-8 và xóa lịch sử cũ |
| `SAVE` | `SAVE output.txt` | Lưu văn bản hiện tại ra file UTF-8 |
| `GROUP ON` | `GROUP ON` | Bật gom nhóm các lệnh `EDIT` liên tiếp cùng dòng |
| `GROUP OFF` | `GROUP OFF` | Tắt chế độ gom nhóm |
| `HISTORY` | `HISTORY` | Xem số bước Undo/Redo và dung lượng ước lượng |
| `HISTORY LIMIT` | `HISTORY LIMIT 1048576` | Bật giới hạn ngân sách lịch sử (tính theo byte ước lượng) |
| `HISTORY UNLIMITED` | `HISTORY UNLIMITED` | Tắt giới hạn ngân sách lịch sử (mặc định) |
| `HELP` | `HELP` | Hiển thị hướng dẫn lệnh |
| `EXIT` | `EXIT` | Thoát chương trình |

### Ví dụ phiên chạy nhanh

```text
> INSERT 1 Hello
OK
> INSERT 2 Java
OK
> INSERT 3 World
OK
> EDIT 2 Python
OK
> UNDO
OK
> SHOW
1. Hello
2. Java
3. World
> REDO
OK
> FIND Python
Found at line 2
> SAVE output.txt
Saved successfully
```

---

## 6. Quy tắc xử lý lỗi

- Các lệnh sai cú pháp, số dòng âm / bằng 0 / vượt phạm vi, `FIND` rỗng, `REPLACE` thiếu dấu `|`, `HISTORY LIMIT` âm, hoặc `OPEN`/`SAVE` thất bại đều trả `ERROR` và **không làm thay đổi** văn bản, liên kết danh sách hay lịch sử Undo/Redo.
- `UNDO` khi Undo Stack rỗng hoặc `REDO` khi Redo Stack rỗng trả `EMPTY`.

---

## 7. Kiểm thử và Benchmark

### Chạy kiểm thử (PowerShell)

```powershell
$tests = (Get-ChildItem test -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -cp out -d out $tests

# Chạy từng bộ kiểm thử
java -cp out editor.ListTests
java -cp out editor.StackTests
java -cp out editor.HistoryTests
java -cp out editor.ServiceTests

# Hoặc chạy bộ tổng hợp (khi đã cài đầy đủ)
java -cp out editor.RunAllTests
```

*(Trên Linux/macOS thay bước biên dịch bằng `javac -encoding UTF-8 -cp out -d out $(find test -name "*.java")`.)*

Các kịch bản kiểm thử tích hợp được lưu tại `data/scenarios/` (`basic_commands`, `undo_redo_commands`, `search_replace_commands`, `grouping_commands`, `history_limit_commands` kèm file `.expected`). Kết quả tổng hợp sau khi chạy được ghi tại `results/test_summary.txt`.

### Chạy Benchmark (PowerShell)

```powershell
$bench = (Get-ChildItem bench -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -cp out -d out $bench
java -cp out editor.Benchmark
```

Benchmark đo thời gian thực bằng `System.nanoTime()` (5 lượt warm-up, 7 lượt đo, lấy trung vị) trên các quy mô dữ liệu `1.000`, `10.000` và `100.000` dòng (tham khảo `data/samples/`). Kết quả thực nghiệm xuất ra `results/benchmark.csv` và biểu đồ `results/benchmark_chart.png` — chỉ báo cáo số liệu thật sau khi chạy trên máy thực nghiệm.

---

## 8. Phân tích độ phức tạp (Big-O)

| Thao tác | Độ phức tạp | Ghi chú |
|---|---|---|
| Chèn / xóa tại nút đã biết | O(1) | Cập nhật tham chiếu `prev`/`next` |
| `INSERT` / `DELETE` / `GOTO` theo số dòng | O(n) | Duyệt tìm nút (đi từ `HEAD` hoặc `TAIL` tùy vị trí) |
| `UP` / `DOWN` | O(1) | Di chuyển 1 bước theo `prev`/`next` |
| `push` / `pop` / `peek` / `removeBottom` | O(1) | `LinkedStack` hai đầu `top`/`bottom` |
| `UNDO` / `REDO` Command đơn (nút đã biết) | O(1) phần liên kết | Chưa tính chi phí kiểm tra/sao chép chuỗi hoặc tính số dòng con trỏ |
| `UNDO` / `REDO` `CompositeCommand` | Tổng chi phí lệnh con | Hoàn tác theo thứ tự ngược để giữ đúng trạng thái |
| Cắt đáy `r` bản ghi vượt ngân sách | O(r) | Mỗi lần `removeBottom()` tốn O(1) |
| `OPEN` / `SAVE` / `SHOW` | O(n + L) | Với `n` là số dòng, `L` là tổng độ dài ký tự |

*(Bộ nhớ văn bản: O(n + L); bộ nhớ lịch sử logic: O(h + S), trong đó `h` là số Command và `S` là tổng độ dài chuỗi được lịch sử giữ lại. Công thức `currentBytes` là ngân sách ước lượng dữ liệu lịch sử, không phải dung lượng heap JVM tuyệt đối.)*

---

## 9. Thành viên nhóm 14

| STT | MSSV | Họ và tên | Vai trò & Phân hệ phụ trách |
| :-: | :--- | :--- | :--- |
| 1 | 25162081 |Nguyễn Trần Quang Minh | Cấu trúc dữ liệu `LineNode`, `LineList`, `TextDocument`, `ListTests`, `EdgeCaseTests` |
| 2 | 25162065 | Lê Hồ Anh Khoa | Cấu trúc dữ liệu `MyStack`, `LinkedStack`, `HistoryManager`, `StackTests`, `HistoryTests` |
| 3 | 25162060 |Nguyễn Gia Khải | Command Pattern (`EditCommand` + 4 Commands), `HistoryPolicy`, `FileHandler`, `SearchReplace`, `ServiceTests` |
| 4 | 25162078 | Tào Trần Bảo Lộc | Nhóm trưởng — `Main`, `CLI`, `CommandParser`, `EditorController`, `ScenarioRunner`, `RunAllTests`, `Benchmark` |

---

## 10. Tài liệu đính kèm & Khai báo AI

- Chi tiết hợp đồng hàm, phân công và câu hỏi ôn tập vấn đáp: `docs/API_CONTRACT.md`, `docs/PHAN_CONG.md`, `docs/QA_PREP.md`.
- Báo cáo và slide trình bày: `report/Báo Cáo đồ án cuối kì.docx`, `report/Báo Cáo đồ án cuối kì.pptx`.
- Khai báo công cụ hỗ trợ AI (nếu có) và tài liệu tham khảo: `docs/Khai_bao_AI.md`.
