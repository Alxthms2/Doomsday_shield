# Privacy Policy: Doomsday Shield

_Last updated: December 12, 2026. Applies to the Doomsday Shield Android app and browser extension._

**Short version:** Doomsday Shield collects nothing, stores nothing about you, and sends nothing
anywhere. It can't: the Android app has no internet permission, and the browser extension makes
no network requests. Everything happens on your own device.

## What the Android app reads, and why

Doomsday Shield uses Android's **Accessibility Service API**. That is the only way an app can see
what Instagram, X, YouTube and similar apps show on screen, so it can cover spoilers.

- **What it reads:** the text those apps show on screen (captions, titles, post text, and the
  labels apps give to buttons and videos). It reads them **only in memory**, checks them against
  a list of Doomsday-related words, and then forgets them.
- **Which apps:** only the apps you tick in the app's settings. Android enforces this limit
  itself: the app tells Android which packages it may see, and Android never sends it anything
  from other apps (banking, email, password managers and so on). Out of the box, messaging apps
  (WhatsApp, Telegram, Snapchat) are **off**.
- **What it never reads:** text boxes you type into, and password fields. They're skipped in code.
- **What it does with it:** it draws a cover over a matching post or video. When you swipe on a
  cover, the app replays the same swipe on the app underneath so scrolling keeps working. That's
  the only action it takes.

## What is stored on your device

Only your settings (on/off, strength, chosen apps, your extra words) and **one number**: how many
spoilers have been blocked. Nothing about *what* was blocked, which posts, which accounts, or
when. Backups are turned off, so even this doesn't leave the phone through cloud backup.

## What is sent anywhere

**Nothing.** The Android app has no `INTERNET` permission. The build explicitly removes it, so no
library can add it back. Android itself stops an app without that permission from opening network
connections. You can check this in Settings → Apps → Doomsday Shield → Permissions, which lists
none.

The browser extension uses `storage` (to save your settings in your browser) and `activeTab` (to
show the current site's name in the popup). It makes no network requests, has no analytics, and
works fully offline.

## No accounts, ads, analytics or trackers

There are none. No sign-up, no ad SDKs, no crash reporting, no third-party code at all: the
Android app has **zero dependencies** beyond Android itself.

## Verify it yourself

- All source code is public: https://github.com/Alxthms2/Doomsday_shield
- Every release is built by GitHub Actions straight from that source code, and the release page
  lists SHA-256 checksums for each file.
- The privacy-relevant code is in `ShieldService.kt` (what it reads), `AndroidManifest.xml` (no
  internet) and `shield_service.xml` (which apps Android lets it see).

## Turning it off

You can turn it off any time: with the switch in the app, the Quick Settings tile, or Android
Settings → Accessibility → Doomsday Shield. Uninstalling removes everything.

## Children

The app doesn't collect data from anyone, children included.

## Changes and contact

If this policy ever changes, the new version will be posted at this address and in the repository
history. For questions, open an issue at https://github.com/Alxthms2/Doomsday_shield/issues.

_Doomsday Shield is a fan-made tool and isn't affiliated with Marvel Studios or Disney._
