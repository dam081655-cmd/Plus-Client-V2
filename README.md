# Plus+ Client

Free, no ads, open source.

- `app/src/main/cpp`: C++ core (modules and their data). No UI code.
- `app/src/main/java`: Kotlin UI only.
- `tests/core_test.cpp`: `g++ -std=c++17 tests/core_test.cpp app/src/main/cpp/core.cpp && ./a.out`

Working now: floating panel, HUD layout, Clock, Battery, Crosshair.
Everything else is UI only until it is hooked into Minecraft.

Build: push to GitHub, then download the APK from the Actions tab.
