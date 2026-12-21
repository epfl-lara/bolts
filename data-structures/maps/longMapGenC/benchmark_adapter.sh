#!/usr/bin/env bash
# Verifies the C interface to the map, generates its C code with GenC (in longMapGenCAdapter.c / .h), compiles it with
# the benchmark written in C (benchmark_adapter.c) and runs it
# Usage: ./benchmark_adapter.sh [stainless option]
set -e
MAPS=../mutablemaps/src/main/scala/com/mutablemaps/map

# Without --functions, the whole map is verified first
stainless-dotty\
 ./LongMapGenCAdapter.scala\
 $MAPS/ListMap.scala\
 $MAPS/ListLongMap.scala\
 $MAPS/MutableLongMap.scala\
 $MAPS/MutableMapsInterface.scala\
  --config-file=../mutablemaps/stainless.conf --genc --genc-output=longMapGenCAdapter.c\
  --functions=main,defaultEntry,mapUpdate,mapLookup,mapContains,mapRemove,runBenchmark "$@"

# -fwrapv: the map relies on integer overflows wrapping around, which is undefined behaviour in C otherwise
gcc -std=c99 -O3 -fwrapv -o benchmark_adapter longMapGenCAdapter.c benchmark_adapter.c
./benchmark_adapter
