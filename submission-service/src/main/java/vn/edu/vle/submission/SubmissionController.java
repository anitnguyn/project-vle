package vn.edu.vle.submission;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class SubmissionController {
    private static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final List<String> ALLOWED = List.of("pdf","doc","docx","xls","xlsx","ppt","pptx","txt","zip","png","jpg","jpeg");
    private final JdbcTemplate jdbc;
    private final CoursePermissionClient permissions;
    private final Path storage;

    public SubmissionController(JdbcTemplate jdbc, CoursePermissionClient permissions,
            @Value("${app.submission-storage}") String storage) {
        this.jdbc = jdbc; this.permissions = permissions; this.storage = Paths.get(storage).toAbsolutePath().normalize();
    }

    @GetMapping("/health") public Map<String,Object> health() { return Map.of("service","submission-service","status","UP"); }

    @PostMapping("/courses/{courseId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createAssignment(@PathVariable UUID courseId, @RequestBody Map<String,String> body,
            Authentication auth, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        requireRole(auth, "giang_vien", "quan_tri");
        Map<String,Object> p = permissions.permissions(courseId.toString(), authorization);
        if (!Boolean.TRUE.equals(p.get("canTeach"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không phụ trách khóa học này");
        String title = required(body.get("title"), "title");
        String description = body.getOrDefault("description", "");
        OffsetDateTime dueAt = null;
        try { if (body.get("dueAt") != null && !body.get("dueAt").isBlank()) dueAt = OffsetDateTime.parse(body.get("dueAt")); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "dueAt phải là ISO-8601 có múi giờ"); }
        return jdbc.queryForMap("INSERT INTO submission_schema.assignments(course_id,title,description,due_at,created_by) VALUES (?,?,?,?,?) RETURNING id::text AS id,course_id::text AS course_id,title,description,due_at,created_at", courseId,title,description,dueAt,auth.getName());
    }

    @GetMapping("/courses/{courseId}/assignments")
    public List<Map<String,Object>> listAssignments(@PathVariable UUID courseId, Authentication auth,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Map<String,Object> p = permissions.permissions(courseId.toString(), authorization);
        if (!Boolean.TRUE.equals(p.get("canAccess"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn chưa được ghi danh vào khóa học này");
        return jdbc.queryForList("SELECT id::text AS id,course_id::text AS course_id,title,description,due_at,created_at FROM submission_schema.assignments WHERE course_id=? ORDER BY created_at DESC", courseId);
    }

    @PostMapping(value="/assignments/{assignmentId}/submissions", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> submit(@PathVariable UUID assignmentId, @RequestPart("file") MultipartFile file,
            Authentication auth, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) throws IOException {
        requireRole(auth, "nguoi_hoc");
        Map<String,Object> assignment = findAssignment(assignmentId);
        String courseId = String.valueOf(assignment.get("course_id"));
        Map<String,Object> p = permissions.permissions(courseId, authorization);
        if (!Boolean.TRUE.equals(p.get("enrolled"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn chưa được ghi danh vào khóa học");
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tệp tải lên đang trống");
        if (file.getSize() > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Dung lượng tối đa là 20 MB");
        String original = file.getOriginalFilename() == null ? "upload" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String extension = extension(original);
        if (!ALLOWED.contains(extension)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Định dạng tệp không được hỗ trợ");
        Files.createDirectories(storage);
        String stored = UUID.randomUUID() + "." + extension;
        Path target = storage.resolve(stored).normalize();
        if (!target.startsWith(storage)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên tệp không hợp lệ");
        file.transferTo(target);
        return jdbc.queryForMap("INSERT INTO submission_schema.submissions(assignment_id,student_id,original_filename,storage_filename,content_type,file_size,submitted_at) VALUES (?,?,?,?,?,?,CURRENT_TIMESTAMP) ON CONFLICT (assignment_id,student_id) DO UPDATE SET original_filename=EXCLUDED.original_filename, storage_filename=EXCLUDED.storage_filename,content_type=EXCLUDED.content_type,file_size=EXCLUDED.file_size,submitted_at=CURRENT_TIMESTAMP RETURNING id::text AS id,assignment_id::text AS assignment_id,student_id,original_filename,file_size,submitted_at", assignmentId,auth.getName(),original,stored,file.getContentType(),file.getSize());
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    public List<Map<String,Object>> listSubmissions(@PathVariable UUID assignmentId, Authentication auth,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        requireRole(auth, "giang_vien", "quan_tri");
        Map<String,Object> assignment = findAssignment(assignmentId);
        Map<String,Object> p = permissions.permissions(String.valueOf(assignment.get("course_id")), authorization);
        if (!Boolean.TRUE.equals(p.get("canTeach"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không phụ trách khóa học này");
        return jdbc.queryForList("SELECT id::text AS id,assignment_id::text AS assignment_id,student_id,original_filename,file_size,submitted_at FROM submission_schema.submissions WHERE assignment_id=? ORDER BY submitted_at DESC", assignmentId);
    }

    @GetMapping("/submissions/{submissionId}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID submissionId, Authentication auth,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Map<String,Object> row;
        try { row = jdbc.queryForMap("SELECT s.student_id,s.original_filename,s.storage_filename,a.course_id::text AS course_id FROM submission_schema.submissions s JOIN submission_schema.assignments a ON a.id=s.assignment_id WHERE s.id=?", submissionId); }
        catch (EmptyResultDataAccessException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài nộp"); }
        Map<String,Object> p = permissions.permissions(String.valueOf(row.get("course_id")), authorization);
        boolean owner = auth.getName().equals(String.valueOf(row.get("student_id")));
        if (!owner && !Boolean.TRUE.equals(p.get("canTeach"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền tải tệp này");
        Path path = storage.resolve(String.valueOf(row.get("storage_filename"))).normalize();
        if (!path.startsWith(storage) || !Files.exists(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tệp không còn tồn tại");
        Resource resource = new FileSystemResource(path);
        String filename = String.valueOf(row.get("original_filename"));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString()).body(resource);
    }

    private Map<String,Object> findAssignment(UUID id) {
        try { return jdbc.queryForMap("SELECT id::text AS id,course_id::text AS course_id,title FROM submission_schema.assignments WHERE id=?", id); }
        catch (EmptyResultDataAccessException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài tập"); }
    }
    private String required(String value, String name) { if (value==null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Thiếu trường "+name); return value.trim(); }
    private String extension(String filename) { int i=filename.lastIndexOf('.'); return i<0?"":filename.substring(i+1).toLowerCase(); }
    private boolean has(Authentication a, String role) { return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(x -> x.equals("ROLE_"+role)); }
    private void requireRole(Authentication a, String... roles) { for(String role:roles) if(has(a,role)) return; throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Không đủ quyền thực hiện thao tác"); }
}
