"""Reads JSON lines from the C++ test bench (stdin or a serial port) and posts a TEST_BENCH report.

    bench-sim --profile profiles/charger_19v.json --order WO-2026-0007 | python agent/bench_bridge.py
    python agent/bench_bridge.py --port COM3 --order WO-2026-0007
"""
from __future__ import annotations

import argparse
import json
import sys
from typing import Any, Dict, Iterable, List, Optional, TextIO

from repairhub_agent.client import AgentError, post_diagnostics
from repairhub_agent.config import load_settings

MAX_SAMPLES = 60


class BenchError(Exception):
    pass


def read_lines(stream: TextIO) -> Iterable[str]:
    for line in stream:
        yield line


def serial_lines(port: str, baudrate: int) -> Iterable[str]:
    try:
        import serial  # type: ignore
    except ImportError as error:  # pragma: no cover - optional dependency
        raise BenchError("pyserial is not installed: pip install pyserial") from error
    with serial.Serial(port, baudrate, timeout=30) as connection:  # pragma: no cover - needs hardware
        while True:
            raw = connection.readline()
            if not raw:
                return
            line = raw.decode("utf-8", errors="replace")
            yield line
            if '"type":"summary"' in line.replace(" ", ""):
                return


def downsample(items: List[Dict[str, Any]], limit: int = MAX_SAMPLES) -> List[Dict[str, Any]]:
    if len(items) <= limit:
        return items
    step = len(items) / limit
    return [items[int(i * step)] for i in range(limit)]


def build_report(lines: Iterable[str], order_override: Optional[str] = None) -> Dict[str, Any]:
    measurements: List[Dict[str, Any]] = []
    summary: Optional[Dict[str, Any]] = None
    for line in lines:
        line = line.strip()
        if not line.startswith("{"):
            continue  # firmware boot messages, logs
        try:
            record = json.loads(line)
        except ValueError:
            continue
        if record.get("type") == "measurement":
            measurements.append(record)
        elif record.get("type") == "summary":
            summary = record

    if summary is None:
        raise BenchError("the bench did not send a summary line")
    order = order_override or summary.get("order")
    if not order:
        raise BenchError("no order number: pass --order or start the bench with --order")

    checks = summary.get("checks", [])
    failed = [f"{c['result']} {c['name']}: {c['message']}" for c in checks if c.get("result") != "PASS"]
    stats = summary.get("stats", {})
    head = f"Bench profile {summary.get('profile', '?')}: {summary.get('result', '?')}."
    if "voltage_avg" in stats:
        head += f" Avg {stats['voltage_avg']} V"
    if "ripple_mv" in stats:
        head += f", ripple {stats['ripple_mv']} mV"
    head += f", {len(measurements)} samples."

    return {
        "order": order,
        "report": {
            "source": "TEST_BENCH",
            "overallResult": summary.get("result", "FAIL"),
            "summary": " ".join([head] + failed),
            "payload": {
                "profile": summary.get("profile"),
                "fault": summary.get("fault"),
                "stats": stats,
                "checks": checks,
                "sampleCount": len(measurements),
                "samples": downsample(measurements),
            },
        },
    }


def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(prog="bench-bridge", description=__doc__.splitlines()[0])
    parser.add_argument("--order", help="order number; overrides the one sent by the bench")
    parser.add_argument("--port", help="serial port of the bench (default: read stdin)")
    parser.add_argument("--baud", type=int, default=115200)
    parser.add_argument("--api")
    parser.add_argument("--api-key")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args(argv)

    try:
        lines = serial_lines(args.port, args.baud) if args.port else read_lines(sys.stdin)
        built = build_report(lines, args.order)
    except BenchError as error:
        print(f"Error: {error}", file=sys.stderr)
        return 2

    if args.dry_run:
        print(json.dumps(built, indent=2))
        return 0

    settings = load_settings(api_url=args.api, api_key=args.api_key)
    try:
        saved = post_diagnostics(settings.api_url, settings.api_key, built["order"], built["report"])
    except AgentError as error:
        print(f"Error: {error}", file=sys.stderr)
        return 2
    print(f"Bench report #{saved['id']} ({saved['overallResult']}) saved on order {saved['orderNumber']}",
          file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
