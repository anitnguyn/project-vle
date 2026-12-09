FR-08 / Keycloak invalid_scope patch

Replace this file:
  vle-bff/src/main/java/vn/edu/vle/bff/OAuth2ClientRegistrationConfig.java

The project realm export currently lists the custom `vle-realm-roles` client scope,
while the BFF requested `openid profile email`. `openid` is the mandatory OIDC
meta-scope; `profile` and `email` must exist and be linked to the client in Keycloak.
This patch requests only `openid` so login does not depend on those missing optional
standard client scopes. The OIDC subject (`sub`) remains the stable username key;
HomeController already falls back to subject when preferred_username is absent.

From the project root, rebuild only the BFF:
  sudo docker compose build --no-cache vle-bff
  sudo docker compose up -d --no-deps --force-recreate vle-bff
  sudo docker compose logs --tail=100 vle-bff
  sudo docker compose ps -a

Do not run `docker compose down -v`.

Note: profile/email claims will not be requested. If the application later needs
those claims, create/verify the Keycloak `profile` and `email` client scopes and link
them to client `vle-bff` as Default Client Scopes, then request them as needed.
