# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** Phạm Việt An
- **Lớp:** HN-KS24-CNTT2
- **Repository GitHub:** [PhamVietAn/HN-KS24-CNTT2_AIDD_Hackathon01](https://github.com/PhamVietAn/HN-KS24-CNTT2_AIDD_Hackathon01)
- **Hệ điều hành kiểm chứng:** Windows, PowerShell.
- **Môi trường thực tế:** Eclipse Temurin JDK 17.0.21.1, Gradle Wrapper 8.10.2, MySQL Community Server 8.0.46, Node.js 24.22.1, npm 11.19.1, React 18, Vite 6.4.6.
- **Ngày hệ thống nghiệp vụ:** `PAWCARE_TODAY=2026-12-20`.
- **Nhánh nộp bài:** `main`.

## 1. Quy trình AI-Driven và tài liệu

Đọc đề DOCX trước, khảo sát toàn bộ starter, phân tích khoảng trống rồi mới triển khai theo yêu cầu của người dùng. Commit gốc `f77b935` lưu starter nguyên bản trước mọi sửa đổi mã nguồn.

| Tài liệu | Nội dung kiểm chứng được |
|---|---|
| [AGENTS.md](AGENTS.md) | Không đọc/commit .env; giữ TODAY; validate tại Backend; transaction và khoá database; quy tắc tiền và trạng thái; kiểm chứng trước commit |
| [docs/requirements.md](docs/requirements.md) | Đặc tả nghiệp vụ, trường hợp biên, API, quy ước đếm theo ngày nhận chuồng, phạm vi không làm |
| [Kế hoạch](docs/superpowers/plans/2026-12-17-pawcare.md) | Các bước API cốt lõi, đổi lịch, hoàn tất/báo cáo, React và kiểm chứng |
| [docs/review.md](docs/review.md) | Hai lỗi được phát hiện khi review và kiểm thử hồi quy trước/sau sửa |
| [README.md](README.md) | Hướng dẫn dựng database mới, nâng cấp starter cũ, chạy ứng dụng và kiểm thử |

Backend chia Controller/DTO/Service/Repository/Entity. Mọi thay đổi đơn lấy khoá ghi database trước khi đọc trạng thái; cập nhật đơn và lịch sử trong cùng transaction. Dữ liệu không bị hard-delete khi huỷ. Phí, giá và giảm giá được tính tại server bằng số nguyên VND.

Kiểm thử theo từng phần: 7 ca cốt lõi thất bại khi chưa có API rồi chạy đạt; thêm đổi lịch thành 15 ca; thêm hoàn tất/báo cáo thành 22 ca. Review cuối phát hiện trạng thái chỉ có khoảng trắng và lỗi giao thức bị chuyển thành 500; thêm hai ca hồi quy, xác nhận thất bại trước sửa rồi đạt đủ 24 ca trên H2 và MySQL thật.

Không mở hay in `.env`; mật khẩu được người dùng cấp riêng và chỉ truyền qua biến môi trường tiến trình, không đưa vào mã hoặc bằng chứng. `sample-agent.diff` không chỉnh sửa.

## 2. Bằng chứng chạy thật – Vấn đề 1

Chạy `scripts/verify-api.ps1` với Backend thật trên cổng 8080, MySQL 8.0.46 cổng 3306, database kiểm chứng riêng `pawcare_hackathon_verify_20261217`, bắt đầu từ đúng 9 seed. **Toàn bộ 57 yêu cầu và các assertion đạt.** Đây là kết quả chạy thật; JSON đầy đủ của mọi request/response nằm trong [api-results.json](docs/evidence/api-results.json).

Các bảng dưới trích trực tiếp từ tệp kết quả; phản hồi danh sách dài được rút gọn thành số dòng và ID, bản đầy đủ giữ trong JSON. Các tình huống được chạy nối tiếp theo đúng thứ tự, nên ID và trạng thái của các ca sau kế thừa ca trước.

| Ca thực tế | Yêu cầu | HTTP | Kết quả thực tế |
|---|---|---|---|
| Fixed system TODAY | `GET /api/health` | 200 | `{"today":"2026-12-20","ok":true}` |
| Nine original seeds, ascending ID | `GET /api/stays` | 200 | `{"count":9,"ids":[1,2,3,4,5,6,7,8,9]}` |
| Trimmed case-insensitive name filter | `GET /api/stays?petName=%20mILo%20&status=BOOKED` | 200 | `{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}` |
| Reject invalid status | `GET /api/stays?status=INVALID` | 400 | `{"error":"Invalid status"}` |
| Initial December26 capacity | `GET /api/reports/daily?date=2026-12-26` | 200 | `{"date":"2026-12-26","capacity":{"SMALL":{"used":4,"available":0,"total":4},"LARGE":{"used":0,"available":4,"total":4}},"completedCount":0,"baseRevenue":0,"totalFees":0,"totalDiscount":0,"netRevenue":0}` |
| Completed seed Max revenue | `GET /api/reports/daily?date=2026-12-15` | 200 | `{"date":"2026-12-15","capacity":{"SMALL":{"used":0,"available":4,"total":4},"LARGE":{"used":0,"available":4,"total":4}},"completedCount":1,"baseRevenue":500000,"totalFees":0,"totalDiscount":0,"netRevenue":500000}` |
| Reject create date 2026-02-31 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-02-31"}` | 400 | `{"error":"checkInDate must be a valid date in YYYY-MM-DD format"}` |
| Reject create date 2026-12-19 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-12-19"}` | 400 | `{"error":"Date must be on or after 2026-12-20"}` |
| Reject create date 2026-2-20 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-2-20"}` | 400 | `{"error":"checkInDate must be a valid date in YYYY-MM-DD format"}` |
| Reject create date invalid | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"invalid"}` | 400 | `{"error":"checkInDate must be a valid date in YYYY-MM-DD format"}` |
| Reject nights 0 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":0,"ownerName":"  API Owner  ","checkInDate":"2026-12-24"}` | 400 | `{"error":"nights must be an integer from 1 to 30"}` |
| Reject nights 31 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":31,"ownerName":"  API Owner  ","checkInDate":"2026-12-24"}` | 400 | `{"error":"nights must be an integer from 1 to 30"}` |
| Reject nights 1.5 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":1.5,"ownerName":"  API Owner  ","checkInDate":"2026-12-24"}` | 400 | `{"error":"Invalid or missing request data"}` |
| Reject blank name | `POST /api/stays {"nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-12-24","petName":"   ","kennelType":"SMALL"}` | 400 | `{"error":"petName must contain 1 to 100 characters"}` |
| Reject invalid kennel type | `POST /api/stays {"kennelType":"MEDIUM","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-12-24"}` | 400 | `{"error":"kennelType must be SMALL or LARGE"}` |
| Reject fifth SMALL on December26 | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":1,"ownerName":"  API Owner  ","checkInDate":"2026-12-26"}` | 409 | `{"error":"No available SMALL kennels on 2026-12-26"}` |
| Create LARGE despite four SMALL | `POST /api/stays {"kennelType":"LARGE","petName":"  API Mochi  ","nights":1,"ownerName":"  API Owner  ","checkInDate":"2026-12-26"}` | 201 | `{"id":10,"petName":"API Mochi","ownerName":"API Owner","kennelType":"LARGE","checkInDate":"2026-12-26","nights":1,"totalPrice":250000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}` |
| Create trimmed two-night SMALL | `POST /api/stays {"kennelType":"SMALL","petName":"  API Mochi  ","nights":2,"ownerName":"  API Owner  ","checkInDate":"2026-12-24"}` | 201 | `{"id":11,"petName":"API Mochi","ownerName":"API Owner","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}` |
| Cancel created stay | `POST /api/stays/11/cancel` | 200 | `{"id":11,"petName":"API Mochi","ownerName":"API Owner","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2,"totalPrice":400000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}` |
| Reject repeated cancellation | `POST /api/stays/11/cancel` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject cancelling completed stay | `POST /api/stays/5/cancel` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject cancelling missing stay | `POST /api/stays/999/cancel` | 404 | `{"error":"Stay not found"}` |
| Cancellation retains row | `GET /api/stays` | 200 | `{"count":11,"ids":[1,2,3,4,5,6,7,8,9,10,11]}` |

## 3. Bằng chứng chạy thật – Vấn đề 2

Milo #1 đổi miễn phí hai lần và bị chặn lần thứ ba. Bong #2 đổi từ 22/12 sang 29/12, phí 90.000 VND do báo trước hai ngày. Lucky #3 đổi từ 20/12 sang 26/12, phí 150.000 VND do đổi trong ngày; bốn SMALL không chặn LARGE. Lần đổi vào ngày đầy bị từ chối mà không thêm lịch sử.

| Ca thực tế | Yêu cầu | HTTP | Kết quả thực tế |
|---|---|---|---|
| Reject new date 2026-02-31 | `POST /api/stays/1/reschedule {"newDate":"2026-02-31"}` | 400 | `{"error":"newDate must be a valid date in YYYY-MM-DD format"}` |
| Reject new date 2026-12-19 | `POST /api/stays/1/reschedule {"newDate":"2026-12-19"}` | 400 | `{"error":"Date must be on or after 2026-12-20"}` |
| Reject new date 2026-12-25 | `POST /api/stays/1/reschedule {"newDate":"2026-12-25"}` | 400 | `{"error":"New date must differ from the current check-in date"}` |
| Reject new date invalid | `POST /api/stays/1/reschedule {"newDate":"invalid"}` | 400 | `{"error":"newDate must be a valid date in YYYY-MM-DD format"}` |
| Milo five days notice fee0 | `POST /api/stays/1/reschedule {"newDate":"2026-12-29"}` | 200 | `{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-29","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":1,"totalFee":0,"discount":0,"finalAmount":null},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-29","daysBefore":5,"fee":0,"performedOn":"2026-12-20"}]}` |
| Milo second change | `POST /api/stays/1/reschedule {"newDate":"2026-12-30"}` | 200 | `{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-30","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":2,"totalFee":0,"discount":0,"finalAmount":null},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-29","daysBefore":5,"fee":0,"performedOn":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-29","newDate":"2026-12-30","daysBefore":9,"fee":0,"performedOn":"2026-12-20"}]}` |
| Reject Milo third change | `POST /api/stays/1/reschedule {"newDate":"2026-12-31"}` | 409 | `{"error":"A stay can be rescheduled at most twice"}` |
| Persisted ordered Milo history | `GET /api/stays/1/history` | 200 | `[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-29","daysBefore":5,"fee":0,"performedOn":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-29","newDate":"2026-12-30","daysBefore":9,"fee":0,"performedOn":"2026-12-20"}]` |
| Bong two days notice fee15percent | `POST /api/stays/2/reschedule {"newDate":"2026-12-29"}` | 200 | `{"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":1,"totalFee":90000,"discount":0,"finalAmount":null},"fee":90000,"history":[{"id":3,"stayId":2,"oldDate":"2026-12-22","newDate":"2026-12-29","daysBefore":2,"fee":90000,"performedOn":"2026-12-20"}]}` |
| Reject moving SMALL into full December26 | `POST /api/stays/2/reschedule {"newDate":"2026-12-26"}` | 409 | `{"error":"No available SMALL kennels on 2026-12-26"}` |
| Failed change does not add history | `GET /api/stays/2/history` | 200 | `{"id":3,"stayId":2,"oldDate":"2026-12-22","newDate":"2026-12-29","daysBefore":2,"fee":90000,"performedOn":"2026-12-20"}` |
| Lucky same-day notice fee30percent, separate LARGE capacity | `POST /api/stays/3/reschedule {"newDate":"2026-12-26"}` | 200 | `{"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":1,"totalFee":150000,"discount":0,"finalAmount":null},"fee":150000,"history":[{"id":4,"stayId":3,"oldDate":"2026-12-20","newDate":"2026-12-26","daysBefore":0,"fee":150000,"performedOn":"2026-12-20"}]}` |
| Reject rescheduling cancelled stay | `POST /api/stays/4/reschedule {"newDate":"2026-12-29"}` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject rescheduling completed stay | `POST /api/stays/5/reschedule {"newDate":"2026-12-29"}` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject rescheduling missing stay | `POST /api/stays/999/reschedule {"newDate":"2026-12-29"}` | 404 | `{"error":"Stay not found"}` |

Lưu bền vững đã được kiểm tra bằng cả trình duyệt tải lại trang và khởi động lại tiến trình Java: Milo còn hai lịch sử; đơn UI #13 còn một lịch sử với phí 90.000 VND. [persistence-results.json](docs/evidence/persistence-results.json) ghi phản hồi sau restart; [mysql-persistence.tsv](docs/evidence/mysql-persistence.tsv) ghi truy vấn MySQL trực tiếp, gồm 5 dòng lịch sử và trạng thái/tiền của các đơn liên quan.

## 4. Bằng chứng chạy thật – Vấn đề 3 và React

Bong #2 hoàn tất với PAW10: `600000 + 90000 - 60000 = 630000`. Báo cáo 29/12 ngay sau ca này có một đơn hoàn tất, doanh thu gốc 600.000, phí 90.000, giảm 60.000, thực thu 630.000. Ca kiểm tra trần giảm giá dùng đơn LARGE 30 đêm vào 10/01/2027 để không làm thay đổi báo cáo 29/12.

| Ca thực tế | Yêu cầu | HTTP | Kết quả thực tế |
|---|---|---|---|
| Reject unknown loyalty code | `POST /api/stays/1/complete {"loyaltyCode":"WRONG"}` | 400 | `{"error":"PAW10 is valid only for stays of at least 2 nights"}` |
| Reject PAW10 for one-night stay | `POST /api/stays/6/complete {"loyaltyCode":"PAW10"}` | 400 | `{"error":"PAW10 is valid only for stays of at least 2 nights"}` |
| Complete Bong with PAW10 and accrued fee | `POST /api/stays/2/complete {"loyaltyCode":"PAW10"}` | 200 | `{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"status":"COMPLETED","rescheduleCount":1,"totalFee":90000,"discount":60000,"finalAmount":630000}` |
| Reject cancellation after completion | `POST /api/stays/2/cancel` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject rescheduling after completion | `POST /api/stays/2/reschedule {"newDate":"2026-12-30"}` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject repeated completion | `POST /api/stays/2/complete {}` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject completion of cancelled stay | `POST /api/stays/4/complete {}` | 409 | `{"error":"Only BOOKED stays can be changed"}` |
| Reject completion of missing stay | `POST /api/stays/999/complete {}` | 404 | `{"error":"Stay not found"}` |
| December29 revenue exactly matches Bong | `GET /api/reports/daily?date=2026-12-29` | 200 | `{"date":"2026-12-29","capacity":{"SMALL":{"used":0,"available":4,"total":4},"LARGE":{"used":0,"available":4,"total":4}},"completedCount":1,"baseRevenue":600000,"totalFees":90000,"totalDiscount":60000,"netRevenue":630000}` |
| Complete without loyalty code | `POST /api/stays/10/complete {}` | 200 | `{"id":10,"petName":"API Mochi","ownerName":"API Owner","kennelType":"LARGE","checkInDate":"2026-12-26","nights":1,"totalPrice":250000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":250000}` |
| December26 refreshed capacity and revenue | `GET /api/reports/daily?date=2026-12-26` | 200 | `{"date":"2026-12-26","capacity":{"SMALL":{"used":4,"available":0,"total":4},"LARGE":{"used":1,"available":3,"total":4}},"completedCount":1,"baseRevenue":250000,"totalFees":0,"totalDiscount":0,"netRevenue":250000}` |
| Create thirty-night LARGE for discount cap | `POST /api/stays {"kennelType":"LARGE","petName":"  API Mochi  ","nights":30,"ownerName":"  API Owner  ","checkInDate":"2027-01-10"}` | 201 | `{"id":12,"petName":"API Mochi","ownerName":"API Owner","kennelType":"LARGE","checkInDate":"2027-01-10","nights":30,"totalPrice":7500000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null}` |
| PAW10 capped at100000 | `POST /api/stays/12/complete {"loyaltyCode":"PAW10"}` | 200 | `{"id":12,"petName":"API Mochi","ownerName":"API Owner","kennelType":"LARGE","checkInDate":"2027-01-10","nights":30,"totalPrice":7500000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":100000,"finalAmount":7400000}` |
| Empty date returns zeros | `GET /api/reports/daily?date=2027-02-01` | 200 | `{"date":"2027-02-01","capacity":{"SMALL":{"used":0,"available":4,"total":4},"LARGE":{"used":0,"available":4,"total":4}},"completedCount":0,"baseRevenue":0,"totalFees":0,"totalDiscount":0,"netRevenue":0}` |
| Reject missing report date | `GET /api/reports/daily` | 400 | `{"error":"Invalid or missing request data"}` |
| Reject report date  | `GET /api/reports/daily?date=` | 400 | `{"error":"date must be a valid date in YYYY-MM-DD format"}` |
| Reject report date 2026-02-31 | `GET /api/reports/daily?date=2026-02-31` | 400 | `{"error":"date must be a valid date in YYYY-MM-DD format"}` |
| Reject report date 2026-2-20 | `GET /api/reports/daily?date=2026-2-20` | 400 | `{"error":"date must be a valid date in YYYY-MM-DD format"}` |
| Reject report date invalid | `GET /api/reports/daily?date=invalid` | 400 | `{"error":"date must be a valid date in YYYY-MM-DD format"}` |

**Kiểm chứng trực tiếp trên React:**

| Thao tác thực tế | Kết quả quan sát |
|---|---|
| Lọc tên ` milo ` | Một dòng Milo #1 |
| Tạo `UI Mochi`, SMALL, 22/12/2026, 3 đêm | Đơn #13, BOOKED, tổng tiền 600.000 |
| Đổi #13 sang 29/12 | Phí 90.000, số lần đổi 1, lịch sử ghi ngày cũ/mới, tải lại vẫn còn |
| Hoàn tất #13 với PAW10 | Giảm 60.000, thanh toán 630.000, trạng thái COMPLETED; chỉ lịch sử còn có thể thao tác |
| Xem báo cáo 29/12 sau khi hoàn tất UI #13 | Hai đơn hoàn tất (#2 và #13); gốc 1.200.000, phí 180.000, giảm 120.000, thực thu 1.260.000 |
| Tạo `UI Cancel` #14 và huỷ | Dòng vẫn còn, trạng thái CANCELLED; tải lại vẫn giữ |
| Lọc CANCELLED | Kiki #4, API Mochi #11, UI Cancel #14 |
| Xem console sau các luồng trên | Không có error hoặc warning |
| Kiểm tra màn hình hẹp/rộng | Không tràn ngang toàn trang; bảng cuộn ngang trong vùng riêng trên màn hình hẹp |

[ui-results.json](docs/evidence/ui-results.json) lưu kết quả; ảnh: [desktop](docs/evidence/desktop-ui.jpg), [mobile](docs/evidence/mobile-ui.jpg), [lịch sử](docs/evidence/history-ui.jpg), [báo cáo](docs/evidence/report-ui.jpg).

Sau kiểm chứng, Backend được chuyển về database ứng dụng `pawcare_db` với **đúng 9 seed gốc còn nguyên**. Dữ liệu ca kiểm chứng giữ riêng trong database verification, không trộn vào dữ liệu ứng dụng. Báo cáo 26/12 trên ứng dụng hiện tại: SMALL dùng 4/còn 0, LARGE dùng 0/còn 4, doanh thu 0.

### Bổ sung giao diện theo góp ý

Bốn thao tác **Lịch sử**, **Đổi lịch**, **Hoàn tất** và **Huỷ** hiển thị thành nút trên cùng một dòng. Nút Hoàn tất dùng nền xanh, nút Huỷ dùng màu cảnh báo. Giảm đệm ngang để tăng diện tích bảng, thu gọn cột thao tác và căn cụm nút sát mép phải theo đệm của thẻ. Tiêu đề **Thao tác** căn giữa cột.

Đơn `CANCELLED` hoặc `COMPLETED` vẫn hiển thị cả bốn nút. Ba nút Đổi lịch, Hoàn tất và Huỷ chuyển sang màu xám, có thuộc tính `disabled`; nút Lịch sử vẫn mở được hộp thoại. Kiểm tra Chromium trên Kiki #4 và Max #5 xác nhận đúng trạng thái này. Kết quả có trong mục `closedStays` của tệp bằng chứng giao diện. Đơn `BOOKED` đã đổi lịch hai lần tiếp tục bị vô hiệu hoá nút Đổi lịch theo giới hạn của đề.

Kiểm tra Chromium sau commit giao diện `913e979` tại `http://localhost:5173/` cho kết quả dưới đây. Các lần kiểm này mở và đóng hộp thoại, dữ liệu ứng dụng vẫn có 9 đơn. Kết quả đo trực tiếp nằm trong [ui-actions-results.json](docs/evidence/ui-actions-results.json).

| Chiều rộng viewport | Kết quả quan sát |
|---|---|
| 1920, 1440 và 1280 px | Cụm nút cùng một dòng, căn phải với đệm 24 px. Bảng hiển thị đủ chiều rộng, tiêu đề căn giữa. |
| 1024 và 390 px | Cụm nút cùng một dòng, căn phải với đệm 18 px. Bảng cuộn ngang trong vùng riêng, toàn trang vừa viewport. |
| Mở lần lượt bốn thao tác | Cả bốn nút mở đúng hộp thoại và đóng được. Console và JavaScript có 0 lỗi. |

Chạy lại `npm run build` thành công với 33 modules. `gradlew.bat test` báo `BUILD SUCCESSFUL` và `test UP-TO-DATE`; kết quả bộ 24 ca đã lưu có 0 failures, 0 errors, 0 skipped.

Ba commit giao diện lần lượt là `9ba5c27`, `3359477` và `913e979`. Kết quả Git trong mục 6 và các ảnh giao diện ban đầu ghi nhận mốc kiểm chứng trước ba commit này. Tệp bằng chứng bổ sung ở trên ghi nhận bố cục mới.

## 5. Phản biện mã agent – Vấn đề 4

| STT | Vị trí/đoạn mã lỗi trong sample-agent.diff | Hậu quả thực tế | Cách sửa đúng |
|---|---|---|---|
| 1 | Dòng 9–11 xoá guard `stay.getStatus() != StayStatus.BOOKED` trong `cancelStay` | Đơn COMPLETED có thể bị đổi thành CANCELLED, làm sai báo cáo doanh thu; đơn đã huỷ tiếp tục bị chấp nhận thay vì 409 | Khôi phục kiểm tra BOOKED trước cập nhật; CANCELLED/COMPLETED trả 409, không tồn tại trả 404; chỉ đổi trạng thái, không xoá dòng |
| 2 | Dòng 27 dùng `countByCheckInDateAndStatus(newDate, BOOKED)` | Đếm gộp SMALL và LARGE; bốn đơn SMALL chặn nhầm LARGE dù LARGE còn bốn chỗ, không đúng sức chứa riêng từng loại | Đếm theo ngày mới, `stay.getKennelType()` và BOOKED; đạt 4 mới từ chối 409; thực hiện kiểm tra/cập nhật trong transaction có khoá tránh vượt chỗ khi đồng thời |
| 3 | Dòng 32 dùng `DAYS.between(stay.getCheckInDate(), newDate)` để tính `daysBefore` | Tính phí theo khoảng dời lịch. Với TODAY 20/12, Bong nhận 22/12 dời 29/12 bị tính 0 thay vì 90.000; Lucky nhận 20/12 dời xa bị miễn phí thay vì 150.000; không phát hiện đơn đã quá ngày nhận | Lưu ngày cũ rồi tính `DAYS.between(today, oldDate)`; âm trả 409; 0 ngày thu 30%, 1–2 ngày thu 15%, từ 3 ngày miễn phí; làm tròn nguyên, cộng dồn totalFee |

Ngoài ba lỗi trọng tâm trên, đoạn diff cũng chưa thể hiện kiểm tra ngày mới trước TODAY/trùng ngày cũ và trả `List.of()` thay cho lưu/đọc lịch sử MySQL. Bài triển khai không sao chép thiếu sót này: có validation ngày, bảng `reschedule_logs`, transaction và API xem lịch sử.

Hash blob `sample-agent.diff` hiện tại và commit gốc đều là `a2b336bef8278e5c7026c1377fc4f393991678ed`.

## 6. Build, kiểm thử, rà soát Git và bàn giao

| Kiểm chứng | Kết quả thực tế | Bằng chứng |
|---|---|---|
| `gradlew.bat test bootJar` với H2 MySQL mode | 24 tests, 0 failures, 0 errors; BUILD SUCCESSFUL | [backend-tests-h2.json](docs/evidence/backend-tests-h2.json) |
| Cùng bộ test với MySQL 8.0.46 riêng, cổng 3307 | 24 tests, 0 failures, 0 errors; BUILD SUCCESSFUL | [backend-tests-mysql.json](docs/evidence/backend-tests-mysql.json), [log build](docs/evidence/backend-mysql-build.txt) |
| Kiểm tra đồng thời | 8 yêu cầu tạo trên ngày trống: đúng 4 thành công, 4 trả 409; 3 yêu cầu đổi cùng đơn: đúng 2 thành công, 1 trả 409 | `concurrentCreatesCannotOverbookAnInitiallyEmptyDate`, `concurrentReschedulesCannotExceedTwoChanges` trong bộ test |
| HTTP thật | 57 yêu cầu đạt, kiểm tra cả dữ liệu/thành tiền ngoài mã HTTP | [api-results.json](docs/evidence/api-results.json) |
| Kiểm tra hồi quy trên server cuối | Health/list/filter 200; trạng thái khoảng trắng 400; đường dẫn sai 404; phương thức sai 405; media type sai 415 | [final-regressions.json](docs/evidence/final-regressions.json) |
| `npm run build` | Thành công, 33 modules, không có lỗi build | [frontend-build.txt](docs/evidence/frontend-build.txt) |
| `npm audit` | 0 lỗ hổng; đã nâng Vite starter lên 6.4.6 vẫn hỗ trợ Node 18 | [frontend-audit.json](docs/evidence/frontend-audit.json) |
| Khởi động lại Backend | Dữ liệu đơn, số lần đổi, phí, lịch sử và thanh toán giữ nguyên | [persistence-results.json](docs/evidence/persistence-results.json) |
| Git | Commit gốc trước sửa; chia nhiều commit theo tiến độ; diff đúng phạm vi; trạng thái sạch tại mốc kiểm chứng | [git-checks.txt](docs/evidence/git-checks.txt) |

Lịch sử commit, thống kê thay đổi so với starter, kết quả git status, git diff --check và đối chiếu hash diff mẫu được lưu nguyên văn trong git-checks.txt. Snapshot Git được cập nhật sau khi commit tài liệu để kiểm tra trạng thái sạch.

Đã kiểm tra ignore và danh sách file tracked: không có `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/` hoặc `.local/`. `.env.example` là tệp mẫu có sẵn được phép lưu. Không thay đổi sample-agent.diff.

Không giả lập kết quả chưa chạy. Các log Gradle có thông báo deprecation của Gradle 8 và cảnh báo CDS của JVM; build/test vẫn thành công. Console trình duyệt không có lỗi/warning trong các luồng UI đã chạy. Ảnh bằng chứng chụp theo viewport; không dùng ảnh chụp toàn trang.
