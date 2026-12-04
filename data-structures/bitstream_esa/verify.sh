# Usage: ./verify.sh [--parallel N] [stainless option]
# N is the number of VCs checked at a time.
PARALLEL=8
if [ "$1" = "--parallel" ]; then
  PARALLEL="$2"
  shift 2
fi

# The default stack is too small for Stainless on these files, as in CI
export JAVA_OPTS="-Xss512M ${JAVA_OPTS}"

stainless-dotty \
asn1jvm.scala  \
asn1jvm_Verification.scala  \
asn1jvm_Helper.scala \
asn1jvm_ListUtils.scala \
asn1jvm_Bitstream.scala \
--config-file=stainless.conf \
-Dparallel="$PARALLEL" \
"$@"