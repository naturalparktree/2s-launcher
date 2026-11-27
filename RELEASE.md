# Releasing 2s launcher

## Decisions

- License: GPL-3.0 (`LICENSE`). Copyright: naturalparktree.
- App ID: `io.github.naturalparktree.twos`. Never change it after the first release. The Kotlin package stays `com.tt990.launcher` (that's fine, it's internal).
- Debug builds install as `io.github.naturalparktree.twos.debug`, next to the release build.
- Default keys: 1 Contacts, 2 WhatsApp, 3 Music, 4 Torch, 5 Camera, 6 Maps, 7 Clock, 8 Calendar, 9 Settings. Shortcut keys: Phone, WhatsApp, Camera.
- Version scheme: `versionName` is `MAJOR.MINOR.PATCH`, `versionCode` goes up by 1 every release. Both are in `app/build.gradle.kts`.
- First release: 1.0.0 (versionCode 1).

## Where to publish

| Channel | Who signs | Notes |
|---|---|---|
| GitHub Releases | Us (release key) | Attach the signed APK to a tag. Users can follow updates with Obtainium. |
| IzzyOnDroid | Us (takes the APK from GitHub Releases) | Shows in the F-Droid app. Same key as GitHub. |
| Main F-Droid | F-Droid, from source | F-Droid's own key unless builds are reproducible. Review takes weeks to months. |

Order: GitHub Releases, then IzzyOnDroid, then main F-Droid later.

## One-time: signing key

Create it **outside the project folder**, choose your own password, and back up the file and password somewhere safe (password manager plus a copy of the file). If it's lost, no update can ever be installed over the released app.

```
"C:\Program Files\Android\Android Studio\jbr\bin\keytool" -genkeypair -v -keystore C:\path\outside\repo\2s-release.jks -alias twos -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=naturalparktree"
```

Then create `keystore.properties` in the project root (gitignored, never commit it):

```
storeFile=C:/path/outside/repo/2s-release.jks
storePassword=your-password
keyAlias=twos
keyPassword=your-password
```

Without this file `assembleRelease` still builds, but unsigned.

## Each release

1. Raise `versionCode` by 1 and set `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (a few lines, under 500 characters).
3. Build: `gradlew assembleRelease`. Output: `app/build/outputs/apk/release/app-release.apk`.
4. Test it on the phone.
5. Rename it to `2s-launcher-<version>.apk`, then commit, tag `v<version>`, push, and create a GitHub release with the APK attached.

## Switching the TT990 to the release build (once)

The release has a new app ID, so it installs next to the old `com.tt990.launcher` build. Nothing needs uninstalling first.

1. In the old build: Settings > Backup > Save.
2. Install the release APK.
3. Settings > Apps > Default apps > Home app > 2s launcher (the new one).
4. In the new build: Settings > Backup > Restore, pick `2s-launcher-backup.json`.
5. Run the adb grants from the README (they use the new app ID).
6. Allow SMS, Contacts and Phone when asked.
7. Uninstall the old build: `adb uninstall com.tt990.launcher`.

## Repository checklist

- [x] `LICENSE` (GPL-3.0)
- [x] `.gitignore` covers `build/`, `local.properties`, `keystore.properties`, `*.jks`
- [x] README for users
- [x] `fastlane/metadata/android/en-US/` text and changelog
- [x] Screenshots in `fastlane/metadata/android/en-US/images/phoneScreenshots/`
- [ ] Create the repo `naturalparktree/2s-launcher` (the README links to that name)
- [ ] Set git's name and email to the project before the first commit:
      `git config user.name "naturalparktree"` and the organization's no-reply email
- [ ] First commit, tag `v1.0.0`, GitHub release with the APK

## IzzyOnDroid

After the GitHub release is up, open a request at the IzzyOnDroid repo (gitlab.com/IzzyOnDroid/repo, "Inclusion request" issue) with the GitHub link. Requirements already met: open-source licence, APK on GitHub Releases, no proprietary libraries, no tracking, no dependency-info blob in the APK.

## Main F-Droid (later)

Open a request or merge request in the fdroiddata repo with a build recipe. Optionally set up reproducible builds so F-Droid ships our signed APK.
