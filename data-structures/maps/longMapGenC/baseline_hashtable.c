/* Hand-written C hash table, as a baseline for the C code that GenC generates from LongMapFixedSize.
 *
 * It runs the workload of LongMapGenCBenchmark.scala, with the same keys and values, and prints the same lines: the
 * checksums must be equal. The table is what one would write directly in C: open addressing with linear probing over a
 * power of 2 of slots, a multiplicative hash, and removed slots that are marked and reused. It is not verified.
 *
 * Compile and run with ./benchmark_baseline.sh
 */
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>

#define SLOTS 65536 /* power of 2 */
#define KEYS 30000
#define ROUNDS 100

enum { EMPTY = 0, FULL = 1, REMOVED = 2 };

typedef struct {
  int64_t keys[SLOTS];
  int64_t values[SLOTS];
  uint8_t states[SLOTS];
} Table;

static Table table; /* zero-initialised: all the slots are EMPTY */

static inline uint32_t slot_of(int64_t key) {
  /* Fibonacci hashing: the 16 high bits of the product, as SLOTS = 2^16 */
  return (uint32_t)(((uint64_t)key * 0x9E3779B97F4A7C15ULL) >> 48);
}

/* The slot of the key if it is in the table, else SLOTS */
static inline uint32_t find(const Table* t, int64_t key) {
  uint32_t i = slot_of(key);
  for (uint32_t probes = 0; probes < SLOTS; probes++) {
    if (t->states[i] == EMPTY) return SLOTS;
    if (t->states[i] == FULL && t->keys[i] == key) return i;
    i = (i + 1) & (SLOTS - 1);
  }
  return SLOTS;
}

/* Returns false if the table is full */
static bool insert(Table* t, int64_t key, int64_t value) {
  uint32_t i = slot_of(key);
  uint32_t freeSlot = SLOTS; /* first removed slot on the way */
  for (uint32_t probes = 0; probes < SLOTS; probes++) {
    if (t->states[i] == EMPTY) {
      if (freeSlot == SLOTS) freeSlot = i;
      break;
    }
    if (t->states[i] == FULL && t->keys[i] == key) {
      t->values[i] = value;
      return true;
    }
    if (t->states[i] == REMOVED && freeSlot == SLOTS) freeSlot = i;
    i = (i + 1) & (SLOTS - 1);
  }
  if (freeSlot == SLOTS) return false;
  t->keys[freeSlot] = key;
  t->values[freeSlot] = value;
  t->states[freeSlot] = FULL;
  return true;
}

static bool contains(const Table* t, int64_t key) { return find(t, key) != SLOTS; }

/* The value of the key, or -1 if it is not in the table (as the default entry of the benchmark) */
static int64_t lookup(const Table* t, int64_t key) {
  uint32_t i = find(t, key);
  return i == SLOTS ? -1 : t->values[i];
}

static bool removeKey(Table* t, int64_t key) {
  uint32_t i = find(t, key);
  if (i == SLOTS) return false;
  t->states[i] = REMOVED;
  return true;
}

static int64_t cpuMillis(void) { return (int64_t)clock() * 1000 / CLOCKS_PER_SEC; }

static int64_t key(int32_t i) { return ((int64_t)i + 1) * 2654435761LL; }
static int64_t absentKey(int32_t i) { return key(i) + 1; }

int main(void) {
  int64_t insertMillis = 0, lookupMillis = 0, lookupAbsentMillis = 0, removeMillis = 0;
  int64_t checksum = 0;
  int absentFound = 0;
  for (int32_t round = 0; round < ROUNDS; round++) {
    int64_t t0 = cpuMillis();
    for (int32_t i = 0; i < KEYS; i++) insert(&table, key(i), key(i) + round);
    int64_t t1 = cpuMillis();
    int64_t acc = 0;
    for (int32_t i = 0; i < KEYS; i++) acc ^= lookup(&table, key(i));
    checksum ^= acc;
    int64_t t2 = cpuMillis();
    for (int32_t i = 0; i < KEYS; i++)
      if (contains(&table, absentKey(i))) absentFound = 1;
    int64_t t3 = cpuMillis();
    for (int32_t i = 0; i < KEYS; i++) removeKey(&table, key(i));
    int64_t t4 = cpuMillis();
    insertMillis += t1 - t0;
    lookupMillis += t2 - t1;
    lookupAbsentMillis += t3 - t2;
    removeMillis += t4 - t3;
  }
  printf("Rounds: %d\n", ROUNDS);
  printf("Operations of each kind per round: %d\n", KEYS);
  printf("Insertions [ms]: %d\n", (int)insertMillis);
  printf("Lookups of present keys [ms]: %d\n", (int)lookupMillis);
  printf("Lookups of absent keys [ms]: %d\n", (int)lookupAbsentMillis);
  printf("Removals [ms]: %d\n", (int)removeMillis);
  printf("Checksum: %d\n", (int32_t)(checksum ^ (int64_t)((uint64_t)checksum >> 32)));
  return absentFound;
}
