package vn.edu.vle.bff;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/ui-api")
public class BffApiController {
    private final RestClient rest;
    private final String courseUrl;
    private final String submissionUrl;

    public BffApiController(RestClient.Builder builder,
            @Value("${app.services.course-url}") String courseUrl,
            @Value("${app.services.submission-url}") String submissionUrl) {
        this.rest = builder.build();
        this.courseUrl = courseUrl;
        this.submissionUrl = submissionUrl;
    }

    @GetMapping("/courses")
    public ResponseEntity<?> courses(@RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.get().uri(courseUrl + "/api/courses").headers(h -> auth(h,c)).retrieve().toEntity(Object.class));
    }

    @PostMapping("/courses")
    public ResponseEntity<?> createCourse(@RequestBody Map<String,Object> body,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.post().uri(courseUrl + "/api/courses").headers(h -> auth(h,c)).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toEntity(Object.class));
    }

    @GetMapping("/courses/{id}/materials")
    public ResponseEntity<?> materials(@PathVariable String id,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.get().uri(courseUrl + "/api/courses/{id}/materials", id).headers(h -> auth(h,c)).retrieve().toEntity(Object.class));
    }

    @PostMapping("/courses/{id}/materials")
    public ResponseEntity<?> addMaterial(@PathVariable String id, @RequestBody Map<String,Object> body,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.post().uri(courseUrl + "/api/courses/{id}/materials", id).headers(h -> auth(h,c)).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toEntity(Object.class));
    }

    @PostMapping("/courses/{id}/enrollments")
    public ResponseEntity<?> enroll(@PathVariable String id, @RequestBody Map<String,Object> body,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.post().uri(courseUrl + "/api/courses/{id}/enrollments", id).headers(h -> auth(h,c)).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toEntity(Object.class));
    }

    @GetMapping("/courses/{id}/assignments")
    public ResponseEntity<?> assignments(@PathVariable String id,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.get().uri(submissionUrl + "/api/courses/{id}/assignments", id).headers(h -> auth(h,c)).retrieve().toEntity(Object.class));
    }

    @PostMapping("/courses/{id}/assignments")
    public ResponseEntity<?> createAssignment(@PathVariable String id, @RequestBody Map<String,Object> body,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.post().uri(submissionUrl + "/api/courses/{id}/assignments", id).headers(h -> auth(h,c)).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toEntity(Object.class));
    }

    @PostMapping(value="/assignments/{id}/submissions", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submit(@PathVariable String id, @RequestPart("file") MultipartFile file,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) throws Exception {
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override public String getFilename() { return file.getOriginalFilename() == null ? "upload.bin" : file.getOriginalFilename(); }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentDispositionFormData("file", resource.getFilename());
        partHeaders.setContentType(file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(file.getContentType()));
        MultiValueMap<String,Object> multipart = new LinkedMultiValueMap<>();
        multipart.add("file", new HttpEntity<>(resource, partHeaders));
        return call(() -> rest.post().uri(submissionUrl + "/api/assignments/{id}/submissions", id)
                .headers(h -> auth(h,c)).contentType(MediaType.MULTIPART_FORM_DATA).body(multipart).retrieve().toEntity(Object.class));
    }

    @GetMapping("/assignments/{id}/submissions")
    public ResponseEntity<?> submissions(@PathVariable String id,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        return call(() -> rest.get().uri(submissionUrl + "/api/assignments/{id}/submissions", id).headers(h -> auth(h,c)).retrieve().toEntity(Object.class));
    }
    @GetMapping("/submissions/{submissionId}/download")
    public ResponseEntity<byte[]> downloadSubmission(
        @PathVariable String submissionId,
        @RegisteredOAuth2AuthorizedClient("keycloak")
        OAuth2AuthorizedClient c) {

    try {
        ResponseEntity<byte[]> upstream = rest.get()
                .uri(submissionUrl +
                     "/api/submissions/{id}/download", submissionId)
                .headers(h -> auth(h, c))
                .retrieve()
                .toEntity(byte[].class);

        HttpHeaders headers = new HttpHeaders();

        if (upstream.getHeaders().getContentType() != null) {
            headers.setContentType(
                upstream.getHeaders().getContentType()
            );
        }

        if (upstream.getHeaders().getFirst(
                HttpHeaders.CONTENT_DISPOSITION) != null) {
            headers.set(
                HttpHeaders.CONTENT_DISPOSITION,
                upstream.getHeaders().getFirst(
                    HttpHeaders.CONTENT_DISPOSITION
                )
            );
        }

        return new ResponseEntity<>(
            upstream.getBody(),
            headers,
            upstream.getStatusCode()
        );

    } catch (RestClientResponseException ex) {
        return ResponseEntity.status(ex.getStatusCode()).build();

    } catch (Exception ex) {
        return ResponseEntity.internalServerError().build();
    }
}
    @PostMapping(value="/courses/{id}/materials/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadMaterial(@PathVariable String id, @RequestPart("file") MultipartFile file,
            @RequestParam("title") String title, @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) throws Exception {
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override public String getFilename() { return file.getOriginalFilename() == null ? "upload.bin" : file.getOriginalFilename(); }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentDispositionFormData("file", resource.getFilename());
        partHeaders.setContentType(file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(file.getContentType()));
        MultiValueMap<String,Object> multipart = new LinkedMultiValueMap<>();
        multipart.add("file", new HttpEntity<>(resource, partHeaders));
        multipart.add("title", title);
        return call(() -> rest.post().uri(courseUrl + "/api/courses/{id}/materials/upload", id)
                .headers(h -> auth(h,c)).contentType(MediaType.MULTIPART_FORM_DATA).body(multipart).retrieve().toEntity(Object.class));
    }

    @GetMapping("/courses/{courseId}/materials/{materialId}/download")
    public ResponseEntity<byte[]> downloadMaterial(@PathVariable String courseId, @PathVariable String materialId,
            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient c) {
        try {
            ResponseEntity<byte[]> upstream = rest.get().uri(courseUrl + "/api/courses/{courseId}/materials/{materialId}/download", courseId, materialId)
                    .headers(h -> auth(h,c)).retrieve().toEntity(byte[].class);
            HttpHeaders headers = new HttpHeaders();
            if (upstream.getHeaders().getContentType()!=null) headers.setContentType(upstream.getHeaders().getContentType());
            if (upstream.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)!=null) headers.set(HttpHeaders.CONTENT_DISPOSITION,upstream.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
            return new ResponseEntity<>(upstream.getBody(),headers,upstream.getStatusCode());
        } catch (RestClientResponseException ex) { return ResponseEntity.status(ex.getStatusCode()).build(); }
    }

    private void auth(HttpHeaders headers, OAuth2AuthorizedClient client) {
        headers.setBearerAuth(client.getAccessToken().getTokenValue());
    }

    private ResponseEntity<?> call(java.util.function.Supplier<ResponseEntity<Object>> supplier) {
        try { return supplier.get(); }
        catch (RestClientResponseException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        }
        catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("error", "SERVICE_UNAVAILABLE", "message", "Không gọi được service. Kiểm tra service và URL kết nối."));
        }
    }
}
