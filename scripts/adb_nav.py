#!/usr/bin/env python3
"""
Keyboard2DPad — ADB navigation bridge (NEXT STEPS, MECHANISM.md #3).

A normal app cannot inject raw KEYCODE_DPAD_* events system-wide on non-root
Fire OS 6.7.1. But `adb shell input keyevent` CAN (proven on this device).
This bridge turns Mouse2DPad's on-screen / logcat action stream into real
`input keyevent` calls, giving genuine global DPAD control while a computer is
tethered via adb.

How it works
------------
1. Run Mouse2DPad on the Fire TV with the controller ENABLED. The app prints
   debug lines like:
        Mouse2DPad: OUT: DPAD_RIGHT
        Mouse2DPad: OUT: HOME
        Mouse2DPad: OUT: BACK
        Mouse2DPad: OUT: SELECT
        Mouse2DPad: SKIP(off): DPAD_LEFT      (only when controller is off)
2. Run this bridge on the host. It watches `adb logcat` and for each OUT line
   issues the equivalent `input keyevent`.
3. Because this runs over adb, it commands the focused window *right now*:
   the Fire TV Home screen, any app, etc.

Keycode map (Fire OS verified):
    DPAD_UP=19, DPAD_DOWN=20, DPAD_LEFT=21, DPAD_RIGHT=22,
    DPAD_CENTER=23, BACK=4, HOME=3

Usage
-----
    adb connect XXX.XXX.XXX.XXX:5555
    python scripts/adb_nav.py XXX.XXX.XXX.XXX:5555
"""
import subprocess
import sys
import time

KEYCODE = {
    "DPAD_UP": 19,
    "DPAD_DOWN": 20,
    "DPAD_LEFT": 21,
    "DPAD_RIGHT": 22,
    "SELECT": 23,       # DPAD_CENTER
    "BACK": 4,
    "HOME": 3,
    "MENU": 119,        # Fire TV menu / "blue" button
    "SCROLL_UP": 19,    # wheel up  -> DPAD_UP
    "SCROLL_DOWN": 20,  # wheel down -> DPAD_DOWN
}


def adb(device, *args):
    cmd = ["adb", "-s", device, "shell", "input"] + list(args)
    subprocess.run(cmd, check=False)


def main():
    device = sys.argv[1] if len(sys.argv) > 1 else "XXX.XXX.XXX.XXX:5555"

    # Ensure we are connected.
    r = subprocess.run(["adb", "connect", device], capture_output=True, text=True)
    print("connect:", r.stdout.strip())

    print(f"Listening to Key2DPad actions on {device} …  (Ctrl+C to stop)")
    # `adb logcat` streams continuously; -s filters to our tag.
    proc = subprocess.Popen(
        ["adb", "-s", device, "logcat", "-v", "time", "-s", "Key2DPad:*"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
        bufsize=1)

    try:
        for line in proc.stdout:
            line = line.strip()
            if "OUT:" in line:
                key = line.split("OUT:")[-1].strip()
                if key in KEYCODE:
                    # throttle: at most one key every 100 ms (safety).
                    print(f"  -> keyevent {KEYCODE[key]} ({key})")
                    adb(device, "keyevent", str(KEYCODE[key]))
                    time.sleep(0.1)
    except KeyboardInterrupt:
        pass
    finally:
        proc.terminate()


if __name__ == "__main__":
    main()
