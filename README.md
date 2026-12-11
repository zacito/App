# Launcher

Personal shortcut menu for Android. Home-screen icon opens a grid of
shortcuts: site tiles open in the browser, app tiles launch the app.

- Add site (name + address) / Add app (pick from installed apps)
- Long-press a tile to edit, move, or delete it
- Shortcuts are stored on the phone; first run seeds a starter set

Lives in the zacito/App repo (the app template, reused at Zac's
direction 2026-12-11) so it inherits that repo's build workflow
and signing secrets. Built by GitHub Actions on push to main;
the APK is the `hello-world-apk` artifact.
