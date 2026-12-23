"""Compare a multi-scenario Compencil UI benchmark suite against equivalent GPUI scenes.

Each scenario is run as a separate process in both frameworks. Per-frame timing is
manual/offscreen: Compencil updates state, builds its display list and submits the
SDL_GPU frame through SdlOffscreenWindow; GPUI updates scene state and runs its
manual window draw (element render, layout, prepaint, paint and GPU submission).
No presentation/vsync is included. One readback after all measured frames forces
GPU completion.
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
from datetime import datetime, timezone
from pathlib import Path

from compare import BENCH, ROOT, output, sha256

SCENARIOS = ["layout", "effects", "text", "shapes", "lazy"]
JVM_ARGS = ["-XstartOnFirstThread", "-Xms768m", "-Xmx768m", "-XX:+UseSerialGC"]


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


def stats(values):
    ordered = sorted(values)
    return {
        "median_ns": statistics.median(values),
        "p95_ns": ordered[math.ceil(0.95 * len(values)) - 1],
        "p99_ns": ordered[math.ceil(0.99 * len(values)) - 1],
        "max_ns": max(values),
    }


def parse(stdout, scenario, samples):
    info = {}
    series = {"frame_ns": [], "update_ns": [], "build_ns": [], "draw_ns": []}
    for line in stdout.splitlines():
        key, _, value = line.partition(" ")
        if key == "configuration":
            parts = value.split()
            if len(parts) != 6 or parts[0] != "scenario" or parts[1] != scenario:
                raise RuntimeError(f"Unexpected configuration line: {line!r}")
            info["count"] = int(parts[2])
            info["width"] = int(parts[3])
            info["height"] = int(parts[4])
            info["seed"] = int(parts[5])
        elif key in ("renderer", "framebuffer", "renders"):
            info[key] = value
        elif key in series:
            series[key].append(int(value))
        elif key == "refresh_ns":
            info[key] = int(value)
        elif line.strip():
            raise RuntimeError(f"Unexpected benchmark output: {line!r}")
    if len(series["frame_ns"]) != samples or min(series["frame_ns"]) <= 0:
        raise RuntimeError(
            f"Incomplete frame samples for {scenario}: {len(series['frame_ns'])}/{samples}"
        )
    result = {
        "count": info["count"],
        "width": info["width"],
        "height": info["height"],
        "seed": info["seed"],
        "renderer": info.get("renderer"),
        "framebuffer": info.get("framebuffer"),
        "renders": int(info["renders"]) if "renders" in info else None,
        "frame": stats(series["frame_ns"]),
        "update": stats(series["update_ns"]),
        "samples_ns": series["frame_ns"],
    }
    if "build_ns" in series and len(series["build_ns"]) == samples:
        result["build"] = stats(series["build_ns"])
        result["build_ns"] = series["build_ns"]
    if "draw_ns" in series and len(series["draw_ns"]) == samples:
        result["draw"] = stats(series["draw_ns"])
        result["draw_ns"] = series["draw_ns"]
    return result


def run(command, timeout, env, cwd):
    completed = subprocess.run(
        command,
        cwd=cwd,
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        timeout=timeout,
    )
    if completed.returncode != 0:
        raise RuntimeError(
            f"{command[0]} failed for {' '.join(command[-3:])}:\n{completed.stderr[-6000:]}"
        )
    return completed.stdout


def tree_sha256(path):
    digest = hashlib.sha256()
    for child in sorted(path.rglob("*")):
        if child.is_file():
            digest.update(child.relative_to(path).as_posix().encode())
            digest.update(child.read_bytes())
    return digest.hexdigest()


def ms(value_ns):
    return f"{value_ns / 1_000_000:.3f} ms"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--warmup", type=int, default=60, help="discarded frames per scenario (default: 60)")
    parser.add_argument("--samples", type=int, default=180, help="recorded frames per scenario (default: 180)")
    parser.add_argument("--scenarios", default=",".join(SCENARIOS), help="comma-separated scenario names")
    parser.add_argument("--runtime", default="native", choices=["native", "jvm"],
                        help="Compencil runtime (default: Kotlin/Native)")
    parser.add_argument("--backend", default="Metal", choices=["Metal", "Vulkan", "OpenGl", "OpenGlEs", "Software"],
                        help="Compencil renderer backend (default: Metal)")
    parser.add_argument("--output", type=Path, help="write JSON report to this path")
    args = parser.parse_args()
    if args.warmup < 0 or args.samples < 1:
        parser.error("warmup >= 0 and samples >= 1 are required")
    scenarios = [value.strip() for value in args.scenarios.split(",") if value.strip()]
    if not scenarios or any(value not in SCENARIOS for value in scenarios):
        parser.error(f"scenarios must be a subset of {', '.join(SCENARIOS)}")
    env, java_version = java_environment()
    gradlew = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    kotlin_version = re.search(r'^kotlin = "([^"]+)"', (ROOT / "gradle/libs.versions.toml").read_text(), re.M).group(1)

    if args.runtime == "native":
        machine = platform.machine().lower()
        if machine in ("arm64", "aarch64"):
            target, target_dir = "MacosArm64", "macosArm64"
        else:
            target, target_dir = "MacosX64", "macosX64"
        subprocess.run(
            [gradlew, "--console=plain", f":benchmarks:native:linkScenariosReleaseExecutable{target}"],
            cwd=ROOT,
            env=env,
            stdout=sys.stderr,
            check=True,
        )
        compencil_binary = (
            BENCH / "native" / "build" / "bin" / target_dir / "scenariosReleaseExecutable" /
            "compencil-scenarios-native.kexe"
        )
        if not compencil_binary.is_file():
            raise SystemExit(f"Native scenario benchmark was not linked: {compencil_binary}")
        runtime_label = f"Kotlin/Native {kotlin_version}"
    else:
        subprocess.run(
            [gradlew, "--console=plain", ":benchmarks:compencil:installWindowFrames"],
            cwd=ROOT,
            env=env,
            stdout=sys.stderr,
            check=True,
        )
        dist = BENCH / "compencil" / "build" / "windowFrames"
        java = Path(env["JAVA_HOME"], "bin", "java")
        compencil_binary = None
        runtime_label = f"Kotlin/JVM {kotlin_version}"

    gpui_crate = BENCH / "gpui" / "scenarios"
    env.setdefault("CARGO_TARGET_DIR", str(BENCH / "gpui" / "target"))
    subprocess.run(
        ["cargo", "build", "--release", "--locked"],
        cwd=gpui_crate,
        env=env,
        stdout=sys.stderr,
        check=True,
    )
    metadata = json.loads(
        output(["cargo", "metadata", "--locked", "--format-version", "1", "--no-deps"], env, gpui_crate)
    )
    gpui_binary = Path(metadata["target_directory"]) / "release" / "compencil-gpui-scenarios"
    if not gpui_binary.is_file():
        raise SystemExit(f"GPUI scenario binary not found: {gpui_binary}")

    results = {}
    for scenario in scenarios:
        if args.runtime == "native":
            compencil_command = [
                str(compencil_binary),
                scenario,
                str(args.warmup),
                str(args.samples),
                f"--backend={args.backend}",
            ]
        else:
            classpath = [str(dist / "classes"), f"{dist / 'lib'}/*"]
            compencil_command = [
                str(java),
                *JVM_ARGS,
                "-cp",
                os.pathsep.join(classpath),
                "cn.enaium.compencil.benchmarks.scenarios.ScenariosKt",
                scenario,
                str(args.warmup),
                str(args.samples),
                f"--backend={args.backend}",
            ]
        gpui_command = [str(gpui_binary), scenario, str(args.warmup), str(args.samples)]
        timeout = 120 + (args.warmup + args.samples) * 0.5
        compencil_stdout = run(compencil_command, timeout, env, ROOT)
        gpui_stdout = run(gpui_command, timeout, env, ROOT)
        compencil = parse(compencil_stdout, scenario, args.samples)
        gpui = parse(gpui_stdout, scenario, args.samples)
        if (compencil["count"], compencil["width"], compencil["height"]) != (
            gpui["count"], gpui["width"], gpui["height"]
        ):
            raise RuntimeError(f"Scenario geometry mismatch for {scenario}: {compencil} vs {gpui}")
        ratio = compencil["frame"]["median_ns"] / gpui["frame"]["median_ns"]
        results[scenario] = {
            "compencil": compencil,
            "gpui": gpui,
            "comparison": {
                "median_ratio_compencil_over_gpui": ratio,
                "median_delta_percent": (ratio - 1.0) * 100.0,
                "compencil_faster": ratio < 1.0,
            },
        }
        print(
            f"{scenario:8s}  scenario  comp={ms(compencil['frame']['median_ns'])} "
            f"gpui={ms(gpui['frame']['median_ns'])}  ratio={ratio:.2f}x"
        , file=sys.stderr)

    report = {
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
        "metric": (
            "Wall-clock nanoseconds for one manual/offscreen frame: state update + front-end scene/display-list "
            "construction + GPU command submission. No presentation/vsync; final readback forces completion."
        ),
        "scope": {
            "compencil": (
                "State update + sendFrame/recomposition + UiComposition.render display-list build + "
                f"SDL_GPU {args.backend} drawOffscreen submission."
            ),
            "gpui": (
                "State update + manual Window::draw (view render, element layout, prepaint, paint, "
                "scene construction and Metal command submission)."
            ),
            "excluded": (
                "Presentation/vsync, scanout/photon latency, input latency, and per-frame GPU completion. "
                "One readback after all samples waits for submitted GPU work."
            ),
            "display_scale": "Both frameworks use the window/framebuffer scale factor; Compencil renders to its 2x framebuffer on Retina.",
        },
        "scenarios": {
            "layout": "160 dashboard cards (10x16): rounded backgrounds, borders, header bars, chip rows; phase changes header width and color parity.",
            "effects": "80 cards (8x10): rounded backgrounds, borders, shadows and conditional alpha; phase changes header width and alpha cardinality.",
            "text": "80 cells (20x4), two real-font labels per cell; the title includes the changing phase so each frame reshapes unique text.",
            "shapes": "3000 deterministic rounded rectangles/circles moving every frame in a Canvas; same LCG and geometry in both frameworks.",
            "lazy": "10,000-row virtualized vertical list scrolled 4 logical pixels per frame; rounded row cards, accent bars and one real-font label per visible row.",
        },
        "sampling": {
            "warmup": args.warmup,
            "samples": args.samples,
            "p95": "nearest rank",
            "processes_per_host_per_scenario": 1,
            "order": ["compencil", "gpui"],
        },
        "environment": {
            "os": platform.platform(),
            "arch": platform.machine(),
            "cpu": output(["sysctl", "-n", "machdep.cpu.brand_string"]) if sys.platform == "darwin" else platform.processor(),
            "compencil_runtime": runtime_label,
            "compencil_build_jdk": java_version,
            "compencil_backend": args.backend,
            "gpui": "0.3.0",
            "rustc": output(["rustc", "-Vv"], env, gpui_crate),
            "cargo_lock_sha256": sha256(gpui_crate / "Cargo.lock"),
            "gpui_binary_sha256": sha256(gpui_binary),
            "compencil_binary_sha256": sha256(compencil_binary) if compencil_binary else None,
            "compencil_classes_sha256": tree_sha256(dist / "classes") if args.runtime == "jvm" else None,
        },
        "results": results,
    }
    if args.output:
        text = json.dumps(report, indent=2) + "\n"
        args.output.write_text(text)

    print()
    print(f"{'scenario':10s} {'comp median':>13s} {'gpui median':>13s} {'ratio':>8s} {'comp p95':>13s} {'gpui p95':>13s}")
    for scenario in scenarios:
        c = results[scenario]["compencil"]
        g = results[scenario]["gpui"]
        ratio = results[scenario]["comparison"]["median_ratio_compencil_over_gpui"]
        print(
            f"{scenario:10s} {ms(c['frame']['median_ns']):>13s} {ms(g['frame']['median_ns']):>13s} "
            f"{ratio:7.2f}x {ms(c['frame']['p95_ns']):>13s} {ms(g['frame']['p95_ns']):>13s}"
        )


if __name__ == "__main__":
    main()
