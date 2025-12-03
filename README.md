# GL-iNet Router Configurator

A secure Android application for automating the configuration of GL-iNet travel routers with enhanced privacy and security features. This app implements the complete configuration workflow from the DSOC training manual, including optional blue-merle installation for IMEI randomization on cellular models.

## 📋 Features

### Core Configuration
- ✅ **Automated Router Setup** - Complete 11-step configuration process
- ✅ **Firmware Management** - Download and install latest firmware
- ✅ **Privacy Enhancement** - Remove cloud callback packages (gl-sdk4-cloud, ddns, mqtt)
- ✅ **MAC Address Randomization** - Change outward-facing and wireless MAC addresses
- ✅ **Hostname Obfuscation** - Generate random or custom hostnames
- ✅ **SSID Configuration** - Configure 2.4GHz and 5GHz networks with custom names
- ✅ **Firewall Hardening** - Install LuCI, disable IPv6, configure traffic rules
- ✅ **VPN Integration** - Enable VPN with kill-switch (block non-VPN traffic)
- ✅ **DNS Configuration** - Encrypted DNS over TLS (Cloudflare)

### Blue-Merle Support (Mudi Only)
- ✅ **IMEI Randomization** - Change cellular modem IMEI
- ✅ **Automatic Installation** - Download and install blue-merle from GitHub
- ✅ **Multiple Methods** - Shell command, AT command, deterministic, or random
- ✅ **IMEI Validation** - Luhn algorithm verification

### Security & Privacy
- 🔒 **GrapheneOS Compatible** - Tested on GrapheneOS with hardened security
- 🔒 **No Telemetry** - Zero analytics, no Google Play Services
- 🔒 **Local Storage Only** - All data stored on device
- 🔒 **SSH Key Support** - Password or key-based authentication
- 🔒 **Network Isolation** - Cleartext traffic only to router IPs

## 🎯 Supported Router Models

| Model | Firmware | Blue-Merle Support |
|-------|----------|-------------------|
| GL-AXT1800 (Slate AX) | 4.5.16+ | ❌ |
| GL-E750 (Mudi) | 4.3.8+ | ✅ |
| GL-MT1300 (Beryl) | 4.0+ | ❌ |
| GL-AR750S (Slate) | 4.0+ | ❌ |
| GL-X3000 (Spitz AX) | 4.0+ | ❌ |

## 🚀 Quick Start

### Prerequisites
- Android device running Android 8.0 (API 26) or higher
- GL-iNet router (factory reset recommended)
- Router connected and powered on
- Android device connected to router's default WiFi

### Installation

1. **Download APK**
   ```bash
   # Download the latest release
   wget https://github.com/yourusername/mudi-configurator/releases/latest/download/mudi-configurator.apk

   # Or build from source (see Building section)
   ```

2. **Install on Android**
   ```bash
   # Via ADB
   adb install mudi-configurator.apk

   # Or manually copy to device and install
   ```

3. **Grant Permissions**
   - Network access (required)
   - Storage access (for firmware downloads)
   - Notifications (for configuration progress)

### First Run

1. Launch **GL-iNet Configurator**
2. Enter router details:
   - IP Address: `192.168.8.1` (default)
   - Password: Your router admin password
3. Choose configuration mode:
   - **Automatic** - Complete configuration (recommended)
   - **Manual** - Step-by-step with user control
4. Monitor progress through 11 configuration steps
5. Verify configuration success

## 📖 Configuration Steps

### Automatic Mode
The app automatically executes all 11 steps:

1. **Router Connection** - SSH and HTTP connectivity test
2. **Firmware Update** - Download and install latest firmware
3. **Package Removal** - Remove gl-sdk4-cloud, ddns, mqtt packages
4. **MAC Address Change** - Randomize WAN MAC address
5. **Hostname Configuration** - Set random hostname
6. **SSID Configuration** - Configure WiFi network names
7. **Internet Connection** - Connect router to upstream network
8. **Firewall Configuration** - Install LuCI, configure rules
9. **VPN Setup** - Enable VPN with kill-switch
10. **DNS Configuration** - Enable encrypted DNS
11. **Blue-Merle Installation** - Install IMEI changer (Mudi only)

### Manual Mode
Execute steps individually with custom parameters and verification between each step.

## 🏗️ Architecture

This app follows **Clean Architecture + MVVM** pattern:

```
┌─────────────────────────────────┐
│   Presentation Layer            │
│   (Compose UI + ViewModels)     │
└─────────────────────────────────┘
            ↕
┌─────────────────────────────────┐
│   Domain Layer                  │
│   (Use Cases + Models)          │
└─────────────────────────────────┘
            ↕
┌─────────────────────────────────┐
│   Data Layer                    │
│   (Repositories + Data Sources) │
└─────────────────────────────────┘
```

### Key Technologies
- **Language**: Kotlin 1.9.22
- **UI**: Jetpack Compose + Material 3
- **DI**: Hilt (Dagger)
- **Networking**: OkHttp 4.12.0 + Retrofit 2.9.0
- **SSH**: JSch 0.1.55
- **Database**: Room 2.6.1
- **Async**: Kotlin Coroutines + Flow

## 🛠️ Building from Source

### Requirements
- JDK 17 or higher
- Android Studio Hedgehog (2023.1.1) or later
- Android SDK 34
- Gradle 8.2+

### Build Steps

```bash
# Clone repository
git clone https://github.com/yourusername/mudi-configurator.git
cd mudi-configurator

# Build debug APK
./gradlew assembleDebug

# Build release APK (requires signing)
./gradlew assembleRelease

# Install to connected device
./gradlew installDebug

# Run tests
./gradlew test
./gradlew connectedAndroidTest
```

### Output Locations
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

## ⚙️ Configuration

### Custom Firmware URLs
Edit `core/constant/RouterConstants.kt`:
```kotlin
const val FIRMWARE_BASE_URL = "https://your-firmware-mirror.com"
```

### Router Connection Settings
Default router IP: `192.168.8.1`

To change, edit `RouterConstants.kt`:
```kotlin
const val DEFAULT_ROUTER_IP = "192.168.1.1"
const val DEFAULT_SSH_PORT = 22
```

### VPN Configuration
Place VPN config files in:
- OpenVPN: `.ovpn` files
- WireGuard: `.conf` files

The app will detect and configure automatically.

## 🔧 Advanced Usage

### Custom Scripts
Add custom post-configuration scripts:

```kotlin
// In ConfigurationOrchestratorViewModel
private suspend fun executeCustomScript() {
    sshCommandExecutor.executeCommand("""
        # Your custom commands here
        echo "Custom configuration applied"
    """)
}
```

### SSH Key Authentication
Generate and use SSH keys:

```bash
# On Android device (via Termux)
ssh-keygen -t ed25519 -f ~/.ssh/mudi_key

# Copy public key to router
ssh-copy-id -i ~/.ssh/mudi_key.pub root@192.168.8.1

# Configure app to use key
# Settings → SSH → Select Key File
```

## 🐛 Troubleshooting

### Connection Issues

**Problem**: "Connection failed" error
```
Solution:
1. Verify router is powered on
2. Check Android device is connected to router WiFi
3. Ping router: ping 192.168.8.1
4. Verify SSH is enabled on router
5. Check firewall isn't blocking port 22
```

**Problem**: "SSH authentication failed"
```
Solution:
1. Verify admin password is correct
2. Try SSH manually: ssh root@192.168.8.1
3. Reset router to factory defaults if needed
4. Check for special characters in password
```

### Firmware Update Issues

**Problem**: "Firmware upload failed"
```
Solution:
1. Ensure sufficient storage on router (check df -h)
2. Verify firmware file is not corrupted (MD5 checksum)
3. Try smaller firmware file
4. Manually upload via LuCI web interface
```

### Blue-Merle Issues

**Problem**: "Blue-merle installation failed"
```
Solution:
1. Verify router model is GL-E750 (Mudi)
2. Check firmware version >= 4.3.8
3. Update MCU firmware if prompted
4. Manually install: opkg update && opkg install blue-merle
```

**Problem**: "IMEI change not persisting"
```
Solution:
1. Ensure router was fully rebooted after IMEI change
2. Verify IMEI using: at+egmr=0,7
3. Check blue-merle logs: logread | grep blue-merle
4. Use AT command method as fallback
```

## 📱 GrapheneOS Compatibility

This app is fully compatible with GrapheneOS and leverages its security features:

### Verified Features
- ✅ Network permission toggle
- ✅ Storage scopes
- ✅ Hardened memory allocator
- ✅ Exploit protection
- ✅ Native code security

### Testing on GrapheneOS
```bash
# Install on GrapheneOS device
adb install mudi-configurator.apk

# Verify network permission
adb shell pm grant com.glinet.configurator android.permission.INTERNET

# Test with network toggle disabled
# Settings → Apps → Mudi Configurator → Network → Disable
```

## 🔐 Security Considerations

### Best Practices
1. **Use Unique Passwords** - Different password for each router
2. **Enable SSH Keys** - More secure than password authentication
3. **Verify Firmware** - Check MD5/SHA256 checksums
4. **Regular Updates** - Keep router firmware up to date
5. **VPN Always On** - Enable kill-switch to prevent leaks
6. **Change Defaults** - Never use default router passwords

### Threat Model
This app protects against:
- 🛡️ Router fingerprinting via MAC/hostname
- 🛡️ Cloud telemetry and tracking
- 🛡️ IPv6 leaks
- 🛡️ DNS leaks
- 🛡️ VPN bypass
- 🛡️ IMEI tracking (Mudi with blue-merle)

Does NOT protect against:
- ⚠️ Physical device seizure
- ⚠️ Router firmware backdoors
- ⚠️ Zero-day exploits
- ⚠️ Traffic analysis by ISP
- ⚠️ Malicious exit nodes (Tor)

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🤝 Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) for details on our code of conduct and the process for submitting pull requests.

### Development Setup
```bash
# Fork and clone
git clone https://github.com/yourusername/mudi-configurator.git

# Create feature branch
git checkout -b feature/amazing-feature

# Make changes and test
./gradlew test

# Commit using conventional commits
git commit -m "feat: add amazing feature"

# Push and create PR
git push origin feature/amazing-feature
```

## 📚 Documentation

- [Architecture Documentation](docs/ARCHITECTURE.md)
- [API Documentation](docs/API.md)
- [Configuration Guide](docs/CONFIGURATION.md)
- [Blue-Merle Guide](docs/BLUE_MERLE.md)

## 🙏 Acknowledgments

- [GL.iNet](https://www.gl-inet.com/) - Router hardware and firmware
- [SRLabs](https://srlabs.de/) - Blue-Merle IMEI randomization tool
- [OpenWrt](https://openwrt.org/) - Router operating system
- [GrapheneOS](https://grapheneos.org/) - Hardened Android OS

## ⚠️ Disclaimer

This software is provided for educational and privacy enhancement purposes. Users are responsible for complying with all applicable laws and regulations in their jurisdiction. Changing IMEI numbers may be illegal in some countries. The authors assume no liability for misuse of this software.

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/yourusername/mudi-configurator/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yourusername/mudi-configurator/discussions)
- **Email**: support@example.com

## 🗺️ Roadmap

- [ ] Add support for more GL-iNet models
- [ ] Implement backup/restore functionality
- [ ] Add scheduled IMEI rotation
- [ ] Create web-based configuration portal
- [ ] Add Tor integration
- [ ] Support for custom OpenWrt builds
- [ ] Multi-router management
- [ ] Configuration profiles

---

**Built with ❤️ for privacy and security**
