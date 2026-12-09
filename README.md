# VLE cơ bản — BFF + Course Service + Submission Service

Hệ thống VLE cơ bản triển khai theo đặc tả SRS-TTTN-L2: đăng nhập một lần OIDC/PKCE qua Keycloak, quản lý khóa học, học liệu, ghi danh, bài tập, nộp bài và xem bài nộp.
- **Công nghệ sử dụng:** Java 21, Spring Boot 3.4.5, PostgreSQL 16, Keycloak 26.0, Thymeleaf, Docker Engine & Docker Compose v2.

## Kiến trúc và cổng
- `vle-bff`: `8080` — đăng nhập OIDC, giữ phiên và giao diện web.
- `course-service`: `8081` — khóa học, học liệu, ghi danh, kiểm tra quyền truy cập.
- `submission-service`: `8082` — bài tập, bài nộp và tải tệp có kiểm tra quyền.
- `keycloak`: `8180` — quản lý định danh và phân quyền realm `vle-lab`.
- `db` (PostgreSQL 16): `5432` — database `vle_db` gồm schema `course_schema` và `submission_schema`.

## 1. Môi trường yêu cầu
- **Để dựng toàn bộ hệ thống (FR-08):** Chỉ cần Docker Engine và Docker Compose v2 (không cần cài sẵn JDK hay Maven trên máy sạch).
- **Để phát triển/chạy trực tiếp trên host:** Cần JDK 21 và Maven 3.9+.

## 2. Dựng toàn bộ hệ thống bằng một lệnh (FR-08)
Tại thư mục gốc dự án, tạo tệp biến môi trường và khởi chạy toàn bộ 5 container (`db`, `keycloak`, `course-service`, `submission-service`, `vle-bff`):
```bash
cp -n .env.example .env
# chỉnh mật khẩu riêng trong .env nếu cần
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
``` 

Nếu Docker trên Ubuntu yêu cầu quyền quản trị, thêm `sudo` trước các lệnh `docker compose`.
Không chạy đồng thời ba ứng dụng bằng `mvn spring-boot:run` trên host, vì chúng sẽ chiếm các cổng `8080`, `8081`, `8082` mà container cần dùng.

BFF được cấu hình riêng các OIDC endpoint: trình duyệt đi tới Keycloak qua `localhost:8180`, còn BFF gọi token/JWKS/UserInfo qua DNS nội bộ `keycloak:8080`. Cách này tránh để container BFF thực hiện discovery nhầm tới `localhost` của chính nó; giá trị issuer vẫn là `http://localhost:8180/realms/vle-lab` để kiểm tra ID token.

**Lưu ý dữ liệu:** Không dùng `docker compose down -v` khi chỉ muốn dựng lại ứng dụng. Tùy chọn `-v` xóa volume PostgreSQL và volume dữ liệu học liệu/bài nộp. Thông thường chỉ cần `docker compose down` (không có `-v`) rồi `docker compose up -d --build`.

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
Để login OIDC trên máy đang mở trình duyệt, forward các cổng 8080 và 8180 trong VS Code Remote SSH. Course và Submission cần 8081, 8082. Không chạy chế độ này cùng lúc với Compose trên cùng máy vì sẽ trùng cổng.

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

## 10. Kiểm tra khi Compose không khởi động

1. Dừng các tiến trình `mvn spring-boot:run` đang chạy trong ba terminal bằng `Ctrl+C`.
2. Kiểm tra cổng bị chiếm: `sudo ss -ltnp | grep -E ':(5432|8080|8081|8082|8180)\b'`.
3. Kiểm tra cú pháp và biến môi trường: `sudo docker compose config --quiet`.
4. Xem trạng thái kể cả container đã thoát: `sudo docker compose ps -a`.
5. Xem log: `sudo docker compose logs --tail=150 db keycloak course-service submission-service vle-bff`.

Nếu có lỗi `address already in use`, xử lý tiến trình đang chiếm cổng rồi chạy lại Compose. Nếu Keycloak ở trạng thái `unhealthy`, đọc log Keycloak trước; các service phụ thuộc sẽ chưa được khởi động. Nếu container BFF thoát, xem log `vle-bff` để xác định lỗi OIDC hoặc cấu hình.

Compose trong repo này đóng gói đủ năm service. Việc hoàn tất FR-08 vẫn cần chạy thử trên máy Ubuntu/máy sạch và lưu ảnh hoặc video chứng minh trang đăng nhập truy cập được, theo tiêu chí SRS.
