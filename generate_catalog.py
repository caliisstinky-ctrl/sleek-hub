#!/usr/bin/env python3
"""Generate Sleek Hub catalog.json from APK files.
Usage: HUB_BASE=https://example.com/hub generate_catalog.py <apk...> > catalog.json
Reads package/version/code via aapt2, sha256 + size from file."""
import hashlib, json, os, re, subprocess, sys
BASE = os.environ.get("HUB_BASE", "https://example.com/hub").rstrip("/")
AAPT2 = os.path.expanduser("~/workspace/android-sdk/build-tools/34.0.0/aapt2")
META = {
 "com.sleekmail.app": ("Sleek Mail", "Clean Gmail-style mail, Bad Apple ASCII banners"),
 "com.sleekkeyboard.app": ("SleekBoard", "Mechanical 3D keyboard, RGB, switch sounds"),
 "com.sleekinstallerreborn.app": ("Sleek Installer", "APK/split installer + ROM-zip updates"),
 "com.sleekmagisk.app": ("SleekGisk", "Magisk companion + migration handoff"),
 "com.sleeklauncher.minimal": ("Sleek Launcher", "Minimal launcher, A-Z grid"),
 "com.sleekimages.app": ("Sleek Images", "Invite-only image host companion"),
 "com.sleekhub.app": ("Sleek Hub", "Install + update all Sleek apps"),
}
CHANGELOG = {'com.sleekmail.app': 'v0.5.17: fix Inbox IMAP UID SEARCH error (missing CHARSET keyword) — inbox loads again; charset-less fallback', 'com.sleekkeyboard.app': 'v0.19.1: RGB smooth fade toggle (on by default) — colors/glow melt instead of popping; 12 original one-tap theme presets (theme+caps+RGB+sound) in Mechanical Studio', 'com.sleekinstallerreborn.app': 'v3.5.5: queue auto-remove fix, centered install popup, ROM-zip update, permission hardening, icon fix', 'com.sleekmagisk.app': 'v0.5.4: Superuser list redo (allowed/denied chips + filter, policy rows with icons, recent su calls) + roast toast when an already-allowed app calls su again', 'com.sleeklauncher.minimal': 'v8.0.0: Full UI redo: Kitsune Sleek dark glass (pink-violet gradient cards, lavender hairlines, AMOLED black), Poppins Regular everywhere; floating glass dock (home/apps/search/settings), glance card (battery + app count), glass search pill — all toggleable in Settings > Look; gradient selected pills/tabs, glass dialogs/widgets/tiles, radius-24 cards; installs over v7.3.2, settings/favorites kept, no INTERNET', 'com.sleekimages.app': 'v0.1.3: allowBackup off, adaptive/themed icon fix', 'com.sleekhub.app': 'v0.3.7: Find watch fixed — own NSD + raw mDNS discovery (library helper only matched the phone itself, watch was dropped); manual IP:port paste-split + Test connection probe'}
apps = []
for path in sys.argv[1:]:
    out = subprocess.check_output([AAPT2, "dump", "badging", path], text=True)
    m = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", out)
    pkg, code, ver = m.group(1), int(m.group(2)), m.group(3)
    name, desc = META.get(pkg, (pkg, ""))
    data = open(path, "rb").read()
    fn = os.path.basename(path)
    apps.append({"name": name, "pkg": pkg, "version": ver, "code": code, "desc": desc,
                 "changelog": CHANGELOG.get(pkg, ""), "apkUrl": f"{BASE}/apks/{fn}",
                 "sha256": hashlib.sha256(data).hexdigest(),
                 "size": f"{len(data)/1024:.0f} KB"})
order = list(META)
apps.sort(key=lambda a: order.index(a["pkg"]) if a["pkg"] in order else 99)
print(json.dumps({"apps": apps}, indent=1))
