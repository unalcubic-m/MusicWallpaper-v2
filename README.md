# MusicWallpaper Personal

This Android 10+ live wallpaper is based on [MusicWallpaper v3.3](https://github.com/lviniciuss-maker/MusicWallpaper-v2/tree/725ae7c028bd73ee2ab7da48cfc49151dc3b2a19). It installs separately as `com.lucasvinicius.musicwallpaper2.personal`. Read the [audit and limitations](AUDIT.md) before granting notification access.

## Set up from a phone

1. Open [Releases](https://github.com/unalcubic-m/MusicWallpaper-v2/releases) and choose the newest personal build. A release appears after a qualifying change to `master` passes its checks.
2. Expand **Assets** and tap the file ending in **.apk**. The other assets contain the SHA-256 checksum, signing certificate details and permissions. The source archives are for developers.
3. Check the linked commit and build run. Anyone with permission to change `master` can affect what you install.
4. Use a trusted on-device SHA-256 utility to hash the downloaded APK. Compare all 64 digits with the digest on the release page. Stop if they differ. A checksum from the same source detects corruption but cannot establish that the source is trustworthy.
5. Open the APK in Files. If needed, temporarily allow **Install unknown apps** for that file manager only. Turn it back off after installation. Keep Play Protect enabled.
6. Open **MusicWallpaper Personal**. In **Setup** or **Playback**, turn on **Only selected players** and choose trusted players. An empty selection in this mode blocks all players. The default uses the original ignored-app list.
7. For music detection, use **Setup → Notification access**. Android grants broad notification access. Grant it only to the verified personal build if you accept that risk. Some Android versions restrict sideloaded apps. Check **Settings → Apps → MusicWallpaper Personal → App info** for device-specific options. Respect managed-device restrictions. Revoke access for any old copy you no longer use.
8. Start a player that shares its cover with Android, check the live preview and tap **Set wallpaper**. Use the system picker for home and lock screens where supported. Screens and wallpaper support vary by manufacturer.

## Keep one signing key for updates

Set this up once. A new identity cannot recover an old one-time signing key.

1. In the private setup page, tap **Set up your signing key**. The source for this phone tool is in [tools/signing](tools/signing). It uses the browser’s Web Crypto API. Use a trusted copy over HTTPS. The setup page has no external scripts or network requests.
2. Choose a unique backup password. Download the encrypted JSON and keep a second copy somewhere safe. Save the password separately. Use **Restore** with that file if you lose the GitHub secret or close the page before saving it. A new key produces a different identity.
3. Tap **Copy secret value** and open [GitHub Actions secrets](https://github.com/unalcubic-m/MusicWallpaper-v2/settings/secrets/actions). Choose **New repository secret**. Enter `MW_SIGNING_KEY` under **Name**. Paste the value into **Secret** and tap **Add secret**. Only the repository owner or an administrator can manage these secrets. Clear your phone clipboard and keyboard history.
4. Keep the public certificate SHA-256 fingerprint for comparison with each release. This fork pins the owner’s certificate in the signing job. If setting up another fork, change the public fingerprint and repository checks in both workflows to match that fork. Keep the private value, backup and password out of Git, issues, logs and chat. GitHub cannot display a saved secret again.
5. If you have an older one-time build installed, export settings, back up local media separately, uninstall that build once, and install the new APK. With the same signer, package ID and a compatible version code, opening a later APK offers an in-place update.

Repository secrets are accessible to eligible workflows in the repository. Review changes to workflows and restrict who can push or merge, especially on a public fork. Losing the backup and secret means future builds need a new key. A stolen signing key can authorize malicious updates.

## Automatic releases and manual builds

- [Release Android APK](https://github.com/unalcubic-m/MusicWallpaper-v2/actions/workflows/automatic-release.yml) runs on pushes and merges to this fork’s `master` that change production sources, resources, the release configuration, Gradle build inputs or the packaging script. A change limited to documentation, workflows or tests does not publish. GitHub can combine rapid pushes by replacing a pending run with the newest one while a release is running.
- The shared build runs unit tests, release lint, strict dependency verification and manifest checks. A separate runner signs the checked input with the saved identity and verifies the APK. A third runner publishes four public files under **Assets**. A missing, invalid or unexpected identity fails the workflow. It creates a `personal-<short commit>` tag targeting the exact source commit. Published releases remain downloadable beyond the temporary Actions artifact window. Re-running the same commit preserves the original release.
- For a build without a GitHub Release, sign in and open [Build personal APK](https://github.com/unalcubic-m/MusicWallpaper-v2/actions/workflows/personal-apk.yml). Choose **Run workflow → master**. Use the browser’s desktop-site option if necessary. Download the **MusicWallpaper-personal** ZIP from **Artifacts** within seven days, extract it in Files and compare the extracted APK’s SHA-256 with the run summary. Skip the internal unsigned build artifact. Signed-in users may also be able to access these temporary artifacts.
- The manual and automatic workflows share one signing identity and derive the version code from the source commit time. Publishing on GitHub does not enable update checks or automatic installation on your phone.

## Controls and privacy

- **Setup** can be skipped and reopened from the editor. Choose **Lock screen** or **Home screen** to preview, then use the expand button for a larger view. Back closes a tool. Edits save as you go. The sample sleeve is only a demonstration.
- **Screens** controls standby photos, videos and paused playback. Choose **Custom** to keep music artwork off your Home screen. To enable **Diffusion**, turn off original artwork first.
- **System → Reduce motion** stops decorative motion including Drift, Fluid, parallax and zoom. System animation settings are respected as well. This setting leaves selected videos playable.
- **Artwork → Show original artwork** keeps the whole cover sharp. **Behind the cover** offers **Drift** (moving blur, the default), **Blur** (fixed blur) and **Black**. The background uses the current image locally. Turn original artwork off to restore the earlier effects and presets.
- **Artwork → Still artwork resolution → Max** is the default. It keeps the sharp foreground still while Drift animates the background. The app picks the largest embedded image by pixel count and checks accessible Android MediaStore album art for a larger copy. The player image readout reports the embedded source dimensions. Android or the player may share a thumbnail even when the player itself shows a sharper original.
- **Max** can use up to 4096 pixels on the long edge within memory and GPU limits. The device limit can be 3000, 2048 or 1440 pixels on smaller heaps. The decoder keeps smaller images at their native size. Stretching a small cover across a phone screen cannot recover detail. Setting your phone to its highest available display resolution helps when the source is sharp enough.
- If you enable **Auto** or **Online**, Max requests high-resolution still art from Apple and keeps the larger image when sources arrive out of order. This may use more data. To allow Apple’s animated video covers, choose a fixed still-image limit of 1024, 1440 or 2048 pixels. The editor preview stays local and can differ from the final wallpaper.
- **Playback → Artwork Search Mode** starts at **Offline**. The app uses embedded media-session art or accessible Android MediaStore album art. A missing cover is possible. The live settings preview uses embedded art from a playing session and stays local.
- The wallpaper and preview skip Spotify’s temporary gray record icon when choosing a cover. If a track still has no artwork after four seconds, the wallpaper can return to standby. A cover that arrives later replaces standby.
- While music plays, the wallpaper prepares artwork on track changes even with the screen off. **Auto** and **Online** can use mobile data for this. Android Battery Saver pauses background updates. The wallpaper checks the current song again when it becomes visible or Battery Saver turns off. Video playback waits until the wallpaper is visible.
- **Auto** and **Online** ask for permission to send track searches to Apple. Auto displays the local cover first. Online prioritizes catalog art. Choosing Offline stops new app artwork requests. Clear previously cached files under **System → Clear Artwork Cache**. The Wi-Fi option only covers animations.
- If song search misses a release, MusicWallpaper can look up the artist and check their albums in the local Apple catalog. This takes up to two additional requests. Ambiguous matches are skipped.
- **System → Export** saves preferences and the ignored-package list to the chosen provider. Keep this file private. Import resets network consent to Offline and leaves the local allowlist alone. It does not restore photo or video files.
- The original app uses a separate package. Uninstalling a personal build removes its private media and app data.

## Build

Use Temurin JDK 25, Android SDK platform `android-37.0` and Build Tools 37.0.0 with `ANDROID_HOME` set on Linux. The pinned Gradle wrapper verifies the Gradle ZIP. Gradle verifies dependency checksums against `gradle/verification-metadata.xml`. Review changes to this file independently when updating dependencies.

```sh
./gradlew --no-daemon --no-configuration-cache --dependency-verification strict :app:test :app:lintRelease :app:assembleRelease
tools/package-personal.sh
```

The script uses Bash, Python 3 and GNU coreutils to prepare an aligned, unsigned APK and inspection files in `dist/`. GitHub’s isolated signing job creates the installable APK. Run `:app:connectedDebugAndroidTest` with a compatible test device for the instrumentation suite.

The upstream app and rendering code are credited to Lucas Vinícius and the MusicWallpaper contributors. See the [upstream document at the audited commit](https://github.com/lviniciuss-maker/MusicWallpaper-v2/blob/725ae7c028bd73ee2ab7da48cfc49151dc3b2a19/README.md) for its history. [Sonora](https://github.com/leo-snczki/sonora/tree/8a65ababd6bf5ebe8bda416cdb2fa82292f6d2da) informed the local preview and player controls. No Sonora source or assets were imported.
