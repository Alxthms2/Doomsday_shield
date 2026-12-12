# 🛡 Doomsday Shield

**Block Avengers: Doomsday spoilers on Instagram, X, YouTube Shorts, TikTok and the web, before
you see them.** Free, open source, and fully offline.

**[⬇ Download for Android (APK)](https://github.com/Alxthms2/Doomsday_shield/releases/latest/download/doomsday-shield.apk)** ·
**[Browser extension (zip)](https://github.com/Alxthms2/Doomsday_shield/releases/download/extension-latest/doomsday-shield-extension.zip)** ·
**[Website](https://alxthms2.github.io/Doomsday_shield/)** ·
**[Privacy policy](PRIVACY.md)**

---

## What it does

| | Android app | Browser extension |
|---|---|---|
| Where | Inside the real Instagram, X, YouTube (incl. Shorts), TikTok, Facebook, Threads, Reddit, Google/Discover and Chrome apps. WhatsApp, Telegram and Snapchat are opt-in | X, YouTube, Reddit, Instagram, Facebook, Threads, TikTok, Bluesky, Google/Bing/DDG, IMDb, plus any other site |
| How | A dark cover over spoiler posts, comments and Reels/Shorts | A frosted blur over spoiler posts, results and paragraphs |
| Reveal | Tap the cover | Click the blur |
| Scrolling | Swipe on a cover and the app passes the swipe through | Works as normal |

- **3 strengths:**
  - **Light:** only obvious spoilers (leaks, deaths, cameos, endings).
  - **Balanced (default):** any mention of the movie.
  - **Strict:** cast and character names too.
- **Your own words:** add anything else you want blocked.
- **Quick Settings tile** to turn it on or off in one swipe, and **Pause 1 hour**.
- **Spoilers-blocked counter.** Only the number is stored.
- An **"I've watched it"** button turns everything off.

## 🔒 Privacy: the short version

Doomsday Shield **can't** spy on you, and it's built that way on purpose:

1. **No internet permission.** The app can't send anything anywhere. Android enforces this, and you
   can see it in Settings → Apps → Doomsday Shield → Permissions.
2. **Android limits which apps it sees.** It only gets events from the apps you tick. Banking,
   email and password apps are never visible to it.
3. **It never reads text boxes or passwords.** Those are skipped in code.
4. **It stores nothing about you.** Only your settings and a single "spoilers blocked" number. Backups
   are off.
5. **Zero third-party code.** No SDKs, ads, analytics or crash reporters. The app has no
   dependencies beyond Android itself.
6. **Open source and built in public.** Every release is built by GitHub Actions from this exact
   code, with SHA-256 checksums.

Full details: **[PRIVACY.md](PRIVACY.md)**

### Why does Android show a scary warning?
Android shows the same warning for **every** app that uses the Accessibility permission. It's the
only way an app can see what's on screen inside other apps, which it needs in order to cover
spoilers. Spoiler blockers, Reels blockers and screen-time apps all use it. Because this app has
no internet permission, whatever it sees stays on your phone.

## Install: Android

1. Download **[doomsday-shield.apk](https://github.com/Alxthms2/Doomsday_shield/releases/latest/download/doomsday-shield.apk)** on your phone and open it. Allow "Install unknown apps" if asked.
2. Open **Doomsday Shield**, tap **Turn on the shield**, read the disclosure, and tap **I agree**.
3. In Accessibility, open **Downloaded apps → Doomsday Shield** and switch it **on**.
   - **Switch greyed out?** That happens on Android 13 and later for apps installed outside the
     Play Store. Go to Settings → Apps → Doomsday Shield → ⋮ → **Allow restricted settings**, then
     try again.
4. Recommended: Settings → Apps → Doomsday Shield → Battery → **Unrestricted**. Xiaomi, Oppo, Vivo
   and Samsung can otherwise stop the shield in the background.
5. Optional: add the **Spoiler shield** tile to Quick Settings.

## iPhone / iPad

iOS doesn't let any app see or cover what other apps show, so there is no iPhone version of
the Android app. The **[iPhone Spoiler Kit](https://alxthms2.github.io/Doomsday_shield/ios.html)**
gets you close:
1. **Orion browser:** Kagi's free iOS browser can install this extension from a file
   (••• → Extensions → + → Install from file). Use X, YouTube and Reddit there.
2. **In-app filters:** the kit has ready-made word lists for X Muted words, TikTok Filter
   keywords, Threads and Instagram Hidden Words, plus a list of spoiler subreddits to mute.

A native Safari version needs a Mac and an Apple Developer account. See `scripts/build-safari.sh`.

## Install: browser extension (Chrome, Edge, Brave)

1. Download and unzip **[doomsday-shield-extension.zip](https://github.com/Alxthms2/Doomsday_shield/releases/download/extension-latest/doomsday-shield-extension.zip)**.
2. Open `chrome://extensions` and turn on **Developer mode**.
3. Click **Load unpacked** and pick the unzipped folder.

Firefox, including Firefox for Android, is supported from the same code.

## Verify a download

Every release includes `SHA256SUMS.txt`, which lists the checksum of each file and the APK's
signing certificate.
```bash
sha256sum doomsday-shield.apk   # compare with SHA256SUMS.txt
```
Official APK signing certificate (SHA-256):
`B7:AE:BB:9C:17:E9:DC:6E:FE:BE:7B:4C:69:2C:9F:6B:87:31:92:B9:FF:6F:1E:6C:7F:A6:C1:BA:5F:05:30:92`

## Known limits

- The app only sees **text**. A spoiler that's purely visual, with no caption, title or label,
  can't be detected.
- On a fast fling, a cover can trail behind its post by a frame.
- There's no iPhone app: iOS doesn't let any app see or cover other apps. Use the
  [iPhone Spoiler Kit](https://alxthms2.github.io/Doomsday_shield/ios.html) instead.

## Build it yourself

```bash
./gradlew assembleDebug        # Android: app/build/outputs/apk/debug/app-debug.apk
```
The extension is the `extension/` folder: load it unpacked.

## Project layout

```
app/src/main/java/.../ShieldService.kt   what's read and how covers work
app/src/main/java/.../Terms.kt           spoiler matching rules
app/src/main/res/xml/shield_service.xml  which apps Android lets it see
app/src/main/AndroidManifest.xml         no internet permission
extension/                               browser extension
docs/                                    website + privacy page (GitHub Pages)
```

## License

MIT. See [LICENSE](LICENSE).

_Fan-made, and not affiliated with Marvel Studios or Disney. "Avengers" and "Doctor Doom" are
trademarks of their respective owners._
