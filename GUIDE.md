# ThinkARKit for Android

The Android SDK for the ThinkAR AI Ultra glasses: scan, bind and connect a glass over
Bluetooth, read its battery, read and change its settings, draw on its display, show a
picture there, take photos and videos, and stream live video from its camera. ThinkARKit
talks only to the glasses. It sends nothing to any server; anything that needs one (an AI
assistant, translation) is yours to build on your own backend with the device calls.

This page is the partner guide. The full API reference is the javadoc jar published with
each version (Android Studio shows it inline).

## Requirements

| | |
| --- | --- |
| minSdk | 24 |
| compileSdk | 36 or newer |
| Kotlin | 2.1.20 or newer (the library is built for Kotlin 2.1) |
| Android Gradle plugin | 8.12 or newer |
| Java | 17 bytecode |

## Install

Add the repository, then the library at one exact version.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.thinkar.com")
            content { includeGroup("com.thinkar") }
        }
    }
}
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation("com.thinkar:thinkarkit-android:X.Y.Z")
}
```

The repository needs no account or token. Each artifact is GPG-signed; the public key is
`thinkarkit-android-signing-key.asc` in `ThinkAR-PTE-LTD/thinkar-android-sdk`, and its
fingerprint is in that repository's README. A published version is never changed, so a build
that resolves `X.Y.Z` today gets the same bytes next year.

The library ships its own R8 rules: you add none.

## Start

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ThinkAR.configure(this, ThinkAROptions(logger = ThinkARLogcatLogger()))
    }
}

// Anywhere after configure:
val glasses = GlassClient.shared
lifecycleScope.launch {
    glasses.state.collect { state -> render(state.link, state.glass) }
}
lifecycleScope.launch {
    val found = glasses.scan().first { it.isNotEmpty() }
    glasses.connect(found.first().id)
}
```

Every call that can fail throws `ThinkARException` with a `ThinkARErrorCode`.

## Permissions

ThinkARKit's manifest adds what the Bluetooth link needs, merged into your app:
`BLUETOOTH_SCAN` (with `neverForLocation`) and `BLUETOOTH_CONNECT` on Android 12 and newer;
`BLUETOOTH`, `BLUETOOTH_ADMIN` and `ACCESS_FINE_LOCATION` on Android 11 and older only
(`maxSdkVersion="30"`), where scanning needs location; `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_CONNECTED_DEVICE` and `WAKE_LOCK`. Live video and the album add
`ACCESS_NETWORK_STATE` and `INTERNET`: the phone watches its own Wi-Fi and opens a socket to the
glasses on it. Android asks `INTERNET` for any socket, a local one too; ThinkARKit reaches no
server. Both are granted at install. While connected, ThinkARKit tells the glass whether the
phone is online (read with `ACCESS_NETWORK_STATE`); when it is offline the glass shows its
no-network screen.

The manifest also declares three foreground services of type `connectedDevice` (the link,
plus two for features not public in this release, which start only when those features run),
and a `<queries>` entry for the phone's speech recognition service, which a feature not
public yet uses. Neither adds a permission. There is no `RECORD_AUDIO` in the library's
manifest. Only the live stream's `audio` needs it: an app that reads it declares
`RECORD_AUDIO` and asks for it at run time, since the sound is the wearer's voice.

You ask for the Bluetooth ones at run time before the first scan: `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT`
on Android 12 and newer, `ACCESS_FINE_LOCATION` on older versions. Without them `scan()` and
`connect()` throw `BLUETOOTH_PERMISSION_DENIED`.

Showing phone notifications on the glass needs one more step, only if you use it.

### Showing phone notifications on the glass

To relay the phone's notifications (`GlassSetting.AppNotificationRelay`, `SmsRelay`),
declare ThinkARKit's listener. It is not in the library's manifest, so no app is listed under
the phone's notification access unless it asks to be:

```xml
<service
    android:name="com.thinkar.kit.glass.session.ThinkARNotificationListener"
    android:exported="true"
    android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
    <intent-filter>
        <action android:name="android.service.notification.NotificationListenerService" />
    </intent-filter>
</service>
```

Then, while a relay is on and `GlassClient.shared.hasNotificationAccess()` is false, send the
wearer to the system screen to grant it with `GlassClient.shared.openNotificationAccessSettings()`,
and read it again when your screen comes back. Until they grant it, nothing is relayed.

Already have a listener your users granted? Keep its class name: make it a subclass of
`ThinkARNotificationListener`, declare it instead, and pass it as
`ThinkAROptions(notificationListener = YourListener::class.java)`. ThinkARKit asks Android to
bind that class again when an app update drops it.

## Foreground service and Google Play

While a glass is connected, ThinkARKit keeps the link alive in a foreground service of type
`connectedDevice`, with a quiet notification. On Android 13 and newer ask for `POST_NOTIFICATIONS` so the
notification shows (the service runs either way).

Play asks every app that targets Android 14 or newer to declare each foreground service type
it uses (Play Console > App content > Foreground service permissions). For
`connectedDevice` you can use this text:

> The app keeps a Bluetooth connection to the user's ThinkAR smart glasses while they wear
> them, so that the glasses keep showing notifications and the app's content while the
> phone's screen is off or another app is in front. The service starts when the user connects their glasses and stops when they
> disconnect.

Play also asks for a short video. Record it on a phone: connect the glasses in your app,
show the ongoing notification, switch to another app or turn the screen off, show the glasses
still working (a notification arriving on them, for example), then disconnect and show the
notification gone. Change the text to match what your app does with the glasses.

## Data safety (Google Play)

ThinkARKit has no server and no analytics: what it reads stays between the phone and the
glasses, over Bluetooth. What you declare in Play's Data safety form depends on what *your*
app does with the data. The data ThinkARKit handles for you:

| Data | When | Where it goes |
| --- | --- | --- |
| Photos | `takePhoto()` | from the glass camera to your app, in memory |
| Photos and videos the glass saved | `album` | from the glass to the folder your app names, over your Wi-Fi network; the glass deletes its copies as it sends them; the network name and password you pass, to the glass, in memory only |
| Live video | `liveStream` | from the glass camera to `GlassLiveStreamView`, over your Wi-Fi network; the network name and password you pass, to the glass, in memory only |
| Live video and sound for your app | `liveStream.frames`, `liveStream.audio` | the stream's H.264 video and the wearer's voice as PCM, to your app, in memory; what your app sends to its own server is yours to declare |
| Photos to translate | `photoTranslation` | from the glass camera to your app, in memory; what your app sends to its own translation server is yours to declare |
| Notifications and SMS | the relays, if you declare the listener | the title and text, to the glass |
| Glass identity | bind and connect | the glass's id, its pairing token and the user id you pass, stored on the phone in encrypted shared preferences |

`clearLocalData()` deletes what ThinkARKit stored on the phone; call it when a user signs out.

## Staying connected in the background

Some phone makers (Samsung, Xiaomi, OnePlus and others) stop background apps more than
Android does, even with a foreground service, which drops the link. If your users report
that, point them at their phone's battery settings to let your app run unrestricted
(<https://dontkillmyapp.com> lists the steps by maker), or ask for
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` if your app qualifies under Play's policy.

## Versions

Semantic versioning: a patch fixes, a minor release adds API and deprecates (the old call
keeps working and its warning names the new one), and a major release removes, only after a
deprecation. Declarations marked `@ThinkARInternalApi` are not part of that promise: they are
for ThinkAR's React Native SDK, which pins one exact version.
