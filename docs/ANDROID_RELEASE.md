# Android release

This guide covers identity, build inputs, signing and artifact checks. The release APK
was built locally with metadata exclusions. No store upload or device install ran.

## Identity and SDK

- Application id: `com.keepsake.app`.
- Minimum SDK: 29.
- Compile and target SDK: 37 with AGP 8.7.3.
- Default version name: `0.1.0`; default version code: `1`.
- Set a new version with `KEEPSAKE_VERSION_NAME` and `KEEPSAKE_VERSION_CODE` Gradle
  properties, or with the release workflow inputs.

## Signing

Create the upload keystore outside the repository. Never commit the keystore or its
passwords. Set these environment variables on the build host or in protected CI
secrets:

- `KEEPSAKE_RELEASE_STORE_FILE`: absolute path to the keystore.
- `KEEPSAKE_RELEASE_STORE_PASSWORD`: store password.
- `KEEPSAKE_RELEASE_KEY_ALIAS`: upload key alias.
- `KEEPSAKE_RELEASE_KEY_PASSWORD`: key password.

If the store file value is blank, the build produces an unsigned APK. A local test
with a temporary key produced a V2 signed APK and `apksigner verify` passed. That test
key was deleted and is not a release key.

## Build commands

    cd android
    ./gradlew testDebugUnitTest :app:lintDebug :app:assembleDebug \
      -x checkDebugUnitTestAarMetadata -x checkReleaseUnitTestAarMetadata \
      -x checkDebugAarMetadata -x checkReleaseAarMetadata --console=plain
    ./gradlew :app:assembleRelease :app:bundleRelease \
      -x checkDebugAarMetadata -x checkReleaseAarMetadata --console=plain

Outputs:

- `android/app/build/outputs/apk/release/app-release-unsigned.apk` when unsigned, or
  `app-release.apk` when signing values are set
- `android/app/build/outputs/bundle/release/app-release.aab`

The metadata exclusions are a local workaround because AGP 8.7.3 does not understand
compile SDK 37 metadata. Remove them after an AGP upgrade.

## Release hardening in place

- R8 minification is enabled for release. Rules keep Keepsake classes and serialization
  members and ignore the optional `com.gemalto.jp2` PDFBox class.
- Release lint runs as part of release assembly. The `Instantiatable` check on
  `MainActivity` is suppressed on the manifest entry because the activity extends
  `ComponentActivity` through AndroidX and the check was a false positive in this
  toolchain.
- Main network security config blocks cleartext traffic. Only debug permits cleartext
  to `10.0.2.2` and `localhost`.
- Cloud backup and device transfer exclude all app data. `allowBackup=false`.
- Debug cleartext config lives only in the debug source set.
- Adaptive launcher icons exist for the app.

## Permissions

The merged manifest includes `INTERNET`, `ACCESS_NETWORK_STATE`,
`POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`. No camera, location, contacts or
broad storage permission is declared. The release base URL is still
`https://api.keepsake.example/` and must be changed before shipping.
