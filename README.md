# MusicWallpaper Personal

This Android 10+ live wallpaper is based on [MusicWallpaper v3.3](https://github.com/lviniciuss-maker/MusicWallpaper-v2/tree/725ae7c028bd73ee2ab7da48cfc49151dc3b2a19). It installs separately as `com.lucasvinicius.musicwallpaper2.personal`. Read the [audit and limitations](AUDIT.md) before granting notification access.

## Set up from a phone

1. Open [Releases](https://github.com/unalcubic-m/MusicWallpaper-v2/releases) and choose the newest personal build. The first release appears after the next qualifying change to `master` passes its checks. Until then you can use the manual build below.
2. Expand **Assets** and tap the file ending in **.apk**. The other assets contain the SHA-256 checksum, signing certificate details and permissions. The source archives are for developers.
3. Check the linked commit and build run. Anyone with permission to change `master` can affect what you install.
4. Use a trusted on-device SHA-256 utility to hash the downloaded APK. Compare all 64 digits with the digest on the release page. Stop if they differ. A checksum from the same source detects corruption but cannot establish that the source is trustworthy.
5. Open the APK in Files. If needed, temporarily allow **Install unknown apps** for that file manager only. Turn it back off after installation. Keep Play Protect enabled.
6. Open **MusicWallpaper Personal**. Under **Behavior**, turn on **Only selected players** and choose trusted players. An empty selection in this mode blocks all players. The default uses the original ignored-app list.
7. For music detection, use **System → Configure Permission**. Android grants broad notification access. Grant it only to the verified personal build if you accept that risk. Some Android versions restrict sideloaded apps. Check **Settings → Apps → MusicWallpaper Personal → App info** for device-specific options. Respect managed-device restrictions. Revoke access for any old copy you no longer use.
8. Start a player that shares its cover with Android, check the live preview and tap **Set Live Wallpaper**. Use the system picker for home and lock screens where supported. Screens and wallpaper support vary by manufacturer.

## Automatic releases and manual builds

- [Release Android APK](https://github.com/unalcubic-m/MusicWallpaper-v2/actions/workflows/automatic-release.yml) runs on pushes and merges to this fork’s `master` that change production sources, resources, the release configuration, Gradle build inputs or the packaging script. A change limited to documentation, workflows or tests does not publish. GitHub can combine rapid pushes by replacing a pending run with the newest one while a release is running.
- The shared build runs unit tests, release lint, strict dependency verification and APK signing and manifest checks with read-only repository access. A separate runner with write access checks the artifact and publishes four public files under **Assets**. It creates a `personal-<short commit>` tag targeting the exact source commit. Published releases remain downloadable beyond the temporary Actions artifact window. Re-running the same commit preserves the original release.
- For a build without a GitHub Release, sign in and open [Build personal APK](https://github.com/unalcubic-m/MusicWallpaper-v2/actions/workflows/personal-apk.yml). Choose **Run workflow → master**. Use the browser’s desktop-site option if necessary. Download the **MusicWallpaper-personal** ZIP from **Artifacts** within seven days, extract it in Files and compare the extracted APK’s SHA-256 with the run summary. Signed-in users may also be able to access these temporary artifacts.
- Each build is signed with a fresh key. Export your settings before uninstalling a previous personal build. Publishing on GitHub does not enable update checks or automatic installation on your phone.

## Controls and privacy

- **Appearance → Show original artwork** starts on. It fits the whole frame on black without the wallpaper effects. Turn it off to restore the presets, diffusion, zoom and other appearance controls. Android may apply its own lock-screen dimming.
- **Behavior → Artwork Search Mode** starts at **Offline**. The app uses embedded media-session art or accessible Android MediaStore album art. A missing cover is possible. The live settings preview uses embedded art from a playing session and stays local.
- **Auto** and **Online** ask for permission to send track searches to Apple. Auto displays the local cover first. Online prioritizes catalog art. Choosing Offline stops new app artwork requests. Clear previously cached files under **System → Clear Artwork Cache**. The Wi-Fi option only covers animations.
- **System → Export** saves preferences and the ignored-package list to the chosen provider. Keep this file private. Import resets network consent to Offline and leaves the local allowlist alone. It does not restore photo or video files.
- Each build has a new one-time signing key. Export settings before uninstalling a previous personal build. Uninstall removes private media and app data. The original app uses a separate package.

## Build

Use Temurin JDK 25, Android SDK platform `android-37.0` and Build Tools 37.0.0 with `ANDROID_HOME` set on Linux. The pinned Gradle wrapper verifies the Gradle ZIP. Gradle verifies dependency checksums against `gradle/verification-metadata.xml`. Review changes to this file independently when updating dependencies.

```sh
./gradlew --no-daemon --no-configuration-cache --dependency-verification strict :app:test :app:lintRelease :app:assembleRelease
tools/package-personal.sh
```

The script needs Bash, OpenSSL, Python 3 and GNU coreutils. It writes to `dist/`. Run `:app:connectedDebugAndroidTest` with a compatible test device for the instrumentation suite.

The upstream app and rendering code are credited to Lucas Vinícius and the MusicWallpaper contributors. See the [upstream document at the audited commit](https://github.com/lviniciuss-maker/MusicWallpaper-v2/blob/725ae7c028bd73ee2ab7da48cfc49151dc3b2a19/README.md) for its history. [Sonora](https://github.com/leo-snczki/sonora/tree/8a65ababd6bf5ebe8bda416cdb2fa82292f6d2da) informed the local preview and player controls. No Sonora source or assets were imported.
