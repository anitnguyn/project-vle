# vle-bff
BFF Spring Boot 3.4.5 / Java 21, cổng 8080. Thực hiện OIDC Authorization Code + PKCE (S256) với Keycloak.

- Trang trạng thái: http://localhost:8080/
- Bắt đầu đăng nhập: http://localhost:8080/oauth2/authorization/keycloak
- Thông tin người dùng sau đăng nhập: http://localhost:8080/api/me
- Callback: http://localhost:8080/login/oauth2/code/keycloak

PKCE được bật bằng `OAuth2AuthorizationRequestCustomizers.withPkce()`; secret client lấy từ biến môi trường, không commit secret thật.
