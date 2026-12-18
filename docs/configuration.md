# Configuration

Each portal instance serves exactly one biobank. Its settings are stored in the
database (table `setting`) and edited on the **Settings** page of the portal, in
the same way as in the data-quality-framework. The browser can change them only
through `PUT /api/settings`, which requires a BBMRI.cz admin.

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

The frontend signs users in with OpenID Connect (authorization code flow with
PKCE, public client) and gets these settings through `GET /api/config`. The
backend accepts the provider's access tokens as bearer tokens; it reads the
issuer from the same setting and picks up changes without a restart.

- `oidcAuthority`: issuer URL of the OIDC provider, e.g. `https://login.aai.lifescience-ri.eu/oidc/`.
- `oidcClientId`: client ID of the portal at the provider.
- `oidcScope`: scopes the frontend requests.

Register these redirect URIs for the client at the provider (replace the origin
with the portal's address):

- `https://portal.example.org/logged-in` (sign-in callback)
- `https://portal.example.org/silent-renew` (token renewal)
- `https://portal.example.org/` (after sign-out)

On every request the backend creates or updates the user from the token's `sub`
claim. The display name comes from the provider's userinfo endpoint (cached for
15 minutes), falling back to `sub`.

### Roles

| Role        | Shown as         | Who                                         | Can                                   |
|-------------|------------------|---------------------------------------------|---------------------------------------|
| `BIOBANKER` | Biobanker        | Everyone who signs in                       | Use the portal                        |
| `ADMIN`     | BBMRI.cz admin   | Subjects listed in `PORTAL_AUTH_ADMIN_SUBJECTS` | Also read and change the settings |

`PORTAL_AUTH_ADMIN_SUBJECTS` (property `portal.auth.admin-subjects`) is a
comma-separated list of `sub` values, e.g.
`PORTAL_AUTH_ADMIN_SUBJECTS=1234abcd@lifescience-ri.eu,5678efgh@lifescience-ri.eu`.
Roles are recalculated on every request, so removing a subject from the list
takes the admin role away on that user's next request.

## `GET` and `PUT /api/settings`

Both require the `ADMIN` role: `401` without a valid token, `403` for other users. `GET` returns all settings; `PUT` replaces them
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

## `GET /api/userinfo`

Returns the signed-in user and their roles:

```json
{ "username": "Jana Nováková", "roles": ["BIOBANKER", "ADMIN"] }
```

## `GET /api/directory/status`

Public endpoint with the result of the last Directory check and when it ran
(`null` if it has not run or is turned off):

```json
{ "status": "FOUND", "checkedAt": "2026-03-14T08:15:00Z" }
```

## Collections

The portal keeps the biobank's collections in its database (tables
`collection` and `collection_change`). The BBMRI-ERIC Directory stays the
source: the backend imports the collections of `biobankDirectoryId` at
startup, every `PORTAL_COLLECTIONS_IMPORT_INTERVAL`, after every save on the
Settings page, and when someone clicks **Import from Directory**. The imported
record is the *published* version; changes made on the **Collections** page are
the *staging* version. Biobankers can edit, create and withdraw collections in
staging. Nothing is written back to the Directory.

| Property (environment variable)                                          | Default | Meaning                                                    |
|--------------------------------------------------------------------------|---------|------------------------------------------------------------|
| `portal.collections.import-on-startup` (`PORTAL_COLLECTIONS_IMPORT_ON_STARTUP`) | `true`  | Import when the backend starts.                            |
| `portal.collections.import-interval` (`PORTAL_COLLECTIONS_IMPORT_INTERVAL`)     | `1h`    | Time between scheduled imports.                            |
| `portal.collections.fhir-export-path` (`PORTAL_COLLECTIONS_FHIR_EXPORT_PATH`)   | none    | File the collections are exported to for the fhir-module. No export when unset. |

### Status of a collection

| Status     | Shown as                 | When                                                                 |
|------------|--------------------------|----------------------------------------------------------------------|
| `NEW`      | Not published yet        | Created in the portal; not in the Directory.                         |
| `SYNCED`   | Same as published        | No staging changes.                                                  |
| `EDITED`   | Staging changes          | Edited in the portal; the staging values are used.                   |
| `CONFLICT` | Published record changed | Edited in the portal, and the Directory record changed afterwards. The staging values are still used until someone saves (keeps them) or discards the changes. |
| `REMOVED`  | Not in Directory         | The last import did not return the collection. Not exported.        |

A collection created in the portal gets the ID
`<biobankDirectoryId>:collection:<suffix>`. When an import later finds a
Directory collection with that ID, the Directory record becomes its published
version and the portal values stay as staging changes.

Withdrawing a collection in the portal only excludes it from the export; the
published record is not changed, and the collection can be restored. A
collection withdrawn in the Directory can only be restored there.

An import never overwrites an edit. When the Directory catches up with an
edit (same values), the edit is dropped and the collection is `SYNCED` again.
Every creation, edit, discard, withdrawal and restore is logged in `collection_change` with the user's `sub`,
name, time and the changed fields; the history is shown on the collection page.

### Validation

Required: name, description, country, contact person, at least one collection
type, at least one data category and the order of magnitude (Directory Data
Manager Manual rev. 3.6.12). Codes must be in the Directory's code lists
(schema `DirectoryOntologies`, cached for an hour). The contact must be a person
linked to the biobank or one of its collections in the Directory. The number of
samples must match the order of magnitude, the lowest age must not exceed the
highest age, and an age needs an age unit. The ID suffix of a new collection
may contain letters, digits, `.`, `_` and `-` (up to 64) and must not be in
use. The `id`, `biobank` and parent collection cannot be changed.

### Export for the fhir-module

After every import and every change the backend writes the collections to
`fhir-export-path`, in the format of the fhir-module's
`SAMPLE_COLLECTIONS_PATH` file (`default_sample_collection.json`). Point the
fhir-module at the same file, e.g. through a shared volume. The file is written
to a temporary file and renamed, so the fhir-module never reads half a file; it
re-reads the file on every sync. Collections created in the portal are
included; collections withdrawn in the Directory or in the portal and
collections no longer in the Directory are left out.

| fhir-module field                  | From                                                                 |
|------------------------------------|----------------------------------------------------------------------|
| `identifier`, `managing_biobank_id` | Collection ID, biobank ID                                           |
| `name`, `alias`, `url`, `description`, `country` | Name, acronym, website, description, country code     |
| `contact_name`, `contact_surname`, `contact_email` | Contact person                                      |
| `material_types`                   | Material types mapped to MIABIS (e.g. `SERUM` → `Serum`, `WHOLE_BLOOD` → `Blood`, `TISSUE_PARAFFIN_EMBEDDED` → `TissueFFPE`); unmapped or none → `Other` |
| `collection_design`                | Collection types that have a MIABIS design (e.g. `CASE_CONTROL` → `CaseControl`) |
| `dataset_type`                     | First data category with a MIABIS dataset type (clinical first)      |
| `sample_source`                    | `Human`, unless the collection type is `NON_HUMAN`                   |

The type-to-collection map (`TYPE_TO_COLLECTION_MAP_PATH`) and the biobank file
(`BIOBANK_PATH`) of the fhir-module are not generated yet.

### API

All endpoints require the `BIOBANKER` role and only see the collections of
`biobankDirectoryId`; other IDs answer `404`.

- `GET /api/collections`: biobank ID, list and the result of the last import.
- `POST /api/collections`: create a collection. The body carries `idSuffix`
  and the same fields as `PUT`; answers `201`, or `400` with `errors`.
- `POST /api/collections/import`: import now.
- `GET /api/collections/code-lists`: code lists and contacts for the form. `503` when the Directory is unreachable.
- `GET /api/collections/{id}`: Directory values, portal values, status, version and history.
- `PUT /api/collections/{id}`: save the portal values. The body carries the
  `version` from the last `GET`; a different version answers `409`. Invalid
  fields answer `400` with `errors` per field, as for the settings. Saving the
  Directory values clears the edit.
- `DELETE /api/collections/{id}/edit?version=…`: discard the portal values.
  Not possible for collections created in the portal (`409`).
- `POST /api/collections/{id}/withdraw?version=…` and
  `POST /api/collections/{id}/restore?version=…`: withdraw or restore in the
  portal. `409` when the version is stale or the action does not apply.

## Local development

Start PostgreSQL with `docker compose up -d` and run the backend with the
`dev` profile from `backend/src/main/resources/application-dev.yml`. On first
start it seeds an example biobank (`bbmri-eric:ID:CZ_MMCI`) and OIDC client into
the database. Override any property on the command line:

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.arguments="--portal.directory.verify-biobank=false"
```

`docker compose up -d` also starts a mock OIDC server
([oidc-server-mock](https://github.com/Soluto/oidc-server-mock)) on
`http://localhost:4011`, configured in `oidc-server-config/`. The `dev` profile
points the portal at it, including a repeatable Flyway migration
(`db/dev/migration`) that overwrites stored OIDC settings with the mock's values.
Its client `biobank-portal-local` accepts the redirect URIs of the Vite dev
server (`localhost:5173`) and of the backend (`localhost:8080`).

| User        | Password    | Subject         | Role           |
|-------------|-------------|-----------------|----------------|
| `biobanker` | `biobanker` | `1001@bbmri.eu` | Biobanker      |
| `admin`     | `admin`     | `1002@bbmri.eu` | BBMRI.cz admin |

Seeding only fills settings that are not stored yet. To start over with the
values from `application-dev.yml`, remove the database volume with
`docker compose down -v`.

## Frontend build settings

| Variable            | Description                                                        |
|---------------------|--------------------------------------------------------------------|
| `VITE_API_BASE_URL` | Base URL of the backend API, baked into the bundle at build time. The container image uses `/api`. |

Everything else the frontend needs comes from `GET /api/config` at runtime.
