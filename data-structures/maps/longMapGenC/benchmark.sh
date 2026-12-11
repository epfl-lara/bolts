#!/usr/bin/env bash
# Verifies the benchmark, generates the C code with GenC (in longMapGenCBenchmark.c / .h), compiles it and runs it
# Usage: ./benchmark.sh [stainless option]
set -e
MAPS=../mutablemaps/src/main/scala/com/mutablemaps/map

# Without --functions, the whole map is verified first
stainless-dotty\
 ./LongMapGenCBenchmark.scala\
 $MAPS/ListMap.scala\
 $MAPS/ListLongMap.scala\
 $MAPS/MutableLongMap.scala\
 $MAPS/MutableMapsInterface.scala\
  --config-file=../mutablemaps/stainless.conf --genc --genc-output=longMapGenCBenchmark.c\
  --functions=main,defaultEntry,cpuMillis,key,absentKey,insertAll,lookupAll,lookupAllAbsent,removeAll "$@"

# -fwrapv: the map relies on integer overflows wrapping around, which is undefined behaviour in C otherwise
gcc -std=c99 -O2 -fwrapv -o longMapGenCBenchmark longMapGenCBenchmark.c
./longMapGenCBenchmark
