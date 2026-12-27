<div align="center">

# ICEBOX

**The offline-first lab icebox ledger.**

Record every well, tag, photo, and archive — on your device.

[Download APK](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/ICEBOX_v2.1.apk) ·
[Open web app](https://megumi-katou-911.github.io/Icebox/) ·
[V2.0 presentation](docs/ICEBOX_V2.0_Presentation.pptx) ·
[Features](#feature-tour) ·
[Build from source](#build-from-source)

<img src="docs/en-main.png" width="340" alt="Icebox English UI">

</div>

ICEBOX is a single-page web app and a small Android wrapper for laboratory freezer/icebox records. No account. No server. No telemetry. Your boxes, samples, tags, photos, and settings stay in local browser storage.

Optional AI features connect to DeepSeek **only when you ask**. The API key stays on your device.

## Why ICEBOX

- **Fast to record.** Tap a well, type a sample name, add tags, move on.
- **Easy to find.** Search across boxes, wells, coordinates, tags, and dates.
- **Ready to archive.** Export an A4 grid and sample list as PDF.
- **Bilingual by design.** Switch Chinese / English without touching your data.
- **Own your data.** Everything is local; no cloud account is required.

## Feature tour

| | |
|---|---|
| **Placing & well editor**<br>Custom box size, per-well name, tags, timestamps, and occupied markers. | **Batch naming**<br>Long-press a rectangle, choose row/column order, preview names, skip or overwrite. |
| **Batch delete**<br>Remove only filled wells in a selection, with confirmation. | **Search**<br>Keyword, tag, and date range; combine filters; jump to the matching coordinate. |
| **Archive & PDF**<br>Star, pin, sort by time/name, reopen, and export A4 grid + sample list. | **Location photos**<br>Multiple compressed photos per box, stored locally. |
| **Themes**<br>Olive, night mode, and 30 annual color themes (2000–2027). | **Box marker colors**<br>Presets, custom color, or AI photo pick; actual color bars in Placing and Archive. |
| **Layout**<br>Compact one-screen view, fit-to-screen grid, hide bottom dock. | **AI assistant**<br>Ask where a sample is; each question uses a fresh Markdown snapshot, including empty boxes. |
| **AI naming**<br>Read tube names from a camera/gallery photo, preview, then write to selected wells. | **AI color pick**<br>Local dominant color + DeepSeek suggestion, confirmed by you before applying. |
| **Icebox lock**<br>Locked by default; unlock to move wells freely with overwrite confirmation. | **Sequence tag**<br>Collapsible `序列✅` note with optional search and copy `name：sequence`. |
| **Add primers**<br>Vendor-agnostic spreadsheet, gallery, or camera import with DeepSeek vision. | **Placement mode**<br>Temporary primer header, progress, overwrite confirmation, multi-undo, then restore the original UI. |
| **Image labels**<br>One 4:3 image label per well; live camera frame, gallery crop/stretch, shared batch image. | **PDF options**<br>Choose sequence (purple) and image labels; images stay whole and can be shown or hidden. |

## A closer look

| Placing | Archive | AI assistant |
| --- | --- | --- |
| <img src="docs/en-main.png" width="230" alt="Placing"> | <img src="docs/en-saved.png" width="230" alt="Archive"> | <img src="docs/en-ai.png" width="230" alt="AI assistant"> |

Chinese interface:

<img src="docs/zh-main.png" width="300" alt="Icebox Chinese UI">

## Quick start

### Android APK

- **Download:** [ICEBOX_v2.1.apk](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/ICEBOX_v2.1.apk)
- Package: `com.feng.icebox`
- Version: `2.1` (versionCode 21)
- Min Android: 7.0 (API 24)
- Permissions: `INTERNET` for optional AI requests and `CAMERA` for live image-label capture.

Open the APK on an Android device and allow installation from unknown sources if prompted.

### Web app

- **Open:** [megumi-katou-911.github.io/Icebox](https://megumi-katou-911.github.io/Icebox/)
- Web file: [ICEBOX_v2.1.html](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/ICEBOX_v2.1.html) + [xlsx.full.min.js](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/xlsx.full.min.js) in the same folder

Or run locally:

```bash
python -m http.server 8137
# http://127.0.0.1:8137/Icebox.html
```

> Use one stable origin for daily use. Different paths or domains get separate browser storage.

## Language switching

- Top bar: **EN / 中文**.
- Settings → **Language / 语言** → **中文 / English**.
- The choice is saved locally and restored on the next launch.
- UI labels, dates, and PDF labels switch language.
- Box names, sample names, custom tags, photos, and AI answers are not translated.

## Data and privacy

- All records live in `localStorage` under `icebox-journal-v1`.
- The optional DeepSeek key lives under `icebox-ai-config-v1`.
- No account, cloud sync, analytics, or tracking.
- No JSON import/export; PDF is a printable output, not a full backup.
- Clearing app/site data removes all records.
- AI requests are made only on an explicit ask, naming, or color-pick action. The current record snapshot is sent to DeepSeek and billed by DeepSeek.
- Do not record or upload data you are not allowed to send to a third-party API.

## Build from source

Requirements:

- Windows 10/11
- PowerShell 5.1+ / PowerShell 7
- JDK 17 recommended (`JAVA_HOME`)
- Android SDK Platform 34 + Build Tools 35.0.0+ (`ANDROID_HOME` or `ANDROID_SDK_ROOT`)

```powershell
cd Icebox
.\tools\build.ps1
```

Output:

```text
dist\ICEBOX_v2.1.apk
```

The script copies `Icebox.html` and `xlsx.full.min.js` into the Android asset and runs:

```text
aapt2 → javac → d8 → zipalign → apksigner
```

### Signing

Without extra environment variables, the build script creates a local development key at `keys/icebox-local.keystore`. Use it for testing only.

For a release build:

```powershell
$env:ICEBOX_KEYSTORE      = "C:\secure\icebox-release.jks"
$env:ICEBOX_KEYSTORE_PASS = "your-strong-password"
$env:ICEBOX_KEY_ALIAS     = "icebox"
.\tools\build.ps1
```

Keep the keystore and password backed up. Android uses the signing identity for future updates. Never commit `keys/`, `*.jks`, or `*.keystore`.

## Version and compatibility

- Current: **v2.1** (versionCode 21)
- Package: `com.feng.icebox`
- v1.8, v1.9, v1.9.1, v2.0, and v2.1 share the same package. Installing v2.1 over an earlier build preserves local data. The experimental lab-map build is not part of v2.0/v2.1.
- Android normally blocks downgrades. Export important records to PDF before changing versions.
- AI features are experimental; use your own DeepSeek key and verify results.

## Repository layout

```text
Icebox/
├── Icebox.html                 # single-page app (plus xlsx.full.min.js for table import)
├── xlsx.full.min.js            # SheetJS table parser
├── index.html                  # GitHub Pages entry
├── android/                    # WebView wrapper
├── tools/build.ps1             # APK build
├── dist/                       # release assets
├── docs/                       # screenshots and V2.0 presentation
├── README.md
├── GITHUB.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── LICENSE
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Changelog: [CHANGELOG.md](CHANGELOG.md). Security: [SECURITY.md](SECURITY.md).

## License

MIT. See [LICENSE](LICENSE).

---

## 中文

<div align="center">

# ICEBOX

**离线优先的实验冰盒记录工具。**

逐格记录样品、标签、位置照片和归档历史。

[下载 APK](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/ICEBOX_v2.1.apk) ·
[打开网页版](https://megumi-katou-911.github.io/Icebox/) ·
[功能](#中文功能)

</div>

### 为什么用 ICEBOX

- **记录快**：点击格子，输入样品名，加标签，继续下一格。
- **找得到**：跨冰盒搜索名称、坐标、标签和时间范围。
- **带得走**：A4 坐标图 + 样品清单，打印或另存为 PDF。
- **中英文**：右上角一键切换，冰盒、样品、标签和照片内容不变。
- **数据在本机**：没有账号、没有云同步、没有埋点。

### 中文功能

| | |
|---|---|
| **正在放置 / 格子编辑**<br>自定义行列，逐格记录名称、标签、时间。 | **批量命名**<br>长按框选，左右/上下递增，预览、跳过/覆盖、复制标签。 |
| **批量删除**<br>只删除选区内有内容的格子，二次确认。 | **搜索**<br>关键词、标签、时间范围自由组合，结果高亮并跳转坐标。 |
| **已保存与 PDF**<br>星标、置顶、时间/名称排序，A4 坐标图 + 样品清单。 | **位置照片**<br>每个冰盒支持多张压缩照片，保存在本机。 |
| **主题**<br>橄榄绿、夜间模式、2000–2027 共 30 个年度色主题。 | **冰盒标记色**<br>预设色、自定义、AI 拍照拾色；正在放置/已保存都显示色条。 |
| **布局**<br>显示优化、自动适应、隐藏底栏。 | **AI 助手**<br>询问样品位置；每次提问使用最新 Markdown 快照，包含空冰盒。 |
| **AI 命名**<br>拍照/图库读取试管名称，预览后写入选中格。 | **AI 拾色**<br>本地主色 + DeepSeek 推荐色，人工确认后应用。 |
| **图片标签**<br>每格一张 4:3 图片；相机固定框，图库可裁切/拉伸，批量共用一张。 | **PDF 选项**<br>可选择输出紫色序列和图片标签；图片完整显示并可缩小排版。 |
| **冰盒锁**<br>默认锁定；解锁后拖动格子，覆盖前询问。 | **序列标签**<br>折叠 `序列✅` 笔记，支持搜索开关和复制「名称：序列」。 |
| **添加引物**<br>不限厂家表格、图库或拍照导入，DeepSeek 识别。 | **放置模式**<br>临时引物顶部栏、进度、覆盖确认、多次撤销，放完恢复原界面。 |

### 中文快速开始

- [下载 APK](https://github.com/megumi-katou-911/Icebox/releases/download/v2.1/ICEBOX_v2.1.apk)
- [打开网页版](https://megumi-katou-911.github.io/Icebox/)
- 包名：`com.feng.icebox`；版本：`2.1`（versionCode 21）；最低 Android 7.0。
- 权限：`INTERNET` 用于可选 AI 请求，`CAMERA` 用于实时拍摄图片标签。

从源码构建：

```powershell
cd Icebox
.\tools\build.ps1
```

输出：`dist\ICEBOX_v2.1.apk`。

### 中文数据与隐私

所有数据保存在本机 `localStorage`。没有账号、云同步或埋点。AI 仅在你主动提问、命名或拾色时联网，API Key 保存在本机；当前记录快照会发送给 DeepSeek，按 DeepSeek 账户计费。

没有 JSON 导入/导出；PDF 是打印输出，不是完整备份。清除应用/站点数据会丢失记录。

### 中文构建与签名

需要 JDK、Android SDK Platform 34 和 Build Tools。正式发布请使用固定签名密钥：

```powershell
$env:ICEBOX_KEYSTORE      = "C:\secure\icebox-release.jks"
$env:ICEBOX_KEYSTORE_PASS = "your-strong-password"
$env:ICEBOX_KEY_ALIAS     = "icebox"
.\tools\build.ps1
```

不要提交 `keys/`、`*.jks` 或 `*.keystore`。

### 许可证

MIT，详见 [LICENSE](LICENSE)。
