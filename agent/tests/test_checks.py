from repairhub_agent.checks import (FAIL, PASS, WARN, BatteryCheck, DiskSpaceCheck, MemoryCheck, NetworkCheck,
                                    TemperatureCheck, UptimeCheck, run_checks, summarize, worst)


def results_of(check, snapshot, **kwargs):
    return [r.result for r in check.run(snapshot, **kwargs)]


def test_healthy_machine_passes_everything(snapshot):
    results = run_checks(snapshot, is_laptop=True)
    assert len(results) == 7
    assert worst(r.result for r in results) == PASS


def test_disk_thresholds(snapshot):
    snapshot["disks"][0]["free_percent"] = 12.0
    assert results_of(DiskSpaceCheck(), snapshot) == [WARN]
    snapshot["disks"][0]["free_percent"] = 3.0
    assert results_of(DiskSpaceCheck(), snapshot) == [FAIL]


def test_every_disk_is_checked(snapshot):
    snapshot["disks"].append({"mount": "D:\\", "total_gb": 100, "used_percent": 99, "free_percent": 1.0})
    assert results_of(DiskSpaceCheck(), snapshot) == [PASS, FAIL]


def test_memory_over_90_percent_warns(snapshot):
    snapshot["memory"]["used_percent"] = 93.5
    assert results_of(MemoryCheck(), snapshot) == [WARN]


def test_missing_battery_only_matters_on_laptops(snapshot):
    snapshot["battery"] = None
    assert results_of(BatteryCheck(), snapshot, is_laptop=False) == [PASS]
    assert results_of(BatteryCheck(), snapshot, is_laptop=True) == [WARN]


def test_battery_health(snapshot):
    snapshot["battery"]["health_percent"] = 71.0
    assert results_of(BatteryCheck(), snapshot) == [WARN]
    snapshot["battery"]["health_percent"] = 29.0
    assert results_of(BatteryCheck(), snapshot) == [FAIL]


def test_low_battery_not_charging(snapshot):
    snapshot["battery"].update(percent=10.0, plugged=False, health_percent=None)
    assert results_of(BatteryCheck(), snapshot) == [WARN]


def test_temperatures(snapshot):
    snapshot["temperatures"] = {"coretemp/Package": 84.0, "nvme/Composite": 40.0}
    check = TemperatureCheck().run(snapshot)[0]
    assert check.result == WARN and "coretemp/Package" in check.message
    snapshot["temperatures"]["coretemp/Package"] = 97.0
    assert results_of(TemperatureCheck(), snapshot) == [FAIL]


def test_long_uptime_and_no_network(snapshot):
    snapshot["uptime_hours"] = 24 * 40
    snapshot["network"] = [{"name": "Ethernet", "is_up": False, "speed_mbps": 0}]
    assert results_of(UptimeCheck(), snapshot) == [WARN]
    assert results_of(NetworkCheck(), snapshot) == [WARN]


def test_worst_and_summary(snapshot):
    snapshot["disks"][0]["free_percent"] = 3.0
    snapshot["memory"]["used_percent"] = 95.0
    results = run_checks(snapshot)
    assert worst(r.result for r in results) == FAIL
    text = summarize(results)
    assert text.startswith("7 checks: 5 PASS, 1 WARN, 1 FAIL.")
    assert "FAIL Disk space C:\\: only 3.0% free" in text
    assert worst([]) == PASS
