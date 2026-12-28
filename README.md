# wakeup-widget
An android widget to wake/sleep a Linux system from suspend state. Uses MAC/broadcast addresses persisted locally and shared across widgets.

## Build

Requires JDK 17 and Android SDK 35. Supports Android 6.0+.

```sh
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Setup

- No app-drawer icon. After installing, long-press your home screen → **Widgets**
  → **Wakeup**. The gear opens a compact settings dialog.
- Enter the laptop interface's MAC and subnet broadcast, e.g. `192.168.1.255`.
  Blank broadcast defaults to `255.255.255.255`. UDP requires a shared IPv4 LAN.
- **Wi-Fi Wake:** enable Wake-on-LAN in firmware and the network adapter.
  Sends a standard 102-byte magic packet over UDP **9**.
- **Bluetooth Wake (experimental):** pair the phone and laptop, enter the laptop's
  controller address from `bluetoothctl show`, and allow Nearby devices on Android
  12+. Wakeup then attempts a Classic Bluetooth connection; the controller must support
  wake from suspend. Clear the Bluetooth field to use Wi-Fi Wake again.
- **Sleep:** keep this helper running on Linux with the same MAC:

  ```sh
  python3 linux/sleep_receiver.py --mac AA:BB:CC:DD:EE:FF
  ```

  Receives `SLEEP\0` + six MAC bytes on UDP **40009**, then runs `systemctl suspend`.
  Run as your normal desktop user with non-interactive suspend permission.

“Sent” confirms UDP transmission, not laptop execution.

**Security:** Sleep is unauthenticated; the MAC is not a secret. Trusted LAN only.
Firewall UDP 40009 to your phone's IP; never expose or port-forward it.
>>>>>>> 7ea6f24 (init: base widget)
