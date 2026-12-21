# Reelio 🎬

**A free, open-source movie tracker for Android with detailed statistics.**
Log what you watch, keep a watchlist and lists, rate movies and see where your time goes.

[Português (Brasil)](README.pt-BR.md) · [Privacy](PRIVACY.md) · [Contributing](CONTRIBUTING.md) · [Ko-fi](https://ko-fi.com/pernambucopirate)

Reelio is available in **English, Português (Brasil), Español, 中文（简体）, हिन्दी, Français, العربية, বাংলা, Русский and اردو**.
It runs on **Android 5.0 and newer** and adapts to phones, tablets, foldables and landscape.

## Features

- **Discover**: trending carousel, recommendations based on your favorites and ratings, now playing, coming soon, popular, top rated and genres; explore with filters (genres, year, minimum rating, votes, original language, sort order), hide what you've already seen, infinite scrolling.
- **Search** for movies and people (`matrix 1999` filters by year).
- **Movie page**: backdrop, poster, age rating, TMDB rating plus **IMDb, Rotten Tomatoes and Metacritic** (via OMDb) and awards, overview, trailers, where to watch (streaming, rent, buy), cast, crew, details (budget, box office, return, countries, languages, companies), collection, keywords, recommendations and similar movies, links to TMDB/IMDb/Letterboxd/JustWatch, sharing. Saved movies work offline.
- **Your relationship with each movie**: multiple watches (rewatches) with dates, several at once or "date unknown", 1–10 rating, favorite, watchlist, notes, custom lists.
- **Library**: Watched, Watchlist, Favorites, Coming soon (with countdown) and Lists; grid or list, 11 sort orders, genre filter, search and "Pick for me" by runtime.
- **Diary** with every watch by month, year filter and rewatch markers.
- **People**: biography, age, acting and crew filmography, seen/not seen filters, how many of their movies you've watched and your average rating.
- **Collections**: franchise progress and a button to add the missing ones.
- **Statistics** (all time, last 12 months or by year): movies, hours, rewatches, monthly average, daily heatmap, streaks, busiest day/month, charts by year/month/weekday (movies or hours), genres, your ratings vs. TMDB and IMDb, decades, most watched actors/directors/writers/producers, countries, languages, studios, franchises, records, "you vs. the audience", fun facts and watchlist numbers.
- **Release notifications** for movies on your watchlist.
- **Backup**: JSON export/import (merging, never duplicating), automatic daily backup to **your own Nextcloud**, and import from **Showly** and **Letterboxd**.
- Light/dark/system theme, Material You, pure black (AMOLED), 120 Hz scrolling, app language, content language and region.

## Getting started

Reelio needs a free **TMDB API key** (it's where movie data comes from):

1. Create an account at <https://www.themoviedb.org>.
2. Go to **Settings › API** and request a developer key (personal use).
3. Paste the **API Key (v3)** or the **API Read Access Token (v4)** on Reelio's first screen.

**Optional – IMDb and Metacritic as main ratings:** get a free key at <https://www.omdbapi.com/apikey.aspx>
(FREE plan, activate it through the email link) and paste it in **Settings › IMDb, Rotten Tomatoes and Metacritic ratings**.

## Download

Get the APK from the [Releases](https://github.com/pernambucopirate/Reelio/releases) page.

## Build from source

Requirements: JDK 17 and the Android SDK (Android Studio installs both).

```bash
git clone https://github.com/pernambucopirate/Reelio.git
cd Reelio
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

In Android Studio: **File › Open**, pick the folder, wait for Gradle to sync and use
**Build › Build App Bundle(s) / APK(s) › Build APK(s)** with the `release` variant
(**View › Tool Windows › Build Variants**). Release builds are much smoother than debug builds.

Optional: put `TMDB_API_KEY=your_key` in `local.properties` to have it pre-filled in your own builds.

### Signing

Without a key of your own, the release build is signed with the debug key (fine for installing on your phone).
To sign with your own key, create `app/keystore.properties` (ignored by Git):

```properties
storeFile=/absolute/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Create the key once with:

```bash
keytool -genkeypair -v -keystore release.jks -alias reelio -keyalg RSA -keysize 4096 -validity 36500
```

Keep it safe: updates must be signed with the same key.

The GitHub Actions workflow builds the APK on every push and publishes a Release when you push a `v*` tag.
To sign there, add the repository secrets `REELIO_KEYSTORE_BASE64` (`base64 -w0 release.jks`),
`REELIO_KEYSTORE_PASSWORD`, `REELIO_KEY_ALIAS` and `REELIO_KEY_PASSWORD`.

## Older Android versions

| Android | Difference |
|---|---|
| 5.0 – 5.1 | No 120 Hz option (the system has no display modes API). |
| 5.0 – 7.1 | Square launcher icon (no adaptive icons). Nextcloud servers using Let's Encrypt certificates may need Android 7.1.1+. |
| 5.0 – 11 | No Material You colors (needs Android 12). |
| 5.0 – 12 | Language is chosen inside the app (Android 13+ also lists it in *Settings › App languages*). |

## Project structure

```
app/src/main/java/io/github/pernambucopirate/reelio/
  data/remote    TMDB, OMDb and Nextcloud clients (Retrofit, OkHttp, kotlinx.serialization)
  data/local     Room database (movies, watches, lists, external ratings)
  data/backup    JSON backup, Showly and Letterboxd import, foreground service
  data/settings  DataStore
  domain         Statistics
  i18n           App language and translated text helpers
  notifications  WorkManager and notifications
  ui             Compose screens, components and charts
app/src/main/res/values*/strings.xml   translations
```

## Credits

This product uses the TMDB API but is not endorsed or certified by TMDB.
Where-to-watch data is provided by JustWatch. IMDb, Rotten Tomatoes and Metacritic ratings come from OMDb.

## License

Reelio is free software: you can redistribute it and/or modify it under the terms of the
**GNU General Public License v3.0 or later**. See [LICENSE](LICENSE).

## Support the project

I created this project for myself and, after using it, decided to share it with others. Thank you for using it.

- ☕ [ko-fi.com/pernambucopirate](https://ko-fi.com/pernambucopirate)
- 🇧🇷 Pix: `7794a7c2-b1c8-4f7a-af95-3ae05116a46c`
