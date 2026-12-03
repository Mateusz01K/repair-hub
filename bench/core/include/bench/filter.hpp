#pragma once

#include <algorithm>
#include <array>
#include <cstddef>

namespace bench {

/// Moving average over the last N samples. No heap allocation, so it also runs on the ESP32.
template <std::size_t N>
class MovingAverageFilter {
    static_assert(N > 0, "window must not be empty");

public:
    double add(double value) {
        sum_ -= window_[next_];
        window_[next_] = value;
        sum_ += value;
        next_ = (next_ + 1) % N;
        if (count_ < N) ++count_;
        return value_();
    }

    double value() const { return value_(); }
    std::size_t size() const { return count_; }
    bool full() const { return count_ == N; }

    void reset() {
        window_.fill(0.0);
        sum_ = 0.0;
        next_ = 0;
        count_ = 0;
    }

private:
    double value_() const { return count_ == 0 ? 0.0 : sum_ / static_cast<double>(count_); }

    std::array<double, N> window_{};
    double sum_ = 0.0;
    std::size_t next_ = 0;
    std::size_t count_ = 0;
};

/// Median of the last N samples: removes single spikes (contact bounce, EMI) that an average would smear.
template <std::size_t N>
class MedianFilter {
    static_assert(N % 2 == 1, "use an odd window so the median is a real sample");

public:
    double add(double value) {
        window_[next_] = value;
        next_ = (next_ + 1) % N;
        if (count_ < N) ++count_;
        return value_();
    }

    double value() const { return value_(); }
    std::size_t size() const { return count_; }

private:
    double value_() const {
        if (count_ == 0) return 0.0;
        std::array<double, N> sorted{};
        std::copy_n(window_.begin(), count_, sorted.begin());
        auto middle = sorted.begin() + static_cast<std::ptrdiff_t>(count_ / 2);
        std::nth_element(sorted.begin(), middle, sorted.begin() + static_cast<std::ptrdiff_t>(count_));
        return *middle;
    }

    std::array<double, N> window_{};
    std::size_t next_ = 0;
    std::size_t count_ = 0;
};

}  // namespace bench
