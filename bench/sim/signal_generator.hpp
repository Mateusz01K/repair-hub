#pragma once

#include <cstdint>
#include <random>
#include <string>
#include <vector>

#include "bench/evaluator.hpp"
#include "bench/measurement.hpp"
#include "bench/test_profile.hpp"

namespace bench {

/// Faults the simulator can inject, to show how the bench reacts to a broken device.
enum class Fault { None, LowVoltage, Ripple, Overcurrent, WornCell };

Fault parseFault(const std::string& name);
const char* faultName(Fault fault);

/// Produces realistic, noisy readings for a profile. Same seed -> same readings (reproducible tests).
class SignalGenerator {
public:
    SignalGenerator(TestProfile profile, Fault fault, std::uint32_t seed);

    std::vector<Measurement> run();

private:
    std::vector<Measurement> powerSupply();
    std::vector<Measurement> battery();
    double noise(double sigma);

    TestProfile profile_;
    Fault fault_;
    std::mt19937 random_;
};

std::string measurementJson(const Measurement& m, double filteredVoltage);
std::string summaryJson(const TestProfile& profile, Fault fault, const std::string& order,
                        const Evaluation& evaluation);

}  // namespace bench
