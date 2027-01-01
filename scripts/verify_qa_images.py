"""Reject missing, blank or non-PNG screenshot evidence; no dependencies.

Also collects the all-pages redesign screenshots that the instrumented
tests wrote into the additional test output directory (pulled by Gradle
into build/outputs/androidTest-results) into qa-screenshots/, so the
evidence artifact carries every page without a workflow change.
"""
from pathlib import Path
import shutil
import subprocess
import struct
import zlib

qa = Path("qa-screenshots")
qa.mkdir(exist_ok=True)
try:
    listing = subprocess.run(
        ["adb", "shell", "ls", "/data/local/tmp/baios-qa-page-*.png"],
        capture_output=True, text=True, timeout=60,
    ).stdout.split()
    for remote in listing:
        local = qa / remote.rsplit("baios-qa-", 1)[-1]
        subprocess.run(["adb", "pull", remote, str(local)],
                       capture_output=True, timeout=60)
except Exception as exc:  # adb absent locally; Gradle output may still exist
    print(f"adb pull skipped: {exc}")
collected = 0
for found in sorted(Path(".").glob("**/build/outputs/androidTest-results/**/*.png")):
    if found.name.startswith("page-"):
        shutil.copyfile(found, qa / found.name)
        collected += 1
print(f"Collected {collected} all-pages screenshots")
collected = len(list(qa.glob("page-*.png")))
print(f"All-pages screenshots in evidence: {collected}")
assert collected >= 50, f"Too few all-pages screenshots: {collected}"

names = ["home", "search", "stopwatch", "length-result", "text-result"]
paths = [qa / (name + ".png") for name in names] + sorted(qa.glob("page-*.png"))
for path in paths:
    raw = path.read_bytes()
    assert len(raw) > 1024 and raw[:8] == b"\x89PNG\r\n\x1a\n", f"Invalid screenshot: {path}"
    assert raw[12:16] == b"IHDR", f"No PNG header: {path}"
    width, height = struct.unpack(">II", raw[16:24])
    assert width >= 320 and height >= 480, f"Unexpected dimensions: {path}"
    offset = 8
    seen = []
    while offset + 12 <= len(raw):
        length, kind = struct.unpack(">I4s", raw[offset:offset+8])
        assert offset + 12 + length <= len(raw), f"Truncated PNG: {path}"
        data = raw[offset+8:offset+8+length]
        crc, = struct.unpack(">I", raw[offset+8+length:offset+12+length])
        assert zlib.crc32(kind + data) & 0xffffffff == crc, f"CRC mismatch: {path}"
        seen.append(kind)
        offset += 12 + length
        if kind == b"IEND":
            break
    assert seen[-1:] == [b"IEND"] and b"IDAT" in seen and offset == len(raw), f"Incomplete PNG: {path}"
    print(f"Verified {path}: {width}x{height}, {len(raw)} bytes")
print(f"Verified {len(paths)} screenshots in total")
