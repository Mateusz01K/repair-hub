#include <doctest/doctest.h>

#include "bench/evaluator.hpp"
#include "signal_generator.hpp"

using namespace bench;

namespace {
Result simulate(const char* profile, Fault fault) {
    TestProfile p = loadProfile(profile);
    return Evaluator(p).evaluate(SignalGenerator(p, fault, 7).run()).result;
}
}  // namespace

TEST_CASE("simulated charger: each fault is detected") {
    CHECK(simulate("profiles/charger_19v.json", Fault::None) == Result::Pass);
    CHECK(simulate("profiles/charger_19v.json", Fault::Ripple) == Result::Fail);
    CHECK(simulate("profiles/charger_19v.json", Fault::LowVoltage) == Result::Fail);
    CHECK(simulate("profiles/charger_19v.json", Fault::Overcurrent) == Result::Fail);
}

TEST_CASE("simulated 18650 cell") {
    CHECK(simulate("profiles/cell_18650.json", Fault::None) == Result::Pass);
    CHECK(simulate("profiles/cell_18650.json", Fault::WornCell) == Result::Fail);
}

TEST_CASE("same seed gives the same readings") {
    TestProfile p = loadProfile("profiles/charger_19v.json");
    auto a = SignalGenerator(p, Fault::None, 1).run();
    auto b = SignalGenerator(p, Fault::None, 1).run();
    REQUIRE(a.size() == 100);
    CHECK(a[50].voltageV == doctest::Approx(b[50].voltageV));
}

TEST_CASE("summary line contains order, result and checks") {
    TestProfile p = loadProfile("profiles/charger_19v.json");
    Evaluation e = Evaluator(p).evaluate(SignalGenerator(p, Fault::Ripple, 3).run());
    std::string line = summaryJson(p, Fault::Ripple, "WO-2026-0007", e);
    CHECK(line.find(R"("type":"summary","order":"WO-2026-0007")") != std::string::npos);
    CHECK(line.find(R"("result":"FAIL")") != std::string::npos);
    CHECK(line.find(R"("name":"Ripple")") != std::string::npos);
    CHECK(line.find('\n') == std::string::npos);
    CHECK_THROWS(parseFault("smoke"));
}
