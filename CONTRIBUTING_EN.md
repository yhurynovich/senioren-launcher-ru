# Contributing to Senioren Launcher

**🌐 Language:** **English** · [Русский](CONTRIBUTING_RU.md) · [Nederlands](CONTRIBUTING.md)

Thank you for wanting to contribute!

## How to contribute

### Reporting bugs
Open an issue using the Bug Report template.

### Contributing code
1. Fork the project
2. Create a feature branch from `dev`: `git checkout -b feature/my-feature dev`
3. Commit: `git commit -m 'Add X'`
4. Push: `git push origin feature/my-feature`
5. Open a Pull Request **against `dev`** (`main` only receives releases)

Every pull request is checked automatically (GitHub Actions): the release build must compile and the unit tests must pass. Run the same before you push: `./gradlew :app:assembleRelease :app:testDebugUnitTest`. The unit tests include screen tests (`app/src/test/.../ui`): they open the real screens on a simulated small phone, no device needed, and save screenshots to `app/build/ui-shots`. When you change a screen, add or adjust a test.

### Changing the database
The senior's contacts, SOS contacts, medications and alarms are kept in a Room database, and phones update themselves. An update must never lose them, so the app has no "start empty" fallback. When you change an entity in `data/model/` (a field, a table, an index), do all three in the same change:
1. raise `DB_VERSION` in `data/db/Migrations.kt`;
2. add a `Migration` from the old to the new version to `DB_MIGRATIONS` that keeps the rows (for example `ALTER TABLE contacts ADD COLUMN x INTEGER NOT NULL DEFAULT 0`);
3. commit the new schema file that the build writes to `app/schemas/`.

`DatabaseSchemaTest` and the pull-request check fail when one of them is missing. Test the update over an installed older version (its data must still be there), not only on a fresh install.

### Building
- JDK 17 or newer is needed to start Gradle (set `JAVA_HOME`). Gradle itself runs on JetBrains JDK 21 (`gradle/gradle-daemon-jvm.properties`) and downloads it when it is missing.
- `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`) → `app/build/outputs/apk/debug/app-debug.apk`.
- Some phones (e.g. Xiaomi/MIUI without a SIM card) block `adb install`; copy the APK to the phone and open it with the Files app.

### Translating
User-visible text lives in resource files, never directly in code:
1. Dutch is the default language: all `strings*.xml` files in `app/src/main/res/values/` (one file per feature, such as `strings_sos.xml` or `strings_remote.xml`).
2. Russian is in `app/src/main/res/values-ru/` (same file names). Use it as an example.
3. For a new language, create a folder `values-XX` (XX = language code), copy all `strings*.xml` files and translate every string. Keep placeholders (`%1$s`, `%2$d`) and their numbering.
4. Add the language code to `LocaleHelper.SUPPORTED` (`util/LocaleHelper.kt`) and to the language list in `SettingsScreen.kt`. The first-run language picker uses `LocaleHelper.SUPPORTED`.
5. In code use `i18n(R.string.key, args)` (works in composables, services and receivers) instead of string literals. In composables `stringResource` also works.
6. Do **not** translate the SMS remote commands (`#WAAR`, `#PING`, ...). They are a protocol between the two apps.
7. Test with the largest text size: Russian and German texts are longer than Dutch ones and must not be cut off.

## Design Principles
1. **Simple** — if grandma doesn't understand it, it is too complex
2. **Large** — everything must be readable without reading glasses, at every text size (the whole UI scales with it, so layouts must scroll or adapt instead of assuming a fixed size)
3. **Safe** — no action may "break something"; prefer big buttons over gestures such as drag-and-drop or long-press-to-delete
4. **Private** — no data leaves the device
