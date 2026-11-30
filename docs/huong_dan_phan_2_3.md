# Hướng dẫn nghiệm thu phần 2 và phần 3

## Phần 2 — Khởi tạo Skeleton Code

| Project | Công nghệ | Cổng | Trách nhiệm ban đầu |
|---|---|---:|---|
| `vle-bff` | Spring Boot 3.4.5, Java 21, Spring Security OAuth2 Client | 8080 | BFF, phiên đăng nhập và OIDC |
| `course-service` | Spring Boot 3.4.5, Java 21, Spring Data JPA | 8081 | Khóa học, học liệu, ghi danh |
| `submission-service` | Spring Boot 3.4.5, Java 21, Spring Data JPA | 8082 | Bài tập, bài nộp |

Mỗi project có `pom.xml`, lớp `@SpringBootApplication`, cấu hình `application.yml`, controller `/api/health` (BFF dùng `/` và `/api/me`) và README riêng.

## Phần 3 — OIDC Authorization Code + PKCE

- Realm: `vle-lab`
- Client: `vle-bff` (confidential client)
- Authorization grant: `authorization_code`
- PKCE: `S256`, bật tại `SecurityConfig.java` bằng `OAuth2AuthorizationRequestCustomizers.withPkce()`.
- Issuer: `http://localhost:8180/realms/vle-lab`
- Redirect URI: `http://localhost:8080/login/oauth2/code/keycloak`
- BFF: `http://localhost:8080`

### Trình tự kiểm thử

1. Chạy PostgreSQL và Keycloak: `docker compose up -d`.
2. Chạy lần lượt 3 project theo mục 6 trong README (mỗi project một terminal).
3. Kiểm tra Keycloak tại `http://localhost:8180` và chờ realm import hoàn tất.
4. Mở `http://localhost:8080/oauth2/authorization/keycloak`.
5. Đăng nhập `qt01` / `Lab@2026!`.
6. Sau khi callback thành công, trang BFF trả JSON với `status` là `authenticated`, `username` là `qt01`.
7. Kiểm tra `http://localhost:8080/api/me`.

### Ảnh minh chứng nên chụp

- `FR-02`: VS Code Explorer hiển thị đủ ba thư mục project; terminal hiển thị mỗi ứng dụng đã khởi động và cổng tương ứng.
- `FR-03`: trình duyệt hiển thị trang đăng nhập Keycloak realm `vle-lab`.
- `FR-03`: sau đăng nhập, trình duyệt tại `localhost:8080` hiển thị JSON `authenticated` và `qt01`.
- Có thể chụp thêm URL callback trên thanh địa chỉ hoặc log BFF có `OAuth2LoginAuthenticationFilter` xác thực thành công. Không chụp/đưa client secret hoặc mật khẩu vào ảnh báo cáo.

> Lưu ý: Skeleton đã tạo cấu trúc và endpoint kiểm tra. Các nghiệp vụ quản lý khóa học/nộp bài đầy đủ sẽ triển khai ở các giai đoạn tiếp theo. Không xem endpoint health là bằng chứng hoàn thành nghiệp vụ.
