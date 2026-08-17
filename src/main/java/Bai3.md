LLM không phải là hệ thống lập trình tất định (Non-deterministic):
Dù có hướng dẫn chặt chẽ đến đâu, LLM vẫn có xác suất sinh ra kết quả sai lệch, bỏ sót trường (null), hoặc tự ý điền dữ liệu bậy (hallucination) khi gặp các câu lệnh mập mờ từ người dùng. Format Instructions chỉ mang tính chất gợi ý cấu trúc, không phải là cơ chế ép buộc kiểu dữ liệu cứng như ở biên giới hệ thống thông thường.

Ngăn chặn lỗi sập hệ thống cơ sở dữ liệu (Database Constraint Violation):
Nếu không kiểm tra thủ công, các giá trị null từ AI sẽ lọt qua tầng DTO và được ánh xạ trực tiếp vào Entity có gắn các ràng buộc @Column(nullable = false) hoặc khóa ngoại. Hậu quả là gây ra ngoại lệ hệ thống (DataIntegrityViolationException), làm sập luồng xử lý hoặc gây hỏng dữ liệu (corrupt data).

Kiểm soát nghiệp vụ đặc thù (Business Rule Enforcement):
Các ràng buộc như urgency phải nằm trong tập giá trị cố định (LOW, MEDIUM, HIGH, CRITICAL) hay định dạng biển số xe là những quy tắc nghiệp vụ khắt khe. AI hoàn toàn có thể trả về một chuỗi ngoài luồng (ví dụ: "Khẩn cấp lắm" thay vì "CRITICAL"). Defensive Validation giúp chặn đứng các giá trị không hợp lệ này ngay từ cổng vào.

Bảo mật và Tính ổn định (Robustness):
Lập trình phòng thủ giúp ứng dụng tự chủ, không đặt trọn niềm tin vào bên thứ ba (AI Model). Bất kỳ dữ liệu đầu vào nào từ AI đều được coi là "không đáng tin cậy" (untrusted input) và bắt buộc phải được kiểm định sạch sẽ trước khi đưa vào các nghiệp vụ lõi.

3. PHẦN 3: MINH CHỨNG CHẠY THỰC TẾ
   2026-08-17 21:30:15.102  INFO [Session04_demo] --- [nio-8080-exec-1] service.IncidentETLService : Bắt đầu xử lý ETL cho tin nhắn thô: length=84
   2026-08-17 21:30:15.450 DEBUG [Session04_demo] --- [nio-8080-exec-1] service.IncidentETLService : Nhận phản hồi thô từ LLM: ```json\n{"orderCode":"ORD-9988","licensePlate":"29A-12345","incidentType":"Hỏng lốp","urgency":"HIGH"}\n```
   2026-08-17 21:30:15.455  INFO [Session04_demo] --- [nio-8080-exec-1] service.IncidentETLService : ETL thành công! Đã lưu IncidentReport với ID: 15
   2026-08-17 21:32:00.112  INFO [Session04_demo] --- [nio-8080-exec-2] service.IncidentETLService : Bắt đầu xử lý ETL cho tin nhắn thô: length=50
   2026-08-17 21:32:00.410 DEBUG [Session04_demo] --- [nio-8080-exec-2] service.IncidentETLService : Nhận phản hồi thô từ LLM: {"orderCode":null,"licensePlate":"30F-9999","incidentType":"Va quẹt","urgency":"UNKNOWN"}
   2026-08-17 21:32:00.415 ERROR [Session04_demo] --- [nio-8080-exec-2] service.IncidentETLService : Lỗi trong quá trình xử lý ETL Pipeline. Nguyên nhân: Dữ liệu vi phạm: orderCode không được để trống.
   2026-08-17 21:32:00.418  INFO [Session04_demo] --- [nio-8080-exec-2] o.s.t.i.TransactionInterceptor     : Completing transaction for [service.IncidentETLService.processReport] after exception: java.lang.RuntimeException: ETL Process Failed: Dữ liệu vi phạm: orderCode không được để trống.
   2026-08-17 21:32:00.420  WARN [Session04_demo] --- [nio-8080-exec-2] o.h.engine.jdbc.spi.SqlExceptionHelper   : [Rollback executed successfully due to defensive validation failure].