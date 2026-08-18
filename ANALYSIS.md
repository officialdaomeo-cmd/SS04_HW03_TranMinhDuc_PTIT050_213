# Tại sao phải Kiểm chứng Dữ liệu Phòng thủ (Defensive Validation) trong AI ETL?

Mặc dù Spring AI cung cấp **JSON Schema** và **Format Instructions** để hướng dẫn mô hình ngôn ngữ lớn (LLM) trả về dữ liệu đúng chuẩn, nhưng **Defensive Validation (Kiểm chứng phòng thủ)** vẫn là một lớp bảo mật bắt buộc đối với các hệ thống cấp doanh nghiệp (Enterprise). Dưới đây là các lý do cốt lõi:

## 1. Bản chất "Không xác định" (Non-deterministic) của LLM
AI (LLM) hoạt động dựa trên xác suất dự đoán từ tiếp theo (token prediction), không phải là một cỗ máy tính toán Logic (Rule-based). 
- **Prompt chỉ là gợi ý, không phải là ràng buộc vật lý**: Dù bạn có yêu cầu trả về chuẩn JSON, LLM vẫn có thể chèn thêm văn bản giải thích, hoặc tự bọc markdown block (ví dụ: ` ```json ... ``` `).
- Ảo giác (Hallucination): LLM có thể bịa ra các dữ liệu (ví dụ: tự tạo mã đơn hàng không tồn tại) hoặc bỏ sót các trường nếu tin nhắn đầu vào quá ngắn, bất chấp Format Instructions.

## 2. JSON Schema của AI không thay thế được Database Constraints
- Trình phân tích cú pháp (`BeanOutputConverter`) của Spring AI chỉ có nhiệm vụ **chuyển chuỗi Text thành Object (DTO)**. Nó **không** kiểm tra logic nghiệp vụ.
- Nếu LLM bỏ sót trường `orderCode`, Jackson Parser sẽ đơn giản gán nó bằng `null`. Khi Spring Data JPA cố gắng lưu xuống database, nó sẽ văng lỗi `DataIntegrityViolationException` (NOT NULL constraint). Lỗi này sẽ làm crash ứng dụng hoặc gây ra rollback phức tạp ở tầng sâu, thay vì chặn từ sớm.

## 3. Ngăn chặn Dữ liệu Rác (Garbage In, Garbage Out)
Một số lỗi dữ liệu có thể lọt qua JSON Parser nhưng lại phá vỡ nghiệp vụ:
- **Sai định dạng**: Biển số xe không tồn tại (ví dụ: `SH150i` thay vì `29A-12345`). AI không thể tự nhận biết định dạng biển số hợp pháp của một quốc gia nếu không được mô tả hàng nghìn token rule (rất tốn kém). Việc dùng Regex ở tầng Java (`^[0-9]{2}[A-Z]-[0-9]{4,5}$`) tiết kiệm chi phí tính toán và chính xác tuyệt đối 100%.
- **Vượt ngoài giới hạn (Enum Bounds)**: LLM có thể trả về `urgency` là `SUPER_HIGH` thay vì `HIGH`. Nếu ánh xạ trực tiếp, ứng dụng sẽ bị Exception `IllegalArgumentException`. Việc Validate thủ công trên DTO cho phép chúng ta chủ động ném `ValidationException` và kiểm soát luồng lỗi dễ dàng.

## 4. Bảo vệ Cơ sở dữ liệu và Cơ chế Transactional
Áp dụng mẫu thiết kế: **"DTO as a Firewall"**.
Thay vì ánh xạ AI trả về trực tiếp vào JPA Entity (`IncidentReport`), ta ánh xạ vào Record DTO (`IncidentExtraction`).
- **Defensive Validation trên DTO**: Chặn mọi dữ liệu dị thường trước khi khởi tạo Entity.
- **Fail-fast (Hỏng sớm)**: Khi kết hợp với `@Transactional`, nếu DTO không hợp lệ, hệ thống từ chối ghi nhận, ném `ValidationException` và Rollback toàn bộ tác vụ liên quan ngay lập tức, không để lại dữ liệu "bẩn" (Dirty Data) trong Database.

## Kết luận
Format Instructions của Spring AI giúp **tăng tỷ lệ thành công (Success Rate)** của kết quả trả về, trong khi Defensive Validation đóng vai trò **chặn đứng tỷ lệ rủi ro (Risk Mitigation)**. Đây là sự kết hợp không thể tách rời để xây dựng một AI-driven Pipeline ổn định.
