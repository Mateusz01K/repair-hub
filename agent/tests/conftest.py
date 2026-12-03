import copy

import pytest

HEALTHY = {
    "hostname": "bench-pc",
    "collected_at": "2026-12-03T10:00:00+00:00",
    "os": "Windows 11",
    "cpu": {"model": "x86", "physical_cores": 4, "logical_cores": 8, "load_percent": 12.0, "frequency_mhz": 2400},
    "memory": {"total_gb": 16.0, "used_percent": 45.0},
    "disks": [{"mount": "C:\\", "filesystem": "NTFS", "total_gb": 475.0, "used_percent": 60.0, "free_percent": 40.0}],
    "battery": {"percent": 80.0, "plugged": True, "minutes_left": None, "health_percent": 92.0},
    "temperatures": {},
    "uptime_hours": 30.0,
    "network": [{"name": "Wi-Fi", "is_up": True, "speed_mbps": 866}],
}


@pytest.fixture
def snapshot():
    return copy.deepcopy(HEALTHY)
