package vn.edu.vle.bff;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestClient;

@Controller
public class HomeController {
    private final RestClient restClient;
    private final String courseUrl;

    public HomeController(RestClient.Builder builder,
                          org.springframework.core.env.Environment env) {
        this.restClient = builder.build();
        this.courseUrl = env.getProperty("app.services.course-url", "http://localhost:8081");
    }

    @GetMapping("/")
    public String index(@AuthenticationPrincipal OidcUser user) {
        return user == null ? "index" : "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal OidcUser user,
                            @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient client,
                            Model model) {
        String username = user.getPreferredUsername();

if (username == null || username.isBlank()) {
    username = user.getSubject();
}

String fullName = user.getFullName();

if (fullName == null || fullName.isBlank()) {
    fullName = username;
}

model.addAttribute("username", username);
model.addAttribute("fullName", fullName);
        model.addAttribute("roles", realmRoles(user));
        model.addAttribute("subject", user.getSubject());
        model.addAttribute("courses", safeCourses(client));
        return "dashboard";
    }

    @GetMapping("/api/me")
    @ResponseBody
    public Map<String, Object> me(@AuthenticationPrincipal OidcUser user) {

    String preferredUsername =
            user.getClaimAsString("preferred_username");

    String usernameClaim =
            user.getClaimAsString("username");

    System.out.println("===== OIDC USER DEBUG =====");
    System.out.println("Claim keys: " + user.getClaims().keySet());
    System.out.println("preferred_username: " + preferredUsername);
    System.out.println("username: " + usernameClaim);
    System.out.println("===========================");

    String username = "";

    if (preferredUsername != null && !preferredUsername.isBlank()) {
        username = preferredUsername;
    } else if (usernameClaim != null && !usernameClaim.isBlank()) {
        username = usernameClaim;
    }

    return Map.of(
            "sub", user.getSubject(),
            "username", username,
            "email", user.getEmail() == null ? "" : user.getEmail(),
            "roles", realmRoles(user)
    );
}

    private List<String> realmRoles(OidcUser user) {
        Object raw = user.getClaims().get("realm_access");
        if (!(raw instanceof Map<?, ?> map)) return List.of();
        Object roles = map.get("roles");
        if (!(roles instanceof List<?> values)) return List.of();
        List<String> result = new ArrayList<>();
        for (Object value : values) if (value instanceof String role) result.add(role);
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> safeCourses(OAuth2AuthorizedClient client) {
        try {
            List<Map<String, Object>> result = restClient.get()
                    .uri(courseUrl + "/api/courses")
                    .headers(h -> h.setBearerAuth(client.getAccessToken().getTokenValue()))
                    .retrieve().body(List.class);
            return result == null ? List.of() : result;
        } catch (Exception ignored) {
            return List.of();
        }
    }
}
