# Building the Android app

Needs JDK 17 and the Android SDK with platform 34 and build-tools 34. Android
Studio brings both. Set `ANDROID_HOME`, or put `sdk.dir=…` in `local.properties`.

```sh
git clone https://github.com/samedayhurt/mudi-configurator.git
cd mudi-configurator
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug       # onto a connected phone
```

On Windows, use `gradlew.bat`.

## Release

`./gradlew assembleRelease` writes `app-release-unsigned.apk`. **Android refuses to
install an unsigned APK**, so sign it before publishing it. Create a key once, and
keep it: updates have to be signed with the same one.

```sh
keytool -genkeypair -keystore mudi.jks -alias mudi -keyalg RSA -keysize 4096 -validity 10000
apksigner sign --ks mudi.jks --out mudi-configurator.apk \
    app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify mudi-configurator.apk
```

`apksigner` is in the SDK's `build-tools` folder. Never commit the key. Raise
`versionCode` and `versionName` in `app/build.gradle.kts` for each release.

## Tests

```sh
./gradlew testDebugUnitTest
```

`RouterLabTest` runs the app's own code against a router, and is skipped unless you
name one. **It changes that router's settings**, so use one you can reset, such as
OpenWrt in a virtual machine:

```sh
MUDI_TEST_ROUTER=127.0.0.1:2222 MUDI_TEST_PASSWORD=… \
    ./gradlew --no-build-cache cleanTestDebugUnitTest testDebugUnitTest --tests '*RouterLabTest*'
```

Without `--no-build-cache` and `cleanTestDebugUnitTest`, Gradle reuses the result
of an earlier router.

## How it fits together

- `scripts/mudi-configure.sh` does all the work on the router, for the app and for
  the command line. The build copies it into the APK. It must stay POSIX `sh`:
  routers have BusyBox, not bash.
- `core/router/RouterScript.kt` turns the chosen settings into the script's
  settings file, uploads both and runs the steps.
- `core/router/ConfigurationPlan.kt` decides which steps run, and in what order.
- The eSIM part of the script (`do_esim`) is a small SGP.22 profile assistant that
  uses only the modem's AT port, GNU wget and BusyBox. `core/router/EsimCard.kt` is
  the app's side of it. Downloads need OpenSSL: curl as OpenWrt 22.03 and later
  build it cannot read GSMA certificates.
- `presentation/ui/` has the screens. Much of `domain/` and `data/` is left from an
  earlier design and is not used by them.

To add a setting: add it to `SETTINGS`, `validate`, a `step_…` function and
`do_verify` in the script, then to `RouterConfiguration` and `RouterScript.kt`.
