# Builds and tests the C++ bench inside Docker (no local compiler needed).
# Extra arguments are passed to bench-sim, e.g.:
#   .\scripts\bench.ps1 --profile profiles/charger_19v.json --fault ripple --order WO-2026-0007
# native tools (docker, mvn, npm) write progress to stderr; Windows PowerShell 5.1 must not treat that as an error
$ErrorActionPreference = 'Continue'
$bench = Join-Path (Split-Path $PSScriptRoot -Parent) 'bench'

docker build -q -t repairhub-bench-build $bench | Out-Null
if ($args.Count -eq 0) {
    docker run --rm -v "${bench}:/src" repairhub-bench-build sh -c "cmake -S . -B build -DCMAKE_BUILD_TYPE=Release >/dev/null && cmake --build build -j 4 && cd build && ctest --output-on-failure"
} else {
    docker run --rm -i -v "${bench}:/src" repairhub-bench-build ./build/bench-sim @args
}
exit $LASTEXITCODE
