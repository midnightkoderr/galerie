# Galerie

An offline photo and video gallery for Android. It has no internet permission, no ads, no tracking and no proprietary libraries.

**Requirements:** Android 11 or later on a 64-bit ARM (arm64-v8a) phone.

**Download:** get the signed APK from [Releases](https://github.com/midnightkoderr/galerie/releases).

## Features

### Browse

- Tabs for Photos, Videos, Albums, Favourites and Search. Videos, Favourites and Search can be hidden.
- Grid with 1 to 5 columns, optional day headings and rounded corners
- Albums as a list or in 2 to 4 columns
- Sort by newest, oldest, recently modified, largest or name
- Search by file or album name, and filter the results by photos, videos or favourites
- New and changed files show up by themselves

### View

- Swipe between items, pinch to zoom up to 8×, double-tap to zoom in and out
- Video playback with options to autoplay, repeat and start without sound
- Picture-in-picture, by button or automatically when you leave the app
- Option to keep the screen on
- Opens photos and videos from other apps

### Organise

- Select several items to favourite, share, copy, move or delete them
- Rename files, and copy or move them to existing or new albums
- Rotate JPEG and PNG photos without losing quality
- Set a photo as wallpaper, or open a file with another app
- Import files from anywhere into the album Imported
- Find files with identical content and move the extra copies to the trash
- Trash that shows the days left, with restore and delete forever
- Option to move to trash without the system's allow or deny dialog (Android 12 or later)

### Privacy

- App lock with fingerprint, face or screen lock, right away or up to 5 minutes after leaving the app
- Removes metadata such as location and camera when sharing photos (on by default)
- Blocks screenshots and hides the app's content in the list of recent apps (optional)
- Ignores taps while another app covers Galerie (on by default)
- Secure delete, which overwrites files before deleting them

### Back up

- Copies new and changed photos and videos into `photos-backup` in a folder you choose, with one subfolder per album. Nothing is deleted there.
- Saves settings as a JSON file and restores them

Backups run when you start them, not on a schedule.

### Look

- Pitch black theme for OLED screens, or a light theme
- Dynamic colours from your wallpaper (Android 12 or later)
- Five app icons: Prints, Eye, Aperture, Golden hour and Butterfly

## Good to know

- **Sharing without metadata** makes a new copy of the photo. PNG stays PNG, and other formats become JPEG. Very large photos are scaled down. The copies are deleted the next time you open the app, once they are an hour old. Videos and GIFs are shared with their metadata.
- **Secure delete** skips the trash and can't be undone. Flash storage may still keep old copies that apps can't reach.
- **Restoring settings** leaves the app lock and the backup folder as they are.

## Permissions

| Permission | Used for |
| --- | --- |
| Photos and videos (storage on Android 11 and 12) | Showing your media. On Android 14 or later you can allow only selected items. |
| Biometrics | App lock |
| Media management (optional, Android 12 or later) | Trashing and changing files without a dialog |

Every build is checked for network permissions and fails if it has any. Android asks you to confirm before Galerie changes or deletes your files, unless you allow media management. Galerie then still asks before it deletes anything for good.

## Development

Galerie is written in Kotlin with Jetpack Compose and Material 3. It reads media through MediaStore, plays videos with Media3 ExoPlayer and stores settings in DataStore.

| Folder in `app/src/main/kotlin/com/galerie` | Content |
| --- | --- |
| `data` | Media and file access, sharing, backup, settings and thumbnails |
| `ui` | Screens, components and theme |

GitHub Actions builds and tests the app:

- **Test builds:** pushes to `develop` and pull requests that change more than documentation produce a debug APK, attached to the workflow run for 7 days. It installs next to the released app. Its signing key is temporary, so uninstall an earlier test build first.
- **Releases:** merging a `release/{version}` branch into `main` publishes a signed APK as a GitHub Release. Raise `versionName` and `versionCode` in `app/build.gradle.kts` first.

To build it yourself, use JDK 21 and the Android SDK:

```sh
./gradlew testDebugUnitTest lintRelease assembleRelease
```

## License

[GNU General Public License v3.0](LICENSE)

*Disclaimer: AI-assisted tools were used during the development and documentation of this project.*
