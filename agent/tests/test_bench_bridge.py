import json

import pytest

from repairhub_agent.bench_bridge import BenchError, build_report, downsample


def bench_output(result="WARN", order="WO-2026-0007", samples=100):
    lines = ["RepairHub bench v1 booting..."]
    for i in range(samples):
        lines.append(json.dumps({"type": "measurement", "t_ms": i * 100, "voltage_v": 19.5, "current_a": 1.2}))
    lines.append(json.dumps({
        "type": "summary", "order": order, "profile": "charger_19v", "fault": "ripple", "result": result,
        "stats": {"voltage_avg": 19.48, "ripple_mv": 260},
        "checks": [
            {"name": "Output voltage", "result": "PASS", "message": "19.48 V within 18.05-19.95 V"},
            {"name": "Ripple", "result": result, "message": "260 mV, limit 200 mV"},
        ],
    }))
    return lines


def test_builds_test_bench_report():
    built = build_report(bench_output(result="FAIL"))
    report = built["report"]
    assert built["order"] == "WO-2026-0007"
    assert report["source"] == "TEST_BENCH"
    assert report["overallResult"] == "FAIL"
    assert "ripple 260 mV" in report["summary"]
    assert "FAIL Ripple: 260 mV, limit 200 mV" in report["summary"]
    assert report["payload"]["sampleCount"] == 100
    assert len(report["payload"]["samples"]) == 60


def test_order_override_and_garbage_lines():
    lines = bench_output(order=None) + ["{not json", ""]
    assert build_report(lines, order_override="WO-1")["order"] == "WO-1"
    with pytest.raises(BenchError, match="no order number"):
        build_report(bench_output(order=None))


def test_missing_summary_is_an_error():
    with pytest.raises(BenchError, match="summary"):
        build_report(bench_output()[:-1])


def test_downsample_keeps_short_lists():
    items = [{"i": i} for i in range(10)]
    assert downsample(items) == items
    assert downsample([{"i": i} for i in range(600)], 60)[1] == {"i": 10}
