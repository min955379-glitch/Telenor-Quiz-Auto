#!/usr/bin/env python3
"""Drives the REAL in-app "Check for update" button on an emulator.

usage: inapp_update_test.py OLD.apk EXPECTED_NEW_VERSION_CODE
Installs OLD.apk, taps "Check for update", taps the Android installer's button,
and checks that the installed versionCode became the expected one.
"""
import re, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "com.ibrahim.telenorquizauto"

def adb(*a, check=False):
    r = subprocess.run(["adb", *a], capture_output=True, text=True, timeout=120)
    if check and r.returncode:
        raise SystemExit(f"adb {a} failed: {r.stdout} {r.stderr}")
    return (r.stdout + r.stderr).strip()

def note(level, msg):
    print(f"::{level} title=In-app update test::" + msg.replace("%", "%25").replace("\n", "%0A"), flush=True)

def nodes():
    for _ in range(4):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        x = adb("shell", "cat", "/sdcard/u.xml")
        i = x.find("<?xml")
        if i >= 0:
            try:
                return [(n.get("text") or n.get("content-desc") or "", n.get("bounds"), n.get("package"))
                        for n in ET.fromstring(x[i:]).iter("node")]
            except ET.ParseError:
                pass
        time.sleep(1)
    return []

def tap(regex):
    for t, b, _ in nodes():
        if re.fullmatch(regex, t.strip(), re.I):
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", b))
            if x2 > x1 and y2 > y1:
                adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                return True
    return False

def version():
    m = re.search(r"versionCode=(\d+)", adb("shell", "dumpsys", "package", PKG))
    return int(m.group(1)) if m else None

def main():
    old, want = sys.argv[1], int(sys.argv[2])
    adb("install", "-r", old, check=True)
    adb("shell", "appops", "set", PKG, "REQUEST_INSTALL_PACKAGES", "allow")
    before = version()
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    time.sleep(3)
    w, h = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    for _ in range(8):
        if tap(r"check for updates?"):
            break
        adb("shell", "input", "swipe", str(w // 2), str(int(h * .8)), str(w // 2), str(int(h * .35)), "400")
        time.sleep(1)
    else:
        note("error", "Button 'Check for update' not found. Screen: " + " | ".join(t for t, _, _ in nodes() if t))
        return 1
    seen = []
    end = time.time() + 120
    while time.time() < end:
        time.sleep(3)
        if version() == want:
            note("notice", f"PASS: installed app went from versionCode {before} to {want} using its own update button.")
            return 0
        n = nodes()
        s = " | ".join(t for t, _, _ in n if t)[:300]
        if s and (not seen or seen[-1] != s):
            seen.append(s)
        if any((p or "").endswith("packageinstaller") for _, _, p in n):
            tap(r"install|update|continue")
    note("error", f"FAIL: versionCode is {version()} (was {before}, wanted {want}). Screens seen:\n" + "\n".join(seen[-6:]))
    return 1

sys.exit(main())
