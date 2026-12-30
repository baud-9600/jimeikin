<img src="screenshots/icon-512.png" width="96" alt="">

# Music Box

A music player for your own files, a Navidrome, Subsonic or Jellyfin server, YouTube Music and internet radio. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 9 or later.

| | | | |
|---|---|---|---|
| ![Songs](screenshots/1-songs.png) | ![Radio](screenshots/2-radio.png) | ![Playing](screenshots/3-player.png) | ![Music server](screenshots/4-server.png) |

## Features

- **Local music:** songs, albums, artists and playlists from folders you add.
- **Music server:** your server's library beside the files on the phone.
- **YouTube Music:** search and stream with no account.
- **Offline:** download songs, albums and playlists.
- **Radio:** browse stations by place or genre, keep favorites, or open the phone's FM tuner.
- **One queue:** mix sources, shuffle and repeat.
- **Long listening:** talks, podcasts and audiobook folders keep your place.
- **Tidy up:** edit tags and names, and group albums into collections.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- Respect artists' rights and your local laws when streaming or downloading from YouTube.
- Use https for a server reachable from outside your home. Others on the network can read plain http.
- FM needs headphones as its aerial.

## Install

Download [jimeikin.apk](https://github.com/wanderwildwood/jimeikin/releases/latest/download/jimeikin.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium). Music Box K, the same app without YouTube Music, is the edition for Mudita's InkApps portal and installs beside this one.

## Privacy

No account, no ads and no tracking. The app goes online only for what you use, such as your server, radio, YouTube, postal code lookups and MusicBrainz album details. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew :app:assembleFullRelease
```

Needs JDK 21 and Android SDK Platform 37 or later. Without a signing key of your own in `signing/`, the APK comes out unsigned. Making each edition is covered in [RELEASING.md](RELEASING.md).

## Credits and license

A fork of [CalmMusic](https://github.com/davidraywilson/CalmMusic) by [David Ray Wilson](https://github.com/davidraywilson). YouTube streams through [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) by TeamNewPipe (GPL-3.0), stations from [Radio Browser](https://www.radio-browser.info), and an idea and first version by [heavencanthandle](https://github.com/heavencanthandle/Music-box). Every library and license is in [the guide's credits](docs/GUIDE.md#credits).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
