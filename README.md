# Ark Re:Code Standalone Server

Standalone JVM server extracted from `ArkReCode_Launcher_EN-ID-VI-TH-ES_v1.5.3.apk` for running on Linux / Windows without an Android emulator.

## Files
- `arkserver.jar` — runnable fat JAR (Java 8+)
- `start.sh` — Linux launcher script
- `start.bat` — Windows launcher script
- `assets/` — static JSON templates (Android `id_patch/` excluded by default; clients download bundles directly from the official CDN)
- `src/` — standalone server shim classes (`Main`, `ServerService`, `HttpCore`, `TlPoc`, stubs)

## Quick Start (Linux)
```bash
chmod +x start.sh
PUBLIC_URL="https://your-public-url" ./start.sh
```

Environment variables / CLI flags:
- `SERVER_HOST` / `--host` (default: `0.0.0.0`)
- `SERVER_PORT` / `--port` (default: `8100`)
- `GM_HOST` / `--gm-host` (default: `127.0.0.1` — keep private!)
- `GM_PORT` / `--gm-port` (default: `8300`)
- `PUBLIC_URL` / `--public-url` (used for `AnnouceDomain`, and `GamePatch` if `--tlpoc` is enabled)
- `--no-gm` to disable the GM panel
- `--tlpoc` to enable Android `id_patch` serving (requires `assets/id_patch/`)

## Security Notes
- Do **not** expose port `8300` (GM Tools) to the public Internet — it has no built-in authentication. Access it via `http://127.0.0.1:8300` locally or through an SSH tunnel.
- External log relay (`Relay337`) is disabled in this standalone build.
