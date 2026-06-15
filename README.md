# Dict Overlay

A minimalist floating dictionary overlay for Android.
Select any word on screen -> definition popup appears instantly.

---

## Features
- Auto-detects language: EN, HI, AR, RU, ZH, JA, KO
- Popup shows: word type (noun/verb/...) + definition + synonyms
- Online lookup (dictionaryapi.dev) with offline Room cache fallback
- Draggable popup and bubble, works over ALL apps
- Persistent green D bubble: copy any text, tap it to look up
- Pure dark minimal UI, no ads, no tracking

---

## Build Steps (Android Studio required)

1. Install Android Studio (Hedgehog 2023.1.1 or newer)
2. Open this folder as an existing Android project
3. Wait for Gradle sync (first time downloads dependencies ~5 min)
4. Connect a phone (Android 8.0 / API 26+) or create an emulator
5. Press Run or build via terminal:
       ./gradlew assembleDebug
6. APK output: app/build/outputs/apk/debug/app-debug.apk

---

## First-Time Setup on Device

Step 1 — Open the app
Step 2 — Tap "Grant Overlay Permission" -> enable "Draw over other apps" for Dict Overlay
Step 3 — Tap "Enable Accessibility Service" -> find "Dict Overlay" in list -> toggle ON
Step 4 — Return to app -> tap START (green button becomes active after both permissions)
Step 5 — Green D bubble appears. You are ready.

---

## Usage

| Action | Result |
|--------|--------|
| Long-press + select a word in any text field | Popup appears automatically |
| Copy any text, then tap the D bubble | Looks up the first word |
| Drag the popup | Move it anywhere on screen |
| Tap X on popup | Dismiss |
| Drag the D bubble | Reposition it |

Tip: The accessibility method works best in messaging, email,
note-taking apps. For browsers and PDFs, use the copy + D bubble method.

---

## Permissions Explained

| Permission | Why needed |
|------------|------------|
| SYSTEM_ALERT_WINDOW | Draw floating window over other apps |
| Accessibility Service | Detect text selection events |
| INTERNET | Fetch definitions from dictionaryapi.dev |
| FOREGROUND_SERVICE | Keep overlay alive in background |

---

## Offline Cache

Every successfully looked-up word is stored in a local SQLite database
(via Room). If there is no internet, the cached definition is shown
with an orange "offline" badge.

---

## Supported Languages (via dictionaryapi.dev)

English, Hindi, Spanish, French, German, Japanese, Russian, Arabic,
Korean, Portuguese, Italian, Turkish, and more.
