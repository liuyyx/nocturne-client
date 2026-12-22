#!/usr/bin/env python3
"""Frame-time statistics for Nocturne FrameLog JSONL (P14.1 analysis helper)."""
import argparse
import json
import math
import sys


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


def self_test():
    rows = [{"nanoTime": int(i * 16_000_000)} for i in range(6)]
    result = frame_stats(rows, 0, 0.1)
    assert result["intervals"] == 5
    assert abs(result["p50_ms"] - 16.0) < 1e-6
    assert abs(result["p95_ms"] - 16.0) < 1e-6
    assert result["long_frames_over_50ms"] == 0
    print("benchmark self-test OK")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("frames")
    parser.add_argument("--warmup", type=float, default=0.0)
    parser.add_argument("--sample", type=float, default=0.0)
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    rows = load(args.frames)
    print(json.dumps(frame_stats(rows, args.warmup, args.sample), indent=2))


if __name__ == "__main__":
    main()
