# Mifi Prompt Library

A lightweight, offline Android app with a curated library of ready-to-use AI prompts for creators. Browse by category, search, copy a prompt in one tap, save favourites, and share prompts with anyone — no account and no internet connection needed for the library itself.

Built and maintained by [Mufassar Raja](https://github.com/mifiraja) as part of the AI Prompt Mifi project ([aipromptmifi.com](https://www.aipromptmifi.com)).

![Mifi Prompt Library icon](docs/icon-512.png)

## Screenshots

| Home | Prompt detail | Favourites |
| --- | --- | --- |
| ![Home](docs/screenshots/screenshot-1-home.png) | ![Prompt detail](docs/screenshots/screenshot-2-detail.png) | ![Favourites](docs/screenshots/screenshot-3-favourites.png) |

## Features

- **36 curated prompts** across 6 categories (6 each):
  - AI Video Drama
  - AI Image
  - YouTube Hooks
  - Thumbnail Ideas
  - Social Captions
  - Story Writing
- **Category filter chips** plus full-text **search** across titles and prompt bodies
- **One-tap copy** to the clipboard, ready to paste into any AI tool
- **Favourites** saved on-device with `SharedPreferences`
- **Share** any prompt through the Android share sheet
- **Fully offline library** — all prompts are bundled in the app
- Premium black-and-gold UI built entirely in code (no XML layouts), portrait-first
- Optional AdMob banner + interstitial, with ad unit IDs kept out of source control

## Tech

- Native Android (Java), single `Activity`, programmatic UI
- `minSdk 24`, `targetSdk 36`, `compileSdk 36`
- Google Mobile Ads SDK (`play-services-ads`)
- No third-party UI libraries; the whole app is two Java files:
  - `MainActivity.java` — UI, search, favourites, sharing, ads
  - `Prompts.java` — the prompt catalogue

## Build

1. Clone the repository and open it in Android Studio.
2. Copy `admob.properties.example` to `admob.properties` in the project root and fill in your own AdMob IDs (the example file contains Google's public test IDs, which are safe for development).
3. Build and run the `app` module on a device or emulator (API 24+).

`admob.properties` and any signing keystores are git-ignored and must never be committed.

## Contributing

Prompt suggestions and fixes are welcome. To add a prompt, append a `{category, title, body}` entry to `Prompts.DATA` in `Prompts.java`, keeping the existing categories balanced. Please open an issue first for larger changes.

## License

Released under the [MIT License](LICENSE).
