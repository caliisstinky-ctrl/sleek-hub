# Third-party components (fetched by setup.sh, not in repo snapshot)

Used only for the wireless-ADB watch install route (Wear Installer method):

- **libadb-android 3.1.1** — ADB pairing/TLS/streams client.
  https://github.com/MuntashirAkon/libadb-android — dual GPL-3.0-or-later /
  Apache-2.0; used under Apache-2.0.
- **spake2-android 2.2.1** — SPAKE2 pairing crypto (native libspake2.so).
  https://github.com/MuntashirAkon/spake2-java — LGPL-3.0.
- **Conscrypt Android 2.5.3** — TLS 1.3 stack for pairing.
  https://github.com/google/conscrypt — Apache-2.0.
- **Bouncy Castle bcprov 1.81 (slim)** — only the classes libadb-android
  references (HKDF, AES-GCM, Base64), extracted by setup.sh.
  https://www.bouncycastle.org — MIT-style Bouncy Castle licence.
- Play Services Wearable jars (existing) — Google Play services terms.

By Cali.
