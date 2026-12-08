# ThinkARSample

A small Jetpack Compose app on ThinkARKit for Android's public API, one screen per feature:
scan and connect, the glass and its settings, the teleprompter, the microphone, the AI screen,
glass controls, the canvas, pictures, photos and the camera, live stream, the album, screen
capture, firmware updates and the log. It uses the ThinkARKit release this folder was
published with, from maven.thinkar.com, the same library your app gets.

## Run it

1. Open this folder in Android Studio (JDK 17 or later).
2. Run it on an Android phone (Android 9 or later). Bluetooth needs a real phone; the
   emulator has none.
3. Put your glasses in pairing mode and tap Scan.

From a terminal: `./gradlew installDebug` with the phone connected.
