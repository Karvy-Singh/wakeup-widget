#!/usr/bin/env python3
"""Trusted-LAN-only sleep receiver. No authentication; never expose to the internet."""

import argparse
import re
import socket
import subprocess
import time

PORT = 40009


def sleep_packet(mac):
    if not re.fullmatch(r"(?:[0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}", mac):
        raise ValueError("Expected MAC address AA:BB:CC:DD:EE:FF")

    return b"SLEEP\0" + bytes.fromhex(mac.replace(":", ""))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mac", required=True, help="Same laptop MAC as in the widget")
    args = parser.parse_args()

    try:
        expected = sleep_packet(args.mac)
    except ValueError as error:
        parser.error(str(error))

    print(
        f"Listening on UDP {PORT}. Restrict this port to your phone with a firewall.",
        flush=True,
    )
    last_request = -float("inf")

    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
        sock.bind(("", PORT))

        while True:
            data, _ = sock.recvfrom(2048)
            now = time.monotonic()

            if data != expected or now - last_request < 5:
                continue

            last_request = now

            try:
                subprocess.run(["systemctl", "suspend"], check=True, timeout=30)
            except (OSError, subprocess.SubprocessError) as error:
                print(f"Suspend failed: {error}", flush=True)


if __name__ == "__main__":
    main()
