# Mudi Configurator

Set up a GL.iNet Mudi (GL-E750), or another GL.iNet or OpenWrt router, for
better privacy in one go. There are two ways to run it:

- **Android app**: pick the settings on your phone.
- **Shell script**: [`scripts/mudi-configure.sh`](scripts/mudi-configure.sh),
  for any computer that can SSH to the router.

Both do exactly the same thing: the app carries a copy of the script and runs it
on the router. Every setting is optional, and every one is checked on the router
afterwards.

## What it can change

| Setting | What happens |
|---|---|
| WiFi | Network name, password and hidden on/off for both bands. Guest networks are left alone |
| MAC addresses | WAN (looks like a phone or laptop) and both radios |
| Radios | On/off and transmit power. One radio always stays on |
| Hostname | Any name, or a random one |
| DNS | Applies to every uplink, including cellular and repeater |
| Firewall | Turn IPv6 off, drop unsolicited traffic from the WAN |
| TTL | Fixed TTL on outgoing packets |
| Packages | Remove GL.iNet cloud, remote access and telemetry packages |
| LuCI | Install the OpenWrt web interface |
| VPN | WireGuard or OpenVPN from your provider's file, with a kill switch |
| [Blue-merle](https://github.com/srlabs/blue-merle) | Install it and set the IMEI (Mudi only) |
| Firmware | Flash an image from a URL or a file |

## From a computer

Needs `ssh` and a POSIX shell: Linux, macOS, WSL or Git Bash on Windows.

```sh
cd scripts
./mudi-configure.sh --init > mudi.conf    # sample settings, with comments
# edit mudi.conf
./mudi-configure.sh -c mudi.conf --dry-run   # show what would run
./mudi-configure.sh -c mudi.conf             # do it
```

Or without a file:

```sh
./mudi-configure.sh -s WIFI_SSID=Cabin -s WIFI_PASSWORD=ask -s WAN_MAC=random -s TTL=65
```

Also useful: `--show` prints the router's current settings, `--verify` only
checks them, `--step dns,ttl` runs some of the steps, and `--help` lists the rest.

- SSH asks for the router's admin password. In Git Bash it asks several times;
  use a key (`-i`) to avoid that.
- The router's `/etc/config` is saved to the current folder first, as
  `mudi-backup-….tar.gz`. It contains passwords, as does `mudi.conf`.
- In a settings file, everything between the outer quotes is taken literally.
  Nothing is expanded and there are no escapes, so `WIFI_PASSWORD='it's $5'` works.

## From a phone

1. Connect the phone to the router's WiFi.
2. Open the app and enter the router's address (usually `192.168.8.1`) and admin
   password.
3. Choose the settings and tap **Proceed**, then **Start Configuration**.
4. When asked, join the new WiFi network and tap **I've Connected**.

If Android says the network has no internet, stay connected, and turn mobile data
off if the router cannot be reached. See [QUICK_START.md](QUICK_START.md) for
more, and [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md) to build the app.

## Good to know

- **Firmware goes first.** Unless you keep the settings, the router comes back
  factory-reset. Set its admin password again, then run the other settings.
- **Blue-merle** is only tested by its authors on Mudi firmware 4.3.26. Other
  versions are refused unless you override that. Changing an IMEI is illegal in
  some countries: check before you do it.
- **VPN**: do not also run GL.iNet's own VPN client, or the two compete. With the
  kill switch on, devices have no internet while the VPN is down.
- **Mullvad's 100.64.0.x DNS** only answers inside a Mullvad VPN.
- **Going back**: restore the backup, or reset the router to factory settings.

## What has been tested

The script and the app were run against OpenWrt 21.02, 22.03 and 23.05 (iptables
and nftables), in containers set up to resemble a Mudi. Not tested yet:
a physical Mudi, a real modem or IMEI change, and a complete firmware flash.

## Security

- No analytics and no Google Play Services. QR codes are decoded on the phone.
- The app keeps passwords and VPN keys in memory only. The router's copy is
  deleted when a run ends, or within 30 minutes if the connection was lost.
- The app does not verify the router's SSH host key, so use it on a network you
  trust. The script uses your normal `known_hosts`.

This helps against router fingerprinting, vendor telemetry, and DNS or IPv6
leaks. It does not help against traffic analysis, a compromised router, or
someone with physical access.

## License and disclaimer

MIT License.

For education and privacy. You are responsible for following the law where you
are, and your carrier's terms. No liability is accepted for misuse.

Thanks to [SRLabs](https://srlabs.de/) for Blue-merle,
[GL.iNet](https://www.gl-inet.com/) and [OpenWrt](https://openwrt.org/).
