#include <doctest/doctest.h>

#include "bench/test_profile.hpp"

using namespace bench;

TEST_CASE("flat JSON parser reads strings and numbers") {
    auto values = parseFlatJson(R"({ "name": "x \"quoted\"", "a": 1.5, "b": -2 , "ok": true })");
    CHECK(values["name"] == "x \"quoted\"");
    CHECK(values["a"] == "1.5");
    CHECK(values["b"] == "-2");
    CHECK(values["ok"] == "true");
    CHECK(parseFlatJson("{}").empty());
}

TEST_CASE("flat JSON parser rejects broken input") {
    CHECK_THROWS_AS(parseFlatJson(R"({"a": 1)"), ProfileError);
    CHECK_THROWS_AS(parseFlatJson(R"({"a": {"b": 1}})"), ProfileError);
    CHECK_THROWS_AS(parseFlatJson(R"({"a": 1} trailing)"), ProfileError);
}

TEST_CASE("power supply profile and its voltage window") {
    TestProfile p = profileFromJson(R"({"name":"charger","nominal_voltage_v":20,"voltage_tolerance_percent":5})");
    CHECK(p.kind == ProfileKind::PowerSupply);
    CHECK(p.minVoltage() == doctest::Approx(19.0));
    CHECK(p.maxVoltage() == doctest::Approx(21.0));
    CHECK(p.sampleIntervalMs == 100);
}

TEST_CASE("profile validation") {
    CHECK_THROWS_AS(profileFromJson(R"({"kind":"battery","nominal_voltage_v":3.7})"), ProfileError);
    CHECK_THROWS_AS(profileFromJson(R"({"kind":"laser","nominal_voltage_v":3.7})"), ProfileError);
    CHECK_THROWS_AS(profileFromJson(R"({"nominal_voltage_v":"abc"})"), ProfileError);
    CHECK_THROWS_AS(profileFromJson(R"({"name":"no voltage"})"), ProfileError);
}

TEST_CASE("bundled profiles load") {
    CHECK(loadProfile("profiles/charger_19v.json").nominalVoltageV == doctest::Approx(19.5));
    CHECK(loadProfile("profiles/usb_5v.json").maxRippleMv == doctest::Approx(100));
    CHECK(loadProfile("profiles/cell_18650.json").kind == ProfileKind::Battery);
    CHECK_THROWS_AS(loadProfile("profiles/missing.json"), ProfileError);
}
