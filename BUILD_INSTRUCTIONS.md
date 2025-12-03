# Build Instructions for GL-iNet Router Configurator

Complete guide for building and deploying the Android APK.

## Prerequisites

### Required Software
- **JDK 17** or higher
- **Android Studio** Hedgehog (2023.1.1) or later
- **Android SDK** with API levels 26-34
- **Gradle** 8.2+ (included in wrapper)
- **Git** for version control

### Install Android Studio
```bash
# Ubuntu/Debian
sudo snap install android-studio --classic

# Or download from: https://developer.android.com/studio

# Install SDK components
sdkmanager "platforms;android-34" "build-tools;34.0.0"
```

## Project Setup

### 1. Clone Repository
```bash
cd /home/gh0st/Desktop
git clone https://github.com/yourusername/mudi-configurator.git
cd mudi-configurator
```

### 2. Verify Project Structure
```bash
ls -la
# Expected output:
# - app/
# - gradle/
# - build.gradle.kts
# - settings.gradle.kts
# - gradle.properties
```

### 3. Sync Gradle Dependencies
```bash
# Using Gradle wrapper (recommended)
./gradlew build

# Or via Android Studio
# File → Sync Project with Gradle Files
```

## Building APK

### Debug Build (Development)

```bash
# Build debug APK
./gradlew assembleDebug

# Output location
# app/build/outputs/apk/debug/app-debug.apk

# Install to connected device
./gradlew installDebug

# Or via ADB
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Release Build (Production)

#### 1. Generate Signing Key
```bash
# Create keystore
keytool -genkey -v \
  -keystore mudi-configurator.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias mudi-configurator

# Enter password and details when prompted
# Store keystore securely!
```

#### 2. Configure Signing
Create `keystore.properties` in project root:

```properties
storePassword=YOUR_KEYSTORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
keyAlias=mudi-configurator
storeFile=/path/to/mudi-configurator.jks
```

#### 3. Update `app/build.gradle.kts`
```kotlin
android {
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties()
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))

    signingConfigs {
        create("release") {
            keyAlias = keystoreProperties["keyAlias"] as String
            keyPassword = keystoreProperties["keyPassword"] as String
            storeFile = file(keystoreProperties["storeFile"] as String)
            storePassword = keystoreProperties["storePassword"] as String
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // ... other configs
        }
    }
}
```

#### 4. Build Release APK
```bash
# Build release APK
./gradlew assembleRelease

# Output location
# app/build/outputs/apk/release/app-release.apk

# Verify signature
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## Building for GrapheneOS

### Additional Steps
```bash
# No special steps required - standard Android build works
# GrapheneOS maintains full AOSP compatibility

# Test on GrapheneOS device
adb install app/build/outputs/apk/debug/app-debug.apk

# Verify permissions
adb shell pm list permissions com.glinet.configurator
```

## ProGuard Configuration

For release builds with code obfuscation:

**app/proguard-rules.pro:**
```proguard
# Keep model classes
-keep class com.glinet.configurator.domain.model.** { *; }

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep JSch SSH library
-keep class com.jcraft.jsch.** { *; }

# Keep OkHttp
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }

# Keep Retrofit
-keep class retrofit2.** { *; }
-keepclassm

embers,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Keep Gson classes
-keep class com.google.gson.** { *; }

# Keep Compose
-keep class androidx.compose.** { *; }
```

## Testing

### Unit Tests
```bash
# Run all unit tests
./gradlew test

# Run specific test class
./gradlew test --tests ConnectToRouterUseCaseTest

# Generate coverage report
./gradlew jacocoTestReport
```

### Instrumentation Tests
```bash
# Connect Android device or start emulator
adb devices

# Run instrumentation tests
./gradlew connectedAndroidTest

# Run specific test
./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.glinet.configurator.SshClientTest
```

### Manual Testing Checklist
- [ ] App launches without crashes
- [ ] Router connection succeeds
- [ ] SSH commands execute properly
- [ ] Firmware upload works
- [ ] MAC address changes persist
- [ ] VPN configuration applies
- [ ] Blue-merle installs (Mudi only)
- [ ] IMEI changes (Mudi only)
- [ ] Error dialogs display correctly
- [ ] Progress indicators work
- [ ] Navigation flows correctly

## Continuous Integration

### GitHub Actions Workflow

**.github/workflows/build.yml:**
```yaml
name: Android CI

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
    - uses: actions/checkout@v3

    - name: Set up JDK 17
      uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'

    - name: Grant execute permission for gradlew
      run: chmod +x gradlew

    - name: Build with Gradle
      run: ./gradlew build

    - name: Run tests
      run: ./gradlew test

    - name: Upload APK
      uses: actions/upload-artifact@v3
      with:
        name: app-debug
        path: app/build/outputs/apk/debug/app-debug.apk
```

## Troubleshooting Build Issues

### Gradle Sync Failed
```bash
# Clear Gradle cache
./gradlew clean
rm -rf ~/.gradle/caches/

# Re-download dependencies
./gradlew build --refresh-dependencies
```

### Compilation Errors
```bash
# Check Java version
java -version  # Should be 17+

# Check Gradle version
./gradlew --version

# Invalidate Android Studio cache
# File → Invalidate Caches → Invalidate and Restart
```

### Missing Dependencies
```bash
# Update SDK
sdkmanager --update

# Install missing platforms
sdkmanager "platforms;android-34"

# Install build tools
sdkmanager "build-tools;34.0.0"
```

### Out of Memory
```bash
# Increase Gradle heap size
# Edit gradle.properties:
org.gradle.jvmargs=-Xmx4096m -XX:MaxPermSize=1024m
```

## APK Size Optimization

### Enable R8 Shrinking
Already configured in `build.gradle.kts`:
```kotlin
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(...)
    }
}
```

### Check APK Size
```bash
# Analyze APK
./gradlew assembleRelease
ls -lh app/build/outputs/apk/release/app-release.apk

# Expected size: 8-12 MB

# Generate APK analyzer report
./gradlew :app:buildAnalyzer
```

## Deployment

### Install on Device
```bash
# Via ADB
adb install -r app/build/outputs/apk/release/app-release.apk

# Via fastboot (if bootloader unlocked)
fastboot flash system app-release.apk
```

### Distribution Options

1. **GitHub Releases**
   ```bash
   # Create release
   git tag v1.0.0
   git push origin v1.0.0

   # Upload APK to GitHub Releases page
   ```

2. **F-Droid** (Open Source)
   - Submit to F-Droid repository
   - Requires reproducible builds

3. **Direct Download**
   - Host APK on your web server
   - Provide SHA256 checksum

## Version Management

### Update Version
Edit `app/build.gradle.kts`:
```kotlin
defaultConfig {
    versionCode = 2  // Increment for each release
    versionName = "1.1.0"
}
```

### Generate Changelog
```bash
# Since last tag
git log v1.0.0..HEAD --oneline

# Format for release notes
```

## Resources

- [Android Build Documentation](https://developer.android.com/studio/build)
- [Gradle User Manual](https://docs.gradle.org/)
- [ProGuard Documentation](https://www.guardsquare.com/manual/home)
- [APK Signing](https://developer.android.com/studio/publish/app-signing)

## Support

For build issues:
1. Check [GitHub Issues](https://github.com/yourusername/mudi-configurator/issues)
2. Review error logs: `./gradlew build --stacktrace`
3. Open new issue with full error output
