# Doomsday Shield for Android

This app covers Avengers: Doomsday spoilers **inside the real apps**: Instagram (feed, Reels,
Stories), X, YouTube (including Shorts), TikTok, Facebook, Threads, Reddit, the Google app and
Discover feed, and Chrome. You can also turn it on for WhatsApp, Telegram and Snapchat.

## How it works
- An Accessibility Service reads the text each chosen app shows on screen: captions, titles,
  tweet text and the labels on video cards. This happens only in the phone's memory.
- A post, card, comment or reel that matches gets a dark green cover drawn over it. Covers use
  `TYPE_ACCESSIBILITY_OVERLAY`, so the app doesn't need the "draw over other apps" permission.
- **Tap** a cover to reveal that one item.
- **Swipe** on a cover and the app replays your swipe on the app underneath with
  `dispatchGesture`, so scrolling keeps working.
- A matching Reel or Short fills the screen with a cover. Swipe up to skip it.
- The matching rules are the same as the browser extension's (Light, Balanced or Strict, plus
  your own words). They're in `Terms.kt`.
- The app has no internet permission and no dependencies. It's plain Android and Kotlin.

## Get an APK (no Android Studio needed)
1. Push this folder to a new GitHub repo.
2. GitHub then runs **Actions → Build APK** automatically. You can also start it by hand with
   "Run workflow".
3. Download the `doomsday-shield-apk` artifact when it finishes, and unzip it to get `app-debug.apk`.
4. Send the APK to your phone and install it. You'll need to allow installing from unknown sources.

## Or build locally
Open the folder in Android Studio (Ladybug or newer) and press Run.
You can also build from the command line with `./gradlew assembleDebug`.

## Turning it on
1. Open Doomsday Shield, tap **Turn on the shield**, then agree to the disclosure.
2. In Accessibility, find Doomsday Shield. It may be under "Downloaded apps" or "Installed
   apps". Turn it on.
3. **The switch is greyed out?** Android 13 and later restricts sideloaded apps. Go to
   Settings › Apps › Doomsday Shield › ⋮ › **Allow restricted settings**, then try step 2 again.
4. On Xiaomi, Oppo, Vivo and Samsung, the battery saver can turn off accessibility services. Set
   Battery for Doomsday Shield to "Unrestricted" or "No restrictions".

## Known limits
- The app only sees text. A video's *visual* spoiler with no caption, title or label can't be
  detected. On Reels and Shorts, captions and on-screen labels usually give them away.
- Covers are redrawn about every 30–90 ms while you scroll. On a fast fling a cover can trail
  the post by a frame or two.
- Instagram splits a feed post into rows. When a caption matches, the 2 rows above it (the media
  and the header) are covered as well.
- iOS can't be supported. Apple doesn't let any app read or cover other apps' content. On an
  iPhone the only option is the Safari/web version of these sites.

## Publishing on Google Play
This app is **not** an accessibility tool under Play's definition, so you'll need to:
- Keep the in-app disclosure that's shown before the settings open. It's already built in.
- Fill in the **Accessibility API declaration** in Play Console (App content), including a short
  video that shows the disclosure and the feature.
- Expect a slower review. Similar apps that cover Reels and Shorts are on Play under the same
  rules.

Package name: `com.doomsdayshield.app`. Change `applicationId` before you publish if you want
your own.
