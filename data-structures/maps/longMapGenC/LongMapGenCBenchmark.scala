/** Small benchmark of LongMapFixedSize, to measure its performance once compiled to C with GenC
  *
  * Each round inserts the same Keys keys, looks them up, looks up as many absent keys, and removes them all. The
  * program prints the time spent in each of these 4 operations over all the rounds, and a checksum of the values read.
  *
  * The C code must be compiled with -fwrapv (see benchmark.sh): the map relies on the overflows of Int and Long
  * wrapping around (e.g., `key == -key`, `q + q == 0` and its hash function), which is undefined behaviour in C.
  * Without it, gcc assumes that removed slots do not exist, the map never reuses them and fills up.
  */
import stainless.annotation._
import stainless.lang._
import stainless.lang.StaticChecks._
import stainless.io._
import com.mutablemaps.map.MutableLongMap.LongMapFixedSize

object LongMapGenCBenchmark {
  /** The map has Mask + 1 = 65536 slots, so that its 2 arrays (1 MiB in total) fit on the stack */
  val Mask: Int = 0xffff
  /** Number of keys in the map, i.e., a bit less than half of the slots */
  val Keys: Int = 30000
  val Rounds: Int = 100

  // GenC only supports lambdas that directly call a function
  def defaultEntry(k: Long): Long = -1L

  /** CPU time used by the program, in milliseconds */
  @extern
  @cCode.function(
    code = """
     |int64_t __FUNCTION__(void) {
     |  return (int64_t) clock() * 1000 / CLOCKS_PER_SEC;
     |}
     """,
    headerIncludes = "time.h",
    cIncludes = ""
  )
  def cpuMillis()(implicit @ghost state: State): Long = System.nanoTime() / 1000000

  /** The i-th key of the benchmark: the keys are spread over the Longs, and are neither 0 nor Long.MinValue */
  def key(i: Int): Long = {
    require(0 <= i && i < Keys)
    (i.toLong + 1) * 2654435761L
  }

  /** The i-th absent key: the keys are multiples of 2654435761, and these ones are not */
  def absentKey(i: Int): Long = {
    require(0 <= i && i < Keys)
    key(i) + 1
  }

  def insertAll(map: LongMapFixedSize[Long], round: Int): Unit = {
    require(map.valid)
    var i = 0
    (while (i < Keys) {
      decreases(Keys - i)
      map.update(key(i), key(i) + round)
      i += 1
    }).invariant(0 <= i && i <= Keys && map.valid)
  }.ensuring (_ => map.valid)

  /** Returns the xor of the values of the keys */
  def lookupAll(map: LongMapFixedSize[Long]): Long = {
    require(map.valid)
    var i = 0
    var acc = 0L
    (while (i < Keys) {
      decreases(Keys - i)
      acc = acc ^ map(key(i))
      i += 1
    }).invariant(0 <= i && i <= Keys && map.valid)
    acc
  }

  /** Returns the number of absent keys that are in the map, which is 0 */
  def lookupAllAbsent(map: LongMapFixedSize[Long]): Int = {
    require(map.valid)
    var i = 0
    var found = 0
    (while (i < Keys) {
      decreases(Keys - i)
      if (map.contains(absentKey(i))) found += 1
      i += 1
    }).invariant(0 <= i && i <= Keys && 0 <= found && found <= i && map.valid)
    found
  }

  def removeAll(map: LongMapFixedSize[Long]): Unit = {
    require(map.valid)
    var i = 0
    (while (i < Keys) {
      decreases(Keys - i)
      map.remove(key(i))
      i += 1
    }).invariant(0 <= i && i <= Keys && map.valid)
  }.ensuring (_ => map.valid)

  @cCode.`export`
  def main(): Int = {
    implicit val state = stainless.io.newState
    val map = LongMapFixedSize.getNewLongMapFixedSize[Long](Mask, (k: Long) => defaultEntry(k))
    var insertMillis = 0L
    var lookupMillis = 0L
    var lookupAbsentMillis = 0L
    var removeMillis = 0L
    var checksum = 0L
    var absentFound = 0
    var round = 0
    (while (round < Rounds) {
      decreases(Rounds - round)
      val t0 = cpuMillis()
      insertAll(map, round)
      val t1 = cpuMillis()
      checksum = checksum ^ lookupAll(map)
      val t2 = cpuMillis()
      if (lookupAllAbsent(map) != 0) absentFound = 1
      val t3 = cpuMillis()
      removeAll(map)
      val t4 = cpuMillis()
      insertMillis += t1 - t0
      lookupMillis += t2 - t1
      lookupAbsentMillis += t3 - t2
      removeMillis += t4 - t3
      round += 1
    }).invariant(0 <= round && round <= Rounds && map.valid)

    StdOut.print("Rounds: ")
    StdOut.println(Rounds)
    StdOut.print("Operations of each kind per round: ")
    StdOut.println(Keys)
    StdOut.print("Insertions [ms]: ")
    StdOut.println(insertMillis.toInt)
    StdOut.print("Lookups of present keys [ms]: ")
    StdOut.println(lookupMillis.toInt)
    StdOut.print("Lookups of absent keys [ms]: ")
    StdOut.println(lookupAbsentMillis.toInt)
    StdOut.print("Removals [ms]: ")
    StdOut.println(removeMillis.toInt)
    StdOut.print("Checksum: ")
    StdOut.println((checksum ^ (checksum >>> 32)).toInt)
    absentFound
  }
}
