"""Compare application animation callback cadence while scrolling two real Metal windows on macOS."""

import argparse
import json
import math
import os
import platform
import re
import statistics
import subprocess
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path

from compare import BENCH, ROOT, java_environment, output, sha256


WIDTH, HEIGHT, ROWS = 384, 240, 32
ROW_HEIGHT = 20
JVM_ARGS = ["-XstartOnFirstThread", "-Xms256m", "-Xmx256m", "-XX:+UseSerialGC"]


def verify_pixels(capture, width, height, offset):
    scale = width // WIDTH
    if scale < 1 or (width, height) != (WIDTH * scale, HEIGHT * scale):
        raise ValueError(f"Unexpected framebuffer dimensions {width}x{height}")
    colors = [bytes.fromhex("e04030ff"), bytes.fromhex("2060c0ff")]
    strips = [b"".join(colors[(row + col) % 2] * ((23 + 2 * (col % 2)) * scale)
                       for col in range(16)) for row in range(2)]
    expected = b"".join(strips[((y // scale + offset) // ROW_HEIGHT) % 2] for y in range(height))
    actual = capture.read_bytes()
    if len(actual) != len(expected):
        raise ValueError(f"Expected {len(expected)} RGBA bytes, got {len(actual)}")
    if actual != expected:
        byte = next(i for i, (a, e) in enumerate(zip(actual, expected)) if a != e)
        pixel = byte // 4
        p = pixel * 4
        raise ValueError(f"{capture.name} at {pixel % width},{pixel // width}: "
                         f"got {actual[p:p+4].hex()}, expected {expected[p:p+4].hex()} (scroll {offset})")
    return sha256(capture)


def display_state():
    script = '''import CoreGraphics
let session = CGSessionCopyCurrentDictionary() as? [String: Any]
let locked = session?["CGSSessionScreenIsLocked"] as? Bool ?? false
print(locked ? 1 : 0, CGDisplayIsAsleep(CGMainDisplayID()))'''
    locked, asleep = map(int, output(["/usr/bin/swift", "-e", script]).split())
    return {"console_locked": bool(locked), "main_display_asleep": bool(asleep)}


def run_window(command, warmup, samples, env, verify_only):
    with tempfile.TemporaryDirectory(prefix="compencil-frame-capture-") as tmp:
        command = [*command, str(warmup), str(samples), tmp]
        if verify_only:
            command.append("--verify-only")
        stdout = subprocess.run(command, env=env, cwd=ROOT, stdout=subprocess.PIPE, text=True,
                                check=True, timeout=30 + (warmup + samples) * 0.2).stdout
        captures = []
        times = []
        info = {}
        for line in stdout.splitlines():
            if line.startswith("capture "):
                index, width, height, offset = map(int, line.split()[1:])
                expected_offset = (warmup + samples + index) * 2 % (ROWS * ROW_HEIGHT - HEIGHT)
                if index != len(captures) or offset != expected_offset:
                    raise ValueError(f"Unexpected capture {line}")
                checksum = verify_pixels(Path(tmp) / f"capture{index}.rgba", width, height, offset)
                captures.append({"width": width, "height": height, "offset": offset, "rgba_sha256": checksum})
            elif line.startswith("sample_ns "):
                times.append(int(line.split()[1]))
            elif line.startswith(("renderer ", "active ", "refresh_ns ")):
                key, value = line.split(" ", 1)
                info[key] = value
        expected_samples = 0 if verify_only else samples
        if len(times) != expected_samples or any(t <= 0 for t in times) or len(captures) != 2 or "renderer" not in info:
            raise RuntimeError(f"Incomplete window benchmark: {stdout}")
    if verify_only:
        return dict(info, captures=captures)
    ordered = sorted(times)
    return dict(info, captures=captures, median_ns=statistics.median(times),
                p95_ns=ordered[math.ceil(samples * 0.95) - 1], max_ns=max(times),
                intervals_over_25_ms=sum(ns > 25_000_000 for ns in times), samples_ns=times)


def main():
    parser = argparse.ArgumentParser(description=__doc__, epilog=(
        "Requires macOS, its Swift command-line tool, and JDK 21. Both windows close automatically. "
        "With a locked console or sleeping display, only Metal pixel captures are verified."
    ))
    parser.add_argument("--warmup", type=int, default=30, help="discarded callback intervals (default: 30)")
    parser.add_argument("--samples", type=int, default=101, help="recorded callback intervals (default: 101)")
    parser.add_argument("--output", type=Path, help="write the JSON report to this path (default: stdout)")
    parser.add_argument("--verify-only", action="store_true", help="check two GPU frames without measuring pacing")
    args = parser.parse_args()
    if sys.platform != "darwin" or args.warmup < 0 or args.samples < 1:
        parser.error("requires macOS, warmup >= 0 and samples >= 1")
    env, jdk = java_environment()
    crate = BENCH / "gpui" / "window"
    env.setdefault("CARGO_TARGET_DIR", str(BENCH / "gpui" / "target"))
    subprocess.run([ROOT / "gradlew", "--console=plain", ":benchmarks:compencil:installWindowFrames"],
                   cwd=ROOT, env=env, stdout=sys.stderr, check=True)
    subprocess.run(["cargo", "build", "--release", "--locked"], cwd=crate, env=env, stdout=sys.stderr, check=True)
    metadata = json.loads(output(["cargo", "metadata", "--locked", "--format-version", "1", "--no-deps"], env, crate))
    gpui = Path(metadata["target_directory"]) / "release" / "compencil-gpui-window"
    dist = BENCH / "compencil" / "build" / "windowFrames"
    java = Path(env["JAVA_HOME"], "bin", "java")
    java_command = [java, *JVM_ARGS, "-cp", f"{dist / 'classes'}{os.pathsep}{dist / 'lib'}/*",
                    "cn.enaium.compencil.benchmarks.WindowFramesKt"]
    initial_display = display_state()
    verify_only = args.verify_only or any(initial_display.values())
    if verify_only:
        print(f"Validating Metal pixels only. Display state: {initial_display}", file=sys.stderr)
    compencil = run_window(java_command, args.warmup, args.samples, env, verify_only)
    rust = run_window([gpui], args.warmup, args.samples, env, verify_only)
    if not verify_only and any(display_state().values()):
        raise RuntimeError("The console locked or the display went to sleep during measurement")
    if rust["captures"] != compencil["captures"]:
        raise ValueError("Real-window output dimensions or pixels differ between the two renderers")
    report = {
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
        "status": "pixels_verified_only" if verify_only else "callback_intervals_measured",
        "display_state": initial_display,
        "metric": "Monotonic wall-clock interval between entries to consecutive application animation callbacks",
        "scope": {
            "compencil": "System.nanoTime at withFrameNanos callback entry, dispatched by the SDL loop before layout, render and present. The host schedules deadlines from the window display's current refresh rate, with a 60 Hz fallback when SDL has no mode.",
            "gpui": "Instant::now at Window::on_next_frame callback entry in the macOS display-driven frame loop, before the dirty window draws. The callback changes the actual scroll offset and requests the next redraw.",
            "limitations": "Callbacks can run independently of drawable display. Neither probe timestamps actual scanout or photon emission, counts dropped presents, or measures input latency. Scroll distance is per callback, not per wall-clock second.",
            "verification": "Two scroll offsets are checked pixel-for-pixel outside timing. Compencil reads its completed Metal render target. GPUI re-renders its window scene into a drawable-sized Metal texture. Pixel-only mode explicitly redraws the GPUI window without awaiting its display link.",
        },
        "workload": {"viewport_logical": [WIDTH, HEIGHT], "columns": 16, "content_rows": ROWS,
                     "tile_widths": [23, 25], "tile_height": ROW_HEIGHT, "logical_scroll_per_callback": 2,
                     "wrap_at": ROWS * ROW_HEIGHT - HEIGHT, "checkerboard_rgb": ["e04030", "2060c0"],
                     "scroll_controls": ["Compencil verticalScroll / ScrollState", "GPUI overflow_y_scroll / ScrollHandle"]},
        "sampling": {"configured_warmup": args.warmup, "configured_samples": args.samples,
                     "recorded_intervals_per_host": 0 if verify_only else args.samples, "p95": "nearest rank",
                     "order": ["compencil", "gpui"], "processes_per_host": 1},
        "environment": {"os": platform.platform(), "cpu": output(["sysctl", "-n", "machdep.cpu.brand_string"]),
                        "java": jdk, "jvm_options": JVM_ARGS, "gpui": "0.3.0", "rust_profile": "release",
                        "gradle": re.search(r"gradle-([0-9.]+)-bin", (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text())[1],
                        "kotlin": re.search(r'^kotlin = "([^"]+)"', (ROOT / "gradle/libs.versions.toml").read_text(), re.M)[1],
                        "rustc": output(["rustc", "-Vv"], env, crate), "cargo_lock_sha256": sha256(crate / "Cargo.lock"),
                        "gpui_binary_sha256": sha256(gpui), "platform_sdl_sha256": sha256(next((dist / "lib").glob("platform-sdl-*.jar")))},
        "compencil": compencil,
        "gpui": rust,
    }
    text = json.dumps(report, indent=2) + "\n"
    if args.output:
        args.output.write_text(text)
    else:
        sys.stdout.write(text)


if __name__ == "__main__":
    main()
