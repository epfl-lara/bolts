/** Runs LongMapGenCBenchmark on the JVM, to compare it with the C code that GenC generates from it (see
  * benchmark_jvm.sh). This file is not given to Stainless.
  */
object LongMapGenCBenchmarkJvm {
  /** The first runs warm the JIT compiler up: the last ones are the ones to compare with C */
  val Runs: Int = 10

  def main(args: Array[String]): Unit = {
    for (run <- 1 to Runs) {
      println(s"--- JVM run $run / $Runs")
      val exitCode = LongMapGenCBenchmark.main()
      if (exitCode != 0) sys.exit(exitCode)
    }
  }
}
