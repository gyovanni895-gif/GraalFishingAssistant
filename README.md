# Graal Fishing Assistant

Android prototype for a user-controlled fishing helper.

## Version 0.2.0

This version adds an opt-in Android MediaProjection screen-capture session.
The user must approve the Android screen-sharing prompt each time a session is started.
A foreground notification remains visible and includes a stop action. The app consumes
frames only to validate that capture is running; it does not save screenshots, send taps,
move the player, or detect fishing bites yet.

## Current capabilities

- Android application shell and status screen.
- User-initiated screen capture using Android MediaProjection.
- Foreground service and persistent notification while capturing.
- Stop button in the app and stop action in the notification.
- Frames are immediately closed and are not stored.

## Next development steps

1. Validate capture start/stop on the target Android device.
2. Add visual bite detection using captured frames, initially in observation-only mode.
3. Add configurable movement detection and safety interlocks.
4. Consider any game-rule restrictions before implementing input automation. The app will not auto-cast.

## Build

The GitHub Actions workflow builds a debug APK when code is pushed to `main`, or when
manually started from the Actions tab.

## Permissions and privacy

The app declares the Android foreground-service permissions required for MediaProjection and requests notification permission on Android 13+ so the user can access the notification stop action.
It does not request accessibility-service access or overlay permission in this version.
Android displays its own consent dialog before each capture session. Captured frames are
not written to disk or transmitted over the network.

Automation may be restricted by the game's rules. Check the game's current terms before
using future automation features.
