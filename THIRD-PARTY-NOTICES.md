# Third-party notices

MazeFlux is licensed under the GPL-3.0-or-later (`LICENSE`). Its
packages bring the following parts by others, each under its own
license. The exact versions are in `gradle.properties`, the Gradle build
files and, for the desktop packages, in the `.cdx.json` file (CycloneDX)
beside each package of a release.

| Part | In | License |
|------|----|---------|
| libGDX (`gdx`, `gdx-backend-android`, `gdx-backend-lwjgl3`, `gdx-freetype`, `gdx-platform`, `gdx-jnigen-loader`) | all packages | Apache License 2.0 |
| FreeType (native library inside `gdx-freetype-platform`) | all packages | FreeType License (FTL) |
| LWJGL 3 (`lwjgl`, `lwjgl-glfw`, `lwjgl-jemalloc`, `lwjgl-openal`, `lwjgl-opengl`, `lwjgl-stb`) | desktop | BSD 3-Clause |
| GLFW (inside `lwjgl-glfw`) | desktop | zlib/libpng License |
| OpenAL Soft (inside `lwjgl-openal`) | desktop | LGPL-2.0-or-later |
| jemalloc (inside `lwjgl-jemalloc`) | desktop | BSD 2-Clause |
| stb (inside `lwjgl-stb`) | desktop | MIT or public domain |
| JLayer (`jlayer`, libGDX build) | desktop | LGPL-2.1 |
| AndroidX (`core`, `annotation`, `lifecycle`, `arch-core`, `collection`, `concurrent-futures`, `interpolator`, `profileinstaller`, `startup-runtime`, `tracing`, `versionedparcelable`), Kotlin standard library and coroutines, Guava `listenablefuture`, JetBrains `annotations` (pulled in by libGDX's Android backend) | Android | Apache License 2.0 |
| JOrbis (`jorbis`) | desktop | LGPL-2.0-or-later |
| OpenJDK runtime (made with `jlink`) | desktop installers and portable packages | GPL-2.0 with Classpath Exception; its notices are in `runtime/legal` (Windows), `lib/runtime/legal` (Linux), `Contents/runtime/Contents/Home/legal` (macOS) |
| Lato Regular font | all packages | SIL Open Font License 1.1, see `assets/fonts/OFL.txt` and `ASSET_LICENSES.md` |

The LGPL libraries are used unmodified as separate `.jar` files or
shared libraries and can be replaced: in the jar package (`lib/`) and
the portable packages (`app/` on Windows, `lib/app/` on Linux) they
are plain files.

The full license texts of the libraries are in their `.jar` files
(`META-INF`) and at their projects: libgdx.com, lwjgl.org, glfw.org,
openal-soft.org, freetype.org, jemalloc.net, github.com/nothings/stb,
jcraft.com/jorbis, openjdk.org.
