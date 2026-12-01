#!/usr/bin/env bash

SBT_TEMP=$ROOT_DIR/sbt-temp
# if TEMP_DIR is not set, set it to the default
JAVA_OPTS_TMP_DIR=${JAVA_OPTS_TMP_DIR:-$ROOT_DIR/temporary}
mkdir -p $JAVA_OPTS_TMP_DIR

STAINLESS="stainless-dotty"
ADMIT_VCS=false
FAST=false
# First check whether the flag --admit-vcs is present
if [[ "$1" = "--admit-vcs" ]]; then
  ADMIT_VCS=true
  shift # Remove the flag from the arguments
fi
# --fast skips the two heavy projects, QOI and ZipLex, which the CI verifies in jobs of their own.
# --lite is its former name, kept until the CI of Stainless passes --fast.
if [[ "$1" = "--fast" || "$1" = "--lite" ]]; then
  FAST=true
  shift
fi
if [[ "$#" = 1 ]]; then
  STAINLESS="$1"
fi

if [ "$FAST" = true ]; then
  echo "Running the fast tests: all the projects but QOI and ZipLex."
  TC_TESTS=$(awk '$1 != "qoi" && $1 != "lexers/regex/ziplex"' tctests.txt) || exit $?
else
  TC_TESTS=`cat tctests.txt`
fi
echo "**************************"
echo "Type Checking vcgen tests:"
echo $TC_TESTS
for project in $TC_TESTS; do
  if [ "$ADMIT_VCS" = true ]; then
    ./run-one-test.sh --admit-vcs  "$STAINLESS" "$project"
  else
    ./run-one-test.sh "$STAINLESS" "$project"
  fi
  status=$?
  if [ $status -ne 0 ]; then
    exit $status
  fi
done

rm -rf $SBT_TEMP
rm -rf $JAVA_OPTS_TMP_DIR
echo "************* Verifying bolts projects was successful! *************"
