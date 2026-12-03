#include <doctest/doctest.h>

#include <stdexcept>
#include <string>
#include <vector>

#include "bench/evaluator.hpp"

using namespace bench;

namespace {

TestProfile charger() {
    TestProfile p;
    p.name = "charger";
    p.nominalVoltageV = 19.5;
    p.voltageTolerancePercent = 5;
    p.maxRippleMv = 200;
    p.maxCurrentA = 3.5;
    return p;
}

std::vector<Measurement> flat(double voltage, double current, unsigned count = 50, double swing = 0.0) {
    std::vector<Measurement> out;
    for (unsigned i = 0; i < count; ++i) {
        out.push_back({i * 100, voltage + (i % 2 == 0 ? swing : -swing), current});
    }
    return out;
}

const CheckResult& find(const Evaluation& e, const std::string& name) {
    for (const auto& c : e.checks) {
        if (c.name == name) return c;
    }
    throw std::runtime_error("check not found: " + name);
}

}  // namespace

TEST_CASE("statistics: averages, ripple and capacity") {
    auto s = Evaluator::statistics(flat(19.5, 2.0, 37, 0.05));
    CHECK(s.samples == 37);
    CHECK(s.voltageAvg == doctest::Approx(19.5).epsilon(0.001));
    CHECK(s.rippleMv == doctest::Approx(100).epsilon(0.15));  // +-50 mV swing
    CHECK(s.durationS == doctest::Approx(3.6));
    CHECK(s.capacityMah == doctest::Approx(2.0 * 3600 / 3600.0));  // 2 A for 3.6 s = 2 mAh
}

TEST_CASE("good charger passes") {
    Evaluation e = Evaluator(charger()).evaluate(flat(19.55, 2.0, 50, 0.02));
    CHECK(e.result == Result::Pass);
    CHECK(e.checks.size() == 3);
}

TEST_CASE("low voltage fails, voltage near the limit warns") {
    CHECK(find(Evaluator(charger()).evaluate(flat(17.2, 2.0)), "Output voltage").result == Result::Fail);
    CHECK(find(Evaluator(charger()).evaluate(flat(18.65, 2.0)), "Output voltage").result == Result::Warn);
}

TEST_CASE("ripple limits") {
    // alternating +-100 mV around a 9-sample average swings 178 mV peak-to-peak: above 80 % of the limit
    CHECK(find(Evaluator(charger()).evaluate(flat(19.5, 2.0, 50, 0.10)), "Ripple").result == Result::Warn);
    Evaluation bad = Evaluator(charger()).evaluate(flat(19.5, 2.0, 50, 0.15));
    CHECK(find(bad, "Ripple").result == Result::Fail);
    CHECK(bad.result == Result::Fail);
}

TEST_CASE("overcurrent fails") {
    auto data = flat(19.5, 2.0);
    data[20].currentA = 5.0;
    CHECK(find(Evaluator(charger()).evaluate(data), "Current").result == Result::Fail);
}

TEST_CASE("too few samples fail") {
    Evaluation e = Evaluator(charger()).evaluate(flat(19.5, 2.0, 3));
    CHECK(e.result == Result::Fail);
    CHECK(e.checks.front().name == "Data");
}

TEST_CASE("battery capacity thresholds") {
    TestProfile cell;
    cell.kind = ProfileKind::Battery;
    cell.nominalVoltageV = 3.7;
    cell.cutoffVoltageV = 3.0;
    cell.minCapacityMah = 1000;
    cell.maxCurrentA = 2.0;

    auto discharge = [](double mah) {
        std::vector<Measurement> out;
        unsigned steps = 100;
        double stepMs = mah / 1.0 * 3600.0 / steps;  // 1 A
        for (unsigned i = 0; i <= steps; ++i) {
            out.push_back({static_cast<std::uint32_t>(i * stepMs), 4.1 - 1.1 * i / steps, 1.0});
        }
        return out;
    };
    CHECK(find(Evaluator(cell).evaluate(discharge(1050)), "Capacity").result == Result::Pass);
    CHECK(find(Evaluator(cell).evaluate(discharge(900)), "Capacity").result == Result::Warn);
    CHECK(find(Evaluator(cell).evaluate(discharge(600)), "Capacity").result == Result::Fail);
    CHECK(find(Evaluator(cell).evaluate(discharge(1050)), "Cut-off").result == Result::Pass);
}
