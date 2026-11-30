# VLE Cơ Bản — Skeleton 3 services & OIDC/Keycloak

## Công nghệ
- Java 21, Spring Boot 3.4.5, Maven
- `vle-bff`: cổng 8080, Spring Security OAuth2 Client, OIDC Authorization Code + PKCE (S256)
- `course-service`: cổng 8081, PostgreSQL schema `course_schema`
- `submission-service`: cổng 8082, PostgreSQL schema `submission_schema`
- Keycloak 26: cổng 8180, realm `vle-lab`, client `vle-bff`

## 1. Chuẩn bị
Cài Docker Desktop + Docker Compose, JDK 21 và Maven 3.9+. Tại thư mục gốc:

```bash
cp .env.example .env
```

## 2. Chạy hạ tầng và 3 project

```bash
docker compose up -d --build
```

Lần đầu PostgreSQL khởi tạo schema từ `db/init.sql`; Keycloak tự import `realm/vle-lab-realm.json`. Đợi Keycloak khởi động hoàn tất (thường 1–2 phút).

## 3. Kiểm tra 3 project

- BFF: http://localhost:8080/ — trạng thái BFF; đăng nhập tại http://localhost:8080/oauth2/authorization/keycloak
- Course: http://localhost:8081/api/health
- Submission: http://localhost:8082/api/health
- Keycloak: http://localhost:8180 (admin / admin)

## 4. Kiểm thử OIDC (Tuần 1–2)
1. Trong VS Code mở thư mục `VLE` (hoặc thư mục gốc repo).
2. Chạy `docker compose up -d --build` ở terminal.
3. Mở VS Code Ports (nếu dùng Dev Container/remote), forward port `8080`; đặt visibility phù hợp. Khi chạy Docker Desktop local, truy cập trực tiếp `http://localhost:8080`.
4. Truy cập `http://localhost:8080/oauth2/authorization/keycloak`.
5. Keycloak hiển thị trang đăng nhập realm `vle-lab`. Đăng nhập `qt01` / `Lab@2026!`.
6. Thành công: trình duyệt quay về `http://localhost:8080/` và JSON hiển thị `status: authenticated`, `username: qt01`.
7. Mở `http://localhost:8080/api/me` để kiểm tra claim người dùng; chọn logout bằng endpoint `POST /logout` (hoặc xóa session/cookie trình duyệt).

## 5. Kiểm tra log / khởi động lại

```bash
docker compose ps
docker compose logs -f vle-bff keycloak
docker compose down
```

Nếu đã chạy Keycloak trước đó với volume/cấu hình cũ, realm import không tự ghi đè realm đã tồn tại. Lab mới hoàn toàn có thể dùng `docker compose down -v` rồi `docker compose up -d --build` (LƯU Ý: xóa dữ liệu PostgreSQL).

## Tài khoản lab
- `qt01`, `gv01`, `gv02`, `hv01`, `hv02`, `hv03`
- Mật khẩu: `Lab@2026!`

## Cấu trúc
```text
VLE/
├── vle-bff/                 # OIDC BFF :8080
├── course-service/          # :8081
├── submission-service/      # :8082
├── db/init.sql
├── realm/vle-lab-realm.json
└── docker-compose.yml
```

## Lưu ý bảo mật
Thông tin đăng nhập trong realm và `.env.example` chỉ dùng cho môi trường lab. Thay client secret và mật khẩu trước khi triển khai thật; không commit `.env`. Các service hiện là skeleton có endpoint health/info, chưa phải toàn bộ nghiệp vụ VLE.

## 6. Chạy ứng dụng trực tiếp trong VS Code (không dùng Docker cho Java)
Để luồng OIDC dùng đúng issuer `http://localhost:8180/realms/vle-lab`, khuyến nghị chạy Keycloak/PostgreSQL bằng Docker và chạy 3 ứng dụng Java trực tiếp trên máy:

```bash
# Terminal 1 (thư mục VLE)
docker compose up -d

# Terminal 2
cd vle-bff && mvn spring-boot:run

# Terminal 3
cd course-service && mvn spring-boot:run

# Terminal 4
cd submission-service && mvn spring-boot:run
```

Mở `http://localhost:8080`. Cách này cũng cho phép VS Code Remote/Dev Containers forward trực tiếp cổng 8080. Các Dockerfile đi kèm là cấu hình build tham khảo; nếu container hóa BFF, cần cấu hình hostname/issuer Keycloak nhất quán giữa URL mà backend truy cập và URL mà trình duyệt truy cập.
