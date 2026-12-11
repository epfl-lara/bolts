/** C interface to LongMapFixedSize, for a benchmark written directly in C (benchmark_adapter.c, see
  * benchmark_adapter.sh)
  *
  * GenC compiles the map and the functions below, which the C benchmark calls. The map is created here, in `main`, as
  * GenC does not support returning it: `main` then calls `runBenchmark`, which is defined in benchmark_adapter.c.
  */
import stainless.annotation._
import stainless.lang._
import stainless.lang.StaticChecks._
import com.mutablemaps.map.MutableLongMap.LongMapFixedSize

object LongMapGenCAdapter {
  /** The map has Mask + 1 = 65536 slots, so that its 2 arrays (1 MiB in total) fit on the stack */
  val Mask: Int = 0xffff

  // GenC only supports lambdas that directly call a function
  def defaultEntry(k: Long): Long = -1L

  @cCode.`export`
  def mapUpdate(map: LongMapFixedSize[Long], key: Long, value: Long): Boolean = {
    require(map.valid)
    map.update(key, value)
  }.ensuring (_ => map.valid)

  @cCode.`export`
  def mapLookup(map: LongMapFixedSize[Long], key: Long): Long = {
    require(map.valid)
    map(key)
  }

  @cCode.`export`
  def mapContains(map: LongMapFixedSize[Long], key: Long): Boolean = {
    require(map.valid)
    map.contains(key)
  }

  @cCode.`export`
  def mapRemove(map: LongMapFixedSize[Long], key: Long): Boolean = {
    require(map.valid)
    map.remove(key)
  }.ensuring (_ => map.valid)

  /** The benchmark, written in C in benchmark_adapter.c. It only uses the map through the functions above, which is
    * not verified.
    */
  @extern
  @cCode.function(
    code = """
     |int32_t __FUNCTION__(LongMapFixedSize_int64* map);
     """,
    headerIncludes = "",
    cIncludes = ""
  )
  def runBenchmark(map: LongMapFixedSize[Long]): Int = {
    require(map.valid)
    0
  }

  @cCode.`export`
  def main(): Int = {
    val map = LongMapFixedSize.getNewLongMapFixedSize[Long](Mask, (k: Long) => defaultEntry(k))
    runBenchmark(map)
  }
}
