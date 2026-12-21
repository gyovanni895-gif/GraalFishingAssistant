# Graal Fishing Assistant

Android prototype for a user-controlled fishing helper.

## Current status

Version 0.1.0 is only a buildable Android shell. It does **not** yet capture the screen, detect a bite, or send touches. Those capabilities will be added and tested in later versions.

## Build

The GitHub Actions workflow builds a debug APK when code is pushed to `main`, or when manually started from the Actions tab.

## Safety and permissions

The app currently requests no special permissions. Future screen capture and accessibility features will require explicit Android system consent and will be opt-in. The assistant is intended to wait for the user's manual cast, stop if movement is detected, and never auto-cast.

Automation may be restricted by the game's rules. Use at your own risk and check the game's current terms.
