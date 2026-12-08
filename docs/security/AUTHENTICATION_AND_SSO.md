# AccessFlow Authentication and Microsoft SSO

## 1. Authentication decision

AccessFlow supports two identity-provider modes behind the same API authorization boundary:

- **Local profile:** development accounts authenticate against Spring Security's in-memory user store. AccessFlow issues a short-lived JWT access token.
- **Entra profile:** Microsoft Entra ID authenticates the employee. The API validates the Entra-issued access token as an OAuth 2.0 resource server.

Request-management services must depend on the authenticated principal and granted authorities, not on how the user authenticated. This keeps business workflows independent of the identity provider.

## 2. Local JWT mode

The default Spring profile is `local`.

Four local development identities are configured: `requester` (REQUESTER), `approver` (APPROVER), `fulfiller` (IT_FULFILLER), and `admin` (ADMIN). Their passwords are supplied only through environment variables and encoded with BCrypt in the in-memory user store. These are local-only accounts, not production identities.

Set these variables before starting the app:

```powershell
$env:ACCESSFLOW_JWT_SECRET = "<base64-encoded-random-secret-at-least-32-bytes>"
$env:ACCESSFLOW_REQUESTER_PASSWORD = "<unique-local-password>"
$env:ACCESSFLOW_APPROVER_PASSWORD = "<unique-local-password>"
$env:ACCESSFLOW_FULFILLER_PASSWORD = "<unique-local-password>"
$env:ACCESSFLOW_ADMIN_PASSWORD = "<unique-local-password>"
```

The JWT secret must be Base64 and decode to at least 32 random bytes. Never commit actual secrets or use these local credentials in production.

### Login

`POST /api/v1/auth/token` accepts a username and password and returns a short-lived Bearer token:

```http
POST /api/v1/auth/token
Content-Type: application/json

{
  "username": "requester",
  "password": "<local-password>"
}
```

Send the returned token to protected endpoints using:

```http
Authorization: Bearer <access-token>
```

`GET /api/v1/auth/me` returns the authenticated username and roles. `GET /api/v1/health` is public. Local JWTs use HS256 and expire after 15 minutes by default. The local user store is in-memory and is not persisted.

## 3. Production Microsoft Entra ID SSO

Microsoft SSO is implementable. The production identity provider would normally be the organization's Microsoft Entra ID tenant (formerly Azure Active Directory).

For a React single-page application and Spring Boot API, the intended flow is:

1. The employee selects Sign in.
2. The React app uses Microsoft's MSAL library with OpenID Connect / OAuth 2.0 authorization-code flow and PKCE.
3. Microsoft Entra ID performs the organization's sign-in and applicable Conditional Access / MFA policies.
4. The frontend obtains an **access token for the AccessFlow API**.
5. The frontend sends that token to Spring Boot as a Bearer token.
6. Spring Security validates signature, issuer, expiry, and audience using the tenant's metadata and signing keys.
7. AccessFlow maps explicitly assigned Entra app roles (or an agreed group mapping) to REQUESTER, APPROVER, IT_FULFILLER, and ADMIN.

Do not send an ID token to the API as if it were an API access token. The API must validate an access token whose audience is the AccessFlow API.

### What requires your organization's Entra configuration

- An Entra tenant and App Registration for the AccessFlow API.
- A client app registration for the React frontend (or an agreed registration strategy).
- An exposed API scope and matching audience.
- Registered redirect URI(s) for the frontend.
- App roles or an agreed group-to-role mapping.
- Tenant ID, client ID, issuer, and API audience configuration.
- User/admin consent and any required enterprise approval from Entra administrators.

We can implement the integration without direct access to the company's tenant. To complete end-to-end SSO testing, the authorized app registration and tenant configuration are required.

### Prepared Spring profile

The `entra` profile configures Spring Security as a JWT resource server. Set:

- `ENTRA_ISSUER_URI`, typically `https://login.microsoftonline.com/<tenant-id>/v2.0`
- `ENTRA_API_AUDIENCE`, matching the AccessFlow API's configured audience

Run with `--spring.profiles.active=entra` after tenant and frontend registrations are configured. Local password login and local token issuance are disabled in this profile.

The current profile validates issuer and audience. Mapping actual Entra app-role or group claims to application roles must be aligned with the organization's tenant configuration before production authorization is enabled.

## 4. Production hardening

Before production use:

- Use HTTPS end to end.
- Validate issuer, audience, signature, expiry, and tenant restrictions.
- Map only explicitly assigned app roles/groups; never trust client-supplied roles.
- Define logout, session, token lifetime, and refresh-token behavior at the identity-provider/client boundary.
- Keep secrets in an approved secret manager or managed identity mechanism.
- Never log access tokens or passwords.
- Add audit events for authentication and authorization outcomes.
- Test with representative Entra access-token claims.
- Confirm how the organization wants to handle group overage and nested groups; app-role assignments are often easier to authorize consistently.

## 5. References

- [Microsoft: OpenID Connect on the Microsoft identity platform](https://learn.microsoft.com/en-us/entra/identity-platform/v2-protocols-oidc)
- [Microsoft: Configure an application to expose a web API](https://learn.microsoft.com/en-us/entra/identity-platform/quickstart-configure-app-expose-web-apis)
- [Microsoft: Authorization code flow](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-auth-code-flow)
- [Spring Security: OAuth 2.0 Resource Server JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)
