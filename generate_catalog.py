#!/usr/bin/env python3
"""Generate Sleek Hub catalog.json from APK files.
Usage: HUB_BASE=https://example.com/hub generate_catalog.py <apk...> > catalog.json
Reads package/version/code via aapt2, sha256 + size from file."""
import hashlib, json, os, re, subprocess, sys
BASE = os.environ.get("HUB_BASE", "https://example.com/hub").rstrip("/")
AAPT2 = os.path.expanduser("~/workspace/android-sdk/build-tools/34.0.0/aapt2")
META = {
 "com.sleekmail.app": ("Sleek Mail", "Clean Gmail-style mail, Bad Apple ASCII banners"),
 "com.sleekkeyboard.app": ("SleekBoard", "Gboard-clean keyboard, Sleek violet"),
 "com.sleekinstallerreborn.app": ("Sleek Installer", "APK/split installer + ROM-zip updates"),
 "com.sleekmagisk.app": ("SleekGisk", "Magisk companion + migration handoff"),
 "com.sleeklauncher.minimal": ("Sleek Launcher", "Minimal launcher, A-Z grid"),
 "com.sleekimages.app": ("Sleek Images", "Invite-only image host companion"),
 "com.sleekhub.app": ("Sleek Hub", "Install + update all Sleek apps"),
}
apps = []
for path in sys.argv[1:]:
    out = subprocess.check_output([AAPT2, "dump", "badging", path], text=True)
    m = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", out)
    pkg, code, ver = m.group(1), int(m.group(2)), m.group(3)
    name, desc = META.get(pkg, (pkg, ""))
    data = open(path, "rb").read()
    fn = os.path.basename(path)
    apps.append({"name": name, "pkg": pkg, "version": ver, "code": code, "desc": desc,
                 "changelog": "", "apkUrl": f"{BASE}/apks/{fn}",
                 "sha256": hashlib.sha256(data).hexdigest(),
                 "size": f"{len(data)/1024:.0f} KB"})
order = list(META)
apps.sort(key=lambda a: order.index(a["pkg"]) if a["pkg"] in order else 99)
print(json.dumps({"apps": apps}, indent=1))
