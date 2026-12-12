# Backend implementation notes

## Technology and structure

- Java 17; Maven project.
- Spring Boot 3.5.16, Spring Web, Validation, Spring Data JPA.
- H2 in file mode by default; optional MySQL using `application-mysql.properties`.
- `ApiController`: JSON routes, DTO validation, optional admin-gated pickup status update.
- `CommunityReport`: report text/status, optional GPS and compressed image string (image excluded from JSON responses).
- `PickupRequest`: request type/location/ward/status and creation timestamp.
- JPA repositories persist report and pickup records.

## Local development

```powershell
mvn spring-boot:run
```

H2 data is written to `backend/data/`; do not commit it. `GET /api/health` should return status `ok`.

## Report payload

```json
{
  "type": "Illegal dumping",
  "location": "Near the community park gate",
  "note": "Mixed waste piled beside the public bin.",
  "ward": "Ward 14 - Talwandi",
  "latitude": 25.15,
  "longitude": 75.84,
  "photoBase64": ""
}
```

`photoBase64` is optional and capped by request validation. Keep this prototype API on trusted local networks; it is not designed for unauthenticated public uploads.

## Pickup status authorization

Set a secret `app.admin-token` outside source control before enabling staff status changes. `PATCH /api/pickups/{id}/status` expects `X-Admin-Token` and a status in `Pending`, `In Progress`, or `Completed`. If no token is configured, the update route is disabled. Do not put a real admin token in an Android APK; a production app needs staff authentication and server-side authorization.

## Production work still required

Authentication and roles, request throttling, image storage/retention/deletion, abuse reporting, database migrations, HTTPS, audit logs, staff console, and privacy disclosures. Static fixture endpoints are illustrative and must be replaced with verified service data.
