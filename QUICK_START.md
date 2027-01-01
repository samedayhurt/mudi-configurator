# Quick start: Android app

## Before you start

- Android 8.0 or newer.
- The router has been set up once: you can log in at `http://192.168.8.1` with an
  admin password. The app uses the same password over SSH.
- The phone is on the router's WiFi.
- To remove packages or install LuCI or Blue-merle, the router needs internet.

## Steps

1. **Connect.** The app logs in and reads the current settings into the form. MAC
   addresses are the exception: it suggests new ones.
2. **Choose settings.** Turn off any section you do not want to change. Note the
   WiFi password if you generate one: the eye icon shows it.
   - **VPN**: choose your provider's `.conf` or `.ovpn` file, or scan a WireGuard
     QR code.
   - **Firmware**: with "Keep Current Configuration" off, the router is
     factory-reset and nothing else is applied in that run.
3. **Start.** The log shows every command. Passwords are masked.
4. **Join the new WiFi** when the app asks, then tap **I've Connected**.
5. **Check the result.** The app compares the router with what you asked for, and
   lists what changed.

If a step fails, the app stops there and says why. Fix the cause and tap
**Retry**: it is safe to run the steps again. Use Back to change the settings.

## eSIM card

The Mudi's firmware no longer manages eSIM profiles, so the app does it from your
phone. For a physical eSIM card in the router's SIM slot:

1. Connect, then tap **Manage eSIM card** at the top of the settings.
2. To install a profile, give the router internet first (a cable or another WiFi
   network). Scan the operator's QR code or type the activation code, add the
   confirmation code if you were given one, and tap **Install**. Keep the router on.
3. Tap **Use this** to switch to a profile. The modem restarts, and going online can
   take a minute. If it does not, check the operator's APN on the router's web page.

Most activation codes work once, so a deleted profile usually cannot be installed
again.

## Problems

| Message | What to do |
|---|---|
| SSH authentication failed | Check the admin password by logging in to the router's web page |
| Connection timeout or refused | Check the phone is on the router's WiFi and turn off mobile data and any VPN on the phone |
| Could not reach the router (after the restart) | Join the new WiFi network first. Hidden networks have to be added by hand |
| A package could not be downloaded | The router has no internet. Connect it first, then Retry |
| This image is not valid for this router | The firmware is for another model. Nothing was flashed |
| No eSIM card found in the SIM slot | Ordinary SIM cards cannot store profiles. Check that the eSIM card is in properly |
| Blue-merle refuses the firmware | Its authors only test one version. Install that version, or tick the box to go ahead anyway |
