# Third-party components

Aurora Store TV retains the copyright, license and REUSE records of Aurora OSS
Aurora Store. LICENSES contains the GPL and Apache license texts; additional
notices distributed inside dependencies remain applicable.

The release also supplies **gplayapi-4.0.0-source.zip** beside the app source and
APK. It is the unmodified upstream source at tag `4.0.0`, commit
`86fc1c001465e93a78b244a29cb98f4d3e0f1846`, from
https://gitlab.com/AuroraOSS/gplayapi, licensed GPL-3.0-or-later. Its original
build scripts, license, author notices and interfaces are retained in the archive.
The app's Gradle version catalog pins `com.auroraoss:gplayapi:4.0.0`.

Other direct components include AndroidX/Compose, Kotlin/coroutines/serialization,
Dagger/Hilt, Room, WorkManager, Coil, OkHttp, libsu, Shizuku APIs and
ProcessPhoenix. Their exact coordinates and versions are in app/build.gradle.kts
and gradle/libs.versions.toml. These projects retain their own licenses and
copyrights; this fork does not claim authorship of them. Release dependency
metadata and available embedded notices are supplied with the release.

The built-in ADB TCP client introduces no additional third-party dependency.
Source screenshots use their own notice in LICENSES; no rights to third-party
catalog artwork, app names or trademarks are implied by the project license.
