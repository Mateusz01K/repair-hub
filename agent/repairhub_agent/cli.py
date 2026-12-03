"""python -m repairhub_agent --order WO-2026-0007 [--dry-run]"""
from __future__ import annotations

import argparse
import json
import sys
from typing import List, Optional

from repairhub_agent import __version__
from repairhub_agent.checks import run_checks, summarize, worst
from repairhub_agent.client import AgentError, post_diagnostics
from repairhub_agent.collector import collect
from repairhub_agent.config import load_settings


def build_report(snapshot, results):
    return {
        "source": "PC_AGENT",
        "overallResult": worst(r.result for r in results),
        "summary": summarize(results),
        "payload": {
            "agentVersion": __version__,
            "checks": [r.to_dict() for r in results],
            "system": snapshot,
        },
    }


def parse_args(argv: Optional[List[str]] = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(prog="repairhub-agent",
                                     description="Checks this PC and sends the result to a RepairHub work order.")
    parser.add_argument("--order", help="order number or id, e.g. WO-2026-0007")
    parser.add_argument("--api", help="API URL (default: REPAIRHUB_API_URL or http://localhost:8280)")
    parser.add_argument("--api-key", help="machine API key (default: REPAIRHUB_API_KEY)")
    parser.add_argument("--laptop", action="store_true", help="treat a missing battery as a problem")
    parser.add_argument("--dry-run", action="store_true", help="print the report instead of sending it")
    parser.add_argument("--version", action="version", version=f"%(prog)s {__version__}")
    args = parser.parse_args(argv)
    if not args.dry_run and not args.order:
        parser.error("--order is required unless --dry-run is used")
    return args


def main(argv: Optional[List[str]] = None) -> int:
    args = parse_args(argv)
    print("Collecting system information...", file=sys.stderr)
    snapshot = collect()
    results = run_checks(snapshot, is_laptop=args.laptop)
    report = build_report(snapshot, results)

    for r in results:
        print(f"  [{r.result:4}] {r.name}: {r.message}", file=sys.stderr)
    print(f"Overall: {report['overallResult']}", file=sys.stderr)

    if args.dry_run:
        print(json.dumps(report, indent=2, ensure_ascii=False))
        return 0

    settings = load_settings(api_url=args.api, api_key=args.api_key)
    try:
        saved = post_diagnostics(settings.api_url, settings.api_key, args.order, report)
    except AgentError as error:
        print(f"Error: {error}", file=sys.stderr)
        return 2
    print(f"Report #{saved['id']} saved on order {saved['orderNumber']}", file=sys.stderr)
    return 0
