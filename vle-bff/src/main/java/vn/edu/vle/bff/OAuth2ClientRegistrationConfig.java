package vn.edu.vle.bff;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

@Configuration
public class OAuth2ClientRegistrationConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${spring.security.oauth2.client.registration.keycloak.client-id}") String clientId,
            @Value("${spring.security.oauth2.client.registration.keycloak.client-secret}") String clientSecret,
            @Value("${app.oidc.issuer-uri}") String issuerUri,
            @Value("${app.oidc.authorization-uri}") String authorizationUri,
            @Value("${app.oidc.token-uri}") String tokenUri,
            @Value("${app.oidc.jwk-set-uri}") String jwkSetUri,
            @Value("${app.oidc.user-info-uri}") String userInfoUri) {

        ClientRegistration keycloak = ClientRegistration.withRegistrationId("keycloak")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                // Request only the mandatory OIDC scope. The imported realm currently
                // does not define/link the optional standard scopes "profile" and "email".
                .scope("openid")
                .authorizationUri(authorizationUri)
                .tokenUri(tokenUri)
                .jwkSetUri(jwkSetUri)
                .userInfoUri(userInfoUri)
                // OIDC guarantees the subject claim; profile claims may be absent.
                .userNameAttributeName("sub")
                .issuerUri(issuerUri)
                .clientName("Keycloak")
                .build();

        return new InMemoryClientRegistrationRepository(keycloak);
    }
}
