# Contributing / 貢獻指南

Thanks for helping make AetherDynamic better! 感謝你的參與！

## Workflow / 流程
1. Fork and create a topic branch (`feat/...`, `fix/...`). 從 `main` 建立分支。
2. Keep changes focused; do not bump `versionCode`/`versionName` in feature PRs.
3. Before opening a PR run:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
   ```
4. Add/extend unit tests for logic changes (`app/src/test`).
5. Describe the change and test evidence in the PR. 請在 PR 說明測試結果。

## Guidelines / 規範
- Kotlin + Jetpack Compose only; **no new dependencies** without discussion.
- All user-facing strings must exist in both English and 繁體中文 (`AppStrings`). Add new strings as class-body getters.
- Use brand-neutral wording; do not reference other vendors' product names in the UI or docs (enforced by `AppStringsTest`).
- No ads, trackers, paywalls or telemetry. Privacy-sensitive data stays on device.
- Never commit signing keys or secrets.
- Release notes live in `docs/releases/<tag>.md` and must be bilingual.

## Code of conduct
Be respectful and constructive.
