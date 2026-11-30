package vn.edu.vle.course;
import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api")
public class ApiController {
 @GetMapping("/health") public Map<String,Object> health() { return Map.of("service","course-service","status","UP","timestamp",Instant.now().toString()); }
 @GetMapping public Map<String,Object> info() { return Map.of("service","course-service","description","Quản lý khóa học, học liệu và ghi danh","status","skeleton-ready"); }
}
