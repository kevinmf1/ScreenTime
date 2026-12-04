# Publishing a GitHub release

GitHub APKs use the same application ID and signing key across releases so Android can install them as updates. Keep the GitHub signing key and its password in secure storage outside the repository. The Play upload key is maintained separately.

1. Update `versionName` and increment `versionCode` in `app/build.gradle.kts`. Update the changelog and use a matching Git tag, such as `v1.0.0`.
2. Run the JVM tests and device checks in [Contributing](../CONTRIBUTING.md).
3. Configure the ignored `keystore.properties` in a private build checkout using [the example](../keystore.properties.example). Point it to the existing GitHub release key.
4. Build the signed, R8-optimized APK and verify its signature.

   ```sh
   ./gradlew --no-configuration-cache :app:assembleRelease
   apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
   ```

5. Check that the certificate fingerprint matches the previous GitHub release. A checkout without a configured key defaults to the Android debug certificate for local testing.
6. Test installation on a clean emulator or test phone. Upload the APK, a SHA-256 checksum, and a copy of the [LICENSE](../LICENSE) from the release tag to the matching [GitHub release](https://github.com/kevinmf1/ScreenTime/releases).

Use a separate Play upload key and the [Play Store checklist](PLAY_STORE.md) when preparing an Android App Bundle for Google Play.
