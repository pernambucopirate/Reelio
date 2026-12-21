<div align="center">

<img src="docs/icon.svg" width="128" alt="Logo do Reelio"><br>

# Reelio

**A free, private and open-source movie tracker for Android with detailed statistics.**

Log what you watch, keep a watchlist and lists, rate movies and see where your time goes.

[Português (Brasil)](README.pt-BR.md) · [Privacy](PRIVACY.md) · [Contributing](CONTRIBUTING.md) · [Ko-fi](https://ko-fi.com/pernambucopirate) · [License: GPL-3.0](LICENSE)

</div>

- 🎞️ **Your movies, your device.** Everything you log stays on your phone, unless you enable your own Nextcloud backup.
- 🌍 **10 languages:** English, Português (Brasil), Español, 中文（简体）, हिन्दी, Français, العربية, বাংলা, Русский and اردو.
- 📱 **Android 5.0 or newer**, phones, tablets, foldables and landscape screens.
- 🌓 Light, dark, system and Material You themes, with pure black (AMOLED) support on Android 12+.

## Screenshots

<div align="center">
<table>
<tr><td align="center" width="33%"><img src="docs/screenshots/01-discover.png" alt="Discover"><br><sub>Discover</sub></td><td align="center" width="33%"><img src="docs/screenshots/02-library.png" alt="Library"><br><sub>Library</sub></td><td align="center" width="33%"><img src="docs/screenshots/03-movie.png" alt="Movie page"><br><sub>Movie page</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/04-where-to-watch.png" alt="Where to watch and cast"><br><sub>Where to watch and cast</sub></td><td align="center" width="33%"><img src="docs/screenshots/05-history.png" alt="Your history and notes"><br><sub>Your history and notes</sub></td><td align="center" width="33%"><img src="docs/screenshots/06-stats.png" alt="Statistics overview"><br><sub>Statistics overview</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/07-genres.png" alt="Genres"><br><sub>Genres</sub></td><td align="center" width="33%"><img src="docs/screenshots/08-ratings.png" alt="Ratings and release decades"><br><sub>Ratings and release decades</sub></td><td align="center" width="33%"><img src="docs/screenshots/09-people.png" alt="Actors, directors, writers and producers"><br><sub>Actors, directors, writers and producers</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/10-countries.png" alt="Countries and languages"><br><sub>Countries and languages</sub></td><td align="center" width="33%"><img src="docs/screenshots/11-franchises.png" alt="Franchises and collections"><br><sub>Franchises and collections</sub></td><td align="center" width="33%"><img src="docs/screenshots/12-fun-facts.png" alt="Records, fun facts and watchlist"><br><sub>Records, fun facts and watchlist</sub></td></tr>
</table>
</div>

## Features

| Area | What it does |
|---|---|
| **Discover** | Trending carousel, recommendations based on your favorites and ratings, now playing, coming soon, popular, top rated and genres. Explore with filters (genres, year, minimum rating, votes, original language, sort order), hide what you've already seen, infinite scrolling. |
| **Search** | Movies and people. `matrix 1999` filters by year. |
| **Movie page** | Backdrop, poster, age rating, TMDB rating plus **IMDb, Rotten Tomatoes and Metacritic** (via OMDb) and awards, overview, trailers, where to watch (streaming, rent, buy), cast, crew, details (budget, box office, return, countries, languages, companies), collection, keywords, recommendations and similar movies, links to TMDB/IMDb/Letterboxd/JustWatch, sharing. Saved movies work offline. |
| **Your relationship with each movie** | Multiple watches (rewatches) with dates, several at once or "date unknown", 1–10 rating, favorite, watchlist, notes, custom lists. |
| **Library** | Watched, Watchlist, Favorites, Coming soon (with countdown) and Lists. Grid or list, 11 sort orders, genre filter, search and "Pick for me" by runtime. |
| **Diary** | Every watch by month, year filter and rewatch markers. |
| **People** | Biography, age, acting and crew filmography, seen/not seen filters, how many of their movies you've watched and your average rating. |
| **Collections** | Franchise progress and a button to add the missing ones. |
| **Statistics** | All time, last 12 months or by year: movies, hours, rewatches, monthly average, daily heatmap, streaks, busiest day/month, charts by year/month/weekday (movies or hours), genres, your ratings vs. TMDB and IMDb, decades, most watched actors/directors/writers/producers, countries, languages, studios, franchises, records, "you vs. the audience", fun facts and watchlist numbers. |
| **Notifications** | Release alerts for movies on your watchlist. |
| **Backup** | JSON export/import (merging, never duplicating), automatic daily backup to **your own Nextcloud**, and import from **Showly** and **Letterboxd**. |
| **Settings** | App language, content language and region, 120 Hz scrolling, theme options. |

## Getting started

Reelio needs a free **TMDB API key**, which is where the movie data comes from.

1. Create an account at <https://www.themoviedb.org>.
2. Go to **Settings › API** and request a developer key (personal use).
3. Paste the **API Key (v3)** or the **API Read Access Token (v4)** on Reelio's first screen.

**Optional: IMDb and Metacritic as main ratings.** Get a free key at <https://www.omdbapi.com/apikey.aspx>
(FREE plan, activate it through the email link) and paste it in **Settings › IMDb, Rotten Tomatoes and Metacritic ratings**.

## Download

Get the APK from the [Releases](https://github.com/pernambucopirate/Reelio/releases) page and open it, or install it from a computer:

```bash
adb install -r Reelio.apk
```

## Older Android versions

Everything works from Android 5.0, with a few differences imposed by the system:

| Android | Difference |
|---|---|
| 5.0 – 5.1 | No 120 Hz option (the system has no display modes API). |
| 5.0 – 7.1 | Square launcher icon (no adaptive icons). Nextcloud servers using Let's Encrypt certificates may need Android 7.1.1+. |
| 5.0 – 11 | No Material You colors (needs Android 12). |
| 5.0 – 12 | Language is chosen inside the app (Android 13+ also lists it in *Settings › App languages*). |

## Build from source

Requirements: **JDK 17** and the **Android SDK** (Android Studio installs both).

```bash
git clone https://github.com/pernambucopirate/Reelio.git
cd Reelio
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

In Android Studio: **File › Open**, pick the folder, wait for Gradle to sync, then use
**Build › Build App Bundle(s) / APK(s) › Build APK(s)** with the `release` variant
(**View › Tool Windows › Build Variants**). Release builds are much smoother than debug builds.

Optional: put `TMDB_API_KEY=your_key` in `local.properties` to have it pre-filled in your own builds.

### Signing

Without a key of your own, the release build is signed with the debug key, which is fine for installing on your phone.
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

- ☕ Ko-fi: [ko-fi.com/pernambucopirate](https://ko-fi.com/pernambucopirate)
- 🇧🇷 Pix: `7794a7c2-b1c8-4f7a-af95-3ae05116a46c`
