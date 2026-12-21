# athara

Three codebases in one repository. The two Android clients are fully isolated from each other.

| Codebase | Path | APK `applicationId` |
|---|---|---|
| **athara:client-personal** | `client-personal/` | `soc.athara.personal` |
| **athara:client-partner** | `client-partner/` | `soc.athara.partner` |
| **athara:backend** | `backend/` (Rust, Axum, sqlx, PostgreSQL) | n/a |

Each client is its own Gradle build (open the folder itself in Android Studio, not the repository root) with its own copy of
`src/core`, `src/shared`, `src/app` and exactly one account module under `src/modules`. There is no account selection screen.
A login with an account of another type is rejected as if the account did not exist. See `client-<type>/README.md`.

Deploying to a VPS (HTTPS, Globe Labs SMS, backups): `docs/DEPLOY_VPS.md`.

`docs/API_CONTRACT.md` stays the single source of truth for the client/backend interface: change it first, then the backend and both clients.

```bash
make backend-run                 # API on http://localhost:8080 (emulator: http://10.0.2.2:8080); needs Rust and PostgreSQL
make client-build-personal       # or -partner
make backend-test                # cargo test (unit tests)
make backend-smoke               # end-to-end curl check against a running server
```

## Slim partner APK and server-hosted assets

The partner app keeps heavy, rarely-changing files on the backend instead of in the APK:

- `backend/client-assets/` is served at `GET /v1/assets/manifest` and `GET /v1/assets/files/<path>` (map JS/WASM libs, glTF models, the Inter font, offline terrain/basemap). On the server run **once**: `bash backend/scripts/fetch-client-assets.sh` (downloads the map libraries, needs internet). The app downloads, verifies (SHA-256) and caches them on first launch.
- `GET /v1/config` returns the `app_config` table (feature flags, strings) with an ETag; edit it with SQL, e.g. `UPDATE app_config SET value = '{"enabled": false}' WHERE key = 'map3d';`
- Build the small sideload APK (arm64 only, R8 + resource shrinking): `cd client-partner && ./gradlew assembleSlim -PapiBaseUrl=http://<phone-ip>:8080/`. CI uploads it as `apkSlim-partner-*`.
