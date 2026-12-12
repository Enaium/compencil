"""Compare the same configurable-count bouncing-square animation in Compencil and GPUI.

With an awake display this measures real window callback cadence. With the
display locked it falls back to a render-only mode: update, scene/display-list
construction and GPU submission, without presentation or vsync.
"""

import argparse
import hashlib
import json
import math
import os
import platform
import re
import statistics
import subprocess
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

from compare import BENCH, ROOT, output, sha256
from window_frames import display_state

WIDTH, HEIGHT, DEFAULT_COUNT, SEED = 1280, 800, 5000, 42
JVM_ARGS = ["-XstartOnFirstThread", "-Xms512m", "-Xmx512m", "-XX:+UseSerialGC"]


def java_environment():
    env = os.environ.copy()
    if not env.get("JAVA_HOME"):
        if sys.platform == "darwin":
            try:
                env["JAVA_HOME"] = output(["/usr/libexec/java_home", "-v", "21"])
            except subprocess.CalledProcessError:
                pass
        if not env.get("JAVA_HOME"):
            env["JAVA_HOME"] = str(Path(sys.executable).resolve().parent.parent)
    java = Path(env["JAVA_HOME"], "bin", "java") if env.get("JAVA_HOME") else "java"
    version = output([java, "--version"], env)
    if not re.search(r"^(?:java|openjdk) (?:2[1-9]|[3-9]\d)", version):
        raise SystemExit("Set JAVA_HOME to JDK 21 or newer.")
    return env, version


def tree_sha256(path):
    digest = hashlib.sha256()
    for child in sorted(path.rglob("*")):
        if child.is_file():
            digest.update(child.relative_to(path).as_posix().encode())
            digest.update(child.read_bytes())
    return digest.hexdigest()


def stats(values):
    ordered = sorted(values)
    return {
        "median_ns": statistics.median(values),
        "p95_ns": ordered[math.ceil(0.95 * len(values)) - 1],
        "p99_ns": ordered[math.ceil(0.99 * len(values)) - 1],
        "max_ns": max(values),
        "median_ms": statistics.median(values) / 1_000_000,
        "p95_ms": ordered[math.ceil(0.95 * len(values)) - 1] / 1_000_000,
        "p99_ms": ordered[math.ceil(0.99 * len(values)) - 1] / 1_000_000,
        "max_ms": max(values) / 1_000_000,
    }


def parse(stdout, samples, real_window, count):
    info = {}
    series = {"sample_ns": [], "frame_ns": [], "update_ns": [], "build_ns": [], "paint_ns": [], "draw_ns": []}
    for line in stdout.splitlines():
        key, _, value = line.partition(" ")
        if key in info:
            continue
        if key in ("configuration", "renderer", "framebuffer", "paints"):
            info[key] = value
        elif key == "refresh_ns":
            info[key] = int(value)
        elif key in series:
            series[key].append(int(value))
        elif key == "warning":
            continue
    if info.get("configuration") != f"{count} {WIDTH} {HEIGHT} {SEED}":
        raise RuntimeError(f"Unexpected workload configuration: {info.get('configuration')!r}")
    primary = "sample_ns" if real_window else "frame_ns"
    if len(series[primary]) != samples or min(series[primary]) <= 0:
        raise RuntimeError(f"Incomplete {primary}: {len(series[primary])} values")
    if not real_window and "paints" in info and int(info["paints"]) != samples:
        raise RuntimeError(f"GPUI painted {info['paints']} of {samples} scenes")
    result = {
        "renderer": info.get("renderer"),
        "framebuffer": info.get("framebuffer"),
        "refresh_ns": info.get("refresh_ns"),
        "paints": int(info["paints"]) if "paints" in info else None,
        "primary": stats(series[primary]),
        "samples_ns": series[primary],
    }
    for key in ("update_ns", "build_ns", "paint_ns", "draw_ns"):
        if len(series[key]) == samples:
            result[key] = stats(series[key])
            result[f"{key}_values"] = series[key]
    return result


def run(command, timeout, env, cwd, focus=False):
    if not focus:
        completed = subprocess.run(command, env=env, cwd=cwd, stdout=subprocess.PIPE,
                                   stderr=subprocess.PIPE, text=True, timeout=timeout)
        if completed.returncode != 0:
            raise RuntimeError(f"{command[0]} failed:\n{completed.stderr[-4000:]}")
        return completed.stdout
    process = subprocess.Popen(command, env=env, cwd=cwd, stdout=subprocess.PIPE,
                               stderr=subprocess.PIPE, text=True)
    try:
        # A window launched by a benchmark does not necessarily become key.
        time.sleep(1.0)
        focused = subprocess.run(
            ["osascript", "-e",
             f'tell application "System Events" to set frontmost of first process whose unix id is {process.pid} to true'],
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
        )
        if focused.returncode != 0:
            print(f"warning: could not focus benchmark process: {focused.stderr.strip()}", file=sys.stderr)
        stdout, stderr = process.communicate(timeout=timeout)
    except subprocess.TimeoutExpired:
        process.kill()
        process.communicate()
        raise RuntimeError(f"{command[0]} timed out")
    if process.returncode != 0:
        raise RuntimeError(f"{command[0]} failed:\n{stderr[-4000:]}")
    return stdout


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--warmup", type=int, default=120, help="discarded frames (default: 120)")
    parser.add_argument("--samples", type=int, default=600, help="recorded frames (default: 600)")
    parser.add_argument("--count", type=int, default=DEFAULT_COUNT, help="rectangle count (default: 5000)")
    parser.add_argument("--output", type=Path, help="write the JSON report here (default: stdout)")
    args = parser.parse_args()
    if args.warmup < 0 or args.samples < 1 or args.count < 1:
        parser.error("warmup >= 0, samples >= 1 and count >= 1 are required")
    if sys.platform != "darwin":
        parser.error("the compared GPUI macOS backend requires macOS")
    env, java_version = java_environment()
    gradlew = ROOT / "gradlew"
    subprocess.run([gradlew, "--console=plain", ":benchmarks:compencil:installWindowFrames"],
                   cwd=ROOT, env=env, stdout=sys.stderr, check=True)
    gpui_crate = BENCH / "gpui" / "bouncing"
    env.setdefault("CARGO_TARGET_DIR", str(BENCH / "gpui" / "target"))
    subprocess.run(["cargo", "build", "--release", "--locked"], cwd=gpui_crate, env=env,
                   stdout=sys.stderr, check=True)
    metadata = json.loads(output(["cargo", "metadata", "--locked", "--format-version", "1", "--no-deps"],
                                 env, gpui_crate))
    gpui = Path(metadata["target_directory"]) / "release" / "compencil-gpui-bouncing"
    dist = BENCH / "compencil" / "build" / "windowFrames"
    java = Path(env["JAVA_HOME"], "bin", "java")
    java_command = [str(java), *JVM_ARGS, "-cp",
                    f"{dist / 'classes'}{os.pathsep}{dist / 'lib'}/*",
                    "cn.enaium.compencil.benchmarks.BouncingSquaresKt",
                    str(args.warmup), str(args.samples)]
    initial_display = display_state()
    real_window = not any(initial_display.values())
    mode = "window_callbacks" if real_window else "offscreen_scene_submission"
    if not real_window:
        print(f"Display state {initial_display}; measuring render-only frames.", file=sys.stderr)
        java_command.extend(["headless", str(args.count)])
        gpui_command = [str(gpui), str(args.warmup), str(args.samples), "--manual",
                        "--count", str(args.count)]
    else:
        java_command.append(str(args.count))
        gpui_command = [str(gpui), str(args.warmup), str(args.samples), "--count", str(args.count)]
    timeout = 60 + (args.warmup + args.samples) * 0.25
    compencil_stdout = run(java_command, timeout, env, ROOT, focus=real_window)
    gpui_stdout = run(gpui_command, timeout, env, ROOT, focus=real_window)
    if real_window and any(display_state().values()):
        raise RuntimeError("The display locked or slept during the measurement")
    compencil = parse(compencil_stdout, args.samples, real_window, args.count)
    rust = parse(gpui_stdout, args.samples, real_window, args.count)
    if compencil["renderer"] is None or rust["renderer"] is None:
        raise RuntimeError("The benchmark did not report its renderer")
    report = {
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
        "status": mode,
        "display_state": initial_display,
        "metric": ("Callback intervals and per-frame CPU work in real windows."
                   if real_window else
                   "Per-frame update, scene/display-list construction and GPU submission without "
                   "presentation or vsync."),
        "scope": {
            "workload": f"{args.count} rectangles with deterministic random size, position, color and velocity; "
                        f"edge bounce in a {WIDTH}x{HEIGHT} logical viewport at seed {SEED}.",
            "compencil": ("withFrameNanos interval and Canvas/DisplayList plus SDL Metal submission."
                          if real_window else
                          "Squares update + UiComposition.render display-list build + SDL_GPU Metal drawOffscreen submission."),
            "gpui": ("Window::on_next_frame interval and Canvas paint_quad scene construction."
                     if real_window else
                     "Squares update + Canvas paint_quad scene construction + Window::draw. "
                     "One readback after all measured frames forces GPU completion."),
            "excluded": ("Presentation/vsync, display scanout, input latency and GPU completion are outside the per-frame "
                         "numbers." if not real_window else
                         "Display scanout, photon latency, input latency and GPU completion are not directly timestamped."),
        },
        "sampling": {"warmup": args.warmup, "samples": args.samples, "p95": "nearest rank",
                     "order": ["compencil", "gpui"], "processes_per_host": 1},
        "environment": {
            "os": platform.platform(), "cpu": output(["sysctl", "-n", "machdep.cpu.brand_string"]),
            "java": java_version, "jvm_options": JVM_ARGS, "gpui": "0.3.0",
            "rustc": output(["rustc", "-Vv"], env, gpui_crate),
            "cargo_lock_sha256": sha256(gpui_crate / "Cargo.lock"),
            "gpui_binary_sha256": sha256(gpui),
            "compencil_classes_sha256": tree_sha256(dist / "classes"),
        },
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
