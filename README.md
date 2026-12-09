# Foody

Native Android food discovery and restaurant reviews, implemented in Java and XML.

## Build

Open with Android Studio, configure the installed Android SDK in local.properties, and use the bundled Gradle wrapper with Android Studio JBR:

```powershell
./gradlew.bat assembleDebug testDebugUnitTest lintDebug
./gradlew.bat connectedDebugAndroidTest
```

The application uses Room schema 7 with non-destructive migrations, local reviews and photos, favourites, search, restaurant contributions and reminders. The new visual system uses Be Vietnam Pro and supports light/dark themes.

Google Maps requires a restricted API key. See [MAPS_SETUP.md](MAPS_SETUP.md).

Read [FOODY_UPGRADE.md](FOODY_UPGRADE.md) for implemented changes, verification evidence and release limitations. The inherited venue catalog is unverified: see [LOCATION_AUDIT.md](LOCATION_AUDIT.md). Local contributions are not a shared community backend.


hihihihii

