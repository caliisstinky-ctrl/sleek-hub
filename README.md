# Sleek Hub v0.1.1

One hub for every Sleek app: install, update (one by one or all), open, uninstall,
version detection, and a Bugs & Suggestions tab. Clean dark-glass Sleek theme,
Poppins Regular, floating dock (Home / Apps / Bugs / Settings), bottom-sheet app detail.

**Icons:** Hub never adds home-screen/launcher icons by default. The only way is
ticking "Add icon to home screen after install" on an app's install sheet —
per app, per install.

## Updating

Settings toggle: **Auto** (Hub checks, downloads and starts installing updates;
Android may still ask you to confirm each install) or **Manual** (Hub checks
and tells you; nothing downloads until you tap Update).

Hub reads a JSON manifest catalog. Bundled catalog ships in `assets/catalog.json`;
set your own manifest URL in Settings and Hub fetches + caches it, compares
installed versionCode vs catalog `code`, and offers Get/Update. Downloads are
SHA-256 checked when the manifest provides `sha256`, then installed via the
system PackageInstaller (you confirm each install).

Manifest format:

```json
{"apps":[{"name":"Sleek Mail","pkg":"com.sleekmail.app","version":"0.5.14","code":514,
"desc":"...","changelog":"...","apkUrl":"https://example.com/app.apk",
"sha256":"<hex>","size":"328K"}]}
```

## Permissions (only what's used)

- `INTERNET` — fetch manifest + APKs
- `REQUEST_INSTALL_PACKAGES` — install/update (system prompt each time)
- `POST_NOTIFICATIONS` — update/install notifications (runtime prompt on Android 13+)

No storage, contacts, location, or shortcut permissions.

## Build

`./setup.sh` then `./build.sh` (JDK 17 + Android SDK build-tools 34).
Poppins Regular font binary is not in the repo snapshot; drop
`poppins_regular.ttf` into `assets/fonts/` before building (OFL license included).

By Cali.
