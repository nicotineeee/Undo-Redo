# KHAI BÁO SỬ DỤNG CÔNG CỤ TRÍ TUỆ NHÂN TẠO (AI) — DỰ ÁN undo-redo

## 1. Thông tin chung
- **Tên đề tài:** Xây dựng trình soạn thảo văn bản dòng lệnh hỗ trợ Undo–Redo bằng danh sách liên kết kép và ngăn xếp tự cài đặt trong Java
- **Tên nhóm:** Nhóm 14
- **Công cụ AI đã sử dụng:** Google Gemini và ChatGPT (hỗ trợ tư vấn kiến trúc, rà soát lỗi biên dịch, gợi ý ca kiểm thử biên và chuẩn hóa tài liệu)

---

## 2. Bảng kê khai chi tiết phạm vi sử dụng AI

| STT | Hạng mục công việc | Phạm vi & Mục đích sử dụng AI | Phần tự thực hiện & Kiểm chứng của nhóm | Phụ trách |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **Thiết kế kiến trúc & Hợp đồng API** (`API_CONTRACT.md`) | Tham khảo cách phân tầng luồng gọi một chiều (`CLI` $\rightarrow$ `CommandParser` $\rightarrow$ `EditorController` $\rightarrow$ `Model/History/Service`) và chuẩn hóa quy ước chỉ số dòng từ 1. | Nhóm tự thống nhất chữ ký phương thức, 7 quy tắc cập nhật con trỏ `cursor` và chốt quy ước xử lý ngăn xếp rỗng trả về `null`. | TV1, TV2 |
| 2 | **Cấu trúc dữ liệu lõi** (`LineNode`, `LineList`, `TextDocument`, `MyStack`, `LinkedStack`) | Hỗ trợ giải thích chi tiết các bước nối/tháo liên kết hai chiều (`detach`, `attachBetween`) và rà soát lỗi cú pháp/ngoại lệ biên. | Tự cài đặt 100% cấu trúc dữ liệu bằng Java thuần (không dùng `java.util.LinkedList` hay `java.util.Stack`), tự viết hàm kiểm tra bất biến `verifyInvariants()`. | TV1, TV2 |
| 3 | **Command Pattern & Dịch vụ** (`EditCommand`, `HistoryManager`, `FileHandler`, `SearchReplace`, `HistoryBudgetHelper`) | Gợi ý cách xử lý hoàn tác nguyên khối với `CompositeCommand`, tách logic tìm/thay thế không chồng lấn và rà soát lỗi truy cập thuộc tính giữa các gói. | Tự hoàn thiện logic gom nhóm `GROUP ON/OFF`, cơ chế cắt đáy ngân sách `HISTORY LIMIT`, đọc/ghi tệp UTF-8 qua bản tạm và chạy kiểm thử `ServiceTests`. | TV2, TV3 |
| 4 | **Giao diện CLI, Kiểm thử tự động & Thực nghiệm** (`Main`, `CLI`, `CommandParser`, `EditorController`, `ScenarioRunner`, `Benchmark`) | Hỗ trợ sinh dữ liệu mẫu (`sample_small.txt`), các bộ kịch bản kiểm thử tự động (`.txt`/`.expected`) và rà soát luồng tích hợp trong `EditorController`. | Tự dựng khung dự án, bộ script `.bat`/`.sh`, chạy kiểm thử tự động đạt 100% PASS, tự chạy đo thực nghiệm xuất `benchmark.csv` và vẽ biểu đồ. | TV4 |
| 5 | **Báo cáo đồ án & Slide thuyết trình** (`BaoCao.docx`, `Slide.pptx`, `README.md`) | Hỗ trợ gợi ý bố cục trình bày, kiểm tra lỗi chính tả và diễn đạt thuật ngữ kỹ thuật rõ ràng hơn. | Toàn bộ số liệu kiểm thử, kết quả đo hiệu năng thực nghiệm, sơ đồ kiến trúc và nội dung phân tích đều do các thành viên tự tổng hợp từ mã nguồn thật. | Cả nhóm |

---

## 3. Cam kết trách nhiệm học thuật của nhóm

Nhóm thực hiện xin cam kết:
1. **Tính trung thực và minh bạch:** Công cụ AI chỉ được sử dụng như một trợ lý tham khảo kỹ thuật, rà soát lỗi và hỗ trợ tạo dữ liệu kiểm thử; nhóm không sao chép thụ động toàn bộ mã nguồn mà không hiểu bản chất.
2. **Làm chủ hoàn toàn mã nguồn:** Mọi file `.java` trong dự án đều được cả nhóm biên dịch, chạy kiểm thử đơn vị và thực hiện **review chéo vòng tròn**


---

## 4. Xác nhận của các thành viên trong nhóm

| STT | MSSV | Họ và tên thành viên | Phần phụ trách chính | Xác nhận |
| :-: | :--- | :--- | :--- | :--- |
| 1 | 25162081 | Nguyễn Trần Quang Minh | `LineNode`, `LineList`, `TextDocument`, `ListTests`, `EdgeCaseTests` | Đã xác nhận |
| 2 | 25162065 | Lê Hồ Anh Khoa | `MyStack`, `LinkedStack`, `HistoryManager`, `StackTests`, `HistoryTests` | Đã xác nhận |
| 3 | 25162060 | Nguyễn Gia Khải | `EditCommand` + 4 Commands, `FileHandler`, `SearchReplace`, `HistoryPolicy`, `HistoryBudgetHelper`, `ServiceTests` | Đã xác nhận |
| 4 | 25162078 |  Tào Trần Bảo Lộc | `Main`, `CLI`, `CommandParser`, `EditorController`, `ScenarioRunner`, `RunAllTests`, `Benchmark` | Đã xác nhận |