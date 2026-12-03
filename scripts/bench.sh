#!/usr/bin/env bash
# Builds and tests the C++ bench. Uses a local compiler when there is one, Docker otherwise.
# Extra arguments are passed to bench-sim:  ./scripts/bench.sh --profile profiles/charger_19v.json --fault ripple
set -euo pipefail
cd "$(dirname "$0")/../bench"

if command -v cmake > /dev/null && command -v c++ > /dev/null; then
  if [ $# -eq 0 ]; then
    cmake -S . -B build -DCMAKE_BUILD_TYPE=Release > /dev/null
    cmake --build build -j 4
    (cd build && ctest --output-on-failure)
  else
    ./build/bench-sim "$@"
  fi
else
  docker build -q -t repairhub-bench-build . > /dev/null
  if [ $# -eq 0 ]; then
    docker run --rm -v "$PWD:/src" repairhub-bench-build sh -c \
      "cmake -S . -B build -DCMAKE_BUILD_TYPE=Release >/dev/null && cmake --build build -j 4 && cd build && ctest --output-on-failure"
  else
    docker run --rm -i -v "$PWD:/src" repairhub-bench-build ./build/bench-sim "$@"
  fi
fi
