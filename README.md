# Plus+ Client

Free, no ads, open source.

- `rust/`: Rust core (modules and their data) and the JNI bridge. Test: `cd rust && cargo test`
- `app/src/main/java`: Kotlin UI only.

- `mod/`: Rust mod for LeviLauncher (FPS, Zoom, Fullbright in Minecraft 1.26.71).

Working now: floating panel, HUD layout, Clock, Battery, Crosshair.
Everything else is UI only until it is hooked into Minecraft.

Build: push to GitHub, then download the APK from the Actions tab.
