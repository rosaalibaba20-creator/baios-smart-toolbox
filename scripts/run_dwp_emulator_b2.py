#!/usr/bin/env python3
"""اجرای آزمون شبیه‌ساز نوا با Backend آزمایشگاهی B2 دات روی یک میزبان.

بسته B2 از مسیر محلی داده‌شده خوانده می‌شود و هرگز در مخزن عمومی کپی
نمی‌شود. داده مصنوعی، فقط loopback، بدون هزینه و بدون بازگشت به Mock.
"""
import argparse
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.request


def run(cmd, **kw):
    print("+", " ".join(cmd), flush=True)
    return subprocess.run(cmd, check=True, text=True, **kw)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sandbox", required=True, help="پوشه بازشده بسته مستقل B2 دات")
    ap.add_argument("--seed", type=int, default=7)
    ap.add_argument("--port", type=int, default=8769)
    ap.add_argument("--serial", default=None, help="شناسه شبیه‌ساز در adb devices")
    args = ap.parse_args()

    sandbox = os.path.abspath(args.sandbox)
    if not os.path.isfile(os.path.join(sandbox, "src", "dwp", "service.py")):
        sys.exit("بسته B2 در مسیر داده‌شده پیدا نشد؛ آزمون متوقف شد.")

    adb = ["adb"] + (["-s", args.serial] if args.serial else [])
    devices = subprocess.run(adb + ["get-state"], capture_output=True, text=True)
    if devices.stdout.strip() != "device":
        sys.exit("شبیه‌ساز فعال روی این میزبان نیست؛ آزمون HOLD است و Mock جایگزین نمی‌شود.")

    work = tempfile.mkdtemp(prefix="dwp-b2-emulator-")
    db = os.path.join(work, "dot002-synthetic.sqlite")
    env = dict(os.environ, PYTHONPATH=sandbox)
    server = subprocess.Popen(
        [sys.executable, "-m", "src.dwp.service", "--db", db, "--port", str(args.port)],
        cwd=sandbox, env=env)
    try:
        health_url = f"http://127.0.0.1:{args.port}/dwp/v1/health"
        health = None
        for _ in range(50):
            try:
                with urllib.request.urlopen(health_url, timeout=2) as r:
                    health = json.load(r)
                break
            except Exception:
                time.sleep(0.2)
        if not health:
            sys.exit("سرویس B2 بالا نیامد؛ نتیجه‌ای جعل نشد.")
        data = health.get("data", health)
        assert data.get("mode") == "local_sandbox", data
        assert health.get("contract_version", data.get("contract_version")) == "1.0.0", health
        assert data.get("effect_authorized") is False, data
        assert data.get("production_ready") is False, data

        run(adb + ["reverse", f"tcp:{args.port}", f"tcp:{args.port}"])
        try:
            run(["gradle", "--no-daemon", ":apps:android:connectedDebugAndroidTest",
                 "-Pandroid.testInstrumentationRunnerArguments.class="
                 "ir.baios.toolbox.dwp.DwpLabEmulatorB2Test",
                 "-Pandroid.testInstrumentationRunnerArguments.dwpLabBaseUrl="
                 f"http://127.0.0.1:{args.port}",
                 "-Pandroid.testInstrumentationRunnerArguments.dwpLabSeed="
                 f"{args.seed}"])
        finally:
            subprocess.run(adb + ["reverse", "--remove", f"tcp:{args.port}"])

        remote = "/sdcard/Android/data/ir.baios.toolbox/files"
        client_result = os.path.join(work, "client-result.json")
        summary = os.path.join(work, "dwp-emulator-summary.json")
        run(adb + ["pull", f"{remote}/client-result.json", client_result])
        run(adb + ["pull", f"{remote}/dwp-emulator-summary.json", summary])
        verify = subprocess.run(
            [sys.executable, "-m", "examples.dwp.verify_dot002_receipt",
             "--db", db, "--client-result", client_result],
            cwd=sandbox, env=env, capture_output=True, text=True)
        print(verify.stdout)
        print(verify.stderr, file=sys.stderr)
        if verify.returncode != 0 or "MATCH" not in verify.stdout:
            sys.exit("تطبیق رسید با DB دات MATCH نشد؛ پذیرش اعلام نمی‌شود.")
        print(open(summary, encoding="utf-8").read())
        print(f"شواهد در {work} نگه داشته شد.")
    finally:
        server.terminate()
        try:
            server.wait(timeout=5)
        except subprocess.TimeoutExpired:
            server.kill()


if __name__ == "__main__":
    main()
