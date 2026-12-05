# Gesture Launcher

A minimal Android home-screen launcher written in Kotlin + Jetpack Compose.

**Gestures on the home screen** (all configurable in-app): swipe up / down / left / right, double tap, long press.

**Actions:** open any app, app drawer, notification shade, flashlight, launcher settings, or nothing.

## Build with GitHub Actions
1. Push this project to a GitHub repo (branch `main`).
2. Open the **Actions** tab → "Build APK" → latest run → download the **GestureLauncher-debug** artifact.
3. Tag a commit `v1.0` to also publish the APK as a GitHub Release.

## Install
Unzip the artifact, copy the `.apk` to your phone, allow "install unknown apps", install, then press Home and choose **Gesture Launcher → Always**.

Defaults: swipe up = app drawer, swipe down = notifications, double tap = flashlight, long press = settings.
