# Sleek Hub v0.5.8 — release notes

- **Wear OS tab:** dedicated tab in the dock on every layout preset
  (Game Shelf / Bento / Radar) — connected watch, ping, Sleek Wear
  companion, every Wear OS catalog app, wireless-ADB install, file/APK
  transfer, and files received from the watch, all in one place.
- **Send → Sent:** once Sleek Wear has been sent/installed and a watch
  is connected, every Send button (Library row, app sheet, shelf,
  Hub + Wear updates, Wear OS tab) becomes greyed-out "Sent". A newer
  catalog version or a disconnected watch re-enables Send; "Send again
  anyway" lives in the Wear OS tab.
- Same signer, installs over v0.5.7/v0.5.6, settings kept, no
  REQUEST_INSTALL_PACKAGES. Not device-tested yet.

# Sleek Hub v0.5.6 — release notes

- Every catalog app shows its real bundled launcher icon in Hub (Library, Updates, sheet, hero, shelf, Bento, Radar) — no glyph/letter tiles for uninstalled apps. Distinguishing badges for SleekGisk/SleekViper/Sleek Wear. Pinned shortcuts use the app's own icon. Sleek Walls added to catalog.
- Same signer, installs over v0.5.5, settings kept, no REQUEST_INSTALL_PACKAGES. Not device-tested yet.

# Sleek Hub v0.5.5 — release notes

- **BBS Haunt splash:** quick true-ASCII splash on fresh/cold open
  only — never when you tab out and back in. Polished BBS window
  (`CONNECT 14400 .. CARRIER OK`), smaller Phantom ghost in his own
  colors: black back, blonde spots + muzzle, Akita curled tail,
  Shepherd ears/muzzle, pink eyes, floating bob + blink.
- Two fake loading bars; the text above each bar changes randomly
  from a premade list of things Hub really loads on open
  (catalog-cache.json, assets/catalog.json, Poppins font, prefs,
  wallpaper colors, installed-app scan, update queue, crash.log...).
  Tap the splash to skip; toggle in Settings > Look & feel
  ("BBS Haunt splash on fresh open", on by default).
- Same signer, installs over v0.5.4, settings kept, permissions
  unchanged, still no REQUEST_INSTALL_PACKAGES. Not device-tested yet.

# Sleek Hub v0.5.4 — release notes

- **Update verification failure fixed, round 2.** v0.5.2's
  `--skip-verification` + verifier-paused retry still hit
  INSTALL_FAILED_VERIFICATION_FAILURE on-device (Jan 2, 2027). Root
  cause candidates removed: Hub no longer names itself installer of
  record (`-i com.sleekhub.app` — Play Protect flags Hub as a
  downloader, so installs *by Hub* were verification-blocked), and
  installs now stage the verified APK in /data/local/tmp and
  `pm install <path>` (Sleek Installer's working route) instead of
  stdin-streaming. Retry ladder on a verification block:
  skip-verification → verifier paused + skip → verifier paused, no
  skip flag → hand the verified APK to Sleek Installer instead of
  dead-ending. Verifier settings are saved + trap-restored, never
  left off.
- Same signer, installs over v0.5.3, settings kept, permissions
  unchanged, still no REQUEST_INSTALL_PACKAGES. Not device-tested
  yet — if the installed Hub still can't update itself, install
  v0.5.4 once via Sleek Installer, then Hub updates normally.

# Sleek Hub v0.5.3 — release notes

- **Settings cleaned up:** grouped Tools / Look & feel / Updates &
  installs / About with icons; duplicate Animation speed + Animate
  toggles removed (one set, with the ASCII banner); custom catalog
  URL moved into Updates with a plain optional hint.
- **All app icons:** every catalog row/shelf/sheet shows an icon —
  the real installed icon when present, a distinct bundled glyph
  (mail/board/installer/gisk/launcher/images/hub/wear/viper/helper/
  tegrity) when not installed. No more plain "S" tiles; Wear no
  longer borrows Hub's icon.
- **Top-left is Hub's fox icon** in Game Shelf / Bento / Radar
  (tap = Settings), not an "S" on a pink circle.
- **Animated banner takeover:** "Banner on every tab" now replaces
  the header/hero in its place (Home greeting+hero / Bento top /
  Radar sweep / tab titles), pauses the animated background behind
  it, and Settings drops the duplicate preview while it's live.
- **Updates tab counts = updates only:** category chips there count
  updates in that category, not installed/available apps.
- Same signer, installs over v0.5.2, settings kept, permissions
  unchanged, still no REQUEST_INSTALL_PACKAGES. Splash screen NOT
  in this build — 5 ASCII concepts sent for Cali's pick first
  (fresh/cold open only when built). Not device-tested yet.

# Sleek Hub v0.5.2 — release notes

- **INSTALL_FAILED_VERIFICATION_FAILURE fixed.** Root `pm install` still
  runs the Play Protect package verifier, so updating Hub itself
  (v0.4.1 -> v0.5.1, seen on-device Jan 2, 2027) died with
  "INSTALL_FAILED_VERIFICATION_FAILURE: Install not allowed…" even in
  root mode. Hub now installs with `--skip-verification` on the first
  try — same fix Sleek Installer shipped in v3.5.8; the download is
  already SHA-256/package/version/signer-verified by Hub and the user
  tapped Update. If the verifier still blocks an install, Hub retries
  once with the verifier settings paused for that install only
  (original values saved and trap-restored, never left off).
- One-time catch: the already-installed old Hub (<= v0.5.1) still has
  the bug in its own updater, so install v0.5.2 once via Sleek
  Installer (root mode) or the APK file — after that, Hub updates
  itself normally again.
- Same signer as v0.5.1/v0.4.2 — installs over, settings kept.
  Permissions unchanged, still no `REQUEST_INSTALL_PACKAGES`.
  Not device-tested yet.

# Sleek Hub v0.5.1 — release notes

- QA-hell fixes over v0.5.0 (no layout/design changes): Update All is now
  reachable in every preset (Updates screen + Library bottom — Bento/Radar
  had no Update All button), Bento Verified tile shows the real SHA-256
  count, Bright background intensity no longer overflows radar-blip alpha,
  Reset appearance also resets the ASCII banner options, the ASCII preview
  respects Show ASCII banner, shelf artwork follows background intensity,
  extra-download filenames are sanitized, empty-catalog Bugs send and a
  missing Wear entry toast instead of crashing/doing nothing.
- Same signer as v0.5.0/v0.4.2 — installs over, settings kept.
  Permissions unchanged, still no `REQUEST_INSTALL_PACKAGES`.
  Not device-tested yet.

# Sleek Hub v0.5.0 — release notes

- **Game Shelf is the new default layout** (Jan 2, 2027 pick, exactly as
  the concept board — only the text is adapted to the catalog):
  greeting header with search + update bell, animated aurora hero banner
  ("N Updates / Ready", Update All), Recently Updated artwork shelf
  (planet / blobs / crystals art, real app icons, pink Update pills),
  Categories tiles with real counts (Apps / Modules / Tools / Wear),
  Up Next rows (recent updates first), floating dock
  (Home / Updates with badge / Library / Profile).
- **Bento Library + Catalog Radar are full dev-made presets**
  (Profile → Layout preset, applies live — not recolors):
  Bento = glowing Updates / Installed / Verified / Modules tiles,
  search on top, category chips with counts, Recent Updates rows with
  outline Update pills / "✓ Up to date", bottom text tabs, no dock.
  Radar = animated radar-sweep update check with center check,
  "N Updates Found", category chips with counts, Latest Updates rows
  with inline blue Update pills, boxed tab bar
  (Catalog / Radar = check now / Library / Profile).
- Search sits directly above the list it filters (Game Shelf: tap the
  search circle), category tiles/chips filter the catalog, counts are
  real (updates ready, installed, SHA-256-verified entries, module
  extra downloads), recent updates sort first.
- **Animated banner/background customization, all live:** background
  preset (Aurora / Radar / Stars / Off), intensity (Low / Calm /
  Bright), animation speed (Slow / Normal / Fast), animate on/off,
  plus the existing themes, fades, corners, card style, compact and
  ASCII banner options (ASCII banner now shows on other tabs when
  enabled; home is the concept hero). Reset appearance to defaults
  returns to Game Shelf. Upgrades keep every existing setting.
- Wear + Bugs & Suggestions live under Profile; Hub + Wear updates and
  installed/icon state live at the bottom of Library. Nothing removed.
- Everything else unchanged: catalog fetch, `extraDownloads` second
  buttons, install/update engine, no `REQUEST_INSTALL_PACKAGES`
  (Play Protect fix), root `pm install` / Sleek Installer handoff,
  SHA-256 + package/version/signer verification.
- Same signer as v0.4.2 — installs over it, settings kept.
  Permissions unchanged. Not device-tested yet: fresh install should
  open on Game Shelf; switch presets in Profile → Layout preset.

# Sleek Hub v0.4.2 — release notes

- **Extra downloads in the app sheet.** Catalog entries can now carry
  `extraDownloads` (label/url/sha256/note/file). Buttons show under the
  app (first use: SleekViper driver modules), downloads are SHA-256
  checked and saved to Downloads — never auto-installed or auto-flashed.
- SleekViper now lists both driver modules (AIDL + Legacy HIDL v2.1.2)
  as extra downloads; flash ONE in Magisk/SleekGisk and reboot.
- Includes v0.4.1: no `REQUEST_INSTALL_PACKAGES` (Play Protect hostile-
  downloader fix), root `pm install` or Sleek Installer handoff.
- Same signer as v0.4.0/v0.4.1 — installs over, settings kept.
  Permissions unchanged: INTERNET, POST_NOTIFICATIONS, Wi-Fi state.
  Not device-tested yet: update Hub, tap SleekViper, driver buttons
  should show under Extra downloads.

# Sleek Hub v0.4.1 — release notes

- **Play Protect "Harmful app blocked" fixed — install permission removed.**
  v0.4.0 still declared `REQUEST_INSTALL_PACKAGES`. With `INTERNET`
  (downloads APKs) that is the exact pair Play Protect classifies as a
  hostile downloader: "This app can install potentially harmful apps
  without your permission" — a hard block with no Install-anyway, seen
  installing v0.4.0 from the browser. Hub now declares **no install
  permission at all**, and the PackageInstaller session code is gone.
- Installs still work both ways: root `pm install` first (needs no
  Android permission, no confirm dialog, same as v0.4.0), and without
  root Hub hands the SHA-256/package/signer-verified APK to **Sleek
  Installer**, which shows its confirm UI and installs under its own
  permission. Update All pauses at a handoff instead of firing the
  whole queue into Installer; tap Update All again after.
- Same signer as v0.4.0 — installs over it, settings kept. If Play
  Protect still blocks the direct APK (reputation can lag a build),
  update Hub from inside the installed Hub or via Sleek Installer root
  mode — both bypass the browser-install block — or pause Play Protect
  scanning for the one install, then turn it back on.

# Sleek Hub v0.4.0 — release notes

- **Install engine redo — installing/updating verified end to end.**
  Root install now streams the APK into `pm install -S` over stdin
  (adb method) instead of copying out of Hub's app-private cache to
  /data/local/tmp, which SELinux could silently break. No confirm
  dialog, no silent-update permission (stays removed — Play Protect).
- **Downloads can't clobber a good APK anymore:** downloads land in a
  `.part` file, are length-checked and fsynced, and only replace the
  cached APK when complete. A dropped connection no longer leaves a
  truncated file for the fallback retry to choke on.
- **Pre-flight verification before installing:** SHA-256 (catalog),
  APK package must match the catalog entry, APK version must be at
  least the catalog version, and signer must match the installed app
  (mismatch now says "uninstall first" up front instead of failing
  opaquely in both installers).
- **Success is verified, never claimed blind:** after install Hub
  re-checks the installed version code; if it isn't really there it
  says so instead of toasting "installed".
- **File installs fixed:** installing an APK file (Wear received /
  intent) used an empty package name, so its result was ignored and
  Hub wedged as busy forever. It now reads the real package/version
  from the APK.
- **Queue can't lose apps:** Update All no longer drops the next app
  if it fires while busy; the stuck-install watchdog re-arms every
  2 minutes (was one-shot at 4) so a lost result can't wedge Hub.
- **Install log:** every download/verify/root/session result is
  logged locally; Settings → Updates → View install log (Copy).
- Same signer as v0.3.15 — installs over it, settings kept.
  Bootstrap: if the installed Hub can't install anything, install
  this build once outside Hub, then updates go through Hub again.

# Sleek Hub v0.3.15 — release notes

- **Root install fallback — updating works even when the system
  installer is broken.** Session installs depend on the system
  package-installer confirm UI; if that UI is disabled (installer
  takeover), verification-blocked, or sessions keep aborting, every
  update fails — Hub's own included. Hub now installs via root
  (`su` + `pm install -r -d`) first: no confirm dialog, no
  silent-update permission (the permission Play Protect flagged in
  v0.3.13 stays removed — permission list unchanged).
- Root install also re-enables the system package installer
  (`pm enable`), so the normal confirm path heals itself too.
- Fallbacks both ways: no root / root denied / root timeout → normal
  system session install. Root-first OFF in Settings → Updates →
  system installer first, and a failed session (aborted / blocked /
  verification) retries the cached APK once via root. Cancelling the
  confirm dialog yourself is respected — no root retry after a cancel.
- Real package errors (signature mismatch, insufficient storage,
  invalid APK) are reported as-is instead of double-prompting through
  both paths. Queue, Update All, self-update-last, crash-log
  auto-send, and per-install home-icon option all work the same on
  the root path. First root install asks for a Magisk/SleekGisk grant.
- Bootstrap: if the installed Hub can't install anything, install
  this build once outside Hub (Sleek Installer root mode / direct
  APK), then updates go through Hub again.

# Sleek Hub v0.3.14 — release notes

- **Play Protect "harmful app" block fixed** — v0.3.13 declared
  `UPDATE_PACKAGES_WITHOUT_USER_ACTION` (silent updates) and Play Protect
  flagged Hub as harmful, blocking Hub's own install and breaking
  updating in general. The permission is removed entirely.
- Hub never requests silent updates anymore: every install, Hub itself
  included, explicitly requires user action and shows the normal Android
  confirm dialog. One tap per app, but installs go through.
- First open of a new Hub build clears any stale in-flight install
  marker left by the replaced/wedged old build (saved queue is kept and
  resumes), so Update / Update All can't dead-end as "already working".
- Bootstrap: install this build once via Sleek Installer / direct APK —
  the blocked v0.3.13 can't update itself past Play Protect.

# Sleek Hub v0.3.13 — release notes

- **INSTALL_FAILED_ABORTED ("Session was abandoned") fix** — three stacked
  causes, all Hub abandoning its own pending installs:
  - Hub asked Android for silent updates (`USER_ACTION_NOT_REQUIRED`) on
    every app, but silent update is only allowed when Hub is the app's
    installer of record / update owner (or updating itself) and declares
    `UPDATE_PACKAGES_WITHOUT_USER_ACTION`. Sleek apps were first installed
    by Sleek Installer, so Hub was ineligible and the session got aborted
    instead of showing the confirm dialog. Hub now declares the
    permission and only requests silent update when actually eligible;
    otherwise it explicitly requires user action and launches the system
    confirm dialog.
  - The pre-install cleanup abandoned every non-"active" session — but a
    committed session waiting on the confirm dialog is not active, so the
    next queued install killed the pending one. Hub no longer abandons
    existing sessions, and the stuck-install watchdog now checks whether
    its exact session still exists instead of `isActive()`.
  - If launching the confirm dialog failed, the receiver reported a
    package-less result that advanced the queue into the next install
    (which then abandoned the pending session). Package-less results are
    now ignored, and a blocked confirm launch posts a tap-to-confirm
    notification while the session stays alive.
- If Android still abandons a session before any dialog is shown, Hub
  retries that one app once automatically. Cancelling the confirm dialog
  yourself is respected — no retry.

# Sleek Hub v0.3.12 — release notes

- **Crash logs auto-send to Muse** — if Hub crashed, the stack trace is
  POSTed to the Sleek server on next open (Hub + Android version + device
  model only, no personal data), hash-deduped so it sends once, toast
  confirms. Toggle in Settings → Updates (on by default). The local log
  still shows with Copy/Share until dismissed.

# Sleek Hub v0.3.11 — release notes

- **Crash hardening (1-by-1 updates too, not just Update All)** — every
  path that could kill Hub during/after an install is now guarded:
  toast/notify can never throw into their caller (dead activity, missing
  notification service), the install-result receiver's toast/notification
  can't throw after the result is sent (which used to re-send a duplicate
  result), and render() failures show a readable fallback + saved log
  instead of crash-looping on open.
- **Crash log actually survives** — handler now installs in the
  Application class before any activity/receiver/service runs (receiver
  and service crashes were previously unlogged), the log is fsynced, and
  it is kept until you tap Dismiss (old code deleted it before showing,
  so a missed/failed dialog destroyed the only evidence). Dialog now has
  Copy + Share, and shows on resume when the window is ready.
- **Stuck-install watchdog** — if a confirm dialog is dismissed or the
  result broadcast is lost, Hub no longer wedges as busy forever; after
  4 minutes with no active install session it clears and resumes the queue.
- SleekViper package added to visibility queries so Hub can see it.
- About shows the real installed version (was hardcoded old).
- Bootstrap note: if the currently installed Hub crashes while updating
  itself, install this build once via Sleek Installer / direct download —
  the old build cannot fix its own self-update crash. From this build on,
  self-update relaunches Hub itself.

# Sleek Hub v0.3.10 — release notes

- **Self-update crash fix (real root cause)** — updating Hub replaces Hub
  itself: Android kills the process mid-install and the install-result
  broadcast to Hub's own receiver dies with it, so Hub vanished like a
  crash and never came back. Worse, the persisted in-flight marker
  (`currentPkg`, added in v0.3.9) then wedged Hub as busy forever on
  reopen — every later Update/Update All dead-ended waiting for a result
  that could never arrive.
- New `MY_PACKAGE_REPLACED` receiver: the one broadcast guaranteed to reach
  the new build. It clears the stale marker, posts "Sleek Hub updated",
  and relaunches Hub so queued updates resume.
- On open, a leftover in-flight marker for Hub's own package (or older
  than 15 minutes) is cleared and the queue resumes instead of waiting
  forever.
- Queue + in-flight state now written with `commit()`, not async
  `apply()` that a self-update kill could lose before it flushed.
- Install thread catches `Throwable`, not just `Exception` — an `Error`
  escaping that thread killed the whole process mid-update.
- Session install: streams/session always closed, failed sessions
  abandoned, and only stale (non-active) sessions are abandoned — never
  one with its confirm dialog up.
- Crash log: any future crash saves its stack trace and Hub shows it once
  on next open, so a crash is diagnosable instead of a mystery.
- Updating Hub now says up front that it will restart itself to finish.

# Sleek Hub v0.3.9 — release notes

- **Update All with 3+ apps crash fix** — duplicate/stale install results can no longer advance the queue twice into overlapping installs; next install waits 900ms for the installer to settle; session copy/commit moved off the UI thread; stale own sessions abandoned; user-initiated updates request no extra confirm where Android allows; queue + in-flight app persist across activity/process death and resume on reopen (self-update still last).

# Sleek Hub v0.3.8 — release notes

- **Update all crash/stall fix** — queue building is guarded and snapshot-based, install early-returns (no download / install permission) now advance or clear the queue instead of leaving Hub busy, failed install sessions are abandoned, and the install-result receiver can no longer crash Hub or leave the queue stuck (confirm-intent failures report back and the next update continues). Self-update still runs last.

# Sleek Hub v0.3.7 — release notes

- **Find watch actually finds the watch now** — root cause: the ADB
  library's mDNS helper only reports a wireless-debugging service whose
  IP matches one of the phone's own addresses (it is built for pairing a
  phone with itself), so a watch on another IP on the same Wi-Fi was
  silently dropped. Hub now runs its own discovery: Android NSD for
  `_adb-tls-connect` / `_adb-tls-pairing` (serialized resolves) plus a
  raw mDNS multicast fallback, live status while searching (phone Wi-Fi
  IP shown), and the phone's own service is tagged/ignored instead of
  being mistaken for the watch.
- **Manual IP fallback that works** — paste the whole `IP:port` string
  from the watch's Wireless debugging screen into Watch IP and Hub
  splits it; new **Test connection** button probes the watch before
  pairing so a wrong IP/port or AP isolation says so plainly. Pairing
  port is remembered now too.

# Sleek Hub v0.3.6 — release notes

- **Wear install actually transfers + installs now** — root cause: the
  Wearable Data Layer channel can only reach Sleek Wear if it is already
  on the watch, so a first install could never arrive. Hub now uses the
  Wear Installer method built in: wireless ADB.
- Wear tab → **Find watch on Wi-Fi** (mDNS discovery fills watch IP +
  connect/pairing ports), **Pair with watch** with the 6-digit code from
  the watch's Wireless debugging → Pair new device screen (SPAKE2 + TLS
  pairing, one-time; Hub's ADB host key is generated on-device and kept
  in app-private storage), then **Install Sleek Wear via ADB** streams
  the APK to `cmd package install -S` like `adb install` and reports the
  watch's real Success/Failure result.
- "Install / update on watch" downloads + hash-checks the Wear APK, then
  installs via ADB when paired, otherwise lands on the Wear tab ready to
  pair. Custom APKs picked in the Wear tab also install via ADB once
  paired. Data Layer still handles ping/file transfer and watch→phone.
- Watch setup: Developer options → ADB debugging + Wireless debugging on,
  same Wi-Fi as phone; turn Wireless debugging off when done.
- New permissions only for mDNS discovery: ACCESS_WIFI_STATE +
  CHANGE_WIFI_MULTICAST_STATE. Third-party ADB libs (libadb-android,
  spake2, Conscrypt, Bouncy Castle slim) fetched by setup.sh — see
  THIRD_PARTY.md.

# Sleek Hub v0.3.5 — release notes

- **Wear download fix** — first Wear install could fail with no usable
  result: Data Layer channels only reach the same app already on the
  watch, so a fresh watch never receives the APK. Hub now always saves
  the downloaded Wear APK to Downloads first; if the watch transfer
  doesn't go through, it says so plainly and points to the saved file
  to sideload once (Wear Installer / adb). After that first install,
  Hub updates Sleek Wear directly over the channel. Download failures
  now report as download failures with a retry hint.

# Sleek Hub v0.3.4 — release notes

- **Installed + icon detection** — Apps tab summary counts installed Sleek
  apps, drawer icons shown/hidden, Hub home shortcuts, and names the
  default launcher. Each app row + detail sheet shows its icon state.
- **Hide/show drawer icon (root)** — disables/enables only the app's
  launcher component (`pm disable/enable`), reversible, app keeps working
  and updating; open it from Hub. Hub refuses to hide itself. Result is
  verified by re-checking the component state, never claimed blind.
- **Remove Hub home shortcut** — disables the pinned shortcut Hub created
  (only when you ticked add-icon at install).
- **Honest Android limits** — Hub cannot enumerate or remove home-screen
  icons another launcher placed (only the default launcher can); long-press
  those to remove, hiding the drawer icon makes them go dead. Without root,
  App info can disable a whole app, but that stops it working — Hub says so.
- Unchanged: no icons added unless ticked per install; Auto/Manual updates;
  Hub self-update; Wear companion.

By Cali.
