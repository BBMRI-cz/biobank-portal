# Configuration

Each portal instance serves exactly one biobank. Its settings are stored in the
database (table `setting`) and edited on the **Settings** page of the portal, in
the same way as in the data-quality-framework. The browser can change them only
through `PUT /api/settings`, which requires a signed-in user.

## First start: seeding from the environment

On startup, the backend copies every setting that is not yet in the database
from its configuration property. Once a setting is stored, the database value
wins and the property is ignored; change it on the Settings page instead.

The backend refuses to start if a required setting is missing in both the
database and the configuration. A malformed `portal.biobank.directory-id`,
`portal.directory.url` or `portal.oidc.authority` also stops the startup. Both
URLs must be absolute `http://` or `https://` URLs with a host.

Properties can be set in any way Spring Boot supports. In Kubernetes, use
environment variables: upper-case the property name and replace `.` and `-`
with `_` (`portal.biobank.directory-id` becomes `PORTAL_BIOBANK_DIRECTORY_ID`).

| Setting                   | Seeded from                       | Required on first start | Default                                                  |
|---------------------------|-----------------------------------|-------------------------|----------------------------------------------------------|
| `biobankName`             | `PORTAL_BIOBANK_NAME`             | yes                     |                                                          |
| `biobankDirectoryId`      | `PORTAL_BIOBANK_DIRECTORY_ID`     | yes                     |                                                          |
| `directoryUrl`            | `PORTAL_DIRECTORY_URL`            | no                      | `https://directory.bbmri-eric.eu/ERIC/directory/graphql` |
| `directoryTimeoutSeconds` | `PORTAL_DIRECTORY_TIMEOUT`        | no                      | `10s`                                                    |
| `directoryVerifyBiobank`  | `PORTAL_DIRECTORY_VERIFY_BIOBANK` | no                      | `true`                                                   |
| `oidcAuthority`           | `PORTAL_OIDC_AUTHORITY`           | yes                     |                                                          |
| `oidcClientId`            | `PORTAL_OIDC_CLIENT_ID`           | yes                     |                                                          |
| `oidcScope`               | `PORTAL_OIDC_SCOPE`               | no                      | `openid profile email`                                   |

## Biobank

- `biobankName`: display name of the biobank, shown in the portal.
- `biobankDirectoryId`: biobank ID in the BBMRI-ERIC Directory. It must match
  `^bbmri-eric:ID:CZ_[A-Za-z0-9_]+$`, for example `bbmri-eric:ID:CZ_MMCI`. Look
  up the ID of a biobank on [directory.bbmri-eric.eu](https://directory.bbmri-eric.eu).

## Directory check

The backend asks the BBMRI-ERIC Directory whether the configured biobank exists
at startup and again after every save on the Settings page. The check never
stops the portal; its result is logged and returned as
`biobank.directoryStatus` from `GET /api/config`:

| Status       | When                                                             | Frontend                       |
|--------------|------------------------------------------------------------------|--------------------------------|
| `FOUND`      | The biobank exists in the Directory.                              | Nothing extra.                 |
| `NOT_FOUND`  | The Directory answered, but has no biobank with this ID (warning logged). | Warning on the dashboard. |
| `UNVERIFIED` | The check is disabled, has not finished yet, or the Directory was unreachable or answered with an error (warning logged). | Nothing extra. |

- `directoryUrl`: GraphQL endpoint of the Directory.
- `directoryTimeoutSeconds`: connect and read timeout of the check, 1 to 300 seconds.
- `directoryVerifyBiobank`: set to `false` to skip the check (e.g. offline).

## OIDC login

The frontend signs users in with OpenID Connect and gets these settings through
`GET /api/config`.

- `oidcAuthority`: issuer URL of the OIDC provider.
- `oidcClientId`: client ID of the portal at the provider.
- `oidcScope`: scopes the frontend requests.

Wrong OIDC values stop everyone from signing in, so nobody can fix them on the
Settings page. To recover, delete the stored values and restart the backend; it
seeds them again from the environment:

```sql
DELETE FROM setting WHERE setting_name LIKE 'oidc%';
```

## `GET` and `PUT /api/settings`

Both require a signed-in user. `GET` returns all settings; `PUT` replaces them
and expects every field:

```json
{
  "biobankName": "Bank of Biological Material, Masaryk Memorial Cancer Institute",
  "biobankDirectoryId": "bbmri-eric:ID:CZ_MMCI",
  "directoryUrl": "https://directory.bbmri-eric.eu/ERIC/directory/graphql",
  "directoryTimeoutSeconds": 10,
  "directoryVerifyBiobank": true,
  "oidcAuthority": "https://login.bbmri-eric.eu",
  "oidcClientId": "biobank-portal",
  "oidcScope": "openid profile email"
}
```

Invalid values are rejected with `400` and a problem detail listing the fields:

```json
{
  "status": 400,
  "detail": "Some settings are invalid.",
  "errors": { "biobankDirectoryId": "must look like bbmri-eric:ID:CZ_<local id>, e.g. bbmri-eric:ID:CZ_MMCI" }
}
```

## `GET /api/config`

Public endpoint (no login) that the frontend loads once at startup, before it
renders anything:

```json
{
  "biobank": {
    "name": "Bank of Biological Material, Masaryk Memorial Cancer Institute",
    "directoryId": "bbmri-eric:ID:CZ_MMCI",
    "directoryStatus": "FOUND"
  },
  "oidc": {
    "authority": "https://login.bbmri-eric.eu",
    "clientId": "biobank-portal",
    "scope": "openid profile email"
  }
}
```

It contains only public information. Never add secrets to it.

## Local development

Start PostgreSQL with `docker compose up -d` and run the backend with the
`dev` profile from `backend/src/main/resources/application-dev.yml`. On first
start it seeds an example biobank (`bbmri-eric:ID:CZ_MMCI`) and OIDC client into
the database. Override any property on the command line:

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.arguments="--portal.directory.verify-biobank=false"
```

Seeding only fills settings that are not stored yet. To start over with the
values from `application-dev.yml`, remove the database volume with
`docker compose down -v`.

## Frontend build settings

| Variable            | Description                                                        |
|---------------------|--------------------------------------------------------------------|
| `VITE_API_BASE_URL` | Base URL of the backend API, baked into the bundle at build time. The container image uses `/api`. |

Everything else the frontend needs comes from `GET /api/config` at runtime.
