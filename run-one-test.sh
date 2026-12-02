#!/usr/bin/env bash

ADMIT_VCS=false
if [[ "$1" = "--admit-vcs" ]]; then
  ADMIT_VCS=true
  shift # Remove the flag from the arguments
fi
STAINLESS="$1"

# When STAINLESS_VC_CACHE_DIR is set, all the projects share the VC cache of that directory, whatever
# their stainless.conf says. The CI of Stainless uses it to keep one cache for all of bolts.
CACHE_ARGS=()
if [ -n "$STAINLESS_VC_CACHE_DIR" ]; then
  mkdir -p "$STAINLESS_VC_CACHE_DIR" || exit 1
  CACHE_DIR=$(cd "$STAINLESS_VC_CACHE_DIR" && pwd) || exit 1
  CACHE_ARGS=("--vc-cache=true" "--cache-dir=$CACHE_DIR")
  echo "Using the VC cache in $CACHE_DIR"
fi

# Number of VCs that Stainless checks at a time in the projects without a verify.sh. Without
# -Dparallel, it checks them one at a time. The verify.sh scripts set their own number.
PARALLEL=8

function run_tests {
  project=$1
  # One shift for stainless executable, the other for the project folder
  shift
  shift

  conf="$project/stainless.conf"
  if [ ! -f $conf ]; then
    conf=stainless.conf.nightly
  fi
  echo ""
  echo `date`
  echo "------------------------------------------------------------------------------------------"
  # Check if there is a verify.sh file in the project folder
  # If yes, then echo a message saying we run it and its content, then run it, other run the command X
  status=-1
  # find .
  # find /tmp/
  if [ -f "$project/verify.sh" ]; then
    echo "Running verify.sh script in bolts project: $project..."
    cd "$project"
    echo "$ cat ./verify.sh"
    cat "./verify.sh"
    echo ""
    if [ "$ADMIT_VCS" = true ]; then
      bash "./verify.sh" "--compact" "--admit-vcs=true" "--debug=stack" "${CACHE_ARGS[@]}"
    else
      bash "./verify.sh" "--compact" "--debug=stack" "${CACHE_ARGS[@]}"
    fi
    status=$?
    cd -
  else
    echo "Running '$STAINLESS --config-file=$conf -Dparallel=$PARALLEL $@' on bolts project: $project..."
    echo "$ find $project -name '*.scala' -exec $STAINLESS --config-file=$conf -Dparallel=$PARALLEL $@ {} +"
    if [ "$ADMIT_VCS" = true ]; then
      find "$project" -name '*.scala' -exec $STAINLESS "--config-file=$conf" "-Dparallel=$PARALLEL" "--compact" "--admit-vcs=true" "--debug=stack" "${CACHE_ARGS[@]}" "$@" {} +
    else
      find "$project" -name '*.scala' -exec $STAINLESS "--config-file=$conf" "-Dparallel=$PARALLEL" "--debug=stack" "${CACHE_ARGS[@]}" "$@" {} +
    fi
    status=$?
  fi

  if [ $ADMIT_VCS = true ]; then
    if [ $status -eq 0 ] || [ $status -eq 1 ]; then
      cat stainless-stack-trace.txt
      echo "Stainless accepted project: $project."
      exit 0
    else
      echo "Stainless rejected project: $project."
      exit 1
    fi
    echo "------------------------------------------------------------------------------------------"
    echo ""
    return $status
  else
    if [ $status -ne 0 ]
    then
      echo "'$STAINLESS $@' failed on bolts project: $project."
      echo "------------------------------------------------------------------------------------------"
      echo ""
      exit 1
    fi
    echo "------------------------------------------------------------------------------------------"
    echo ""
    exit 0
  fi
}

run_tests "${@:2}"
