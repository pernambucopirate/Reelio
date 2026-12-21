# Contributing / Como contribuir

Thanks for helping! / Obrigado por ajudar!

## Bugs and ideas / Problemas e ideias

Open an [issue](https://github.com/pernambucopirate/Reelio/issues) using one of the templates.
Include the app version (Settings › About), your device and Android version.

## Translations / Traduções

All texts live in `app/src/main/res/values*/strings.xml`:

| Folder | Language |
|---|---|
| `values` | English (default, used for any unsupported language) |
| `values-pt` | Português (Brasil) |
| `values-es` | Español |
| `values-zh` | 中文（简体） |
| `values-hi` | हिन्दी |
| `values-fr` | Français |
| `values-ar` | العربية |
| `values-bn` | বাংলা |
| `values-ru` | Русский |
| `values-ur` | اردو |

- Keep placeholders such as `%1$s` and `%2$s` (you may reorder them).
- `<plurals>` use your language's plural categories (`zero`, `one`, `two`, `few`, `many`, `other`).
- Escape apostrophes as `\'` and quotes as `\"`.
- To add a new language, copy `values/strings.xml` to `values-xx/`, translate it, and add the language to
  `LocaleHelper.LANGUAGES` and `res/xml/locales_config.xml`.

## Code / Código

- Kotlin + Jetpack Compose + Material 3. Keep `minSdk 21` working: guard newer APIs with `Build.VERSION.SDK_INT`.
- User-facing text goes to `strings.xml` and is read with `str(R.string.x)` / `pl(R.plurals.x, n)` (see `i18n/L.kt`),
  which also work outside Compose.
- Don't remove features in a refactor; open an issue first for big changes.
- By contributing you agree your code is licensed under GPL-3.0-or-later.
