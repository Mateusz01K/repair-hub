#include <doctest/doctest.h>

#include "bench/filter.hpp"

using bench::MedianFilter;
using bench::MovingAverageFilter;

TEST_CASE("moving average uses only the samples it has seen") {
    MovingAverageFilter<4> filter;
    CHECK(filter.value() == doctest::Approx(0.0));
    CHECK(filter.add(2.0) == doctest::Approx(2.0));
    CHECK(filter.add(4.0) == doctest::Approx(3.0));
    CHECK_FALSE(filter.full());
}

TEST_CASE("moving average drops the oldest sample when the window is full") {
    MovingAverageFilter<3> filter;
    filter.add(1.0);
    filter.add(2.0);
    filter.add(3.0);
    CHECK(filter.full());
    CHECK(filter.add(10.0) == doctest::Approx((2.0 + 3.0 + 10.0) / 3.0));
    filter.reset();
    CHECK(filter.size() == 0);
}

TEST_CASE("median filter removes a single spike") {
    MedianFilter<5> filter;
    for (double v : {5.0, 5.1, 4.9, 5.0}) filter.add(v);
    CHECK(filter.add(48.0) == doctest::Approx(5.0));  // contact bounce, ignored
}

TEST_CASE("median of a partly filled window") {
    MedianFilter<5> filter;
    filter.add(3.0);
    filter.add(1.0);
    CHECK(filter.add(2.0) == doctest::Approx(2.0));
    CHECK(filter.size() == 3);
}
