#!/usr/bin/env bash
# Compiles and runs the hand-written C hash table, to compare with the C code that GenC generates (see benchmark.sh)
set -e
gcc -std=c99 -O3 -o baseline_hashtable baseline_hashtable.c
./baseline_hashtable
