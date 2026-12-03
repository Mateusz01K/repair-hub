"""Checks turn a system snapshot into PASS / WARN / FAIL results.

Each check is a small class with a name and a run() method; add a new one to DEFAULT_CHECKS.
"""
from __future__ import annotations

from dataclasses import asdict, dataclass
from typing import Any, Dict, Iterable, List, Sequence

PASS, WARN, FAIL = "PASS", "WARN", "FAIL"
_SEVERITY = {PASS: 0, WARN: 1, FAIL: 2}


@dataclass
class CheckResult:
    name: str
    result: str
    message: str

    def to_dict(self) -> Dict[str, str]:
        return asdict(self)


def worst(results: Iterable[str]) -> str:
    return max(results, key=lambda r: _SEVERITY[r], default=PASS)


class Check:
    name = "check"

    def run(self, snapshot: Dict[str, Any], is_laptop: bool = False) -> List[CheckResult]:
        raise NotImplementedError


class DiskSpaceCheck(Check):
    name = "Disk space"

    def __init__(self, warn_below: float = 15.0, fail_below: float = 5.0):
        self.warn_below = warn_below
        self.fail_below = fail_below

    def run(self, snapshot, is_laptop=False):
        results = []
        for disk in snapshot.get("disks", []):
            free = disk["free_percent"]
            label = f"{self.name} {disk['mount']}"
            if free < self.fail_below:
                results.append(CheckResult(label, FAIL, f"only {free}% free"))
            elif free < self.warn_below:
                results.append(CheckResult(label, WARN, f"{free}% free, clean up soon"))
            else:
                results.append(CheckResult(label, PASS, f"{free}% free of {disk['total_gb']} GB"))
        return results or [CheckResult(self.name, WARN, "no disks found")]


class MemoryCheck(Check):
    name = "Memory usage"

    def run(self, snapshot, is_laptop=False):
        used = snapshot["memory"]["used_percent"]
        total = snapshot["memory"]["total_gb"]
        if used > 90:
            return [CheckResult(self.name, WARN, f"{used}% of {total} GB used")]
        return [CheckResult(self.name, PASS, f"{used}% of {total} GB used")]


class CpuLoadCheck(Check):
    name = "CPU load"

    def run(self, snapshot, is_laptop=False):
        load = snapshot["cpu"]["load_percent"]
        result = WARN if load > 90 else PASS
        return [CheckResult(self.name, result, f"{load}% (1 s sample)")]


class BatteryCheck(Check):
    name = "Battery"

    def run(self, snapshot, is_laptop=False):
        battery = snapshot.get("battery")
        if battery is None:
            if is_laptop:
                return [CheckResult(self.name, WARN, "laptop but no battery detected")]
            return [CheckResult(self.name, PASS, "no battery (desktop)")]
        health = battery.get("health_percent")
        if health is not None and health < 50:
            return [CheckResult(self.name, FAIL, f"health {health}%, replace the battery")]
        if health is not None and health < 80:
            return [CheckResult(self.name, WARN, f"health {health}%")]
        if battery["percent"] < 20 and not battery["plugged"]:
            return [CheckResult(self.name, WARN, f"{battery['percent']}% and not charging")]
        state = "charging" if battery["plugged"] else "on battery"
        extra = f", health {health}%" if health is not None else ""
        return [CheckResult(self.name, PASS, f"{battery['percent']}% {state}{extra}")]


class TemperatureCheck(Check):
    name = "Temperatures"

    def run(self, snapshot, is_laptop=False):
        temps = snapshot.get("temperatures") or {}
        if not temps:
            return [CheckResult(self.name, PASS, "not exposed by this OS")]
        label, hottest = max(temps.items(), key=lambda item: item[1])
        if hottest >= 90:
            return [CheckResult(self.name, FAIL, f"{label} at {hottest} °C")]
        if hottest >= 80:
            return [CheckResult(self.name, WARN, f"{label} at {hottest} °C")]
        return [CheckResult(self.name, PASS, f"hottest {label} {hottest} °C")]


class UptimeCheck(Check):
    name = "Uptime"

    def run(self, snapshot, is_laptop=False):
        days = snapshot["uptime_hours"] / 24
        if days > 30:
            return [CheckResult(self.name, WARN, f"{days:.0f} days without restart")]
        return [CheckResult(self.name, PASS, f"{snapshot['uptime_hours']} h")]


class NetworkCheck(Check):
    name = "Network"

    def run(self, snapshot, is_laptop=False):
        up = [n["name"] for n in snapshot.get("network", []) if n["is_up"]]
        if not up:
            return [CheckResult(self.name, WARN, "no network interface is up")]
        return [CheckResult(self.name, PASS, f"{len(up)} interface(s) up")]


DEFAULT_CHECKS: Sequence[Check] = (
    DiskSpaceCheck(), MemoryCheck(), CpuLoadCheck(), BatteryCheck(),
    TemperatureCheck(), UptimeCheck(), NetworkCheck(),
)


def run_checks(snapshot: Dict[str, Any], is_laptop: bool = False,
               checks: Sequence[Check] = DEFAULT_CHECKS) -> List[CheckResult]:
    results: List[CheckResult] = []
    for check in checks:
        results.extend(check.run(snapshot, is_laptop=is_laptop))
    return results


def summarize(results: Sequence[CheckResult]) -> str:
    counts = {level: sum(1 for r in results if r.result == level) for level in (PASS, WARN, FAIL)}
    head = f"{len(results)} checks: {counts[PASS]} PASS, {counts[WARN]} WARN, {counts[FAIL]} FAIL."
    problems = [f"{r.result} {r.name}: {r.message}" for r in results if r.result != PASS]
    return " ".join([head] + problems)
