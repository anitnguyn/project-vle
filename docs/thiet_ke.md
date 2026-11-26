# Tài Liệu Thiết Kế Kiến Trúc & Dữ Liệu (VLE-L2)

## 1. Phân tách dịch vụ & Ranh giới dữ liệu
Hệ thống gồm 3 thành phần ứng dụng chính:
1. **BFF (`vle-bff`):** Cổng giao tiếp duy nhất với trình duyệt, quản lý phiên đăng nhập, thực hiện luồng OIDC Authorization Code + PKCE với Keycloak (`clientId: vle-bff`).
2. **Dịch vụ Khóa học (`course-service`):** Quản lý khóa học, học liệu và ghi danh. Kết nối độc quyền vào `course_schema`.
3. **Dịch vụ Nộp bài (`submission-service`):** Quản lý bài tập, bài nộp và lưu trữ tệp ngoài web root. Kết nối độc quyền vào `submission_schema` và gọi API nội bộ sang `course-service` để kiểm tra điều kiện ghi danh trước khi nhận hoặc trả tệp.

## 2. Sơ đồ thực thể dữ liệu (DR-01 đến DR-04)

```mermaid
erDiagram
    COURSES ||--o{ MATERIALS : "co_hoc_lieu (DR-02)"
    COURSES ||--o{ ENROLLMENTS : "co_ghi_danh (DR-03)"
    COURSES ||--o{ ASSIGNMENTS : "co_bai_tap (lien_dich_vu)"
    ASSIGNMENTS ||--o{ SUBMISSIONS : "co_bai_nop (DR-04)"

    COURSES {
        uuid id PK
        varchar code UK "Ma khoa khong trung (DR-01)"
        varchar name
        varchar teacher_id "Sub/Username Keycloak"
        timestamptz created_at
    }

    MATERIALS {
        uuid id PK
        uuid course_id FK
        varchar type "FILE hoac LINK"
        text url
        timestamptz created_at
    }

    ENROLLMENTS {
        uuid id PK
        uuid course_id FK
        varchar student_id
        timestamptz created_at
    }

    ASSIGNMENTS {
        uuid id PK
        uuid course_id "ID khoa hoc (khong FK cung)"
        varchar title
        timestamptz created_at
    }

    SUBMISSIONS {
        uuid id PK
        uuid assignment_id FK
        varchar student_id
        text file_url "Duong dan ngoai web root"
        timestamptz submitted_at "Gio may chu"
    }