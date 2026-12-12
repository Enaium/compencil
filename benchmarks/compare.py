"""Build and time the same checkerboard layout on Compencil/JVM and GPUI."""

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
from datetime import datetime, timezone
from pathlib import Path

BENCH = Path(__file__).resolve().parent
ROOT = BENCH.parent


def output(command, env=None, cwd=ROOT):
    return subprocess.check_output(command, cwd=cwd, env=env, text=True).strip()


def java_environment():
    env = os.environ.copy()
    if not env.get("JAVA_HOME") and sys.platform == "darwin":
        env["JAVA_HOME"] = output(["/usr/libexec/java_home", "-v", "21"])
    java = Path(env["JAVA_HOME"], "bin", "java") if env.get("JAVA_HOME") else "java"
    version = output([java, "--version"], env)
    if not re.search(r"^(?:java|openjdk) 21[. +]", version):
        raise SystemExit("Set JAVA_HOME to a JDK 21 installation.")
    return env, version


def sha256(path):
    with path.open("rb") as stream:
        digest = hashlib.sha256()
        for chunk in iter(lambda: stream.read(65536), b""):
            digest.update(chunk)
        return digest.hexdigest()


def measure(command, parameters, env):
    stdout = output([*command, *map(str, parameters)], env)
    samples = [int(line.split()[1]) for line in stdout.splitlines() if line.startswith("sample_ns ")]
    if len(samples) != parameters[-1] or min(samples) <= 0:
        raise RuntimeError(f"Invalid result from {command[0]}: {stdout}")
    return {
        "median_ns": statistics.median(samples),
        "p95_ns": sorted(samples)[math.ceil(0.95 * len(samples)) - 1],
        "samples_ns": samples,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__, epilog=(
        "Requires JDK 21, the repository Gradle wrapper, and Rust 1.100.1 (pinned for rustup). "
        "Both executables validate every rectangle's color, size and position outside the timer. "
        "This measures synchronous CPU layout only. No window is presented."
    ))
    parser.add_argument("--output", type=Path, help="write the JSON report to this path (default: stdout)")
    parser.add_argument("--columns", type=int, default=16, help="positive even column count (default: 16)")
    parser.add_argument("--rows", type=int, default=12, help="positive row count (default: 12)")
    parser.add_argument("--tile-width", type=int, default=24, help="mean tile width in pixels (default: 24)")
    parser.add_argument("--tile-height", type=int, default=20, help="tile height in pixels (default: 20)")
    parser.add_argument("--warmup", type=int, default=256, help="discarded iterations per process (default: 256)")
    parser.add_argument("--samples", type=int, default=101, help="retained single-layout samples (default: 101)")
    args = parser.parse_args()
    if (args.columns < 2 or args.columns % 2 or args.rows < 1 or args.tile_width < 2 or
            args.tile_height < 1 or args.warmup < 0 or args.samples < 1):
        parser.error("use positive dimensions, an even column count, tile width >= 2, warmup >= 0 and samples >= 1")
    parameters = [args.columns, args.rows, args.tile_width, args.tile_height, args.warmup, args.samples]
    env, java_version = java_environment()
    manifest = BENCH / "gpui" / "Cargo.toml"
    gradlew = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    subprocess.run([gradlew, "--console=plain", ":benchmarks:compencil:installDist"],
                   cwd=ROOT, env=env, stdout=sys.stderr, check=True)
    subprocess.run(["cargo", "build", "--release", "--locked"],
                   cwd=manifest.parent, env=env, stdout=sys.stderr, check=True)
    metadata = json.loads(output(["cargo", "metadata", "--locked", "--format-version", "1", "--no-deps"],
                                 env, manifest.parent))
    gpui = Path(metadata["target_directory"]) / "release" / ("compencil-gpui-layout" + (".exe" if os.name == "nt" else ""))
    dist = BENCH / "compencil" / "build" / "install" / "compencil-layout"
    compencil = dist / "bin" / ("compencil-layout" + (".bat" if os.name == "nt" else ""))
    cpu = output(["sysctl", "-n", "machdep.cpu.brand_string"]) if sys.platform == "darwin" else platform.processor()
    kotlin = re.search(r'^kotlin = "([^"]+)"', (ROOT / "gradle/libs.versions.toml").read_text(), re.M)[1]
    gradle = re.search(r"gradle-([0-9.]+)-bin", (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text())[1]
    report = {
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
        "metric": "Wall-clock nanoseconds for one synchronous CPU layout on a freshly constructed tree",
        "scope": {
            "compencil": "UiNode.measureNode with fixed constraints followed by Placeable.place(0, 0)",
            "gpui": "AnyElement.layout_as_root with definite dimensions, including Div layout requests and Taffy computation",
            "excluded": "Tree construction, recomposition, drawing commands, prepaint, rasterization, presentation, and verification are outside both timers.",
        },
        "workload": {
            "columns": args.columns, "rows": args.rows, "rectangles": args.columns * args.rows,
            "width_px": args.columns * args.tile_width, "height_px": args.rows * args.tile_height,
            "tile_width_px": args.tile_width, "tile_height_px": args.tile_height, "device_scale": 1,
            "width_pattern": "Alternating mean width minus/plus one pixel, reversed every iteration",
            "checkerboard_rgb": ["e04030", "2060c0"],
        },
        "sampling": {"warmup": args.warmup, "samples": args.samples, "p95": "nearest rank", "order": ["compencil", "gpui"]},
        "environment": {
            "os": platform.platform(), "arch": platform.machine(), "cpu": cpu, "java": java_version,
            "gradle": gradle, "kotlin": kotlin, "jvm_options": ["-Xms256m", "-Xmx256m", "-XX:+UseSerialGC"],
            "gpui": "0.3.0", "cargo": output(["cargo", "--version"], env, manifest.parent),
            "rustc": output(["rustc", "-Vv"], env, manifest.parent),
            "rust_profile": "release", "cargo_lock_sha256": sha256(manifest.with_name("Cargo.lock")),
            "gpui_binary_sha256": sha256(gpui),
            "jars_sha256": {jar.name: sha256(jar) for jar in sorted((dist / "lib").glob("*.jar"))},
        },
        "compencil": measure([compencil], parameters, env),
        "gpui": measure([gpui], parameters, env),
    }
    text = json.dumps(report, indent=2) + "\n"
    if args.output:
        args.output.write_text(text)
    else:
        sys.stdout.write(text)


if __name__ == "__main__":
    main()
