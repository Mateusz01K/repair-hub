#pragma once

#include <string>

namespace bench {

/// Builds one JSON object on a single line (JSON Lines), e.g. {"type":"measurement","voltage_v":19.5}
class JsonWriter {
public:
    JsonWriter& field(const std::string& key, const std::string& value);
    JsonWriter& field(const std::string& key, const char* value);
    JsonWriter& field(const std::string& key, double value, int decimals = 3);
    JsonWriter& field(const std::string& key, long long value);
    JsonWriter& field(const std::string& key, unsigned value);
    JsonWriter& field(const std::string& key, int value);
    JsonWriter& field(const std::string& key, bool value);
    JsonWriter& raw(const std::string& key, const std::string& json);  ///< already encoded value (array, object)
    std::string str() const;

    static std::string escape(const std::string& text);

private:
    void key(const std::string& name);
    std::string body_;
};

}  // namespace bench
