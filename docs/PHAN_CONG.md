# BẢNG PHÂN CÔNG NHIỆM VỤ & TIẾN ĐỘ THỰC HIỆN — DỰ ÁN undo-redo

## 1. Thông tin chung
* **Tên đề tài:** Xây dựng trình soạn thảo văn bản dòng lệnh hỗ trợ Undo–Redo bằng danh sách liên kết kép và ngăn xếp tự cài đặt trong Java (`undo-redo` )
* **Tên nhóm:** Nhóm 14
* **Hình thức cộng tác:** Lập trình đồng bộ qua VS Code Live Share và quản lý mã nguồn, tài liệu trên GitHub

---

## 2. Phân công chi tiết theo từng thành viên

| STT | MSSV | Họ và tên | Vai trò | Danh sách file & Hạng mục phụ trách | Tỷ lệ |
| :-: | :--- | :--- | :--- | :--- | :-: |
| 1 | 25162081 | Quang Minh | Thành viên | **• Mã nguồn (`src/` — 3 file):** `LineNode.java`, `LineList.java`, `TextDocument.java` (danh sách liên kết kép có 2 nút canh `HEAD`/`TAIL`, 7 quy tắc con trỏ `cursor`, các cổng hỗ trợ tháo/nối nút `detach`/`attachBetween`).<br>**• Kiểm thử (`test/` — 2 file):** `ListTests.java` (12 ca `L01`–`L12`), khung `EdgeCaseTests.java` (9 ca biên danh sách & con trỏ `E01`–`E09`).<br>**• Tài liệu (`docs/`, `report/`):** Đồng soạn `API_CONTRACT.md`; viết Mục 2 & Mục 3 trong `BaoCao.docx` (phần DSLK kép, con trỏ, phân tích Big-O); thiết kế Slide 1, 4, 5 trong `Slide.pptx`. | 25% |
| 2 | 25162065 | Lê Hồ Anh Khoa | Thành viên | **• Mã nguồn (`src/` — 3 file):** `MyStack.java`, `LinkedStack.java` (ngăn xếp liên kết 2 chiều `top`/`bottom` hỗ trợ `peekBottom`, `removeBottom` trong $O(1)$), `HistoryManager.java` (`execute`, `undo`, `redo`, xóa nhánh Redo khi có chỉnh sửa mới).<br>**• Kiểm thử (`test/` — 2+ file):** `StackTests.java`, `HistoryTests.java` (gồm test ngẫu nhiên `1.000`–`10.000` bước với `Random(179)`), bổ sung ca biên Stack vào `EdgeCaseTests.java`.<br>**• Tài liệu (`docs/`, `report/`):** Đồng soạn `API_CONTRACT.md`; viết Mục 2 (phần Stack) & Mục 3 (thuật toán Undo/Redo) trong `BaoCao.docx`; thiết kế Slide 6, 7 trong `Slide.pptx`. | 25% |
| 3 | 25162060 |Nguyễn Gia Khải | Thành viên | **• Mã nguồn (`src/` — 9 file):** `EditCommand.java`, `InsertLineCommand.java`, `DeleteLineCommand.java`, `EditLineCommand.java`, `CompositeCommand.java`, `HistoryPolicy.java`, `HistoryBudgetHelper.java` (gom nhóm `GROUP ON/OFF`, tự hủy `A -> B -> A`, cắt đáy ngân sách `HISTORY LIMIT`), `FileHandler.java` (đọc/ghi UTF-8), `SearchReplace.java` (`FIND`, `REPLACE`).<br>**• Kiểm thử & Dữ liệu (`test/`, `data/` — 2 file):** `ServiceTests.java`, `data/samples/sample_small.txt`.<br>**• Tài liệu (`report/`):** Viết Mục 2 & Mục 3 (Command Pattern, gom nhóm, cắt ngân sách, File UTF-8) trong `BaoCao.docx`; thiết kế Slide 3, 8, 9 trong `Slide.pptx`. | 25% |
| 4 | 25162078 | Bảo Lộc | Nhóm trưởng / Host | **• Mã nguồn (`src/` — 4 file):** `Main.java`, `CLI.java`, `CommandParser.java`, `EditorController.java` (tích hợp toàn bộ 21 lệnh).<br>**• Kiểm thử & Thực nghiệm (`test/`, `bench/` — 6 file):** `TestUtil.java`, `ScenarioRunner.java`, `RunAllTests.java`, `SnapshotBaseline.java`, `ArrayStackBaseline.java`, `Benchmark.java`.<br>**• Dữ liệu, Script & Kết quả:** `README.md`, 8 script `.bat`/`.sh`, `sample_1000.txt`, `sample_100000.txt`, 5 cặp kịch bản `.txt`/`.expected`, xuất `test_summary.txt`, `benchmark.csv`, vẽ `benchmark_chart.png`, chụp `screenshots/`.<br>**• Tài liệu & Điều phối:** Soạn `PHAN_CONG.md`, `QA_PREP.md`, `Khai_bao_AI.md`; viết Mục 1, 4, 5, 6 và tổng hợp `BaoCao.docx` (≤ 15 trang); thiết kế Slide 2, 10, 11, 12 và ghép `Slide.pptx` (≤ 12 slide); điều phối Live Share & nộp bài lên GitHub. | 25% |

---

## 3. Kế hoạch triển khai 

| Mốc thời gian | Mục tiêu chung | Công việc trọng tâm của từng thành viên |
| :--- | :--- | :--- |
| **Ngày 1** | Chốt API, CTDL lõi & Khung CLI | • **Quang Minh + Hồ Khoa:** Chốt `docs/API_CONTRACT.md`.<br>• **Quang Minh:** Hoàn thiện `LineNode`, `LineList`, `TextDocument`, `ListTests`.<br>• **Hồ Khoa:** Hoàn thiện `MyStack`, `LinkedStack`, `StackTests`.<br>• **Gia Khải:** Hoàn thiện `EditCommand`, khung 4 Command con và `FileHandler`.<br>• **Bảo Lộc:** Dựng cây thư mục, script `.bat`/`.sh`, `Main`, `CLI`, `CommandParser`, `TestUtil`. |
| **Ngày 2** | Lõi Undo–Redo, Dịch vụ & Tích hợp | • **Quang Minh:** Hoàn thiện khung `EdgeCaseTests` và hỗ trợ Gia Khải nối/tháo nút.<br>• **Hồ Khoa:** Hoàn thiện `HistoryManager` và các ca cơ bản trong `HistoryTests`.<br>• **Gia Khải:** Hoàn thiện 4 Command con, `SearchReplace`, `ServiceTests`, `sample_small.txt`.<br>• **Bảo Lộc:** Nối đủ lệnh vào `EditorController`, cài `ScenarioRunner` và 3 kịch bản đầu tiên. |
| **Ngày 3** | Tính năng nâng cao, Ca biên & Benchmark | • **Quang Minh + Hồ Khoa:** Hoàn thiện toàn bộ `EdgeCaseTests` và test ngẫu nhiên/ngân sách trong `HistoryTests`.<br>• **Gia Khải:** Hoàn thiện `HistoryPolicy` và `HistoryBudgetHelper` (`GROUP`, `HISTORY LIMIT`).<br>• **Bảo Lộc:** Viết 2 kịch bản nâng cao còn lại, hoàn thiện `RunAllTests`, `bench/editor/*`, tạo mẫu lớn và chạy xuất `benchmark.csv`. |
| **Ngày 4** | Review chéo, Báo cáo/Slide & Nộp GitHub | • **Cả nhóm:** Chạy sạch toàn bộ quy trình kiểm thử & benchmark; thực hiện review chéo vòng tròn; hoàn thiện `BaoCao.docx` và `Slide.pptx` đặt vào thư mục `report/`; tập dượt demo 8 kịch bản và vấn đáp thử; Bảo Lộc đẩy mã nguồn sạch lên GitHub và mời giảng viên. |

---

## 4. Ma trận Review chéo & Kiểm soát chất lượng

Để đảm bảo mọi thành viên đều nắm rõ toàn bộ kiến trúc hệ thống và không tồn tại lỗi tích hợp, nhóm thực hiện kiểm tra chéo mã nguồn theo vòng tròn trước khi đóng gói:

* **Quang Minh  $\rightarrow$ Review code của Hồ Khoa :** Kiểm tra tính tự cài đặt của `LinkedStack`, độ phức tạp $O(1)$ của `peekBottom`/`removeBottom`, quy ước trả về `null` khi rỗng, trình tự `peek` $\rightarrow$ `undo` $\rightarrow$ `pop` và xóa `redoStack` khi rẽ nhánh.
* **Hồ Khoa  $\rightarrow$ Review code của Gia Khải :** Kiểm tra tính toàn vẹn khi hoàn tác ngược trong `CompositeCommand`, điều kiện gom nhóm `GROUP ON/OFF`, cơ chế tự hủy `A -> B -> A` và cắt nguyên khối khi vượt `HISTORY LIMIT`.
* **Gia Khải  $\rightarrow$ Review code của Bảo Lộc :** Kiểm tra phân tích cú pháp trong `CommandParser`, xử lý ngoại lệ đầu vào trong `EditorController`, tính chính xác của `ScenarioRunner` và kịch bản đo `Benchmark`.
* **Bảo Lộc  $\rightarrow$ Review code của Quang Minh :** Kiểm tra bất biến liên kết kép `prev`/`next`, hai nút canh `HEAD`/`TAIL`, 7 quy tắc cập nhật con trỏ `cursor` và luồng gọi từ `EditorController` xuống `TextDocument`.

---

## 5. Xác nhận của các thành viên

| STT | MSSV | Họ và tên thành viên | Ký / Xác nhận |
| :-: | :--- | :--- | :---: |
| 1 | 25162081 |Nguyễn Trần Quang Minh | Đã thống nhất |
| 2 | 25162065 | Lê Hồ Anh Khoa | Đã thống nhất |
| 3 | 25162060 | Nguyễn Gia Khải | Đã thống nhất |
| 4 | 25162078 | Tào Trần Bảo Lộc | Đã thống nhất |