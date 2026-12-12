# Google Maps for Foody

1. In Google Cloud Console, select a project, attach a billing account and enable **Maps SDK for Android**. Foody does not use the Directions API or build its own turn-by-turn navigation.
2. Create an API key. Restrict its API access to Maps SDK for Android. Restrict application access to Android apps with package `vn.edu.course.foody` and your signing certificate SHA-1.
3. Run `./gradlew.bat signingReport` to find the debug certificate SHA-1. Add the production certificate separately; Google Play App Signing uses its own app signing certificate.
4. Add this line to the ignored `local.properties`, alongside `sdk.dir`:

   ```properties
   MAPS_API_KEY=your_actual_restricted_key
   ```

   Alternatively set the `MAPS_API_KEY` environment variable for the build. The environment value takes precedence. No key is stored in the Java source.
5. Rebuild and install the APK. Keys are packaged in the manifest as required by the SDK; restrictions are essential because an Android APK cannot conceal an API key.
6. Verify real map tiles, authentication errors in Logcat, marker selection, camera bounds, approximate/precise location, permission denial, GPS disabled, offline mode, and both themes on a device with Google Play services.

Without a key, Foody shows the saved restaurant list and permits external Google Maps directions. This fallback does not establish that the SDK authenticates successfully.

Coordinates remain nullable. Only records with valid coordinates receive markers. Do not bulk geocode the inherited catalog: an address match is not proof of the restaurant's identity. See [LOCATION_AUDIT.md](LOCATION_AUDIT.md).

Official reference: [Get an API key for Maps SDK for Android](https://developers.google.com/maps/documentation/android-sdk/get-api-key).
