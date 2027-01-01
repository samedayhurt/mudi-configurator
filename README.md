<div align="center">

# 🛰️ Mudi Configurator

**One tap (or one command) to turn a GL.iNet travel router into a quieter, more private one.**

![Version](https://img.shields.io/badge/version-1.2.0-7c3aed?style=for-the-badge)
![Android](https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7f52ff?style=for-the-badge&logo=kotlin&logoColor=white)
![Shell](https://img.shields.io/badge/POSIX-shell_script-f59e0b?style=for-the-badge&logo=gnubash&logoColor=white)
![Telemetry](https://img.shields.io/badge/telemetry-zero-ef4444?style=for-the-badge)

[📱 Get the app](#-install-the-app) · [💻 Use the script](#-run-it-from-a-computer) · [✨ Features](#-features) · [🐛 Help](#-troubleshooting)

</div>

---

Built for the **GL.iNet Mudi (GL-E750)**, and usable on other GL.iNet and OpenWrt
routers. There are two ways to run it:

| 📱 **Android app** | 💻 **Shell script** |
|---|---|
| Pick your settings on your phone and watch the log roll by | One file, for any computer that can SSH to the router |
| Scan a WireGuard QR code, generate passwords, see before and after | Settings file, dry runs, single steps, easy to repeat |

> 💡 **Same engine in both.** The app carries a copy of
> [`mudi-configure.sh`](scripts/mudi-configure.sh) and runs it on the router, so you
> get the same result either way.

## ✨ Features

Every setting is optional, and every one is **checked on the router afterwards**.

### 🎭 Blend in
- 🪪 **MAC addresses**: the WAN side can look like a phone or laptop, and both radios get their own
- 🏷️ **Hostname**: pick a name, or roll a random one
- ⏱️ **TTL**: a fixed TTL on outgoing packets
- 📡 **Blue-merle**: install it and set the IMEI *(Mudi only)*

### 🔒 Lock down
- 🧱 **Firewall**: drop unsolicited traffic from the WAN
- 🚫 **IPv6**: turn it off to prevent leaks
- 🌐 **DNS**: Cloudflare, Quad9, AdGuard, Mullvad and more, or your own, on every uplink including cellular and repeater
- 🛡️ **VPN**: WireGuard or OpenVPN from your provider's file, with a kill switch

### 💳 Swap carriers
- ➕ **Install**: put eSIM profiles on a **physical eSIM card** in the router's SIM slot, from the operator's QR code or activation code
- 🔀 **Switch**: change, rename or delete profiles without touching the SIM tray

### 🧹 Clean up
- 🗑️ **Packages**: remove GL.iNet cloud, remote access and telemetry packages
- 🖥️ **LuCI**: install the full OpenWrt web interface
- 💾 **Firmware**: flash an image from a URL or a file

### 📶 Make it yours
- 🛜 **WiFi**: name, password and hidden on/off for both bands. Guest networks are left alone
- 🔊 **Radios**: on/off and transmit power. One radio always stays on

## 🎯 Which routers?

| Router | Settings | Blue-merle |
|---|:---:|:---:|
| **GL-E750 (Mudi)** | 🎯 Main target | ✅ |
| Other GL.iNet routers | 🤞 Should work | ❌ |
| Other OpenWrt routers | 🤞 Should work | ❌ |

See [what has been tested](#-what-has-been-tested) for the honest details.

## 📱 Install the app

1. ⬇️ Download **[mudi-configurator.apk](https://github.com/samedayhurt/mudi-configurator/releases/latest/download/mudi-configurator.apk)** on your phone.
2. 📦 Open it, and allow installs from your browser if Android asks.
3. 🛜 Join the router's WiFi.
4. 🔑 Open **GL-iNet Configurator** and enter the router's address (usually
   `192.168.8.1`) and admin password.
5. 🎛️ Choose your settings, tap **Proceed**, then **Start Configuration**.
6. 🔄 When asked, join the new WiFi network and tap **I've Connected**.
7. 🎉 See what changed.

> 📶 If Android says the network has no internet, stay connected. If the router
> can't be reached, turn mobile data off.

The full walkthrough is in [QUICK_START.md](QUICK_START.md).

## 💻 Run it from a computer

Works with `ssh` and a POSIX shell: 🐧 Linux, 🍎 macOS, or 🪟 Windows with WSL or Git Bash.

```sh
cd scripts
./mudi-configure.sh --init > mudi.conf       # 📝 sample settings, with comments
# ✏️  edit mudi.conf
./mudi-configure.sh -c mudi.conf --dry-run   # 👀 preview, changes nothing
./mudi-configure.sh -c mudi.conf             # 🚀 go
```

In a hurry? Skip the file:

```sh
./mudi-configure.sh -s WIFI_SSID=Cabin -s WIFI_PASSWORD=ask -s WAN_MAC=random -s TTL=65
```

| Option | What it does |
|---|---|
| `--show` | 🔍 Print the router's current settings |
| `--verify` | ✅ Only check that the settings are in place |
| `--step dns,ttl` | 🎯 Run just some of the steps |
| `-i KEY` | 🗝️ Log in with an SSH key |
| `--help` | 📖 Everything else |

- 🔑 SSH asks for the router's admin password. Git Bash asks several times, so a
  key is nicer there.
- 💾 The router's `/etc/config` is saved to the current folder first, as
  `mudi-backup-….tar.gz`. **It contains passwords, and so does `mudi.conf`.**
- ✍️ In a settings file, everything between the outer quotes is taken literally, so
  `WIFI_PASSWORD='it's $5'` just works.

## 💳 eSIM cards

**The Mudi's firmware dropped eSIM management. This brings it back, right from your
phone.** 📱

A physical eSIM card (5ber, eSIM.me, sysmocom and others) looks like a normal SIM but
stores several profiles. The router itself talks to the card and to the operator's
server: no card reader, no extra app, no account. 🙌

**📱 In the app:** connect, tap **Manage eSIM card**, scan the operator's QR code and
tap **Install**. Then tap **Use this** on the profile you want.

**💻 From a computer:**

```sh
./mudi-configure.sh --esim list              # 👀 what is on the card?
./mudi-configure.sh --esim add               # ➕ asks for the activation code
./mudi-configure.sh --esim enable ICCID      # 🔀 switch to a profile
./mudi-configure.sh --esim rename ICCID Trip # 🏷️ call it something useful
./mudi-configure.sh --esim delete ICCID      # 🗑️ gone for good
```

- 🌍 **Installing needs internet on the router**, by cable or another WiFi. Switching doesn't.
- 🎟️ Most activation codes work **once**. Deleting a profile doesn't give the code back.
- 📶 A new carrier may need its own APN, which you set on the router's web page.
- 🕵️ The operator's server sees the card's number (EID) and the router's model, but this
  tool doesn't send it the IMEI.

## 🔄 How a run works

```
 🔌 Connect ──▶ 🔍 Read current ──▶ ⚙️ Apply steps ──▶ 🔁 Restart ──▶ ✅ Verify
```

The steps run in this order, and a run stops at the first one that fails:

🗑️ packages → 🛜 WiFi → 🪪 MAC → 🔊 radios → 🏷️ hostname → 🌐 DNS → 🧱 firewall →
⏱️ TTL → 🖥️ LuCI → 🛡️ VPN → 📡 Blue-merle

Fix the cause and run it again: repeating a step is safe.

## ⚠️ Good to know

- 💾 **Firmware goes first.** Unless you keep the settings, the router comes back
  factory-reset. Set its admin password again, then run the other settings.
- 📡 **Blue-merle** is only tested by its authors on Mudi firmware 4.3.26. Other
  versions are refused unless you override that.
- ⚖️ **Changing an IMEI is illegal in some countries.** Check before you do it.
- 🛡️ **One VPN at a time.** Don't also run GL.iNet's own VPN client. With the kill
  switch on, devices have no internet while the VPN is down.
- 🦫 **Mullvad's 100.64.0.x DNS** only answers inside a Mullvad VPN.
- ⏪ **Going back**: restore the backup, or reset the router to factory settings.

## 🔐 Privacy and security

- 🙅 **No analytics, no Google Play Services.** QR codes are decoded on the phone.
- 🧠 **Secrets stay in memory.** The app doesn't save passwords or VPN keys. The
  router's copy is deleted when a run ends, or within 30 minutes if the connection
  was lost.
- 🙈 **Passwords are masked** in the log.
- 🤝 **Use the app on a network you trust**: it doesn't verify the router's SSH host
  key. The script uses your normal `known_hosts`.

| 🛡️ Helps against | ⚠️ Does not help against |
|---|---|
| Router fingerprinting by MAC or hostname | Traffic analysis by your ISP |
| Vendor cloud and telemetry | A compromised router or firmware |
| DNS and IPv6 leaks | Zero-day exploits |
| Traffic slipping past the VPN | Someone with physical access |

## 🧪 What has been tested

| | |
|---|---|
| ✅ **Tested** | OpenWrt 21.02, 22.03 and 23.05 (iptables and nftables), in containers set up to resemble a Mudi. The app on an Android 14 emulator |
| 🛰️ **On a real Mudi** | The configurator has been run on a physical GL-E750 |
| 💳 **eSIM, simulated** | Installing, switching and deleting against a simulated card and operator server. The install sends the card exactly what [lpac](https://github.com/estkme-group/lpac) sends |
| ⏳ **Not yet** | eSIM with a real card and operator, a real IMEI change, and a complete firmware flash |

Tried it on real hardware? [Tell us how it went!](https://github.com/samedayhurt/mudi-configurator/issues) 🙌

## 🐛 Troubleshooting

| 😵 Problem | 🔧 Fix |
|---|---|
| SSH authentication failed | Check the admin password by logging in to the router's web page |
| Connection timeout or refused | Join the router's WiFi, and turn off mobile data and any VPN on the phone |
| Can't reach the router after the restart | Join the **new** WiFi first. Hidden networks have to be added by hand |
| A package could not be downloaded | The router has no internet. Connect it, then retry |
| Image is not valid for this router | The firmware is for another model. Nothing was flashed |
| No eSIM card found | The SIM slot needs a physical eSIM card. An ordinary SIM can't store profiles |
| The operator's certificate could not be verified | Check the router's date first. If it is right, you can choose to go ahead: the card still checks the server itself |
| Blue-merle refuses the firmware | Install the version its authors tested, or choose to go ahead anyway |

## 🛠️ Build it yourself

You need JDK 17 and Android SDK 34.

```sh
git clone https://github.com/samedayhurt/mudi-configurator.git
cd mudi-configurator
./gradlew assembleDebug        # 🔨 build
./gradlew testDebugUnitTest    # 🧪 test
```

Made with Kotlin, Jetpack Compose, Material 3, Hilt, JSch and ZXing. Signing,
router tests and how it all fits together are in
[BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md).

## 🤝 Contributing

Bug reports, ideas and pull requests are welcome. Router logic goes in
[`mudi-configure.sh`](scripts/mudi-configure.sh), so the app and the script both get
it.

## 🙏 Thanks

- 📡 [SRLabs](https://srlabs.de/) for [Blue-merle](https://github.com/srlabs/blue-merle)
- 💳 [lpac](https://github.com/estkme-group/lpac) and [OpenEUICC](https://github.com/estkme-group/openeuicc), whose work shows how eSIM cards really behave
- 🛰️ [GL.iNet](https://www.gl-inet.com/) for the routers
- 🐧 [OpenWrt](https://openwrt.org/) for the system they run on

## 📄 License and disclaimer

MIT License.

For education and privacy. You are responsible for following the law where you are,
and your carrier's terms. No liability is accepted for misuse.

---

<div align="center">

**Built with ❤️ for privacy and security**

</div>
