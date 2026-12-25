#!/usr/bin/env python3
"""Frame-time statistics for Nocturne FrameLog JSONL (P14.1 analysis helper)."""
import argparse
import json
import math
import os
import subprocess
import sys
import time


def load(path):
    rows = []
    with open(path, encoding="utf8") as stream:
        for line in stream:
            try:
                row = json.loads(line)
            except json.JSONDecodeError:
                continue
            if isinstance(row, dict) and "nanoTime" in row:
                rows.append(row)
    rows.sort(key=lambda row: row["nanoTime"])
    return rows


def percentile(values, q):
    if not values:
        return None
    ordered = sorted(values)
    return ordered[min(len(ordered) - 1, max(0, math.ceil(len(ordered) * q) - 1))]


def frame_stats(rows, warmup_s=0.0, sample_s=0.0):
    if len(rows) < 2:
        return {"frames": 0, "error": "need at least two frames"}
    start = rows[0]["nanoTime"] + int(warmup_s * 1e9)
    end = start + int(sample_s * 1e9) if sample_s > 0 else rows[-1]["nanoTime"]
    selected = [row for row in rows if start <= row["nanoTime"] <= end]
    intervals = [
        (b["nanoTime"] - a["nanoTime"]) / 1e6
        for a, b in zip(selected, selected[1:])
    ]
    if not intervals:
        return {"frames": len(selected), "intervals": 0}
    return {
        "frames": len(selected),
        "intervals": len(intervals),
        "p50_ms": percentile(intervals, 0.50),
        "p95_ms": percentile(intervals, 0.95),
        "p99_ms": percentile(intervals, 0.99),
        "max_ms": max(intervals),
        "long_frames_over_50ms": sum(1 for value in intervals if value > 50.0),
        "fps_from_p50": 1000.0 / percentile(intervals, 0.50),
    }


def latency_summary(values):
    if not values:
        return {"count": 0, "p50_ms": None, "p95_ms": None, "max_ms": None, "pass": False}
    p95 = percentile(values, 0.95)
    return {
        "count": len(values),
        "p50_ms": percentile(values, 0.50),
        "p95_ms": p95,
        "max_ms": max(values),
        "pass": len(values) >= 100 and p95 <= 50.0,
    }


def latency_stats(path):
    values = []
    with open(path, encoding="utf8") as stream:
        for line in stream:
            try:
                row = json.loads(line)
            except json.JSONDecodeError:
                continue
            if isinstance(row, dict) and isinstance(row.get("ms"), (int, float)):
                values.append(row["ms"])
    return latency_summary(values)


def self_test():
    rows = [{"nanoTime": int(i * 16_000_000)} for i in range(6)]
    result = frame_stats(rows, 0, 0.1)
    assert result["intervals"] == 5
    assert abs(result["p50_ms"] - 16.0) < 1e-6
    assert abs(result["p95_ms"] - 16.0) < 1e-6
    assert result["long_frames_over_50ms"] == 0
    assert median_round_p95([10.0, 30.0, 20.0]) == 20.0
    assert worst_round_p95([10.0, 30.0, 20.0]) == 30.0
    assert summarize_states({"off": [{"p95_ms": 10.0}, {"p95_ms": 30.0}, {"p95_ms": 20.0}]})[
        "off"] == {"p95_median_ms": 20.0, "p95_worst_ms": 30.0, "rounds": 3}
    latency = latency_summary([10.0] * 95 + [100.0] * 5)
    assert latency == {
        "count": 100, "p50_ms": 10.0, "p95_ms": 10.0, "max_ms": 100.0, "pass": True}
    assert latency_summary([10.0] * 99)["pass"] is False
    assert percentile(list(range(1, 101)), 0.95) == 95
    assert latency_summary([60.0] * 100)["pass"] is False
    assert latency_summary([])["pass"] is False
    print("benchmark self-test OK")


def median_round_p95(values):
    return percentile(values, 0.5)


def worst_round_p95(values):
    return max(values)


def summarize_states(rounds_by_state):
    result = {}
    for state, rounds in rounds_by_state.items():
        values = [round_result["p95_ms"] for round_result in rounds]
        result[state] = {
            "p95_median_ms": median_round_p95(values),
            "p95_worst_ms": worst_round_p95(values),
            "rounds": len(values),
        }
    return result


def proc_sample(pid):
    with open(f"/proc/{pid}/status", encoding="utf8") as stream:
        status = {}
        for line in stream:
            key, _, value = line.partition(":")
            status[key] = value.strip()
    with open(f"/proc/{pid}/stat", encoding="utf8") as stream:
        fields = stream.read().split()
    ticks = int(fields[13]) + int(fields[14])
    rss_kb = int(status.get("VmRSS", "0 kB").split()[0])
    threads = int(status.get("Threads", "0"))
    try:
        fds = len(os.listdir(f"/proc/{pid}/fd"))
    except OSError:
        fds = None
    return {"rss_kb": rss_kb, "threads": threads, "fds": fds, "ticks": ticks}


def resource_stats(pid, duration, interval=1.0):
    samples = []
    previous = proc_sample(pid)
    previous_time = time.monotonic()
    deadline = previous_time + duration
    while time.monotonic() < deadline:
        time.sleep(min(interval, max(0.0, deadline - time.monotonic())))
        now = proc_sample(pid)
        now_time = time.monotonic()
        elapsed = max(now_time - previous_time, 1e-6)
        hz = os.sysconf(os.sysconf_names["SC_CLK_TCK"])
        cpu = (now["ticks"] - previous["ticks"]) / hz / elapsed * 100.0
        samples.append({
            "rss_kb": now["rss_kb"],
            "threads": now["threads"],
            "fds": now["fds"],
            "cpu_percent": cpu,
        })
        previous = now
        previous_time = now_time
    if not samples:
        return {"samples": 0}
    fds = [sample["fds"] for sample in samples if sample["fds"] is not None]
    return {
        "samples": len(samples),
        "rss_kb_min": min(sample["rss_kb"] for sample in samples),
        "rss_kb_max": max(sample["rss_kb"] for sample in samples),
        "threads_max": max(sample["threads"] for sample in samples),
        "fds_max": max(fds) if fds else None,
        "cpu_percent_max": max(sample["cpu_percent"] for sample in samples),
    }


def nvidia_sample():
    try:
        output = subprocess.check_output(
            ["nvidia-smi", "--query-gpu=utilization.gpu,memory.used,memory.total",
             "--format=csv,noheader,nounits"], text=True, stderr=subprocess.DEVNULL)
    except (OSError, subprocess.CalledProcessError):
        return None
    values = output.strip().splitlines()[0].split(",")
    return {"gpu_util_percent": float(values[0]), "vram_used_mb": float(values[1]),
            "vram_total_mb": float(values[2])}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("frames", nargs="?")
    parser.add_argument("--warmup", type=float, default=0.0)
    parser.add_argument("--sample", type=float, default=0.0)
    parser.add_argument("--pid", type=int)
    parser.add_argument("--duration", type=float, default=0.0)
    parser.add_argument("--interval", type=float, default=1.0)
    parser.add_argument("--summarize")
    parser.add_argument("--latency")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    if args.pid:
        result = resource_stats(args.pid, args.duration, args.interval)
        gpu = nvidia_sample()
        if gpu:
            result["gpu"] = gpu
        print(json.dumps(result, indent=2))
        return
    if args.summarize:
        with open(args.summarize, encoding="utf8") as stream:
            print(json.dumps(summarize_states(json.load(stream)), indent=2))
        return
    if args.latency:
        print(json.dumps(latency_stats(args.latency), indent=2))
        return
    if not args.frames:
        parser.error("frames path required")
    rows = load(args.frames)
    print(json.dumps(frame_stats(rows, args.warmup, args.sample), indent=2))


if __name__ == "__main__":
    main()
