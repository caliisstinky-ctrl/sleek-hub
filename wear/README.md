# Sleek Wear v0.1.1

Wear OS companion for Sleek Hub (same package `com.sleekhub.app`, same signer —
required for the Wearable Data Layer link).

- **Check for updates** — asks phone Hub, shows per-app phone versions and
  which Sleek apps have updates; **Update all on phone** or per-app update.
- **Update Sleek Wear** — self-update from the Hub catalog (hash-verified),
  or push it from Hub → Wear tab.
- **Send file to phone** / **Install APK on phone** — pick on the watch,
  streamed over a Data Layer channel; phone Hub prompts to install APKs.
- **Received** — files/APKs sent from the phone, installable on the watch.
- Clean Sleek theme, Poppins Regular, round-screen safe layout.

Setup: `./setup.sh` then `./build.sh` (needs JDK 17 + Android SDK 34;
Play Services Wearable jars in `libs/`, Poppins Regular in `assets/fonts/`).
Install on watch via Hub → Wear → Install/update on watch, or sideload.

By Cali.
