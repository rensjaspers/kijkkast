# Kijkkast

Android TV client for a Jellyfin server at home. Kotlin, Compose for TV, Media3, Jellyfin SDK.
The UX rules are in `docs/ux.md`. Change that file together with the behaviour.

## Structure

- `domain`: pure Kotlin. Library tree, queue, channels, search. No Android, no display text. Unit tested.
- `data`: Jellyfin and local storage.
- `playback`: ExoPlayer and the two ways to play, `QueuePlayback` and `ChannelPlayback`.
- `ui`: one presenter (state and remote keys) and one screen (Compose) per feature. Composables are the templates. Choosing
  a color, icon or sentence for a screen happens in the `...Look` object below it, not in loose functions.

The whole app is one focus target. `RemoteInput` turns key events into `RemotePress`, `ShellViewModel` routes them to the
active presenter, and the presenter decides what is selected. Do not add focusable composables, except on the login screen,
which needs the system keyboard.

The full library is held in memory. That keeps columns and search instant for the few thousand videos this is made for.

Channels and their progress are stored on the server in the user's display preferences, so they survive a reinstall.
`default_lineup.json` is the starting lineup, here with example folders. This repository is public: keep real folder names,
addresses and screenshots of a real library out of it. `kijkkast.assets` points to a folder with your own
`default_lineup.json`, which replaces the example in release builds. A source is a folder path; new folders under it join the channel by themselves.

Work that belongs to one login (reporting, saving) runs in `SessionWork`. Ending a session goes through one path,
`ShellViewModel.endSessionWork`, so nothing of the previous user can reach the next one.

`Library.structure` stays the same object while only watch states change. Search index and programmes are kept as long as it
is the same; build anything else that is expensive on a background thread and keep it the same way. `ChannelOverviewRepository`
has the programmes and channels for Start, Tv and the channel editor.

A Tv channel plans in memory (`AiringPlan`) and stores the plan only when the picture is there.

## Jellyfin SDK 1.9

- `SessionApiClient` moves every request to a background thread: the SDK reads the response body on the calling thread, and
  Android ends the app for that on the main thread. This only shows in release builds.
- `PlaybackInfoReader` reads playback info itself: the SDK requires `MediaStream.IsOriginal`, which 10.11 servers do not send.

Try to remove both when the SDK is updated.

## Build and test

Needs JDK 17, the Android SDK (platform 37.2) and a `local.properties`:

    sdk.dir=...
    kijkkast.serverUrl=http://<server>:8096
    kijkkast.assets=...              # optional folder with your own default_lineup.json, release builds only
    kijkkast.keystore=...            # release builds only
    kijkkast.keystorePassword=...    # release builds only

    ./gradlew :app:testDebugUnitTest :app:lintDebug
    ./gradlew :app:assembleRelease

Keep using the same keystore, otherwise the TV refuses the update.

## Test server

    python3 testserver/generate_library.py <folder>/media
    docker run -d --name kijkkast-test-jellyfin -p 127.0.0.1:18096:8096 -v <folder>/config:/config -v <folder>/media:/media:ro jellyfin/jellyfin:10.11.6
    python3 testserver/configure_server.py http://127.0.0.1:18096

User `test`, password `test`. All videos are synthetic. An emulator reaches it at `http://10.0.2.2:18096`.

## Install on the TV

    adb connect <tv>:5555
    adb install -r app/build/outputs/apk/release/app-release.apk
    adb shell cmd package compile -m speed -f nl.rensjaspers.kijkkast

Without the last command Android interprets the app for the first days, which makes scrolling less smooth. Run it after every
install, when nobody is watching.
