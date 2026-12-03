// bench-sim: runs a test profile on simulated readings and prints JSON lines, exactly like the
// ESP32 bench prints them over USB serial. Pipe it into agent/bench_bridge.py to store the result.
//
//   bench-sim --profile profiles/charger_19v.json --fault ripple --order WO-2026-0007

#include <cstdint>
#include <cstdlib>
#include <iostream>
#include <string>

#include "bench/evaluator.hpp"
#include "bench/filter.hpp"
#include "signal_generator.hpp"

namespace {

void usage() {
    std::cerr << "usage: bench-sim --profile <file.json> [--fault none|low_voltage|ripple|overcurrent|worn_cell]\n"
                 "                 [--order WO-2026-0001] [--seed N] [--summary-only]\n";
}

}  // namespace

int main(int argc, char** argv) {
    std::string profilePath;
    std::string faultName = "none";
    std::string order;
    std::uint32_t seed = 42;
    bool summaryOnly = false;

    for (int i = 1; i < argc; ++i) {
        std::string arg = argv[i];
        auto value = [&]() -> std::string {
            if (i + 1 >= argc) {
                usage();
                std::exit(2);
            }
            return argv[++i];
        };
        if (arg == "--profile") profilePath = value();
        else if (arg == "--fault") faultName = value();
        else if (arg == "--order") order = value();
        else if (arg == "--seed") seed = static_cast<std::uint32_t>(std::stoul(value()));
        else if (arg == "--summary-only") summaryOnly = true;
        else if (arg == "--help" || arg == "-h") {
            usage();
            return 0;
        } else {
            std::cerr << "unknown option " << arg << "\n";
            usage();
            return 2;
        }
    }
    if (profilePath.empty()) {
        usage();
        return 2;
    }

    try {
        const bench::TestProfile profile = bench::loadProfile(profilePath);
        const bench::Fault fault = bench::parseFault(faultName);
        std::cerr << "Bench simulator: profile " << profile.name << ", fault " << faultName << "\n";

        bench::SignalGenerator generator(profile, fault, seed);
        const auto measurements = generator.run();

        if (!summaryOnly) {
            bench::MovingAverageFilter<9> filter;
            for (const auto& m : measurements) {
                std::cout << bench::measurementJson(m, filter.add(m.voltageV)) << "\n";
            }
        }
        const bench::Evaluation evaluation = bench::Evaluator(profile).evaluate(measurements);
        std::cout << bench::summaryJson(profile, fault, order, evaluation) << std::endl;

        std::cerr << "Result: " << bench::resultName(evaluation.result) << "\n";
        for (const auto& c : evaluation.checks) {
            std::cerr << "  [" << bench::resultName(c.result) << "] " << c.name << ": " << c.message << "\n";
        }
    } catch (const std::exception& error) {
        std::cerr << "Error: " << error.what() << "\n";
        return 1;
    }
    return 0;
}
