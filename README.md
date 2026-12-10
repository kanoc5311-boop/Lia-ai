# Lia AI

Status: Parts 01-06 and the received portion of Part 07. **Not yet compiled against the Android SDK.**

## Build
    ./gradlew assembleDirectDebug assemblePlayDebug
    ./gradlew testDirectDebugUnitTest testPlayDebugUnitTest

Needs JDK 17+ and Android SDK platform 36 (set `sdk.dir` in `local.properties`).
Release signing: create a git-ignored `keystore.properties` with
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`.

The Gemini API key is typed in the app. It is never stored in this repository.

## Deviations from the brief
- Live model is `gemini-3.8-live`; the named 3.1 preview was retired on 17 Nov 2026.
  Tools are declared `BLOCKING` because 3.8 defaults to non-blocking.
- Barge-in: the echo guard mutes the mic during playback, so you can only interrupt with
  wired or USB headphones. On loudspeaker and Bluetooth, wait for the reply to finish.
- A turn ends when queued audio has finished playing, not when the last chunk arrives.
- Playback is written on its own thread so "interrupted" is not delayed.
- The reconnect counter resets after a connection stays up for 30 s.
- Direct `message_contact` only opens the composer. Auto-Send is not implemented because the
  brief was cut off in the middle of that rule.
- "Ask before irreversible taps" is currently a prompt instruction, not enforced in code.
- Android blocks background activity starts: when the app is not visible (and has no overlay
  or accessibility access) tools return `blocked_open_the_assistant_app_first`.
- `build_website` is not declared until the Website Forge exists.
- AccessKeyManager, OverlayEdgeGlowController and FlavorRoutes are empty placeholders.
- `ui/TestScreen.kt` is a temporary console, not the final design.
