# Galerie

An offline photo and video gallery for 64-bit ARM (arm64-v8a) phones with Android 11 or later. It has no network permission, no analytics and no proprietary libraries.

The project is at an early stage: the app starts, but the gallery features are not in it yet.

## Builds

GitHub Actions builds the app. Every push to `develop` and every pull request produces a test APK, attached to the workflow run. Its signing key is temporary, so uninstall other versions before installing it.

Merging a `release/{version}` branch into `main` publishes a signed APK as a GitHub Release.

## License

[GNU General Public License v3.0](LICENSE)

*Disclaimer: AI-assisted tools were used during the development and documentation of this project.*
