/** Small program using LongMapFixedSize, to check whether it compiles to C with GenC
  */
import stainless.annotation._
import stainless.lang.{ghost => ghostExpr, _}
import com.mutablemaps.map.MutableLongMap.LongMapFixedSize

object LongMapGenCExample {

  // GenC only supports lambdas that directly call a function
  def defaultEntry(k: Long): Long = -1L

  /** Creates a map with 1024 slots, stores 2 pairs and reads one of them back.
    *
    * The map is built here rather than with LongMapFixedSize.getNewLongMapFixedSize, because GenC does not support
    * functions returning arrays (or objects containing arrays). The ghost calls below establish its invariant, as
    * getNewLongMapFixedSize does.
    */
  @cCode.`export`
  def storeAndRead(): Long = {
    val map = LongMapFixedSize[Long](
      defaultEntry = (k: Long) => defaultEntry(k),
      mask = 1023,
      extraKeys = 0,
      zeroValue = -1L,
      minValue = -1L,
      _size = 0,
      _keys = Array.fill(1024)(0L),
      _values = Array.fill(1024)(-1L),
      _vacant = 0
    )
    ghostExpr(LongMapFixedSize.lemmaFilled0ArrayIsAllZero(1024, 0))
    ghostExpr(LongMapFixedSize.lemmaArrayCountValidKeysOfFilled0ArrayIs0(map._keys, 0, 1024))
    ghostExpr(LongMapFixedSize.lemmaArrayForallSeekEntryOrOpenFoundAlwaysTrueFor0Array(map._keys, 1023, 0))
    ghostExpr(LongMapFixedSize.lemmaArrayNoDuplicatesInAll0Array(map._keys, 0, 1024))
    map.update(42L, 1234L)
    map.update(7L, 5678L)
    map(42L)
  }.ensuring (res => res == 1234L)

  @cCode.`export`
  def main(): Int = {
    if (storeAndRead() == 1234L) 0 else 1
  }
}
