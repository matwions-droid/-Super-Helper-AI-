# Super Helper AI

Android floating assistant with a draggable ~1 cm bubble and a compact Gemini chat panel.

## Connect Gemini (one-time Firebase setup)

The Android code uses **Firebase AI Logic** with the Gemini Developer API. The Gemini API key is managed by Firebase and is not hard-coded in this repository.

1. Open the [Firebase Console](https://console.firebase.google.com/) and create a Firebase project.
2. Add an Android app with this exact package name: `com.matwions.superhelperai`.
3. Download the app's `google-services.json` file and put it in the `app/` folder (next to `app/build.gradle.kts`).
4. In Firebase Console, open **AI Services → AI Logic → Get started**.
5. Choose **Gemini Developer API** and finish the guided setup.
6. Build and install the debug APK. The first run prints an App Check debug token in Logcat.
7. In Firebase Console, open **Security → App Check → Apps → your Android app → Manage debug tokens**, then register that debug token.
8. Rebuild/reinstall and try sending a message in the floating chat.

Do not paste a Gemini API key into source code or commit secrets. The repository ignores `app/google-services.json`; keep a local copy for building.

## Build

GitHub Actions builds a debug APK after `app/google-services.json` has been supplied to the build environment. Download the artifact named `Super-Helper-AI-debug` from a successful Actions run.

## Features

- Draggable floating bubble, approximately 1 cm (64 dp).
- Compact chat panel shown above other apps.
- Gemini responses through Firebase AI Logic.
- Android's **Display over other apps** permission is required.

Screen capture is not enabled. Reading other apps' screen contents would require a separate, explicit Android screen-capture permission and user action.

The App Check debug provider is for development only. Before public release, configure a production App Check provider.
