# Releases

One version number for the whole game: browser, Android and Mac go out together, because they share the levels and the rules.

1. Make a branch from `main` named `release/` and the number, such as `release/1.1`.
2. GitHub Actions tests it. When the browser tests are green, the files in `web/` go to the `release/netlify` branch by themselves, and Netlify puts them online.
3. The new Android, Mac and browser files go to the `builds` branch.

A later fix pushed to the same release branch goes out the same way.

- `release/netlify` is written only by GitHub Actions. It holds the browser game alone, with `index.html` at the top. In Netlify, choose this branch, leave the build command empty, and leave the publish directory empty.
- An older release never replaces a newer one: a push to `release/1.0` is not sent while `release/1.1` exists.
- Nothing is sent when the browser files did not change, so no Netlify credit is spent on it.
- `release/1.0` was made before this, so it does not publish.
