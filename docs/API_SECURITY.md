# API security

This document describes the hardening of the Spring Boot HTTP API.

## 1. Authentication and sessions

- All routes require a valid JWT access token except:
  - `POST /api/v1/auth/register`, `/login`, `/refresh`, `/logout` and
    `/password-reset/request` and `/password-reset/confirm`.
  - `GET /api/v1/health`, `/actuator/health`, `/actuator/info`.
- OpenAPI and Swagger UI routes also require a valid access token. The production
  profile disables both routes.
- Stateless sessions. No cookies and no server HTTP session are used.
- CSRF protection is disabled because the API takes a bearer token from the Authorization
  header and does not use ambient cookie credentials.
- Missing or invalid auth returns a small JSON error body with a fixed message.

## 2. HTTP security headers

The security filter chain adds these headers to responses:

- `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`
- `X-Frame-Options: DENY`
- `Strict-Transport-Security` with subdomains and a one year max age
- `Referrer-Policy: no-referrer`
- `Permissions-Policy: camera=(), microphone=(), geolocation=()`
- The Spring Security defaults for content type options and cache control.

## 3. CORS

CORS allows only configured origins from `KEEPSAKE_ALLOWED_ORIGINS`, the listed methods
and the Authorization and Content-Type headers. Wildcard origins are not used. The local
profile lists only local development origins.

## 4. Request limits and validation

- A filter limits declared JSON and form request bodies to the configured maximum and
  returns 413 `PAYLOAD_TOO_LARGE`. Multipart upload routes are excluded from this filter
  and use their own part size, part count and total size limits.
- Request DTOs use Jakarta Bean Validation. Invalid input returns 400 with field errors.
- Identifiers are parsed as UUID values. Invalid identifiers do not reach a query.
- Upload metadata is checked: MIME type, leading file signature, per part checksum and
  final document hash.

## 5. Error handling

- The API error body has a stable code, a message and a correlation id.
- Unexpected exceptions return a fixed internal error message. Exception class names and
  stack traces are not sent to clients.
- The fallback error handler and API exception handler do not echo exception messages.
- Authentication errors do not reveal whether an email is registered.

## 6. Rate limiting and abuse

- Login and registration attempts are limited per client address with shared PostgreSQL
  counters. A failed login is also audited.
- Each account has an API request quota. The default is 300 requests per minute
  (`KEEPSAKE_API_REQUESTS_PER_MINUTE`). Exceeding it returns 429.
- Upload size, part count and export bounds limit resource use.
- `deploy/nginx.conf` and `deploy/waf/keepsake.conf` define TLS, WAF rules and edge
  limits. Text tests check them only. A public deployment still needs a running edge
  proxy and request logging with bounded body capture.

## 7. Response filtering and caching

- Responses contain only fields defined in DTOs. JPA entities are not returned directly.
- Document export and other sensitive responses set `Cache-Control: no-store`.
- Internal storage keys, file paths and database identifiers are not exposed except where
  the API contract defines an id.

## 8. Administrative and documentation routes

- There is no administrator API.
- Actuator exposes only health and info. Other actuator endpoints are not exposed.
- OpenAPI and Swagger UI require authentication. Production disables API docs and
  Swagger UI.

## 9. Transport and Android client

- Production requires TLS in front of the server. The server sets HSTS.
- The Android client uses a release HTTPS base URL. Debug uses HTTP to the emulator host.
- The Android network layer sends the bearer token from the encrypted token store.

## 10. Not implemented

- IP allow lists and bot protection.
- Certificate pinning.
- A live run of the edge proxy and WAF rules.
