package vn.edu.vle.submission;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class CoursePermissionClient {
    private final RestClient rest;
    private final String baseUrl;
    public CoursePermissionClient(RestClient.Builder builder, @Value("${app.course-service-url}") String baseUrl) {
        this.rest = builder.build(); this.baseUrl = baseUrl;
    }
    @SuppressWarnings("unchecked")
    public Map<String,Object> permissions(String courseId, String authorization) {
        try {
            return rest.get().uri(baseUrl + "/api/internal/courses/{id}/permissions", courseId)
                    .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(Map.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Không kiểm tra được quyền với course-service");
        }
    }
}
