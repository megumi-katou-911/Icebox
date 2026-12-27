# Changelog

## v2.1 – 2026-12-27

### Added

- Per-well image label: one 4:3 image per cell, stored as a cell attribute.
- Live camera capture with a fixed 4:3 frame; gallery images are cropped when oversized and stretched when undersized.
- Batch naming image-label upload shared by all selected cells; image data is stored once in `box.imageTags` and referenced by cell IDs.
- PDF export dialog with two checkboxes for sequence and image labels; images are shown complete at a smaller 26 × 19.5 mm size.

### Changed

- Version 2.1 (versionCode 21).
- Added `CAMERA` permission for live image-label capture.
- Fixed sequence persistence when reloading from local storage.
- PDF export now shows both sequence and image-label options in one dialog.

## v2.0 – 2026-12-18

### Added

- ICEBOX V2.0, based on the pure V1.9.1 icebox app; the experimental lab-map/equipment hierarchy is not included.
- Icebox lock button: locked by default; unlocked wells can be dragged to new coordinates with overwrite confirmation.
- Sequence special tag: collapsible `序列✅` note, optional sequence search, and copy-as-`name：sequence`.
- Add-primers flow: file upload (any file type), gallery, and camera; DeepSeek recognition; vendor-agnostic spreadsheet parsing; empty columns omitted; missing TM left empty.
- Temporary primer placement mode: current primer header, progress/next list, overwrite confirmation, multi-undo, and automatic return to the original V1.9 header.
- AI setting for thinking effort: Off / Low / High / Max; thinking mode no longer sends `temperature`; `max_tokens` cap removed.
- Robust JSON parsing, long-image tiling without client compression, and Android file-manager selection for non-image uploads.

### Changed

- App name is **ICEBOX**; APK versionCode 18, versionName 2.0.
- Kept the existing `icebox-journal-v1` storage key and package `com.feng.icebox`.
- `xlsx.full.min.js` is required beside the web app for spreadsheet import.
- Added the V2.0 presentation to `docs/`.

## v1.9.1 — 2026-12-11

### Changed

- UI copy and bilingual consistency polish.
- Version bumped to 1.9.1 (versionCode 11).

## v1.9 — 2026-12-11

### Added

- Chinese / English UI switch in the top bar and Settings.
- Full English labels for the main views, dialogs, search, settings, PDF, and AI panel.
- English date formatting (`YYYY-MM-DD`) and English calendar month/weekday labels.
- `Icebox` product name across the HTML app and Android APK.
- MIT license, GitHub publishing guide, contribution/security docs.
- Portable build script using `ANDROID_HOME`/`ANDROID_SDK_ROOT` and `JAVA_HOME`.
- Local development signing key support; release keys via environment variables.

### Changed

- HTML title and app label now use Icebox.
- PDF headings and labels follow the selected UI language.
- v1.9 uses versionCode 10 and package `com.feng.icebox`; data from v1.8 is preserved.

## v1.8 — 2026-12-10

- Batch delete with confirmation.
- Date-range search calendar.
- Aqua Splash 2027 Color of the Year theme.
- DeepSeek AI tab with live Markdown snapshot.
- AI naming from camera/gallery.
- Box marker colors with AI photo pick.
- EXIF-free compressed location photos and A4 PDF export.

## v1.7 — 2026-12-09

- Fixed green residue in Night mode.
- Stable no-network APK.
