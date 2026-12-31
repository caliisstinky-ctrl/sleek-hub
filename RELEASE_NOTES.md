# Sleek Hub v0.3.3 — release notes

- **Wear OS installer crash fix** — tapping Install/update on watch (or
  Install APK on watch) could crash Hub. Root causes hardened:
  Play Services' required `GoogleApiActivity` was not declared (crash on
  the GMS error path), and every Wear link/channel/message/file-picker
  call was unguarded, so any Play Services, channel, or transfer failure
  took the app down. All paths now report a plain error toast/notification
  and Hub stays open.
- Null display-name guard for picked files; streams/channels always closed.
- Phone-side Wear service message/channel handlers guarded the same way.
- Unchanged: no home-screen icons unless ticked per install; Auto/Manual
  updates; Hub self-update; Wear companion v0.1.0.

By Cali.
