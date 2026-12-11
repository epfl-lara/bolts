#!/usr/bin/env bash
# Verifies the example and generates the C code with GenC (in longMapGenC.c / longMapGenC.h)
# Usage: ./genc.sh [stainless option]
MAPS=../mutablemaps/src/main/scala/com/mutablemaps/map

stainless-dotty\
 ./LongMapGenCExample.scala\
 $MAPS/ListMap.scala\
 $MAPS/ListLongMap.scala\
 $MAPS/MutableLongMap.scala\
 $MAPS/MutableMapsInterface.scala\
  --config-file=../mutablemaps/stainless.conf --genc --genc-output=longMapGenC.c "$@"
