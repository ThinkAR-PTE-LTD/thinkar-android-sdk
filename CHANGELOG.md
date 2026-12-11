# Changelog

ThinkARKit for Android follows [semantic versioning](https://semver.org): a patch release only
fixes, a minor release adds and deprecates (a deprecated call keeps working and its warning
names the new one), and only a major release removes. Each release lists what changed for an
app.

## 2.0.5

Fixes from QA of the 2.0.4 sample apps. One error code is added; nothing is changed or removed,
so an app on 2.0.4 updates with no code changes.

- "Save a photo" on the AI Ultra now checks the glass's Camera app switch first. With the
  Camera app off the glass menu (the factory setting), the glass does not take a photo for
  this call: it opens Photo translation instead. `camera.savePhoto()` now sends nothing in that
  case and throws the new `GLASS_CAMERA_NOT_ON_MENU` error; turn the switch on with
  `camera.showOnGlassMenu(true)` (the glass restarts). Starting a video is not affected.
- While connected, the session tells the glass whether the phone is online, once a connect
  finishes and again when that changes. When the phone is offline the glass shows its
  no-network screen.

## 2.0.4

Fixes from QA of the sample apps. Nothing is added, changed or removed in the public API, so an
app on 2.0.3 updates with no code changes.

- "Save a photo" no longer opens the glass's Photo translation window. The glass sends the
  saved photo to the phone, and photo translation took it as its own and showed "Couldn't
  translate this photo". A photo that arrives while a save is in progress now goes to no one.
- Docs: the live stream docs say that the glass shows a stream, and text sent with `show`,
  only on its Livestream page, which the wearer opens on the glass.

## 2.0.3

New calls for partner apps: photo translation, the glass album and the Camera menu switch, and
the live stream's video and sound. Nothing is changed or removed, so an app on 2.0.2 updates
with no code changes.

- Photo translation is public: `GlassClient.photoTranslation`, checked with
  `GlassCapability.PHOTO_TRANSLATION`. The wearer takes a photo in the glass's Photo
  Translation window; `events` hands the app each photo (`PhotoReceived`, with its shot id,
  JPEG and size) and says when the window opens and closes. The app translates the photo with
  its own server and answers with `send(lines, shotId)`, up to 20 `GlassTranslatedLine`s.
  `setStatusTexts(texts)` sets the pending and failed lines the glass shows by itself; they are
  English until set.
- The glass album is public: `GlassClient.album`, checked with `GlassCapability.ALBUM`.
  `counts()` and `countUpdates` say how many photos and videos the glass saved (with
  `camera.savePhoto()` and `startVideo()`, or by the wearer). `copyToPhone(directory, network,
  onCopied, progress)` copies them to the phone over Wi-Fi and returns a
  `GlassAlbumCopyResult`; the glass deletes each file once it has sent it. Cancel the coroutine
  to stop: it returns what was copied so far.
- `camera.isOnGlassMenu()` and `camera.showOnGlassMenu(shown)` are public: they show or hide the
  glass's Camera app. Changing it restarts the glass.
- The live stream hands the app its video and sound, to send on to the app's own server:
  `liveStream.frames` is each H.264 frame as the glass sends it (`GlassLiveStreamFrame`:
  Annex-B `data`, `timestamp`, `isKeyframe`), and `liveStream.audio` is the glass's sound as
  16 kHz mono 16-bit PCM (`GlassLiveStreamAudio`). Both flow only while a stream runs, and a
  collector that falls behind loses the oldest. `audio` needs the app's `RECORD_AUDIO` grant,
  which the app declares and asks for itself; the library's manifest still does not add it.
  ThinkARKit itself still sends nothing to any server.

## 2.0.2

Fixes from testing 2.0.1 on the AI Ultra glasses, with no AI agent running.

- `GlassClient.takePhoto()` comes about 5 seconds sooner: the glass runs the camera only once
  told the command is done, and ThinkARKit now tells it.
- `GlassCamera.savePhoto()` sends what the ThinkAR app sends for "take a photo". The command
  it used fired whichever tab the glass's camera screen was on, so after a video it started
  another video.
- A volume change from `set(GlassSetting.Volume(...))` shows its widget at once, as brightness does, rather
  than about 5 seconds later.
- `GlassClient.hasNotificationAccess()` and `GlassClient.openNotificationAccessSettings()`:
  check whether the user allowed ThinkARKit's notification listener, and open the system
  screen where they allow it. Text and app notifications reach the glass only once they have.
- The volume and brightness widgets close by themselves about 3 seconds after a change. The
  glass never closes them on its own. A widget is left alone once the glass has moved to
  another screen, or another card has gone up over it.

## 2.0.1

Version 2.0.0 was published and withdrawn before anyone used it; its tag can't be reused,
so the first release is 2.0.1.

The first release of ThinkARKit for Android, the Android twin of ThinkARKit for iOS, for the
AI Ultra glasses. It starts at major version 2 so the two always share it: ThinkARKit
2.x on either platform is the same API generation. Install and set up: the partner guide.

- `ThinkAR.configure` (a logger, your own notification listener), then `GlassClient.shared`
  for scan, bind, connect, auto-reconnect, one link state, the battery, stored glasses and
  sign-out (`clearLocalData`), and the glass's settings: `state.settings` holds them, and
  `set(...)` changes one (brightness, automatic brightness, volume, the name, text and app
  notifications, the eyes the display shows on, screen-off time, raise to wake, sleep when
  looking down, brighten when worn, and pause audio when taken off).
- `ConnectedGlass.capabilities`: what the connected glass can do, by its model and firmware,
  so an app shows only the features and settings that glass has.
  `ConnectedGlass.isSupported` says whether this release supports the glass (AI Ultra
  glasses); on any other glass the capabilities are empty.
- Canvas mode (`GlassClient.canvas`) on the glass's canvas firmware: text, lines, boxes and
  pen strokes, and `show` to redraw a whole drawing, paced so the glass drops none.
- Pictures on the display (`GlassClient.display.show`): ThinkARKit shrinks a picture bigger
  than 640 x 480 to fit, turns it into 256 greys and sends it. The wearer closes it with a
  double tap and the glass never says so, so after a picture shows, the next `show` is
  refused until the app calls `display.markClosed()`; `display.pictureMayShow()` says whether
  that is so. Check `DISPLAY_IMAGE`.
- Photos: `GlassClient.takePhoto()` returns a JPEG from the glass camera, as on iOS. Check
  `PHOTO`.
- The camera (`GlassClient.camera`): start a video, take a photo the glass keeps, and read
  and set the video length (1 to 180 s, keeping the glass's other camera settings). The phone
  cannot stop a video; it stops at its length or on a tap. Check `CAMERA`.
- Live video from the glass camera over Wi-Fi (`GlassClient.liveStream`): check the glass can
  join a network, start and stop a stream, follow its status (phase, frames a second, size,
  time, why it failed), show a line of text on the glass while it streams, let the wearer
  start one from the glass, and put the Livestream app on the glass menu (no restart).
  `GlassLiveStreamView` shows the picture. Check `LIVE_STREAM`.
- `GlassSetting.Volume` also moves the phone's media volume to the same level while media
  plays to the glass, so the new level is heard at once, as on iOS. With media on other
  headphones the phone's volume is left alone until media plays to the glass again, and then
  it moves to the level chosen.
- A call waiting on the glass when the link drops fails at once with
  `DISCONNECTED_UNEXPECTEDLY`, rather than at the end of its timeout.
- Typed errors (`ThinkARException` with a `ThinkARErrorCode`, the same codes as iOS).
- No server code: nothing in the library talks to a server.
- `com.thinkar:thinkarkit-android-testing`: a fake glass and frame builders for your tests.
