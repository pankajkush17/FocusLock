# FocusLock

An Android app that blocks distracting apps and websites for as long as you choose. If you want to open one anyway, you have to type out why.

FocusLock has no account, no ads and no internet permission. Everything it saves stays on your phone.

## What it does

- **Focus sessions:** drag the tank to set 5 minutes to 4 hours. It drains as the session runs.
- **App blocking:** every app is blocked unless you allow it, including apps you install later. Phone, home screen, clock and settings are never blocked.
- **Website blocking:** a separate on/off switch. While it's on, listed sites and their subdomains are covered in Chrome, with or without a focus session.
- **Typed reasons:** opening something blocked takes at least 10 typed words, with no pasting. It then opens for 5 minutes. Ending a session early also needs a reason.
- **Paused notifications:** notifications are hidden until the session ends. Calls, alarms and media still come through, and your earlier Do Not Disturb settings are restored afterwards.
- **Your reasons:** a list of everything you typed, so you can see what pulls you away.

FocusLock adds friction. It isn't a lock you can't get out of: you can still turn it off in Android settings.

## Install

You need Android 11 or later, JDK 17 and the Android SDK (platform 35).

1. Create `local.properties` with the path to your SDK, or set `ANDROID_HOME`:

   ```properties
   sdk.dir=/path/to/Android/sdk
   ```

2. Turn on USB debugging on the phone, connect it, then run:

   ```bash
   ./gradlew installDebug
   ```

3. Open FocusLock and follow the Setup screen.

### Permissions

| Permission | Why it's needed |
|---|---|
| Accessibility | To see which app or website is open, and cover it if it's blocked |
| Do Not Disturb access | To pause notifications during a session |
| Notifications | To show the session status and help the app keep running |
| Exact alarms | To end the session on time while the phone is asleep |

### Xiaomi, Redmi and POCO phones

These phones stop background apps aggressively. FocusLock needs all three of these:

- **Autostart** turned on
- **Battery saver** set to **No restrictions**
- FocusLock **locked in recent apps**: long-press its card and tap the lock

Without the first and last, "clear all" stopped blocking during testing.

## How it works

An accessibility service looks at the app windows on screen and, in Chrome, the address bar. If something is blocked, it draws a full-screen cover over it. On a blocked website the cover sits below the address bar, so you can still go somewhere else.

| File | What it's for |
|---|---|
| `BlockPolicy.kt` | Decides what to cover. Plain Kotlin with no Android code, so it's easy to test |
| `BlockerService.kt` | Watches the screen and shows the cover |
| `BlockScreen.kt` | The cover and the typed-reason form |
| `FocusSession.kt` | Starts, ends and restores sessions |
| `QuietMode.kt` | Pauses and restores notifications |
| `ui/` | The app's screens, in Jetpack Compose |

Run the tests and checks with:

```bash
./gradlew testDebugUnitTest lintDebug
```

## Status

Tested on one phone, a Redmi Note 11 Pro+ 5G with Android 13 and HyperOS 1, in short sessions. Blocking after an hour locked and after a restart hasn't been confirmed yet.

Known limits:

- Websites are only blocked in Chrome, not in other browsers.
- Apps can be set to ignore Do Not Disturb. Their notifications will still come through.
- Nothing is covered during a call, so that you can always answer.
