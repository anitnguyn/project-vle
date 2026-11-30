package vn.edu.vle.course;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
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
@RequestMapping("/api/courses/{courseId}/materials")
public class MaterialFileController {
    private static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final List<String> ALLOWED = List.of("pdf","doc","docx","xls","xlsx","ppt","pptx","txt","zip","png","jpg","jpeg");
    private final JdbcTemplate jdbc;
    private final Path storage;

    public MaterialFileController(JdbcTemplate jdbc, @Value("${app.material-storage}") String storage) {
        this.jdbc = jdbc; this.storage = Paths.get(storage).toAbsolutePath().normalize();
    }

    @PostMapping(value="/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> upload(@PathVariable UUID courseId, @RequestPart("file") MultipartFile file,
            @RequestParam("title") String title, Authentication auth) throws IOException {
        ensureTeacher(courseId, auth);
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tệp đang trống");
        if (file.getSize()>MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"Dung lượng tối đa 20 MB");
        String original=file.getOriginalFilename()==null?"upload":Paths.get(file.getOriginalFilename()).getFileName().toString();
        String ext=extension(original);
        if(!ALLOWED.contains(ext)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Định dạng tệp không được hỗ trợ");
        Files.createDirectories(storage);
        String stored=UUID.randomUUID()+"."+ext;
        Path target=storage.resolve(stored).normalize();
        if(!target.startsWith(storage)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tên tệp không hợp lệ");
        file.transferTo(target);
        return jdbc.queryForMap("INSERT INTO course_schema.materials(course_id,title,type,url,created_by,original_filename,storage_filename,content_type,file_size) VALUES (?,?,'file',?,?,?,?,?,?) RETURNING id::text AS id,course_id::text AS course_id,title,type,original_filename,file_size,created_at", courseId, required(title), stored, auth.getName(), original, stored, file.getContentType(), file.getSize());
    }

    @GetMapping("/{materialId}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID courseId, @PathVariable UUID materialId, Authentication auth) {
        ensureAccess(courseId,auth);
        Map<String,Object> row;
        try { row=jdbc.queryForMap("SELECT original_filename,storage_filename FROM course_schema.materials WHERE id=? AND course_id=? AND type='file'",materialId,courseId); }
        catch(Exception ex){ throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy tệp học liệu"); }
        Path path=storage.resolve(String.valueOf(row.get("storage_filename"))).normalize();
        if(!path.startsWith(storage)||!Files.exists(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Tệp không còn tồn tại");
        Resource resource=new FileSystemResource(path);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(String.valueOf(row.get("original_filename"))).build().toString()).body(resource);
    }

    private void ensureTeacher(UUID id,Authentication auth){
        if(has(auth,"quan_tri")) return;
        Boolean ok=jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM course_schema.courses WHERE id=? AND teacher_id=?)",Boolean.class,id,auth.getName());
        if(!Boolean.TRUE.equals(ok)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ giảng viên phụ trách mới được thêm học liệu");
    }
    private void ensureAccess(UUID id,Authentication auth){
        if(has(auth,"quan_tri")) return;
        Boolean teacher=jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM course_schema.courses WHERE id=? AND teacher_id=?)",Boolean.class,id,auth.getName());
        Boolean enrolled=jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM course_schema.enrollments WHERE course_id=? AND student_id=?)",Boolean.class,id,auth.getName());
        if(!Boolean.TRUE.equals(teacher)&&!Boolean.TRUE.equals(enrolled)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Bạn chưa được ghi danh vào khóa học này");
    }
    private boolean has(Authentication a,String role){return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(x->x.equals("ROLE_"+role));}
    private String required(String value){if(value==null||value.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Thiếu tiêu đề học liệu");return value.trim();}
    private String extension(String filename){int i=filename.lastIndexOf('.');return i<0?"":filename.substring(i+1).toLowerCase();}
}
