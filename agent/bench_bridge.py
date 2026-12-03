"""Shortcut so the bridge can be run as `python agent/bench_bridge.py` from the repo root."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from repairhub_agent.bench_bridge import main  # noqa: E402

if __name__ == "__main__":
    raise SystemExit(main())
