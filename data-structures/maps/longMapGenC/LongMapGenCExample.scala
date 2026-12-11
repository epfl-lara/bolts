/** Small program using LongMapFixedSize, to check whether it compiles to C with GenC
  */
import stainless.annotation._
import stainless.lang._
import com.mutablemaps.map.MutableLongMap.LongMapFixedSize

object LongMapGenCExample {

  // GenC only supports lambdas that directly call a function
  def defaultEntry(k: Long): Long = -1L

  /** Creates a map with 1024 slots, stores 2 pairs and reads one of them back */
  @cCode.`export`
  def storeAndRead(): Long = {
    val map = LongMapFixedSize.getNewLongMapFixedSize[Long](1023, (k: Long) => defaultEntry(k))
    map.update(42L, 1234L)
    map.update(7L, 5678L)
    map(42L)
  }.ensuring (res => res == 1234L)

  @cCode.`export`
  def main(): Int = {
    if (storeAndRead() == 1234L) 0 else 1
  }
}
