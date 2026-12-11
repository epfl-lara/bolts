#!/usr/bin/env bash
# Compiles the benchmark and the map with the Scala compiler and library of the installed Stainless, and runs it on the
# JVM, to compare with the C code (see benchmark.sh). The map is compiled with its benchmarking imports, which erase the
# ghost code (see ../mutablemaps/switch_imports.py); the sources of ../mutablemaps are not modified.
set -e
MAPS=../mutablemaps/src/main/scala/com/mutablemaps/map
BUILD=target/jvm
# Jars of the staged Stainless: the Scala compiler it is built with, and the Stainless library
STAINLESS_LIB="$(dirname "$(readlink -f "$(command -v stainless-dotty)")")/../lib"

rm -rf $BUILD && mkdir -p $BUILD/src $BUILD/classes
cp $MAPS/ListMap.scala $MAPS/ListLongMap.scala $MAPS/MutableLongMap.scala $MAPS/MutableMapsInterface.scala\
 $MAPS/OptimisedChecks.scala $BUILD/src
../mutablemaps/switch_imports.py benchmark --root $BUILD/src > /dev/null

java -cp "$STAINLESS_LIB/*" dotty.tools.dotc.Main -nowarn -experimental -d $BUILD/classes -classpath "$STAINLESS_LIB/*"\
 $BUILD/src/*.scala LongMapGenCBenchmark.scala LongMapGenCBenchmarkJvm.scala
java -cp "$BUILD/classes:$STAINLESS_LIB/*" LongMapGenCBenchmarkJvm
