# VLE cơ bản — BFF + Course Service + Submission Service

Bản cập nhật triển khai nghiệp vụ nền tảng theo SRS-TTTN-L2: OIDC/PKCE, quản lý khóa học, học liệu, ghi danh, bài tập, nộp bài và xem bài nộp. Công nghệ: Java 21, Spring Boot 3.4.5, PostgreSQL 16, Keycloak 26, Thymeleaf.

## Kiến trúc và cổng
- `vle-bff`: 8080 — đăng nhập OIDC, giữ phiên và giao diện web.
- `course-service`: 8081 — khóa học, học liệu, ghi danh, kiểm tra quyền truy cập.
- `submission-service`: 8082 — bài tập, bài nộp và tải tệp có kiểm tra quyền.
- Keycloak: 8180 — realm `vle-lab`.
- PostgreSQL: 5432 — schema `course_schema` và `submission_schema`.

## 1. Môi trường
Cần JDK 21, Maven 3.9+, Docker Engine và Docker Compose v2.

Kiểm tra Maven đang dùng đúng JDK:
```bash
java -version
javac -version
mvn -version
```
Ba lệnh phải trỏ tới cùng JDK 21. Nếu `java` là 21 nhưng `mvn -version` vẫn báo 17, đặt `JAVA_HOME` về JDK 21 trước khi chạy Maven.

## 2. Khởi động hạ tầng
```bash
cp .env.example .env
# chỉnh mật khẩu riêng trong .env nếu cần
# Docker Compose v2:
docker compose up -d
```
Đợi Keycloak và PostgreSQL sẵn sàng:
```bash
docker compose ps
curl -f http://localhost:8180/realms/vle-lab/.well-known/openid-configuration
```
Keycloak import realm từ `realm/vle-lab-realm.json` khi realm chưa tồn tại.

## 3. Cập nhật database hiện có
Nếu volume PostgreSQL đã được tạo từ bản skeleton cũ, script `db/init.sql` không tự chạy lại. Chạy migration một lần:
```bash
docker exec -i vle-postgres psql -U postgres -d vle_db < db/migrations/002_vle_features.sql
```
Không cần xóa volume database.

## 4. Chạy ba ứng dụng trực tiếp trên Ubuntu
Mở 3 terminal tại thư mục gốc repo:
```bash
cd vle-bff && mvn spring-boot:run
```
```bash
cd course-service && mvn spring-boot:run
```
```bash
cd submission-service && mvn spring-boot:run
```
Để login OIDC trên máy đang mở trình duyệt, forward các cổng 8080 và 8180 trong VS Code Remote SSH. Course và Submission cần 8081, 8082.

## 5. Tài khoản lab
- Quản trị: `qt01`
- Giảng viên: `gv01`, `gv02`
- Người học: `hv01`, `hv02`, `hv03`
- Mật khẩu mẫu: `Lab@2026!`

Chỉ dùng tài khoản giả lập cho lab. Không dùng mật khẩu này ở môi trường thật.

## 6. API chính
### Course Service
- `GET /api/courses` — danh sách khóa học người dùng có quyền xem.
- `POST /api/courses` — quản trị tạo khóa học `{code,name,teacherId}`.
- `GET /api/courses/{id}` — xem khóa học nếu là quản trị, giảng viên phụ trách hoặc người học đã ghi danh.
- `GET /api/courses/{id}/materials` — xem học liệu nếu có quyền truy cập khóa.
- `POST /api/courses/{id}/materials` — giảng viên phụ trách thêm `{title,type,url}`; `type` là `file` hoặc `link`.
- `POST /api/courses/{id}/enrollments` — quản trị ghi danh `{studentId}`.

### Submission Service
- `POST /api/courses/{courseId}/assignments` — giảng viên tạo `{title,description,dueAt}`.
- `GET /api/courses/{courseId}/assignments` — xem bài tập nếu có quyền truy cập khóa.
- `POST /api/assignments/{assignmentId}/submissions` — người học đã ghi danh upload multipart field `file`.
- `GET /api/assignments/{assignmentId}/submissions` — giảng viên phụ trách xem danh sách bài nộp.
- `GET /api/submissions/{submissionId}/download` — người nộp hoặc giảng viên phụ trách tải tệp.

Các API nghiệp vụ yêu cầu Bearer access token do Keycloak phát hành. BFF tự chuyển tiếp access token khi giao diện gọi API qua `/ui-api/**`.

## 7. Giao diện
- `http://localhost:8080/` — trang đăng nhập.
- `http://localhost:8080/dashboard` — bảng điều khiển, hiển thị thao tác dựa trên realm role.
- `http://localhost:8080/api/me` — JSON danh tính hiện tại.

## 8. Quy tắc bảo vệ file
Tệp bài nộp lưu ở `SUBMISSION_STORAGE_DIR` (mặc định `/tmp/vle-submissions` khi chạy trực tiếp), không nằm trong static/web root. Giới hạn 20 MB; cho phép PDF, Office, TXT, ZIP và ảnh JPG/PNG. Khi chạy container cần mount volume riêng tại `/data/submissions` và đặt `SUBMISSION_STORAGE_DIR=/data/submissions`.

## 9. Chính sách nộp bài
Chọn lưu **lần nộp mới nhất** cho mỗi cặp bài tập/người học (`UNIQUE(assignment_id, student_id)`); bản ghi được cập nhật khi nộp lại. Tệp cũ không tự xóa, cần tác vụ dọn rác định kỳ nếu đưa vào sử dụng lâu dài.

## 10. Giới hạn bản cập nhật
Các endpoint nghiệp vụ đã được bổ sung để chạy theo luồng API; cần chạy kiểm thử tích hợp trên máy Ubuntu thực tế sau khi áp dụng migration và cấu hình Keycloak. Giao diện hiện có màn hình đăng nhập, dashboard và form quản trị/giảng viên cơ bản. FR-08 yêu cầu đóng gói toàn bộ app + DB + Keycloak bằng một lệnh Compose vẫn cần hoàn thiện/test riêng; hiện tại Compose khởi động PostgreSQL và Keycloak, còn 3 ứng dụng chạy bằng Maven trên host.
