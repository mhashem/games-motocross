# Releases

One version number for the whole game: browser, Android and Mac go out together, because they share the levels and the rules.

1. Make a branch from `main` named `release/` and the number, such as `release/1.1`.
2. GitHub Actions tests it. When the browser tests are green, the files in `web/` go to the `release/netlify` branch by themselves, and Netlify puts them online.
3. The new Android, Mac and browser files go to the `builds` branch and to GitHub Packages.
4. When every test of both workflows is green, a GitHub Release `v1.1` appears with the APK, both Mac apps and the browser zip attached, and links to the packages.

A published GitHub Release never changes: this repository has immutable releases, so its files stay as they are, and its name can never be used again, not even after deleting it. Never delete one (v1.5 was lost that way). A later fix pushed to the same release branch still reaches Netlify and the packages; for a new GitHub Release make a branch such as `release/1.1.1`.

- `release/netlify` is written only by GitHub Actions. It holds the browser game alone, with `index.html` at the top. In Netlify, choose this branch, leave the build command empty, and leave the publish directory empty.
- An older release never replaces a newer one: a push to `release/1.0` is not sent while `release/1.1` exists.
- Nothing is sent when the browser files did not change, so no Netlify credit is spent on it.
- `release/1.0` was made before this, so it does not publish.

## Packages

`mud-beast-android`, `mud-beast-mac-apple`, `mud-beast-mac-intel` and `mud-beast-web`, on GitHub Packages (ghcr.io). Each keeps only its newest build, from `main` or a release branch; the files of a release stay on its release page. To fetch one: `oras pull ghcr.io/mhashem/mud-beast-android:latest`. On a phone, take the APK from the release page instead: a browser cannot open a package directly.

The version in the apps comes from the branch: `release/1.2.3` gives 1.2.3, and 10203 as Android's own number, which must grow for an update to install.

GitHub does not always have a free Mac with an M chip, and then cancels that job. The other apps still go to the packages, but the GitHub Release waits: choose "Re-run failed jobs" on the run page, and it is published with all apps.
