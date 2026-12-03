#pragma once

#include <string>
#include <utility>
#include <vector>

#include "bench/measurement.hpp"
#include "bench/test_profile.hpp"

namespace bench {

struct CheckResult {
    std::string name;
    Result result = Result::Pass;
    std::string message;
};

struct Statistics {
    std::size_t samples = 0;
    double voltageAvg = 0.0;
    double voltageMin = 0.0;
    double voltageMax = 0.0;
    double rippleMv = 0.0;     ///< peak-to-peak of the raw voltage around the filtered value
    double currentAvg = 0.0;
    double currentMax = 0.0;
    double capacityMah = 0.0;  ///< integrated current over time
    double durationS = 0.0;
};

struct Evaluation {
    Result result = Result::Pass;
    Statistics stats;
    std::vector<CheckResult> checks;
};

/// Compares measurements with a profile and explains every PASS / WARN / FAIL.
class Evaluator {
public:
    explicit Evaluator(TestProfile profile) : profile_(std::move(profile)) {}

    Evaluation evaluate(const std::vector<Measurement>& measurements) const;

    static Statistics statistics(const std::vector<Measurement>& measurements);

private:
    void checkPowerSupply(const Statistics& stats, std::vector<CheckResult>& checks) const;
    void checkBattery(const Statistics& stats, std::vector<CheckResult>& checks) const;
    void checkCurrent(const Statistics& stats, std::vector<CheckResult>& checks) const;

    TestProfile profile_;
};

std::string formatNumber(double value, int decimals);

}  // namespace bench
