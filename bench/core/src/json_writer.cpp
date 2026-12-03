#include "bench/json_writer.hpp"

#include <cmath>
#include <cstdio>

namespace bench {

std::string JsonWriter::escape(const std::string& text) {
    std::string out;
    out.reserve(text.size() + 2);
    for (char c : text) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (static_cast<unsigned char>(c) < 0x20) {
                    char buffer[8];
                    std::snprintf(buffer, sizeof buffer, "\\u%04x", static_cast<unsigned>(static_cast<unsigned char>(c)));
                    out += buffer;
                } else {
                    out += c;
                }
        }
    }
    return out;
}

void JsonWriter::key(const std::string& name) {
    if (!body_.empty()) body_ += ',';
    body_ += '"' + escape(name) + "\":";
}

JsonWriter& JsonWriter::field(const std::string& name, const std::string& value) {
    key(name);
    body_ += '"' + escape(value) + '"';
    return *this;
}

JsonWriter& JsonWriter::field(const std::string& name, const char* value) {
    return field(name, std::string(value));
}

JsonWriter& JsonWriter::field(const std::string& name, double value, int decimals) {
    key(name);
    if (!std::isfinite(value)) {
        body_ += "null";
        return *this;
    }
    char buffer[64];
    std::snprintf(buffer, sizeof buffer, "%.*f", decimals, value);
    body_ += buffer;
    return *this;
}

JsonWriter& JsonWriter::field(const std::string& name, long long value) {
    key(name);
    body_ += std::to_string(value);
    return *this;
}

JsonWriter& JsonWriter::field(const std::string& name, unsigned value) {
    return field(name, static_cast<long long>(value));
}

JsonWriter& JsonWriter::field(const std::string& name, int value) {
    return field(name, static_cast<long long>(value));
}

JsonWriter& JsonWriter::field(const std::string& name, bool value) {
    key(name);
    body_ += value ? "true" : "false";
    return *this;
}

JsonWriter& JsonWriter::raw(const std::string& name, const std::string& json) {
    key(name);
    body_ += json;
    return *this;
}

std::string JsonWriter::str() const {
    return '{' + body_ + '}';
}

}  // namespace bench
