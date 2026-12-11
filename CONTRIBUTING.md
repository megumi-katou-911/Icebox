# Contributing

Thanks for helping improve Icebox.

## Before you start

- Open an issue for large changes so the design can be discussed first.
- Keep the app dependency-free: plain HTML/CSS/JavaScript in `Icebox.html`.
- Preserve the single-file build and the Android WebView wrapper.
- Do not commit API keys, signing keys, or personal lab data.

## Local checks

1. Open `Icebox.html` in a browser.
2. Test both languages: top-bar `EN` / `中文`, then Settings → Language.
3. Check these flows in both languages:
   - Create a box, edit a well, add tags.
   - Long-press batch naming and batch delete.
   - Search by keyword, tag, and date range.
   - Save, star, sort, reopen, export PDF.
   - Theme switch and box marker color.
   - AI panel (with your own key, or mock the native bridge).
4. Build the APK with `.\tools\build.ps1` and install it on a test device.

## Pull requests

- Keep changes focused and describe the user-facing behavior.
- Include screenshots for UI changes, in both Chinese and English if applicable.
- Update `CHANGELOG.md` for user-visible changes.
- Avoid adding third-party assets unless their license is compatible with MIT.

## Data compatibility

`localStorage` key: `icebox-journal-v1`. Do not rename or migrate this key without a migration path. The Android package is `com.feng.icebox`; changing it will break upgrade installs.
