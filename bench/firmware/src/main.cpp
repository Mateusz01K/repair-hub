// RepairHub test bench firmware (ESP32 + INA219 + MOSFET-switched load).
//
// Serial protocol (115200 baud, one command per line):
//   start charger_19v WO-2026-0007   -> runs the profile, prints JSON lines, ends with a summary line
//   start cell_18650 WO-2026-0012
//   stop                             -> opens the load MOSFET immediately
// The PC side (agent/bench_bridge.py --port COM3) reads the lines and stores the report in RepairHub.
// Wiring: see docs/hardware/wiring.md

#include <Adafruit_INA219.h>
#include <Arduino.h>
#include <Wire.h>

#include <string>
#include <vector>

#include "bench/evaluator.hpp"
#include "bench/filter.hpp"
#include "bench/json_writer.hpp"
#include "bench/test_profile.hpp"

namespace {

constexpr int kLoadPin = 25;       // gate of the IRLZ44N low-side switch
constexpr int kStatusLedPin = 2;
constexpr unsigned kBatteryStepMs = 30000;
constexpr std::size_t kMaxSamples = 2000;

const char* kChargerProfile = R"({"name":"charger_19v","kind":"power_supply","nominal_voltage_v":19.5,
  "voltage_tolerance_percent":5,"max_ripple_mv":200,"load_current_a":2.0,"max_current_a":3.5,
  "duration_s":10,"sample_interval_ms":100})";
const char* kUsbProfile = R"({"name":"usb_5v","kind":"power_supply","nominal_voltage_v":5.0,
  "voltage_tolerance_percent":5,"max_ripple_mv":100,"load_current_a":1.0,"max_current_a":2.4,
  "duration_s":10,"sample_interval_ms":100})";
const char* kCellProfile = R"({"name":"cell_18650","kind":"battery","nominal_voltage_v":3.7,
  "cutoff_voltage_v":3.0,"min_capacity_mah":2500,"load_current_a":1.0,"max_current_a":2.0})";

// INA219 with a 0.01 ohm external shunt for up to 3.2 A (the module's 0.1 ohm shunt is replaced)
Adafruit_INA219 sensor;

bench::Measurement read(std::uint32_t timeMs) {
    bench::Measurement m;
    m.timeMs = timeMs;
    m.voltageV = sensor.getBusVoltage_V() + sensor.getShuntVoltage_mV() / 1000.0;
    m.currentA = sensor.getCurrent_mA() / 1000.0 * 10.0;  // x10 because of the 0.01 ohm shunt
    return m;
}

void load(bool on) {
    digitalWrite(kLoadPin, on ? HIGH : LOW);
    digitalWrite(kStatusLedPin, on ? HIGH : LOW);
}

bool stopRequested() {
    if (!Serial.available()) return false;
    String line = Serial.readStringUntil('\n');
    line.trim();
    return line == "stop";
}

void printLine(const std::string& json) {
    Serial.println(json.c_str());
}

void runProfile(const bench::TestProfile& profile, const std::string& order) {
    std::vector<bench::Measurement> samples;
    samples.reserve(kMaxSamples);
    bench::MovingAverageFilter<9> filter;
    const bool battery = profile.kind == bench::ProfileKind::Battery;
    const unsigned stepMs = battery ? kBatteryStepMs : profile.sampleIntervalMs;
    const std::uint32_t start = millis();

    load(true);
    while (samples.size() < kMaxSamples) {
        const std::uint32_t now = millis() - start;
        bench::Measurement m = read(now);
        samples.push_back(m);
        printLine(bench::JsonWriter()
                      .field("type", "measurement")
                      .field("t_ms", static_cast<long long>(m.timeMs))
                      .field("voltage_v", m.voltageV, 3)
                      .field("current_a", m.currentA, 3)
                      .field("filtered_voltage_v", filter.add(m.voltageV), 3)
                      .str());

        if (m.currentA > profile.maxCurrentA) break;                     // protect the load
        if (battery && m.voltageV <= profile.cutoffVoltageV) break;      // end of discharge
        if (!battery && now >= profile.durationS * 1000UL) break;
        if (stopRequested()) break;
        delay(stepMs);
    }
    load(false);

    const bench::Evaluation e = bench::Evaluator(profile).evaluate(samples);
    std::string checks = "[";
    for (std::size_t i = 0; i < e.checks.size(); ++i) {
        if (i) checks += ',';
        checks += bench::JsonWriter().field("name", e.checks[i].name)
                      .field("result", bench::resultName(e.checks[i].result))
                      .field("message", e.checks[i].message).str();
    }
    checks += ']';
    bench::JsonWriter stats;
    stats.field("samples", static_cast<long long>(e.stats.samples))
        .field("voltage_avg", e.stats.voltageAvg, 3)
        .field("current_max", e.stats.currentMax, 3)
        .field(battery ? "capacity_mah" : "ripple_mv", battery ? e.stats.capacityMah : e.stats.rippleMv, 0);

    bench::JsonWriter summary;
    summary.field("type", "summary");
    if (!order.empty()) summary.field("order", order);
    printLine(summary.field("profile", profile.name)
                  .field("fault", "unknown")
                  .field("result", bench::resultName(e.result))
                  .raw("stats", stats.str())
                  .raw("checks", checks)
                  .str());
}

const char* profileJson(const String& name) {
    if (name == "charger_19v") return kChargerProfile;
    if (name == "usb_5v") return kUsbProfile;
    if (name == "cell_18650") return kCellProfile;
    return nullptr;
}

}  // namespace

void setup() {
    pinMode(kLoadPin, OUTPUT);
    pinMode(kStatusLedPin, OUTPUT);
    load(false);
    Serial.begin(115200);
    Wire.begin();
    if (!sensor.begin()) {
        Serial.println("INA219 not found, check the wiring");
    }
    sensor.setCalibration_32V_2A();
    Serial.println("RepairHub bench ready. Commands: start <profile> [order], stop");
}

void loop() {
    if (!Serial.available()) return;
    String line = Serial.readStringUntil('\n');
    line.trim();
    if (!line.startsWith("start ")) return;

    String rest = line.substring(6);
    int space = rest.indexOf(' ');
    String name = space < 0 ? rest : rest.substring(0, space);
    String order = space < 0 ? "" : rest.substring(space + 1);

    const char* json = profileJson(name);
    if (!json) {
        Serial.println("unknown profile");
        return;
    }
    try {
        runProfile(bench::profileFromJson(json), order.c_str());
    } catch (const std::exception& error) {
        load(false);
        Serial.printf("error: %s\n", error.what());
    }
}
