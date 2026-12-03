"""Collects a snapshot of the machine the agent runs on."""
from __future__ import annotations

import platform
import socket
import time
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional

import psutil

GB = 1024 ** 3


def _round(value: float, digits: int = 1) -> float:
    return round(float(value), digits)


def cpu_info() -> Dict[str, Any]:
    freq = psutil.cpu_freq()
    return {
        "model": platform.processor() or platform.machine(),
        "physical_cores": psutil.cpu_count(logical=False),
        "logical_cores": psutil.cpu_count(logical=True),
        "load_percent": _round(psutil.cpu_percent(interval=1.0)),
        "frequency_mhz": _round(freq.current, 0) if freq else None,
    }


def memory_info() -> Dict[str, Any]:
    memory = psutil.virtual_memory()
    return {"total_gb": _round(memory.total / GB), "used_percent": _round(memory.percent)}


def disk_info() -> List[Dict[str, Any]]:
    disks = []
    for partition in psutil.disk_partitions(all=False):
        if "cdrom" in partition.opts or partition.fstype == "":
            continue
        try:
            usage = psutil.disk_usage(partition.mountpoint)
        except (PermissionError, OSError):
            continue
        disks.append({
            "mount": partition.mountpoint,
            "filesystem": partition.fstype,
            "total_gb": _round(usage.total / GB),
            "used_percent": _round(usage.percent),
            "free_percent": _round(100 - usage.percent),
        })
    return disks


def _linux_battery_health() -> Optional[float]:
    """Wear level from sysfs (energy_full / energy_full_design); not available on Windows."""
    for supply in Path("/sys/class/power_supply").glob("BAT*"):
        for full, design in (("energy_full", "energy_full_design"), ("charge_full", "charge_full_design")):
            try:
                now_full = float((supply / full).read_text())
                design_full = float((supply / design).read_text())
            except (OSError, ValueError):
                continue
            if design_full > 0:
                return _round(now_full / design_full * 100)
    return None


def battery_info() -> Optional[Dict[str, Any]]:
    battery = psutil.sensors_battery() if hasattr(psutil, "sensors_battery") else None
    if battery is None:
        return None
    seconds = battery.secsleft
    return {
        "percent": _round(battery.percent),
        "plugged": bool(battery.power_plugged),
        "minutes_left": None if seconds in (psutil.POWER_TIME_UNLIMITED, psutil.POWER_TIME_UNKNOWN)
        else int(seconds // 60),
        "health_percent": _linux_battery_health(),
    }


def temperature_info() -> Dict[str, float]:
    if not hasattr(psutil, "sensors_temperatures"):
        return {}  # Windows and macOS do not expose temperatures through psutil
    result: Dict[str, float] = {}
    for chip, entries in (psutil.sensors_temperatures() or {}).items():
        for entry in entries:
            label = f"{chip}/{entry.label or 'temp'}"
            result[label] = _round(entry.current)
    return result


def network_info() -> List[Dict[str, Any]]:
    stats = psutil.net_if_stats()
    return [
        {"name": name, "is_up": s.isup, "speed_mbps": s.speed}
        for name, s in sorted(stats.items())
        if not name.lower().startswith(("lo", "loopback"))
    ]


def collect() -> Dict[str, Any]:
    return {
        "hostname": socket.gethostname(),
        "collected_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "os": f"{platform.system()} {platform.release()} ({platform.version()})",
        "cpu": cpu_info(),
        "memory": memory_info(),
        "disks": disk_info(),
        "battery": battery_info(),
        "temperatures": temperature_info(),
        "uptime_hours": _round((time.time() - psutil.boot_time()) / 3600),
        "network": network_info(),
    }
