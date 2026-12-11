#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
engine_root=/home/thiz/NetBeansProjects/Dizzy-Engine
engine_jar=${1:-$engine_root/dist/DizzyEngine.jar}
output_dir=${2:-artifacts/bake-benchmark/current}
mkdir -p "$output_dir" artifacts/bake-benchmark/classes
benchmark_cp="build/classes:src:lib/*:$engine_jar:$engine_root/dist/lib/*"
javac -sourcepath test -cp "$benchmark_cp" -d artifacts/bake-benchmark/classes test/NewWorldBakeBenchmark.java
xvfb-run -a -s '-screen 0 1280x720x24' java \
  -XX:CompileCommand=exclude,com/thizthizzydizzy/dizzyengine/graphics/batch/Batch.writeModelMatricies \
  -Dout.dir="$output_dir" -Dverify="${VERIFY:-true}" -Dvideo="${VIDEO:-false}" -Ddirect="${DIRECT:-false}" \
  -cp "artifacts/bake-benchmark/classes:$benchmark_cp" NewWorldBakeBenchmark
