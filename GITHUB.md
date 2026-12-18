# Publish ICEBOX on GitHub

This repository is already structured as a standalone project. You can publish it without changing the app code.

## 1. Create the repository

The public repository already exists at:

```text
https://github.com/megumi-katou-911/Icebox
```

For a fork, create a new public repository and use its URL in the commands below.

## 2. Push this folder

From `D:\research论文\ai工作区\Icebox`:

```powershell
git init
git branch -M main
git add .
git commit -m "ICEBOX v2.0: lock, sequence, primer import, AI updates"
git remote add origin https://github.com/megumi-katou-911/Icebox.git
git push -u origin main
```

If the remote already exists:

```powershell
git remote set-url origin https://github.com/megumi-katou-911/Icebox.git
git push -u origin main
```

With GitHub CLI, an alternative is:

```powershell
gh repo create Icebox --public --source=. --remote=origin --push
```

## 3. Publish the APK as a Release

Do not commit the APK to the repository. Upload it as a Release asset:

1. GitHub → **Releases** → **Draft a new release**.
2. Tag: `v2.0`.
3. Title: `ICEBOX v2.0`.
4. Upload:
   - `dist/ICEBOX_v2.0.apk`
   - `dist/ICEBOX_v2.0.html`
   - `xlsx.full.min.js`
   - `docs/ICEBOX_V2.0_Presentation.pptx`
5. Add release notes from `CHANGELOG.md` and publish.

Or with GitHub CLI:

```powershell
git tag v2.0
git push origin v2.0
gh release create v2.0 "dist/ICEBOX_v2.0.apk" "dist/ICEBOX_v2.0.html" "xlsx.full.min.js" "docs/ICEBOX_V2.0_Presentation.pptx" `
  --title "ICEBOX v2.0" `
  --notes "Lock, sequence tag, primer import/placement, thinking effort, no max_tokens cap, Android file picker fix."
```

## 4. Turn on GitHub Pages for the HTML app

1. GitHub → **Settings** → **Pages**.
2. Source: **Deploy from a branch**.
3. Branch: `main`, folder: `/ (root)`.
4. Save.
5. Open:

```text
https://megumi-katou-911.github.io/Icebox/
```

`index.html` redirects to `Icebox.html`. The direct URL is:

```text
https://megumi-katou-911.github.io/Icebox/Icebox.html
```

Notes:

- Use one stable URL so localStorage stays on one origin.
- `https://` is better for camera/file APIs and for sharing.
- GitHub Pages does not run the Android build; use Releases for APKs.

## 5. Repository settings to add

- **About**: “Offline lab icebox ledger with optional DeepSeek AI.”
- **Topics**: `laboratory`, `icebox`, `sample-management`, `offline-first`, `android`, `webview`, `deepseek`, `bilingual`.
- **License**: MIT (already in `LICENSE`).
- **Security**: enable private vulnerability reporting; see `SECURITY.md`.
- **Issues**: enable issues; use labels `bug`, `enhancement`, `i18n`, `ai`.

## 6. Never publish these

- `keys/` or any `*.jks` / `*.keystore` file.
- `ICEBOX_KEYSTORE_PASS`, API keys, or personal `.env` files.
- Personal lab records, exported PDFs, or unredacted screenshots.

The included `.gitignore` excludes build output and signing keys. Before pushing, check:

```powershell
git status
git ls-files | Select-String -Pattern "keystore|\.jks|\.env|api[_-]?key"
```

If a signing key was committed, removing it from the latest commit is not enough — rotate or invalidate it and clean the Git history.

## 7. Build the APK from the public repo

On a Windows machine with JDK and Android SDK:

```powershell
$env:ANDROID_HOME = "C:\Users\megumi-katou-911\AppData\Local\Android\Sdk"
$env:JAVA_HOME    = "C:\Program Files\Java\jdk-17"
.\tools\build.ps1
```

The output is `dist\ICEBOX_v2.0.apk`.

For a production signing key:

```powershell
$env:ICEBOX_KEYSTORE      = "C:\secure\icebox-release.jks"
$env:ICEBOX_KEYSTORE_PASS = "your-strong-password"
$env:ICEBOX_KEY_ALIAS     = "icebox"
.\tools\build.ps1
```

Back up the keystore and password. Android requires the same signing identity for future updates.

## 8. Recommended release checklist

- [ ] Test Chinese and English in a browser.
- [ ] Test the APK on a real Android device.
- [ ] Check `Icebox.html` is the exact file embedded in the APK.
- [ ] Confirm `INTERNET` is the only permission.
- [ ] Confirm no API key or signing key is committed.
- [ ] Add a screenshot and feature list to the GitHub Release.
- [ ] Tag the release `v2.0`.
- [ ] Enable GitHub Pages and test the URL.
