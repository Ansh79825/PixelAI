# PixelAI — AI Photo Editor Studio (Android)

[![Live Demo](https://img.shields.io/badge/Live%20Demo-GitHub%20Pages-7C3AED?style=for-the-badge&logo=githubpages&logoColor=white)](https://ansh79825.github.io/PixelAI/)
[![Download APK](https://img.shields.io/badge/Download-Android%20APK-3B82F6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Ansh79825/PixelAI/releases/latest/download/PixelAI-debug.apk)
[![Android CI](https://github.com/Ansh79825/PixelAI/actions/workflows/android-build.yml/badge.svg)](https://github.com/Ansh79825/PixelAI/actions/workflows/android-build.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20%2B%20Hilt-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://developer.android.com/compose)

A modern, OLED-first AI-powered photo editing Android application combining **non-destructive manual editing** with **conversational natural-language AI editing**.

## Live App Demo & Download
- **🌐 Live Interactive Demo:** [https://ansh79825.github.io/PixelAI/](https://ansh79825.github.io/PixelAI/) — Edit any photo (or studio sample) directly in your browser with real Canvas sliders, 10 filters, AI prompt chat, interactive Before/After slider, and **JPEG/PNG/WebP** export!
- **📦 Direct Android APK Download:** [PixelAI-debug.apk (Latest Release)](https://github.com/Ansh79825/PixelAI/releases/latest/download/PixelAI-debug.apk) — Install directly on Android (allow *Install unknown apps* if prompted).
- **⚙️ Releases & CI Builds:** [GitHub Releases](https://github.com/Ansh79825/PixelAI/releases) · [GitHub Actions](https://github.com/Ansh79825/PixelAI/actions)

## Tech Stack
- **Android UI:** Kotlin, Jetpack Compose, Material 3 (OLED dark theme with purple–blue gradient accents), Navigation Compose
- **Architecture:** MVVM + Clean Architecture (`domain` / `data` / `presentation` / `di`), Kotlin Coroutines & StateFlow
- **DI & Persistence:** Hilt (`2.59.2` + KSP `2.3.6`), Room Database (`2.8.4`), DataStore Preferences
- **Networking & Media:** Retrofit 2, OkHttp 4, Coil (`2.7.0` with memory + disk caching), Android Photo Picker (`PickVisualMedia`), CameraX (`1.6.2`), ExifInterface, MediaStore Scoped Export (`JPEG`, `PNG`, `WebP`)
- **AI Backend Proxy (`backend/`):** Node.js/Express proxy keeping **zero paid API keys in the Android APK**, powered by:
  - **`gemini-4-hydrogen`** — interprets natural-language edit commands & conversation context
  - **`gemini-nano-banana-2.1`** — performs generative image editing (background swap, object removal, relighting, restoration, colorization, style transfer)

## All 13 Implemented Screens
1. **Splash Screen** — Animated OLED purple–blue gradient brand intro
2. **Onboarding** — 3-page swipeable feature & privacy introduction
3. **Home Dashboard** — Hero create card, Studio Tools, 13-tool AI suite carousel, recent Room projects & bottom navigation
4. **Image Selection** — Android Photo Picker, embedded CameraX capture & built-in studio samples
5. **Professional Photo Editor** — Live preview, Undo/Redo, Adjust sliders (Brightness, Contrast, Saturation, Exposure, Sharpness, Temperature, Blur, Vignette), Crop/Rotate/Flip, Text & Stickers
6. **AI Prompt Editor** — Conversational multi-turn chat preserving edit history + smart prompt chips + all 13 AI operations
7. **Background Removal & Replacement** — Checkerboard cutout preview + preset backdrops (Transparent, Snowy Peak, Studio Glow, Sunset Beach, Cyber Neon, Portrait Blur)
8. **Object Selection & Removal** — Interactive glowing purple brush mask canvas, brush size slider, Eraser/Clear & AI removal
9. **Filters & Effects** — 10 curated filters (Cinematic, Moody, Golden, Noir B&W, Cyber, Vintage, Arctic, Portrait, Emerald) with intensity & vignette controls
10. **Before & After Comparison** — Fullscreen draggable comparison slider
11. **Saved Projects** — Room-backed project grid with Coil thumbnails, reopen & delete
12. **Export Screen** — JPEG / PNG / WebP format, resolution preset (`Original`, `4K`, `1080p`, `720p`), quality slider, estimated size, MediaStore save & native Share
13. **Settings & Security** — Backend proxy URL, AI Upload Consent toggle, Offline Preview Mode toggle, default export config & clear Coil cache

## Project Structure
```text
PixelAI/
├── app/src/main/java/com/pixelai/app/
│   ├── PixelAiApplication.kt            # @HiltAndroidApp
│   ├── MainActivity.kt                  # Navigation Compose host (all 13 routes)
│   ├── di/AppModule.kt                  # Hilt DI: Room, OkHttp, Retrofit, Coil
│   ├── domain/model/EditModels.kt       # Non-destructive edit & AI models
│   ├── data/
│   │   ├── local/PixelAiDatabase.kt     # Room entities + DAO
│   │   ├── local/SettingsDataStore.kt   # Consent, backend URL & preferences
│   │   ├── remote/AiDtos.kt             # Retrofit proxy interface & DTOs
│   │   ├── imaging/ImageEngine.kt       # ColorMatrix, crop, blur, sharpen, MediaStore export
│   │   └── repository/Repositories.kt   # ProjectRepository + AiEditingRepository
│   └── presentation/
│       ├── theme/Theme.kt               # OLED dark purple-blue Material 3 theme
│       ├── state/PixelAiViewModel.kt    # @HiltViewModel with Undo/Redo & AI state
│       ├── components/SharedComponents.kt # Gradient buttons, Before/After slider, Mask canvas, Consent dialog
│       └── screens/
│           ├── EntryAndHomeScreens.kt   # Splash, Onboarding, Home, Image Selection
│           ├── EditorCoreScreens.kt     # Photo Editor, AI Prompt, BG Removal, Object Removal
│           └── ToolsAndLibraryScreens.kt # Filters, Compare, Projects, Export, Settings
├── backend/
│   ├── server.js                        # Secure Express proxy (Gemini 4 Hydrogen + Nano Banana 2.1)
│   ├── package.json
│   ├── .env.example
│   └── Dockerfile
└── .github/workflows/android-build.yml  # CI debug APK build
```

## Running Locally
### 1. Android App (Works immediately in Offline Preview Mode)
Open `PixelAI` in **Android Studio**, let Gradle Sync complete, and run on a device or emulator.
- Use **Offline Preview Mode** (default) to test all manual tools, filters, before/after slider, undo/redo, Room persistence, MediaStore export, and local AI preview simulations without a server.

### 2. Optional: Secure Cloud AI Backend
```bash
cd backend
cp .env.example .env
# Add your real GEMINI_API_KEY inside backend/.env
npm install
npm start
```
Then deploy behind HTTPS (e.g., Cloud Run, Railway, Render), paste the HTTPS URL into **PixelAI → Settings → Secure Backend Proxy URL**, disable Offline Mode, and approve the **Cloud AI Upload Consent** dialog.

> **Security Note:** Never hardcode production API keys in the Android APK. All Gemini & generative image editing calls are designed to pass through `backend/server.js` over HTTPS.
