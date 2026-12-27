# FocusLock Step 1 Implementation Plan

**Goal:** Prove that a personal app can reliably block Instagram on a Redmi Note 11 Pro+ 5G.

**Architecture:** An accessibility service checks which app windows are visible and covers Instagram with a full-screen accessibility overlay. The show/hide decision is a pure function with unit tests. An overlay is used, not an activity, because Xiaomi restricts activities opened from the background.

**Tech stack:** Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.9, JUnit 4. minSdk 30, targetSdk 34.

## Constraints
- No internet permission, no account. Everything stays on the phone.
- In step 1 Instagram is blocked whenever the service is on. No schedule or unlock yet.
- Never cover the lock screen or an incoming call.

## Review focus
- Lock screen: overlay must go away so the phone can be unlocked.
- Window with an unreadable package: keep the current state, so the overlay does not flicker.
- Split screen: block if either app is Instagram.
- Picture-in-picture: must not cover the whole phone.
- Service killed by Xiaomi: the app must say so, rather than claim it is working.

## Tasks
- [x] 1. `BlockPolicy.shouldCover(visibleApps: List<String?>, locked: Boolean, covering: Boolean): Boolean`, tests first
- [x] 2. `BlockerService` (window checks, overlay) and `MainActivity` (status, settings shortcuts)
- [x] 3. `./gradlew testDebugUnitTest lintDebug assembleDebug` passes
- [x] 4. On the Redmi: Instagram is covered; Back to focus goes home; calls and unlocking work
- [ ] 5. On the Redmi: still blocks after one hour locked, and after a reboot

If task 5 fails after Autostart and battery settings are set, stop and rethink before step 2.

## Version 0.2 (2026-12-27)
Built together after step 1:
- Duration picker (5 min to 4 h). This replaces the fixed weekly schedule.
- App list. Apps are blocked unless switched off; phone, home screen, clock and settings are never blocked.
- 10-word reason, no pasting, opens one app or site for 5 minutes. Ending early also needs a reason.
- Do Not Disturb during a session, except calls, alarms and media. Previous settings are restored.
- Site blocking in Chrome, reason log and setup check.

Tried on the phone in short sessions. Still to check: one hour locked, and a restart.

## Device findings (HyperOS 1, Android 13)
- Recent apps "clear all" (`OneKeyClean`) kills the service unless FocusLock is locked in recent apps.
- With Autostart off it stays dead. With Autostart on it was running again within seconds.
- Both settings are required. The Setup screen explains them.
