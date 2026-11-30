package vn.edu.vle.bff;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
public class HomeController {
 @GetMapping("/") public Map<String,Object> home(@AuthenticationPrincipal OidcUser user) {
   if (user == null) return Map.of("application","VLE BFF","status","running","login","/oauth2/authorization/keycloak","message","Truy cập /oauth2/authorization/keycloak để đăng nhập Keycloak");
   return Map.of("application","VLE BFF","status","authenticated","username",user.getPreferredUsername()==null?user.getSubject():user.getPreferredUsername(),"name",user.getFullName()==null?"":user.getFullName(),"subject",user.getSubject(),"authorities",user.getAuthorities().stream().map(Object::toString).toList());
 }
 @GetMapping("/api/me") public Map<String,Object> me(@AuthenticationPrincipal OidcUser user) { return Map.of("sub",user.getSubject(),"username",user.getPreferredUsername()==null?"":user.getPreferredUsername(),"email",user.getEmail()==null?"":user.getEmail()); }
}
