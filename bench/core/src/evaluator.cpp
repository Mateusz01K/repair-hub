#include "bench/evaluator.hpp"

#include <algorithm>
#include <cmath>
#include <cstdio>

#include "bench/filter.hpp"

namespace bench {

std::string formatNumber(double value, int decimals) {
    char buffer[64];
    std::snprintf(buffer, sizeof buffer, "%.*f", decimals, value);
    return buffer;
}

Statistics Evaluator::statistics(const std::vector<Measurement>& measurements) {
    Statistics s;
    s.samples = measurements.size();
    if (measurements.empty()) return s;

    s.voltageMin = s.voltageMax = measurements.front().voltageV;
    double voltageSum = 0.0;
    double currentSum = 0.0;
    double deviationMin = 0.0;
    double deviationMax = 0.0;
    MovingAverageFilter<9> average;

    for (std::size_t i = 0; i < measurements.size(); ++i) {
        const Measurement& m = measurements[i];
        voltageSum += m.voltageV;
        currentSum += m.currentA;
        s.voltageMin = std::min(s.voltageMin, m.voltageV);
        s.voltageMax = std::max(s.voltageMax, m.voltageV);
        s.currentMax = std::max(s.currentMax, m.currentA);

        // ripple: how far the raw value swings around the filtered one, once the filter is warmed up
        double filtered = average.add(m.voltageV);
        if (average.full()) {
            double deviation = m.voltageV - filtered;
            deviationMin = std::min(deviationMin, deviation);
            deviationMax = std::max(deviationMax, deviation);
        }
        if (i > 0) {
            double dtMs = static_cast<double>(m.timeMs - measurements[i - 1].timeMs);
            s.capacityMah += m.currentA * dtMs / 3600.0;  // A * ms / 3600 = mAh
        }
    }
    double n = static_cast<double>(measurements.size());
    s.voltageAvg = voltageSum / n;
    s.currentAvg = currentSum / n;
    s.rippleMv = (deviationMax - deviationMin) * 1000.0;
    s.durationS = (measurements.back().timeMs - measurements.front().timeMs) / 1000.0;
    return s;
}

Evaluation Evaluator::evaluate(const std::vector<Measurement>& measurements) const {
    Evaluation e;
    e.stats = statistics(measurements);
    if (e.stats.samples < 10) {
        e.checks.push_back({"Data", Result::Fail,
                            "only " + std::to_string(e.stats.samples) + " samples, at least 10 needed"});
    } else if (profile_.kind == ProfileKind::PowerSupply) {
        checkPowerSupply(e.stats, e.checks);
    } else {
        checkBattery(e.stats, e.checks);
    }
    if (e.stats.samples > 0) checkCurrent(e.stats, e.checks);

    for (const CheckResult& c : e.checks) e.result = worse(e.result, c.result);
    return e;
}

void Evaluator::checkPowerSupply(const Statistics& s, std::vector<CheckResult>& checks) const {
    const double minV = profile_.minVoltage();
    const double maxV = profile_.maxVoltage();
    const std::string range = formatNumber(minV, 2) + "-" + formatNumber(maxV, 2) + " V";
    const double deviation = std::fabs(s.voltageAvg - profile_.nominalVoltageV) / profile_.nominalVoltageV * 100.0;

    if (s.voltageAvg < minV || s.voltageAvg > maxV) {
        checks.push_back({"Output voltage", Result::Fail, formatNumber(s.voltageAvg, 2) + " V outside " + range});
    } else if (deviation > profile_.voltageTolerancePercent * 0.8) {
        checks.push_back({"Output voltage", Result::Warn,
                          formatNumber(s.voltageAvg, 2) + " V close to the limit of " + range});
    } else {
        checks.push_back({"Output voltage", Result::Pass, formatNumber(s.voltageAvg, 2) + " V within " + range});
    }

    const std::string ripple = formatNumber(s.rippleMv, 0) + " mV, limit " + formatNumber(profile_.maxRippleMv, 0) + " mV";
    if (s.rippleMv > profile_.maxRippleMv) {
        checks.push_back({"Ripple", Result::Fail, ripple + " (worn output capacitors?)"});
    } else if (s.rippleMv > profile_.maxRippleMv * 0.8) {
        checks.push_back({"Ripple", Result::Warn, ripple});
    } else {
        checks.push_back({"Ripple", Result::Pass, ripple});
    }
}

void Evaluator::checkBattery(const Statistics& s, std::vector<CheckResult>& checks) const {
    const double health = s.capacityMah / profile_.minCapacityMah * 100.0;
    const std::string capacity = formatNumber(s.capacityMah, 0) + " mAh of rated " +
                                 formatNumber(profile_.minCapacityMah, 0) + " mAh (" + formatNumber(health, 0) + "%)";
    if (s.capacityMah < profile_.minCapacityMah * 0.8) {
        checks.push_back({"Capacity", Result::Fail, capacity + ", replace the cell"});
    } else if (s.capacityMah < profile_.minCapacityMah) {
        checks.push_back({"Capacity", Result::Warn, capacity});
    } else {
        checks.push_back({"Capacity", Result::Pass, capacity});
    }

    if (s.voltageMin < profile_.cutoffVoltageV - 0.2) {
        checks.push_back({"Cut-off", Result::Fail, "voltage fell to " + formatNumber(s.voltageMin, 2) +
                                                       " V, below the " + formatNumber(profile_.cutoffVoltageV, 2) +
                                                       " V cut-off"});
    } else {
        checks.push_back({"Cut-off", Result::Pass, "stopped at " + formatNumber(s.voltageMin, 2) + " V"});
    }
}

void Evaluator::checkCurrent(const Statistics& s, std::vector<CheckResult>& checks) const {
    const std::string text = "max " + formatNumber(s.currentMax, 2) + " A, limit " + formatNumber(profile_.maxCurrentA, 2) + " A";
    if (s.currentMax > profile_.maxCurrentA) {
        checks.push_back({"Current", Result::Fail, "overcurrent: " + text});
    } else {
        checks.push_back({"Current", Result::Pass, text});
    }
}

}  // namespace bench
