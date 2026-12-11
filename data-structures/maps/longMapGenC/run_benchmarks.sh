#!/usr/bin/env bash
# Runs the benchmarks of this folder and gathers their results in one JSON file:
#   genc      LongMapGenCBenchmark.scala compiled to C with GenC                       (benchmark.sh)
#   adapter   the same workload written in C, on the map compiled to C with GenC       (benchmark_adapter.sh)
#   jvm       LongMapGenCBenchmark.scala on the JVM, after warm-up                     (benchmark_jvm.sh)
#   baseline  a hand-written C hash table, not verified                                (benchmark_baseline.sh)
#
# They all do the same operations and print a checksum of the values they read, which must be the same.
# A benchmark that fails is reported as failed in the JSON file, and the others still run.
#
# The results (longmap_genc.json, and one log per benchmark) go to the output directory.
# ../mutablemaps/benchmark_results/generate_benchmark_report.py adds them to the report of the mutable maps.
#
# Needs stainless-dotty, gcc, java and python3.

set -u -o pipefail

show_help() {
	cat <<'EOF'
Usage: ./run_benchmarks.sh [--output DIR] [--runs N] [--verify] [--benchmarks "b1 b2 ..."]

Options:
  --output DIR     Output directory (default: benchmark_results).
  --runs N         Times the C programs are run; the median of each time is kept (default: 5).
                   The JVM benchmark runs once, and repeats the workload itself to warm up.
  --verify         Verify the benchmarks before GenC compiles them (needs the solvers).
                   By default they are not, so that the benchmarks run without the solvers.
  --benchmarks B   Space-separated benchmarks to run (default: "genc adapter jvm baseline").
  -h, --help       Show this help message and exit.

Exit status: 0 if every benchmark ran and the checksums agree, 1 otherwise.
EOF
}

OUTPUT_DIR="benchmark_results"
RUNS=5
VERIFY=false
BENCHMARKS="genc adapter jvm baseline"
while [ $# -gt 0 ]; do
	case "$1" in
		-h|--help) show_help; exit 0 ;;
		--output) OUTPUT_DIR="$2"; shift 2 ;;
		--runs) RUNS="$2"; shift 2 ;;
		--verify) VERIFY=true; shift ;;
		--benchmarks) BENCHMARKS="$2"; shift 2 ;;
		*) echo "Unknown argument: $1" >&2; show_help >&2; exit 2 ;;
	esac
done

# A relative --output is relative to the directory the script is called from, not to the script
case "$OUTPUT_DIR" in
	/*) ;;
	*) OUTPUT_DIR="$PWD/$OUTPUT_DIR" ;;
esac
cd "$(dirname "${BASH_SOURCE[0]}")" || exit 1
mkdir -p "$OUTPUT_DIR"

STAINLESS_ARGS=()
if [ "$VERIFY" = false ]; then
	STAINLESS_ARGS=(--skip-verification)
fi

# The script of each benchmark generates the C code if needed, compiles and runs once. The C programs are then
# run again RUNS - 1 times, the JVM one is not.
script_of() {
	case "$1" in
		genc) echo "./benchmark.sh" ;;
		adapter) echo "./benchmark_adapter.sh" ;;
		jvm) echo "./benchmark_jvm.sh" ;;
		baseline) echo "./benchmark_baseline.sh" ;;
		*) return 1 ;;
	esac
}
binary_of() {
	case "$1" in
		genc) echo "./longMapGenCBenchmark" ;;
		adapter) echo "./benchmark_adapter" ;;
		baseline) echo "./baseline_hashtable" ;;
	esac
}
label_of() {
	case "$1" in
		genc) echo "Map and benchmark compiled to C with GenC" ;;
		adapter) echo "Map compiled to C with GenC, benchmark written in C" ;;
		jvm) echo "Map and benchmark on the JVM" ;;
		baseline) echo "Hand-written C hash table (not verified)" ;;
	esac
}

FAILED=""
STATUSES=""
for BENCHMARK in $BENCHMARKS; do
	SCRIPT="$(script_of "$BENCHMARK")" || { echo "Unknown benchmark: $BENCHMARK" >&2; FAILED="$FAILED $BENCHMARK"; continue; }
	LOG="$OUTPUT_DIR/longmap_genc_$BENCHMARK.log"
	echo "=========================================="
	echo "Benchmark $BENCHMARK: $(label_of "$BENCHMARK")"
	echo "  log: $LOG"
	case "$BENCHMARK" in
		genc|adapter) ARGS=(${STAINLESS_ARGS[@]+"${STAINLESS_ARGS[@]}"}) ;;
		*) ARGS=() ;;
	esac
	STATUS_TEXT="ok"
	"$SCRIPT" ${ARGS[@]+"${ARGS[@]}"} > "$LOG" 2>&1 || STATUS_TEXT="failed"
	BINARY="$(binary_of "$BENCHMARK")"
	if [ "$STATUS_TEXT" = ok ] && [ -n "$BINARY" ]; then
		for _ in $(seq 2 "$RUNS"); do
			"$BINARY" >> "$LOG" 2>&1 || { STATUS_TEXT="failed"; break; }
		done
	fi
	if [ "$STATUS_TEXT" = failed ]; then
		echo "  FAILED" >&2
		tail -n 15 "$LOG" >&2
		FAILED="$FAILED $BENCHMARK"
	else
		echo "  done"
	fi
	STATUSES="$STATUSES $BENCHMARK=$STATUS_TEXT"
done

# What the benchmarks were compiled with, for the report
GCC_VERSION="$(gcc --version 2> /dev/null | head -n 1)"
GCC_FLAGS="$(grep -h -o -E 'gcc -std=c99 [^ ]+( -fwrapv)?' benchmark.sh | head -n 1 | sed 's/^gcc //')"
JAVA_VERSION="$(java -version 2>&1 | sed -n 2p)"
STAINLESS_VERSION="$(stainless-dotty --version 2> /dev/null | sed 's/\x1b\[[0-9;]*m//g' | grep -o -E 'Version: [^ ]+' | head -n 1 | sed 's/Version: //')"

# Gathers the lines that the benchmarks print ("Insertions [ms]: 51", ...) in longmap_genc.json
OUTPUT_DIR="$OUTPUT_DIR" STATUSES="$STATUSES" GCC_VERSION="$GCC_VERSION" GCC_FLAGS="$GCC_FLAGS" JAVA_VERSION="$JAVA_VERSION" \
STAINLESS_VERSION="$STAINLESS_VERSION" python3 - <<'EOF' || FAILED="$FAILED results"
import json, os, re, statistics, sys
from pathlib import Path

out = Path(os.environ["OUTPUT_DIR"])
LABELS = {
    "genc": "Map and benchmark compiled to C with GenC",
    "adapter": "Map compiled to C with GenC, benchmark written in C",
    "jvm": "Map and benchmark on the JVM",
    "baseline": "Hand-written C hash table (not verified)",
}
FIELDS = {
    "insert_ms": "Insertions [ms]",
    "lookup_ms": "Lookups of present keys [ms]",
    "lookup_absent_ms": "Lookups of absent keys [ms]",
    "remove_ms": "Removals [ms]",
}
JVM_KEPT = 3  # the JVM benchmark repeats the workload: its last runs are the warmed-up ones

def values(text, name):
    return [int(v) for v in re.findall(r"^" + re.escape(name) + r": (-?\d+)\s*$", text, re.M)]

variants, rounds, keys = [], None, None
for item in os.environ["STATUSES"].split():
    bid, status = item.split("=")
    log = out / f"longmap_genc_{bid}.log"
    text = log.read_text(errors="replace") if log.is_file() else ""
    variant = {"id": bid, "label": LABELS[bid], "status": status, "log": log.name}
    if status == "ok":
        for field, name in FIELDS.items():
            vs = values(text, name)
            if bid == "jvm":
                vs = vs[-JVM_KEPT:]
            if not vs:
                variant["status"] = "failed"
                break
            variant[field] = statistics.median(vs)
            variant["runs"] = len(vs)
        checksums = set(values(text, "Checksum"))
        if len(checksums) == 1:
            variant["checksum"] = checksums.pop()
        else:
            variant["status"] = "failed"
        rounds = (values(text, "Rounds") or [rounds])[0]
        keys = (values(text, "Operations of each kind per round") or [keys])[0]
    variants.append(variant)

checksums = {v["checksum"] for v in variants if "checksum" in v}
result = {
    "rounds": rounds, "keys": keys,
    "operations": rounds * keys if rounds and keys else None,
    "checksums_agree": len(checksums) <= 1,
    "gcc": os.environ["GCC_VERSION"], "gcc_flags": os.environ["GCC_FLAGS"],
    "java": os.environ["JAVA_VERSION"], "stainless": os.environ["STAINLESS_VERSION"],
    "variants": variants,
}
(out / "longmap_genc.json").write_text(json.dumps(result, indent=2) + "\n")

print("==========================================")
for v in variants:
    if v["status"] == "ok":
        print(f'{v["id"]:9s} insertions {v["insert_ms"]:g} ms · lookups {v["lookup_ms"]:g} ms · '
              f'lookups of absent keys {v["lookup_absent_ms"]:g} ms · removals {v["remove_ms"]:g} ms')
    else:
        print(f'{v["id"]:9s} failed, see {v["log"]}')
if not result["checksums_agree"]:
    print("The checksums of the benchmarks differ", file=sys.stderr)
sys.exit(0 if result["checksums_agree"] and all(v["status"] == "ok" for v in variants) else 1)
EOF

# The generated C code, the binaries and the classes are not kept
rm -rf longMapGenCBenchmark longMapGenCBenchmark.c longMapGenCBenchmark.h longMapGenCAdapter.c longMapGenCAdapter.h \
	benchmark_adapter baseline_hashtable target stainless-stack-trace.txt

echo "Results saved in: $OUTPUT_DIR"
if [ -n "$FAILED" ]; then
	echo "Failed:$FAILED" >&2
	exit 1
fi
