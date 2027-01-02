# Sleek Hub — Figma/Dribbble lean (Dec 30, 2026)

Patterns pulled from current Figma Community / Dribbble dark hub & dashboard work (inspiration only, original build):
- Dark glassmorphism, neon/pink-violet accent, soft radial gradients/glow pools — Faulta/Vaulta Figma kit, Growly, Tempo.
- Variables/tokens first, reusable components, floating glass tab bar/dock — Growly, Lucent, FinPay.
- Bento mosaic: mixed-span tiles, hero stat tile + small tiles — UI8 Bento Pro dark, Dribbble bento dashboards.
- Layered card stacks, depth, bold editorial type + compact utility text, asymmetric balance — Dribbble immersive direction.
- Capsule segmented controls, pill CTAs (Get/Update/Open), bottom-sheet detail.
- Avoid: flat SaaS sameness, glass everywhere with no hierarchy, fake 3D hurting readability.

## Revised concepts A–J
A Bento Hero · B Glass Dock · C Aurora Feed · D Spotlight · E Fox Editorial · F Capsule Tabs · G Updates First · H Tile Gallery · I Radial Glow · J ASCII Bento

Sheet: workspace/your_files/sleek-hub-concepts-v2.png
Recommendation: A+G+I mix — bento hero (updates tile), updates-first sections, bottom-sheet app detail, floating glass dock, optional ASCII header toggle (J).
Engine unchanged: manifest catalog, version detection, individual install/update/uninstall, hash/signature check, toasts/notifications, Bugs & Suggestions tab.

## v3 — exact clean theme (Vincent correction, Dec 30 2026)
Vincent: use the exact clean Kitsune-style theme (labeled Sleek in UI). Removed v2 aurora blobs / radial glow clutter.
Tokens exact: bg #000000, surface #120A24, card gradient #1A0B26 -> #0D0618 radius 24, pink #FF6BCE -> violet #A86BFF gradient ONLY for primary/selected, lavender #E8B7FF hairlines, text #F5F0FF, muted #B8ADD1, Poppins Regular by default everywhere (no Medium/SemiBold emphasis weights; size/color carry hierarchy), fox mark header, floating dock radius 28 with selected gradient pill.
Concepts v3: A Clean Home (recommended) · B Updates First · C App Grid · D Capsule Tabs · E What's New · F Detail Sheet · G Minimal List · H Clean Stats · I Spotlight · J Feedback.
Sheet: workspace/your_files/sleek-hub-concepts-v3-kitsune-clean.png
Recommendation: A + F + J (clean home, bottom-sheet detail with Update/Uninstall/Report, feedback tab), dock Home/Apps/Bugs/Settings.
