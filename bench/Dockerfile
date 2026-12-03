# Build environment for the bench (this repo's Windows machine has no C++ compiler).
FROM gcc:14
RUN apt-get update && apt-get install -y --no-install-recommends cmake && rm -rf /var/lib/apt/lists/*
WORKDIR /src
