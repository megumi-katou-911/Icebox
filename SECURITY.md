# Security and privacy

## What is stored

Icebox stores boxes, wells, tags, photos, settings, and the optional DeepSeek API key in the browser/WebView `localStorage`. There is no account or cloud sync.

## AI requests

- AI is opt-in. No request is made until the user asks a question, runs AI naming, or uses AI color pick.
- The current record snapshot is sent to `https://api.deepseek.com` using the user's own API key.
- The API key is stored locally and is not embedded in the APK.
- Do not record or upload sensitive data that you are not allowed to send to a third-party API.
- DeepSeek usage is billed by DeepSeek.

## Android permissions

- `android.permission.INTERNET` only, used for optional AI requests.
- Camera capture uses the system camera and an app-private cache `FileProvider`; the app does not request camera or storage permissions.

## Signing keys

Never commit `keys/`, `*.jks`, `*.keystore`, or passwords. If a signing key is exposed, generate a new key and publish a new package identity, or follow the Play Store key rotation process.

## Reporting

Open a GitHub security advisory or contact the maintainer privately. Do not include API keys or personal data in a public issue.
