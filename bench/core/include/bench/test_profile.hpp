#pragma once

#include <map>
#include <stdexcept>
#include <string>

namespace bench {

enum class ProfileKind { PowerSupply, Battery };

/// What a device under test must meet. Loaded from a small flat JSON file in profiles/.
struct TestProfile {
    std::string name;
    ProfileKind kind = ProfileKind::PowerSupply;
    double nominalVoltageV = 0.0;
    double voltageTolerancePercent = 5.0;  ///< power supply: allowed deviation of the average voltage
    double maxRippleMv = 200.0;            ///< power supply: peak-to-peak limit
    double loadCurrentA = 1.0;             ///< current drawn by the electronic load
    double maxCurrentA = 3.0;              ///< anything above is an overcurrent
    double cutoffVoltageV = 3.0;           ///< battery: stop discharging here
    double minCapacityMah = 0.0;           ///< battery: rated capacity the cell must still give
    unsigned durationS = 10;               ///< power supply: test length
    unsigned sampleIntervalMs = 100;

    double minVoltage() const { return nominalVoltageV * (1.0 - voltageTolerancePercent / 100.0); }
    double maxVoltage() const { return nominalVoltageV * (1.0 + voltageTolerancePercent / 100.0); }
};

class ProfileError : public std::runtime_error {
public:
    using std::runtime_error::runtime_error;
};

/// Parses a flat JSON object of "key": number | "string" pairs (no nesting, no arrays).
std::map<std::string, std::string> parseFlatJson(const std::string& text);

TestProfile profileFromJson(const std::string& text);
TestProfile loadProfile(const std::string& path);

}  // namespace bench
