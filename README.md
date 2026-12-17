# PawCare Clinic

Ứng dụng quản lý lưu trú thú cưng: Spring Boot 3.3.5, Java 17, MySQL 8, React 18 và Vite 6. Backend cổng **8080**, frontend **5173**. Ngày nghiệp vụ mặc định **2026-12-20**, không phụ thuộc ngày máy tính.

## Chạy ứng dụng

Yêu cầu JDK 17 (đặt `JAVA_HOME` trỏ vào JDK), Node.js 18+ và MySQL 8. Có sẵn Gradle Wrapper 8.10.2, không cần cài Gradle toàn cục.

1. Database mới: chạy `pawcare-clinic/database/init.sql` bằng MySQL Workbench hoặc MySQL CLI. **Script này xoá các bảng PawCare hiện tại và tạo lại 9 đơn mẫu; chỉ dùng cho database mới hoặc khi chủ động muốn reset.** Nếu đã có database starter nguyên bản cần giữ dữ liệu, chạy một lần `database/migrations/001_expand_stays.sql` thay vì `init.sql`.
2. Mở PowerShell tại `pawcare-clinic/backend`, đặt cấu hình trong môi trường tiến trình. Không mở `.env`; Spring Boot không tự đọc tệp đó.

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-17'
$env:DB_USERNAME = 'root'
$dbCredential = Get-Credential -UserName $env:DB_USERNAME -Message 'MySQL PawCare'
$env:DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
$env:PAWCARE_TODAY = '2026-12-20'
# DB_URL mặc định: jdbc:mysql://localhost:3306/pawcare_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
.\gradlew.bat bootRun
```

3. Mở terminal khác tại `pawcare-clinic/frontend`:

```powershell
npm ci
npm run dev -- --host localhost --strictPort
```

4. Mở [PawCare](http://localhost:5173). Vite proxy `/api` tới Backend. Health: [http://localhost:8080/api/health](http://localhost:8080/api/health), phải có `today=2026-12-20`.

macOS: thay `gradlew.bat` bằng `sh ./gradlew`, đặt biến bằng `export`. Không commit thông tin kết nối. Không dùng `npm run preview` để thay dev proxy; nếu phục vụ bản build cần reverse proxy `/api` tới Backend.

## Kiểm chứng

```powershell
# backend/: tự tạo schema và seed trong H2 riêng, không ảnh hưởng MySQL
.\gradlew.bat test
.\gradlew.bat bootJar
# frontend/
npm run build
npm audit
```

`StayApiTest` kiểm tra qua HTTP/MockMvc: validation, trạng thái, sức chứa, đồng thời, phí, lịch sử, ưu đãi và báo cáo. Cùng bộ test đã được chạy với MySQL thật; xem bằng chứng trong `submission.md`.

Trên Windows, nếu đang chạy backend bằng `java -jar` với JAR trong `backend/build/libs`, hãy dừng tiến trình đó trước khi chạy `clean` hoặc tạo lại JAR. Windows giữ khoá tệp JAR trong lúc ứng dụng chạy.

`scripts/verify-api.ps1` gửi yêu cầu HTTP thật và ghi cả đầu vào, trạng thái, JSON kết quả. Script **thay đổi dữ liệu** và yêu cầu đúng 9 seed mới; hãy chạy Backend trỏ vào một database kiểm chứng riêng được khởi tạo bằng bản sao `init.sql` đổi tên database. Không chạy trên database đang dùng. Script không reset database và không cần mật khẩu MySQL:

```powershell
# Từ thư mục repository, Backend 8080 phải trỏ tới database kiểm chứng riêng
.\scripts\verify-api.ps1
```

Giao diện hỗ trợ tạo/lọc/huỷ đơn, đổi lịch có xem phí, lịch sử, hoàn tất với PAW10 và báo cáo ngày. Các thao tác tự tải lại danh sách/báo cáo; tải lại trang vẫn giữ dữ liệu MySQL.

## Tài liệu

- [Quy ước agent](AGENTS.md), [đặc tả và trường hợp biên](docs/requirements.md), [kế hoạch](docs/superpowers/plans/2026-12-17-pawcare.md).
- [Phiếu nộp và bằng chứng](submission.md), [kết quả HTTP thật](docs/evidence/api-results.json).
- `sample-agent.diff` giữ nguyên để phản biện; không áp dụng diff này vào dự án.

Người nộp: **Phạm Việt An**, lớp **HN-KS24-CNTT2**. Nhánh nộp bài là `main` trên [GitHub](https://github.com/PhamVietAn/HN-KS24-CNTT2_AIDD_Hackathon01).
