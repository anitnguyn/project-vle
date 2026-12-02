package vn.edu.vle.course;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class CourseController {
    private final JdbcTemplate jdbc;
    public CourseController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/health")
    public Map<String,Object> health() { return Map.of("service", "course-service", "status", "UP"); }

    @GetMapping("/courses")
public List<Map<String,Object>> listCourses(Authentication auth) {

    String principal = userId(auth);

    System.out.println("===== COURSE SERVICE DEBUG =====");
    System.out.println("Principal name: " + auth.getName());
    System.out.println("JWT subject: " + principal);
    System.out.println("Authorities: " + auth.getAuthorities());

    if (has(auth, "quan_tri")) {
        System.out.println("Branch: ADMIN");

        return jdbc.queryForList(
            "SELECT id::text AS id, code, name, teacher_id, created_at " +
            "FROM course_schema.courses ORDER BY created_at DESC"
        );
    }

    if (has(auth, "giang_vien")) {
        System.out.println("Branch: TEACHER");

        return jdbc.queryForList(
            "SELECT id::text AS id, code, name, teacher_id, created_at " +
            "FROM course_schema.courses WHERE teacher_id=? ORDER BY created_at DESC",
            principal
        );
    }

    System.out.println("Branch: STUDENT");

    List<Map<String,Object>> result = jdbc.queryForList(
        "SELECT c.id::text AS id, c.code, c.name, c.teacher_id, c.created_at " +
        "FROM course_schema.courses c " +
        "JOIN course_schema.enrollments e ON e.course_id=c.id " +
        "WHERE e.student_id=? ORDER BY c.created_at DESC",
        principal
    );

    System.out.println("Returned course count: " + result.size());
    System.out.println("================================");

    return result;
}

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createCourse(@RequestBody Map<String,String> body, Authentication auth) {
        require(auth, "quan_tri");
        String code = required(body.get("code"), "code").trim().toUpperCase();
        String name = required(body.get("name"), "name").trim();
        String teacherId = required(body.get("teacherId"), "teacherId").trim();
        try {
            return jdbc.queryForMap("INSERT INTO course_schema.courses(code,name,teacher_id) VALUES (?,?,?) RETURNING id::text AS id,code,name,teacher_id,created_at", code,name,teacherId);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã khóa học đã tồn tại");
        }
    }

    @GetMapping("/courses/{id}")
    public Map<String,Object> getCourse(@PathVariable UUID id, Authentication auth) {
        ensureAccess(id, auth);
        return jdbc.queryForMap("SELECT id::text AS id,code,name,teacher_id,created_at FROM course_schema.courses WHERE id=?", id);
    }

    @GetMapping("/courses/{id}/materials")
    public List<Map<String,Object>> materials(@PathVariable UUID id, Authentication auth) {
        ensureAccess(id, auth);
        return jdbc.queryForList("SELECT id::text AS id,course_id::text AS course_id,title,type,url,original_filename,file_size,created_at FROM course_schema.materials WHERE course_id=? ORDER BY created_at DESC", id);
    }

    @PostMapping("/courses/{id}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> addMaterial(@PathVariable UUID id, @RequestBody Map<String,String> body, Authentication auth) {
        ensureTeacher(id, auth);
        String title = required(body.get("title"), "title");
        String type = required(body.get("type"), "type").toLowerCase();
        if (!List.of("link").contains(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tệp phải được gửi bằng API upload multipart");
        String url = required(body.get("url"), "url");
        return jdbc.queryForMap("INSERT INTO course_schema.materials(course_id,title,type,url,created_by) VALUES (?,?,?,?,?) RETURNING id::text AS id,course_id::text AS course_id,title,type,url,created_at", id,title,type,url,userId(auth));
    }

    @PostMapping("/courses/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> enroll(@PathVariable UUID id, @RequestBody Map<String,String> body, Authentication auth) {
        require(auth, "quan_tri");
        if (!courseExists(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khóa học");
        String studentId = required(body.get("studentId"), "studentId");
        try {
            return jdbc.queryForMap("INSERT INTO course_schema.enrollments(course_id,student_id) VALUES (?,?) RETURNING id::text AS id,course_id::text AS course_id,student_id,created_at", id,studentId);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Người học đã được ghi danh vào khóa này");
        }
    }

    @GetMapping("/internal/courses/{id}/permissions")
    public Map<String,Object> permissions(@PathVariable UUID id, Authentication auth) {
        Map<String,Object> course;
        try { course = jdbc.queryForMap("SELECT teacher_id FROM course_schema.courses WHERE id=?", id); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khóa học"); }
        boolean admin = has(auth, "quan_tri");
        String principal = userId(auth);

boolean teacher = principal.equals(
    String.valueOf(course.get("teacher_id"))
);

boolean enrolled = jdbc.queryForObject(
    "SELECT EXISTS(SELECT 1 FROM course_schema.enrollments WHERE course_id=? AND student_id=?)",
    Boolean.class,
    id,
    principal
);
        return Map.of("canAccess", admin || teacher || enrolled, "canTeach", admin || teacher, "enrolled", enrolled, "courseId", id.toString());
    }

    private void ensureAccess(UUID id, Authentication auth) {
        Map<String,Object> p = permissions(id, auth);
        if (!Boolean.TRUE.equals(p.get("canAccess"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn chưa được ghi danh vào khóa học này");
    }
    private void ensureTeacher(UUID id, Authentication auth) {
        Map<String,Object> p = permissions(id, auth);
        if (!Boolean.TRUE.equals(p.get("canTeach"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ giảng viên phụ trách hoặc quản trị được thao tác");
    }
    private boolean courseExists(UUID id) { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM course_schema.courses WHERE id=?)", Boolean.class, id)); }
    private String userId(Authentication auth) {

    if (auth.getPrincipal() instanceof Jwt jwt) {

        String subject = jwt.getSubject();

        System.out.println("JWT claim keys: " + jwt.getClaims().keySet());

        if (subject != null && !subject.isBlank()) {
            return subject;
        }
    }

    throw new ResponseStatusException(
        HttpStatus.UNAUTHORIZED,
        "Access Token không chứa claim sub hợp lệ"
    );
}
    private boolean has(Authentication a, String role) { return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(x -> x.equals("ROLE_" + role)); }
    private void require(Authentication a, String role) { if (!has(a,role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Thiếu vai trò " + role); }
    private String required(String v, String field) { if (v == null || v.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu trường " + field); return v; }
}
