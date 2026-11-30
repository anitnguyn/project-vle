# Bộ lệnh kiểm thử API VLE

Đăng nhập BFF bằng trình duyệt trước. Lấy access token từ môi trường kiểm thử an toàn (không commit token vào Git). Các lệnh dưới đây dùng biến `$TOKEN`.

```bash
export TOKEN='ACCESS_TOKEN_TU_KEYCLOAK'
export COURSE_ID='UUID_KHOA_HOC'
export ASSIGNMENT_ID='UUID_BAI_TAP'
```

## FR-03 — tạo khóa (dùng token qt01)
```bash
curl -i -X POST http://localhost:8081/api/courses \
 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
 -d '{"code":"JAVA101","name":"Lập trình Java","teacherId":"SUB_CUA_GV01"}'
```
Tạo trùng mã phải trả HTTP 409.

## FR-04 — thêm học liệu (dùng token giảng viên phụ trách)
```bash
curl -i -X POST http://localhost:8081/api/courses/$COURSE_ID/materials \
 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
 -d '{"title":"Slide tuần 1","type":"link","url":"https://example.org/slide"}'
```

## FR-05 — ghi danh (dùng token qt01)
```bash
curl -i -X POST http://localhost:8081/api/courses/$COURSE_ID/enrollments \
 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
 -d '{"studentId":"SUB_CUA_HV01"}'
```

## FR-06 — nộp bài (dùng token người học đã ghi danh)
```bash
curl -i -X POST http://localhost:8082/api/assignments/$ASSIGNMENT_ID/submissions \
 -H "Authorization: Bearer $TOKEN" -F 'file=@./bai-lam.pdf'
```

## FR-07 — xem bài nộp (dùng token giảng viên phụ trách)
```bash
curl -i http://localhost:8082/api/assignments/$ASSIGNMENT_ID/submissions \
 -H "Authorization: Bearer $TOKEN"
```
