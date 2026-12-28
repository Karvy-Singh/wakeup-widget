# wakeup-widget
An android widget to wake/sleep a Linux system from suspend state. Uses MAC/broadcast addresses persisted locally and shared across widgets.

<img width="734" height="492" alt="WhatsApp Image 2026-12-28 at 18 08 26" src="https://github.com/user-attachments/assets/4d102e86-2e6a-4f47-93ac-8eef6693fc9c" />
<img width="1080" height="1431" alt="WhatsApp Image 2026-12-28 at 18 08 32" src="https://github.com/user-attachments/assets/26e90779-39d0-4f53-9372-2786561d6274" />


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
- **Bluetooth Wake:** pair the phone and laptop, enter the laptop's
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
