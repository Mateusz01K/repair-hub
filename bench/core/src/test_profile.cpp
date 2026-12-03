#include "bench/test_profile.hpp"

#include <cctype>
#include <fstream>
#include <sstream>

namespace bench {
namespace {

class FlatJsonParser {
public:
    explicit FlatJsonParser(const std::string& text) : text_(text) {}

    std::map<std::string, std::string> parse() {
        std::map<std::string, std::string> values;
        expect('{');
        skipSpace();
        if (peek() == '}') {
            ++pos_;
            return values;
        }
        while (true) {
            std::string key = readString();
            expect(':');
            values[key] = readValue();
            skipSpace();
            char c = next();
            if (c == '}') break;
            if (c != ',') fail("expected ',' or '}'");
        }
        skipSpace();
        if (pos_ != text_.size()) fail("unexpected text after the object");
        return values;
    }

private:
    void skipSpace() {
        while (pos_ < text_.size() && std::isspace(static_cast<unsigned char>(text_[pos_]))) ++pos_;
    }
    char peek() const { return pos_ < text_.size() ? text_[pos_] : '\0'; }
    char next() {
        if (pos_ >= text_.size()) fail("unexpected end of profile");
        return text_[pos_++];
    }
    void expect(char c) {
        skipSpace();
        if (next() != c) fail(std::string("expected '") + c + "'");
    }
    [[noreturn]] void fail(const std::string& what) const {
        throw ProfileError("profile JSON: " + what + " at position " + std::to_string(pos_));
    }

    std::string readString() {
        expect('"');
        std::string out;
        while (true) {
            char c = next();
            if (c == '"') return out;
            if (c == '\\') {
                char escaped = next();
                out += escaped == 'n' ? '\n' : escaped;
            } else {
                out += c;
            }
        }
    }

    std::string readValue() {
        skipSpace();
        if (peek() == '"') return readString();
        if (peek() == '{' || peek() == '[') fail("nested values are not supported");
        std::size_t start = pos_;
        while (pos_ < text_.size() && text_[pos_] != ',' && text_[pos_] != '}' &&
               !std::isspace(static_cast<unsigned char>(text_[pos_]))) {
            ++pos_;
        }
        if (start == pos_) fail("missing value");
        return text_.substr(start, pos_ - start);
    }

    const std::string& text_;
    std::size_t pos_ = 0;
};

double number(const std::map<std::string, std::string>& values, const std::string& key, double fallback) {
    auto it = values.find(key);
    if (it == values.end()) return fallback;
    try {
        std::size_t used = 0;
        double value = std::stod(it->second, &used);
        if (used != it->second.size()) throw std::invalid_argument(key);
        return value;
    } catch (const std::exception&) {
        throw ProfileError("profile field '" + key + "' must be a number, got '" + it->second + "'");
    }
}

}  // namespace

std::map<std::string, std::string> parseFlatJson(const std::string& text) {
    return FlatJsonParser(text).parse();
}

TestProfile profileFromJson(const std::string& text) {
    auto values = parseFlatJson(text);
    TestProfile p;
    p.name = values.count("name") ? values["name"] : "unnamed";

    std::string kind = values.count("kind") ? values["kind"] : "power_supply";
    if (kind == "power_supply") {
        p.kind = ProfileKind::PowerSupply;
    } else if (kind == "battery") {
        p.kind = ProfileKind::Battery;
    } else {
        throw ProfileError("unknown profile kind '" + kind + "' (use power_supply or battery)");
    }

    p.nominalVoltageV = number(values, "nominal_voltage_v", 0.0);
    if (p.nominalVoltageV <= 0.0) throw ProfileError("nominal_voltage_v must be greater than 0");
    p.voltageTolerancePercent = number(values, "voltage_tolerance_percent", p.voltageTolerancePercent);
    p.maxRippleMv = number(values, "max_ripple_mv", p.maxRippleMv);
    p.loadCurrentA = number(values, "load_current_a", p.loadCurrentA);
    p.maxCurrentA = number(values, "max_current_a", p.maxCurrentA);
    p.cutoffVoltageV = number(values, "cutoff_voltage_v", p.cutoffVoltageV);
    p.minCapacityMah = number(values, "min_capacity_mah", p.minCapacityMah);
    p.durationS = static_cast<unsigned>(number(values, "duration_s", p.durationS));
    p.sampleIntervalMs = static_cast<unsigned>(number(values, "sample_interval_ms", p.sampleIntervalMs));
    if (p.sampleIntervalMs == 0) throw ProfileError("sample_interval_ms must be greater than 0");
    if (p.kind == ProfileKind::Battery && p.minCapacityMah <= 0.0) {
        throw ProfileError("a battery profile needs min_capacity_mah");
    }
    return p;
}

TestProfile loadProfile(const std::string& path) {
    std::ifstream file(path);
    if (!file) throw ProfileError("cannot open profile " + path);
    std::stringstream buffer;
    buffer << file.rdbuf();
    return profileFromJson(buffer.str());
}

}  // namespace bench
