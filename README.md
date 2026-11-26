# VLE Cơ Bản — Kiến Trúc Dịch Vụ & Đăng Nhập Một Lần (OIDC/Keycloak)

- **Đề tài:** VLE cơ bản cho đào tạo từ xa, kiến trúc dịch vụ, đăng nhập một lần qua Keycloak (SRS-TTTN-L2)
- **Nhóm thực hiện:** Nhóm 8 — Nguyễn Đại Thiên Ân (MSSV: DH52300106)
- **Phạm vi:** Hệ thống xây dựng mới hoàn toàn, tách biệt khỏi mã nguồn và CSDL CakePHP (`vle-source`).

## 1. Công nghệ & Phiên bản công cụ thực dùng
- **Container & Hạ tầng:** Docker `29.1.3`, Docker Compose v2
- **Hệ quản trị CSDL:** PostgreSQL `16` (tách 2 schema: `course_schema` và `submission_schema`)
- **Định danh (IdP):** Keycloak `26.0` (chạy 1 node độc lập trong Compose, tự động nạp realm `vle-lab`)
- **Backend & BFF:** Spring Boot 3 (Java 21) — *chọn vì tối ưu cho kiến trúc dịch vụ và hỗ trợ sẵn luồng OAuth2/OIDC Authorization Code + PKCE*

## 2. Các quyết định thiết kế (SRS 2.4 & DR-04)
- **Triển khai Keycloak:** Sử dụng 1 node Keycloak cục bộ tích hợp sẵn trong `docker-compose.yml` với tệp cấu hình `realm/vle-lab-realm.json`.
- **Chính sách lưu bài nộp (DR-04):** Hệ thống **chỉ giữ lại lần nộp mới nhất** cho mỗi cặp `(assignment_id, student_id)`. Khi người học nộp lại bài, bản ghi thời điểm (`submitted_at`) và tệp mới sẽ ghi đè bản nộp cũ; tệp vật lý cũ được xóa khỏi volume lưu trữ.
- **Bảo mật tệp nộp (NFR-03):** Tệp bài nộp lưu tại volume riêng ngoài thư mục công khai của web và chỉ cho phép tải qua API sau khi kiểm tra quyền ghi danh.

## 3. Hướng dẫn dựng hệ thống bằng một lệnh (FR-08 & NFR-04)
1. Sao chép tệp mẫu biến môi trường:
   ```bash
   cp .env.example .env