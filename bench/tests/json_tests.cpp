#include <doctest/doctest.h>

#include "bench/json_writer.hpp"

using bench::JsonWriter;

TEST_CASE("json writer builds one line objects") {
    std::string json = JsonWriter().field("type", "summary").field("v", 19.4567, 2).field("n", 3)
                           .field("ok", true).raw("list", "[1,2]").str();
    CHECK(json == R"({"type":"summary","v":19.46,"n":3,"ok":true,"list":[1,2]})");
}

TEST_CASE("json writer escapes text") {
    CHECK(JsonWriter::escape("a \"b\"\n\\") == R"(a \"b\"\n\\)");
    CHECK(JsonWriter::escape(std::string(1, '\x01')) == "\\u0001");
}

TEST_CASE("non finite numbers become null") {
    CHECK(JsonWriter().field("x", 0.0 / 0.0).str() == R"({"x":null})");
}
