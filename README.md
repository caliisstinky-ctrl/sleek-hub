# Sleek Hub v0.5.2

One hub for every Sleek app: install, update (one by one or all), open, uninstall,
version detection, and a Bugs & Suggestions tab. Poppins Regular, bottom-sheet
app detail.

## Layout presets (v0.5.0)

Three full dev-made layouts (Profile → Layout preset, applies live, not
recolors), exactly as the Jan 2, 2027 concept board with text adapted to
the catalog:

- **Game Shelf (default)** — greeting header, animated aurora hero banner
  with Update All, Recently Updated artwork shelf, category tiles with
  counts (Apps / Modules / Tools / Wear), Up Next rows, floating dock
  (Home / Updates / Library / Profile).
- **Bento Library** — glowing Updates / Installed / Verified / Modules
  bento tiles, search on top, category chips with counts, Recent Updates
  rows, bottom text tabs, no dock.
- **Catalog Radar** — animated radar-sweep update check, category chips
  with counts, Latest Updates rows with inline Update pills, tab bar
  (Catalog / Radar / Library / Profile).

Search sits above the list it filters; recent updates sort first.
Animated background preset (Aurora / Radar / Stars / Off) with speed,
intensity and on/off, all live; reset-to-defaults in Profile. Wear and
Bugs & Suggestions live under Profile.

## Customization (v0.2.0)

Settings → Appearance: 11 preset themes, Monet wallpaper colors (theme or
fade, detected hex shown), 8 color fades with gradient previews, card
corners/style, compact layout. Settings → Animated ASCII banner: 12
Omarchy-style terminal-art presets (Sleek Blocks, Terminal Fox, BBS Login,
Starfield, Matrix Rain, Waveform, Sakura Drift, Cassette, Moon Post,
Heartbeat, Grid Scan, Minimal Prompt) colored by theme/fade/Monet, with
show/animate/every-tab toggles and size + speed controls. Everything applies
instantly and is kept on upgrade. Full notes in `RELEASE_NOTES.md`.

**Icons:** Hub never adds home-screen/launcher icons by default. The only way is
ticking "Add icon to home screen after install" on an app's install sheet —
per app, per install.

## Icons (v0.3.4)

Apps tab detects installed Sleek apps and icon state (drawer shown/hidden,
Hub home shortcuts, default launcher). Tap an app → Icons: hide/show its
drawer icon via root (`pm disable/enable` the launcher component, reversible,
app keeps working), remove a Hub pinned shortcut, or open App info.
Android limit, stated in-app: Hub can't see/remove home icons another
launcher placed — long-press those; only the default launcher controls them.

## Updating

Hub reads a JSON manifest catalog. Bundled catalog ships in `assets/catalog.json`;
set your own manifest URL in Settings and Hub fetches + caches it, compares
installed versionCode vs catalog `code`, and offers Get/Update. Downloads are
SHA-256 checked when the manifest provides `sha256`. Installs go via root
(`su` + `pm install`, no confirm dialog) by default — Settings → Updates can
switch to system-installer-first, with a one-time root retry if a system
install fails. No root / root denied falls back to the system PackageInstaller
(you confirm each install). Root install also re-enables the system package
installer if a takeover disabled it.

Manifest format:

```json
{"apps":[{"name":"Sleek Mail","pkg":"com.sleekmail.app","version":"0.5.14","code":514,
"desc":"...","changelog":"...","apkUrl":"https://example.com/app.apk",
"sha256":"<hex>","size":"328K"}]}
```

## Permissions (only what's used)

- `INTERNET` — fetch manifest + APKs
- No install permission — root `pm install`, or handoff to Sleek Installer
  (`INTERNET` + install permission = Play Protect hostile-downloader block)
- `POST_NOTIFICATIONS` — update/install notifications (runtime prompt on Android 13+)
- `ACCESS_WIFI_STATE` + `CHANGE_WIFI_MULTICAST_STATE` — mDNS-find the watch's
  wireless-debugging endpoint for ADB install

No storage, contacts, location, or shortcut permissions.

## Build

`./setup.sh` then `./build.sh` (JDK 17 + Android SDK build-tools 35).
Poppins Regular font binary is not in the repo snapshot; drop
`poppins_regular.ttf` into `assets/fonts/` before building (OFL license included).

By Cali.

## Wear + self-update

v0.3.4: installed/icon detection + drawer hide/show (root) + Hub shortcut removal. Earlier: Wear OS installer crash fix — every Wear link/channel/file-picker
path is guarded so a Play Services or transfer failure shows an error
instead of crashing Hub; declared the GoogleApiActivity Play Services
requires; null file-name guard in the picker.


Home has a **Hub + Wear updates** section: check now, update/reinstall Hub
from itself (self-update runs last in Update all), and install/update the
**Sleek Wear** companion on a connected watch. The **Wear tab** shows the
connected watch, sends any file to it, picks an APK to install on the watch,
and lists files/APKs received from the watch (installable on the phone).
Watch source lives in `wear/` — same package/signer, Wearable Data Layer
messages + channels. No icons are added anywhere unless ticked per install.

## Wear install via wireless ADB (v0.3.7)

First install on a watch cannot use the Wearable Data Layer — channels only
reach the same app already installed on the watch. So Hub now installs the
way Wear Installer 2 does: wireless ADB, built in. On the watch enable
Developer options → ADB debugging + Wireless debugging (same Wi-Fi as the
phone). In Hub's Wear tab: **Find watch on Wi-Fi** (mDNS fills IP/ports),
**Pair new device** on the watch, enter the 6-digit code + pairing port,
tap **Pair with watch** (one-time; Hub's ADB host key is generated on-device
and kept in app-private storage), then **Install Sleek Wear via ADB** —
the APK streams to `cmd package install -S`, like `adb install`. Custom
APKs picked in the Wear tab use the same route once paired. Turn Wireless
debugging off on the watch when done. Third-party ADB components and their
licenses: see `THIRD_PARTY.md`; `./setup.sh` fetches them into `libs/` +
`jniLibs/` (binaries are not in the repo snapshot).
