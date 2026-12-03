#pragma once

#include <cstdint>

namespace bench {

/// One reading from the INA219 sensor (or the simulator).
struct Measurement {
    std::uint32_t timeMs = 0;  ///< time since the test started
    double voltageV = 0.0;     ///< bus voltage
    double currentA = 0.0;     ///< current through the shunt
};

enum class Result { Pass, Warn, Fail };

inline const char* resultName(Result result) {
    switch (result) {
        case Result::Pass: return "PASS";
        case Result::Warn: return "WARN";
        case Result::Fail: return "FAIL";
    }
    return "FAIL";
}

inline Result worse(Result a, Result b) {
    return static_cast<int>(a) > static_cast<int>(b) ? a : b;
}

}  // namespace bench
