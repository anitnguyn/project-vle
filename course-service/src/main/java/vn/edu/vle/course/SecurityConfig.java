package vn.edu.vle.course;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(a -> a.requestMatchers("/api/health", "/actuator/health", "/actuator/info").permitAll().anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));
        return http.build();
    }
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            System.out.println(
                "[JWT DEBUG] realm_access = "
                 + jwt.getClaims().get("realm_access")
            );

            System.out.println(
                "[JWT DEBUG] resource_access = "
                + jwt.getClaims().get("resource_access")
            );
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Object raw = jwt.getClaims().get("realm_access");
            if (raw instanceof Map<?, ?> map && map.get("roles") instanceof List<?> roles) {
                for (Object role : roles) if (role instanceof String name) authorities.add(new SimpleGrantedAuthority("ROLE_" + name));
            }
            return authorities;
        });
        return converter;
    }
}
