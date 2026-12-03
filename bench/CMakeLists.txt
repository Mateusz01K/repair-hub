cmake_minimum_required(VERSION 3.20)
project(repairhub_bench VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

if(MSVC)
  add_compile_options(/W4 /WX)
else()
  add_compile_options(-Wall -Wextra -Wpedantic -Werror)
endif()

# Portable core: no hardware or OS calls, shared by the simulator, the tests and the ESP32 firmware.
add_library(bench_core
  core/src/test_profile.cpp
  core/src/evaluator.cpp
  core/src/json_writer.cpp)
target_include_directories(bench_core PUBLIC core/include)

add_executable(bench-sim sim/main.cpp sim/signal_generator.cpp)
target_link_libraries(bench-sim PRIVATE bench_core)

option(BENCH_BUILD_TESTS "Build unit tests" ON)
if(BENCH_BUILD_TESTS)
  include(FetchContent)
  # doctest 2.4.11 declares cmake_minimum_required(3.0), which CMake 4 rejects without this
  set(CMAKE_POLICY_VERSION_MINIMUM 3.5)
  FetchContent_Declare(doctest
    URL https://github.com/doctest/doctest/archive/refs/tags/v2.4.11.tar.gz
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE)
  FetchContent_MakeAvailable(doctest)

  enable_testing()
  add_executable(bench_tests
    tests/main.cpp tests/filter_tests.cpp tests/profile_tests.cpp tests/evaluator_tests.cpp
    tests/json_tests.cpp tests/simulation_tests.cpp sim/signal_generator.cpp)
  target_include_directories(bench_tests PRIVATE sim)
  target_link_libraries(bench_tests PRIVATE bench_core doctest::doctest)
  add_test(NAME bench_tests COMMAND bench_tests)
  set_tests_properties(bench_tests PROPERTIES WORKING_DIRECTORY ${CMAKE_SOURCE_DIR})
endif()
