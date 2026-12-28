# ShareBite Offline Branch and Android APK Upload

Keep the original application on `master`. Put the offline demo on `offline-demo` without merging it into `master`. Add only a navigation notice to the master README. Repository administrator access is not required for this layout, but writing to the branches and creating releases requires the corresponding repository permissions.

## Files

| File | Purpose |
|---|---|
| `ShareBite-GitHub-Upload.zip` | Clean source, README and tests; extract into the repository |
| `ShareBite-Offline-Demo-v1.0.0.apk` | Installable offline Android demo; upload as a Releases asset |

The APK and source ZIP have different purposes. Do not put the APK or the upload ZIP into the source commit.

## Source upload using Codespaces

1. Open `NicoleChia0789/ShareBite`, select **Code > Codespaces**, and open/create a Codespace.
2. Open a terminal and inspect existing work:

```sh
cd "$(git rev-parse --show-toplevel)"
git branch --show-current
git status
```

Save uncommitted changes you want to keep before switching branches or overwriting files.

If the offline branch does not exist yet:

```sh
git switch master
git pull --ff-only
git switch -c offline-demo
```

If `offline-demo` already exists, use this instead:

```sh
git switch offline-demo
```

Confirm that the branch is correct:

```sh
git branch --show-current
```

It must print `offline-demo` before extracting the upload package.

3. Upload `ShareBite-GitHub-Upload.zip` into the repository root, beside `settings.gradle.kts`, then extract:

```sh
python3 -m zipfile -e ShareBite-GitHub-Upload.zip .
rm -- ShareBite-GitHub-Upload.zip
chmod +x gradlew
```

4. Remove tracked machine-generated files and old planning notes from this repository. These exact paths were present in the original tree:

```sh
git rm -r --ignore-unmatch -- .idea .kotlin
git rm --ignore-unmatch -- task_plan.md progress.md findings.md
```

There was also a stray root filename beginning with `creen`. Inspect it in Explorer and delete that stray file if still present. Keep application files, the Gradle wrapper JAR, original images and `supabase/functions/`.

5. Stage and review the source:

```sh
git add -- .gitignore README.md UPLOAD-STEPS.md build-demo.bat app gradle gradlew gradlew.bat build.gradle.kts settings.gradle.kts gradle.properties supabase docs
git diff --cached --stat
git diff --cached --check
git status
```

Do not stage a personal SDK path, APK, build directory, signing key or private configuration. Then:

```sh
git commit -m "Add persistent offline demo with role workflows and Android tests"
git push -u origin offline-demo
```

Do not create a pull request to merge the offline application into `master`. Keep both versions separate. You need write access to this repository; otherwise its maintainer must upload the prepared files.

Codespaces can edit and upload the source. Building there additionally requires JDK 25 and an Android SDK platform/build-tools installation. The supplied APK is already built and tested; rebuilding is not required for this upload.

## Add navigation to the master README

On GitHub, select `master` using the branch selector. If README.md exists, edit it and prepend the following notice while preserving its existing content. If it does not exist, use **Add file > Create new file**, name it `README.md`, and paste the notice:

```markdown
> ## Try the Offline Android Demo
>
> The standalone offline demo is available on the
> [offline-demo branch](https://github.com/NicoleChia0789/ShareBite/tree/offline-demo).
>
> Download the installable APK from
> [Releases](https://github.com/NicoleChia0789/ShareBite/releases).
>
> This master branch preserves the original Supabase-based implementation.
> The original Supabase backend is currently unavailable.

---
```

Commit this README-only change to `master` with the message:

```text
Add navigation to the offline Android demo
```

The default branch remains `master`, so visitors see this navigation notice when opening the repository. Only README.md should change on master; do not upload the offline application files there. If branch rules require a pull request, that documentation-only change must follow those rules; it is separate from merging the offline application.

## Build locally in Android Studio

Open the source project, let Gradle sync, and select **demoDebug** in Build Variants. Use the project's JDK/SDK settings described in README. The connected variant still needs a working Supabase backend and is not the demo download.

To build in a Windows terminal:

```bat
build-demo.bat
```

The APK is created at `app/build/outputs/apk/demo/debug/app-demo-debug.apk`. Rename a copy to `ShareBite-Offline-Demo-v1.0.0.apk` for the release asset.

## GitHub Releases

After pushing the source, open **Releases > Draft a new release**:

| Field | Value |
|---|---|
| Tag | `v1.0.0-demo` |
| Target | `offline-demo` with the offline demo source |
| Title | `ShareBite v1.0.0 - Offline Android Demo` |
| Description | Copy `docs/RELEASE-NOTES.md` |
| Asset | `ShareBite-Offline-Demo-v1.0.0.apk` |

Mark this as a **pre-release**, because it is a local academic demo. Attach the APK before publishing. Use a new version/tag if this tag already exists; do not move an existing published tag.

README links to the releases list, so it works with a pre-release. GitHub's Source code ZIP is not an installable Android application.

## Phone installation

Download the APK under Assets, open it on an Android phone and allow installation from that browser/file manager when prompted. Open **ShareBite Demo**. The demo package is `com.sharebite.app.demo`, separate from the original `com.sharebite.app`.

All three sample accounts use `DemoPass123!`. The account buttons on the login screen fill the corresponding credentials.

This APK uses the Android debug signing certificate. Future APKs for the same package must use the same certificate for an in-place update. Preserve your own development keystore privately; never upload it to GitHub. A build made with a different key may require uninstalling the demo first, which removes its local data. For a production release, configure a maintained release signing key instead.

## Scope

This package does not restart Supabase, send real food requests, synchronise devices, contact charities, call AI services or provide live map routing. It is explicitly the offline demo requested for project review.
