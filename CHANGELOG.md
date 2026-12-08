# Changelog

ThinkARKit for Android follows [semantic versioning](https://semver.org): a patch release only
fixes, a minor release adds and deprecates (a deprecated call keeps working and its warning
names the new one), and only a major release removes. Each release lists what changed for an
app.

## 2.0.0

The first release of ThinkARKit for Android, the Android twin of ThinkARKit for iOS. It
starts at 2.0.0 so the two always share the major version: ThinkARKit 2.x on either
platform is the same API generation. Install and set up: the partner guide.

- `ThinkAR.configure`, then `GlassClient.shared` for scan, bind, connect, auto-reconnect, one
  link state, battery and settings, the teleprompter, navigation, contacts, screenshots,
  firmware updates and device logs from files, and the glass microphone as a flow.
- Teleprompter voice follow on the Ultra (`TeleprompterMode.VOICE`): ThinkARKit listens and
  scrolls the script to where the wearer is reading, the same as iOS.
- `ConnectedGlass.capabilities`: what the connected glass can do, by its model and firmware,
  so an app shows only the features and settings that glass has.
- Canvas mode (`GlassClient.canvas`) on V1 and on the Ultra's canvas firmware: text, lines,
  boxes and pen strokes, and `show` to redraw a whole drawing, paced so the glass drops none.
- On a Bach (V1) glass, App notifications also covers apps the glass doesn't list, and stays
  on after the glass restarts: ThinkARKit puts the switch back on every connect.
- `GlassSetting.Volume` on the Ultra also moves the phone's media volume to the same level
  while media plays to the glass, so the new level is heard at once, as on iOS. With media on
  other headphones the phone's volume is left alone until media plays to the glass again,
  and then it moves to the level chosen.
- A call waiting on the glass when the link drops fails at once with
  `DISCONNECTED_UNEXPECTEDLY`, rather than at the end of its timeout.
- Typed errors (`ThinkARException` with a `ThinkARErrorCode`, the same codes as iOS).
- No server code: nothing in the library talks to a server.
- `com.thinkar:thinkarkit-android-testing`: a fake glass and frame builders for your tests.
- A teleprompter page session on V1 glasses (`GlassClient.teleprompter.startPages`), as on iOS.
  With `autoTurn` it turns the pages on its own at that speed; a V1 has no timer of its own.
  It sets the page font, lays the script out for the glass's page area, shows the first page
  and starts the session, then turns the page on each tap of the wearer. `TeleprompterPageRun`
  has the pages, `state` and `states` (`Showing(page, of)`, then `Ended`), `flip` and `stop`.
  The run ends when it is stopped, the wearer leaves the teleprompter, the session stops
  another way, or the link is lost; after a reconnect ThinkARKit makes on its own, it sets the
  glass up again on the same page. Starting a run stops the last one (on iOS a run nobody holds
  stops by itself; the JVM has no such hook), and `stop` sends nothing once a run has ended.
  It throws `INVALID_ARGUMENT` when nothing in the script can
  be drawn, and `OPERATION_NOT_SUPPORTED_BY_DEVICE` on the Ultra, which has no page fonts.
  For your own paging, `GlassTeleprompter.screenSize` and `fonts` read the glass, and
  `TeleprompterPages` splits a script into pages with the same layout as iOS.
- A picture on the glass display (`GlassClient.display`) on V1 glasses: `show` any `Bitmap`
  and ThinkARKit fits it to the 640 x 480 display in 16 greys; `close` takes the glass to
  its menu, where Back works. One picture goes at a time, and of several waiting only the newest is
  sent. `ConnectedGlass.capabilities` has the new `DISPLAY_IMAGE`.
- Pictures on the Ultra display too (`GlassClient.display.show`): ThinkARKit shrinks a picture
  bigger than 640 x 480 to fit, turns it into 256 greys and sends it as the firmware's image
  push asks. The wearer closes it with a double tap and the glass never says so, so after a
  picture shows, the next `show` is refused until the app calls `display.markClosed()`;
  `display.pictureMayShow()` says whether that is so. `display.close()` throws on an Ultra. `DISPLAY_IMAGE` is set on every glass.
- `GlassClient.microphone()` turns the glass microphone on itself, on V1 and Ultra, so
  audio flows with no AI screen open; it turns it off when the last collector leaves.
  `ConnectedGlass.capabilities` has the new `MICROPHONE` on every glass.
- The glass AI screen with no AI server (`GlassClient.aiScreen`), on V1 and Ultra: open it
  (with the glass mic off, or listening), set its status, show the reply as your own AI writes it, show weather,
  news, sports and stock cards, and close it (a V1 goes to its menu). `ConnectedGlass.capabilities` has the new
  `AI_SCREEN` on every glass, and `AI_SCREEN_STATUS` on V2 glasses, which show the status (V1
  draws its own animation). On an Ultra, close clears the reply or card and stays on the AI screen, every status but listening sets tap-to-talk so idle and done take effect, and a brightness change shows the glass's brightness card while the AI screen is open.
- A photo from the glass camera, back on the phone as JPEG (`GlassClient.takePhoto`), as on
  iOS. Check `PHOTO`.
- The Ultra camera (`GlassClient.camera`): start a video, take a photo the glass keeps, read
  and set the video length (1 to 180 s, keeping the glass's other camera settings), and put
  the camera on the glass menu (the glass restarts). The phone cannot stop a video; it stops
  at its length or on a tap. `ConnectedGlass.capabilities` has the new `CAMERA` on glasses
  with a camera.
- Live video from the Ultra camera over Wi-Fi (`GlassClient.liveStream`): check the glass can
  join a network, start and stop a stream, follow its status (phase, frames a second, size,
  time, why it failed), show a line of text on the glass while it streams, and let the wearer
  start one from the glass, and put the Livestream app on the glass menu (no restart).
  `GlassLiveStreamView` shows the picture.
  `ConnectedGlass.capabilities` has the new `LIVE_STREAM` on glasses with a camera.
- Photos and videos copied from the Ultra to the phone over Wi-Fi (`GlassClient.album`): ask
  how many the glass holds, then `copyToPhone` into a folder, with progress, each file as it is
  saved, and a typed result (file, cover, time taken, length, size, whether it arrived whole,
  and why a copy stopped early). The glass deletes each file it sends, so the copies are the
  only ones. Cancel the coroutine to stop. `ConnectedGlass.capabilities` has the new `ALBUM`
  on glasses with a camera.
  An empty (0-byte) file on the glass is counted in `failed`, not copied.
  Cancelling returns what was copied, with the stop `CANCELLED`, as on iOS.
  `album.countUpdates` follows the counts the glass reports, so a screen stays right after a
  copy without asking again. It gives `null` while no Ultra is linked, and again when it goes.
- `GlassClient.perform`: make the glass act as if the wearer had used its touch bar or button
  (swipe, tap, double tap, long press, home button), on V1 and V2 glasses, the Ultra included.
  `GLASS_CONTROLS` is set on every V2 glass.
- `GlassClient.gestures`: what the wearer does on a V1 glass (home, back, confirm, tap), with
  the glass screen it happened on. V1 reports it from its navigation screens; the Ultra
  keeps its taps. `ConnectedGlass.capabilities` has the new `GLASS_GESTURES` on V1.
