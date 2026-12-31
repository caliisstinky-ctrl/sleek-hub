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
