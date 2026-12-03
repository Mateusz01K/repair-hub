#include "signal_generator.hpp"

#include <cmath>
#include <stdexcept>
#include <utility>

#include "bench/json_writer.hpp"

namespace bench {

namespace {
constexpr double kPi = 3.14159265358979323846;
constexpr unsigned kBatteryStepMs = 30000;  // one battery sample = 30 s of discharge (accelerated)
}  // namespace

Fault parseFault(const std::string& name) {
    if (name == "none") return Fault::None;
    if (name == "low_voltage") return Fault::LowVoltage;
    if (name == "ripple") return Fault::Ripple;
    if (name == "overcurrent") return Fault::Overcurrent;
    if (name == "worn_cell") return Fault::WornCell;
    throw std::invalid_argument("unknown fault '" + name + "' (none, low_voltage, ripple, overcurrent, worn_cell)");
}

const char* faultName(Fault fault) {
    switch (fault) {
        case Fault::None: return "none";
        case Fault::LowVoltage: return "low_voltage";
        case Fault::Ripple: return "ripple";
        case Fault::Overcurrent: return "overcurrent";
        case Fault::WornCell: return "worn_cell";
    }
    return "none";
}

SignalGenerator::SignalGenerator(TestProfile profile, Fault fault, std::uint32_t seed)
    : profile_(std::move(profile)), fault_(fault), random_(seed) {}

double SignalGenerator::noise(double sigma) {
    std::normal_distribution<double> distribution(0.0, sigma);
    return distribution(random_);
}

std::vector<Measurement> SignalGenerator::run() {
    return profile_.kind == ProfileKind::PowerSupply ? powerSupply() : battery();
}

std::vector<Measurement> SignalGenerator::powerSupply() {
    std::vector<Measurement> out;
    const unsigned count = profile_.durationS * 1000 / profile_.sampleIntervalMs;
    const double dc = profile_.nominalVoltageV * (fault_ == Fault::LowVoltage ? 0.88 : 1.0);
    const double rippleAmplitude = (fault_ == Fault::Ripple ? 0.140 : 0.025);  // V, half of peak-to-peak
    std::uniform_real_distribution<double> phase(0.0, 2.0 * kPi);

    for (unsigned i = 0; i < count; ++i) {
        Measurement m;
        m.timeMs = i * profile_.sampleIntervalMs;
        // 100 Hz ripple sampled at random phase + small measurement noise
        m.voltageV = dc + rippleAmplitude * std::sin(phase(random_)) + noise(0.004);
        m.currentA = profile_.loadCurrentA + noise(0.01);
        if (fault_ == Fault::Overcurrent && i > count / 2 && i < count / 2 + 5) {
            m.currentA = profile_.maxCurrentA * 1.4;  // short circuit on the output for 0.5 s
            m.voltageV = dc * 0.7;
        }
        out.push_back(m);
    }
    return out;
}

std::vector<Measurement> SignalGenerator::battery() {
    std::vector<Measurement> out;
    // a healthy cell gives ~105% of the rated capacity, a worn one ~65%
    const double capacityMah = profile_.minCapacityMah * (fault_ == Fault::WornCell ? 0.65 : 1.05);
    const double current = profile_.loadCurrentA;
    const double full = 4.18;
    double usedMah = 0.0;

    for (unsigned i = 0; i < 2000; ++i) {
        const double soc = std::max(0.0, 1.0 - usedMah / capacityMah);  // state of charge 1 -> 0
        // Li-ion curve: fast drop at the start, plateau, knee at the end
        double voltage = profile_.cutoffVoltageV + (full - profile_.cutoffVoltageV) *
                         (0.15 * soc + 0.85 * std::pow(soc, 0.35)) + noise(0.003);
        if (fault_ == Fault::LowVoltage) voltage -= 0.25;

        Measurement m;
        m.timeMs = i * kBatteryStepMs;
        m.voltageV = voltage;
        m.currentA = current + noise(0.005);
        if (fault_ == Fault::Overcurrent && i == 10) m.currentA = profile_.maxCurrentA * 1.5;
        out.push_back(m);

        if (voltage <= profile_.cutoffVoltageV && i > 0) break;  // the bench opens the MOSFET here
        usedMah += m.currentA * kBatteryStepMs / 3600.0;
    }
    return out;
}

std::string measurementJson(const Measurement& m, double filteredVoltage) {
    return JsonWriter()
        .field("type", "measurement")
        .field("t_ms", static_cast<long long>(m.timeMs))
        .field("voltage_v", m.voltageV, 3)
        .field("current_a", m.currentA, 3)
        .field("filtered_voltage_v", filteredVoltage, 3)
        .str();
}

std::string summaryJson(const TestProfile& profile, Fault fault, const std::string& order,
                        const Evaluation& evaluation) {
    std::string checks = "[";
    for (std::size_t i = 0; i < evaluation.checks.size(); ++i) {
        const CheckResult& c = evaluation.checks[i];
        if (i > 0) checks += ',';
        checks += JsonWriter().field("name", c.name).field("result", resultName(c.result)).field("message", c.message).str();
    }
    checks += ']';

    const Statistics& s = evaluation.stats;
    JsonWriter stats;
    stats.field("samples", static_cast<long long>(s.samples))
        .field("voltage_avg", s.voltageAvg, 3)
        .field("voltage_min", s.voltageMin, 3)
        .field("voltage_max", s.voltageMax, 3)
        .field("current_avg", s.currentAvg, 3)
        .field("current_max", s.currentMax, 3)
        .field("duration_s", s.durationS, 1);
    if (profile.kind == ProfileKind::PowerSupply) {
        stats.field("ripple_mv", s.rippleMv, 0);
    } else {
        stats.field("capacity_mah", s.capacityMah, 0);
    }

    JsonWriter summary;
    summary.field("type", "summary");
    if (!order.empty()) summary.field("order", order);
    return summary.field("profile", profile.name)
        .field("fault", faultName(fault))
        .field("result", resultName(evaluation.result))
        .raw("stats", stats.str())
        .raw("checks", checks)
        .str();
}

}  // namespace bench
