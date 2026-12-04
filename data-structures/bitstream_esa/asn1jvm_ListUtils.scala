package asn1scala

import stainless.*
import stainless.lang.*
import stainless.collection.*
import stainless.collection.ListSpecs.isPrefix
import stainless.annotation.*
import stainless.proof.*

/** Lemmas on lists. Those marked "from ziplex" come from the ziplex lexer (`lexers/regex/ziplex`), with
  * `ListSpecs.isPrefix` in place of its own copy.
  */
object ListUtils {

  // From ziplex
  @inlineOnce @opaque @ghost
  def lemmaTakeIsPrefix[B](l: List[B], n: BigInt): Unit = {
    require(n >= 0)
    decreases(n)
    l match {
      case Cons(hd, tl) => {
        if (n > 0) {
          lemmaTakeIsPrefix(tl, n - 1)
        }
      }
      case Nil() => ()
    }
  }.ensuring(_ => isPrefix(l.take(n), l))

  /** Updating an element does not change the elements before it. */
  @inlineOnce @opaque @ghost
  def lemmaUpdatedTake[B](l: List[B], i: BigInt, v: B): Unit = {
    require(0 <= i && i < l.size)
    decreases(i)
    if (i > 0) lemmaUpdatedTake(l.tail, i - 1, v)
  }.ensuring(_ => l.updated(i, v).take(i) == l.take(i))

  /** The elements before `i` are a prefix of the list updated at `i`. */
  @inlineOnce @opaque @ghost
  def lemmaTakeIsPrefixOfUpdated[B](l: List[B], i: BigInt, v: B): Unit = {
    require(0 <= i && i < l.size)
    lemmaUpdatedTake(l, i, v)
    lemmaTakeIsPrefix(l.updated(i, v), i)
  }.ensuring(_ => isPrefix(l.take(i), l.updated(i, v)))

  /** Updating an element of the left list of a concatenation. */
  @inlineOnce @opaque @ghost
  def lemmaUpdatedConcatLeft[B](l1: List[B], l2: List[B], i: BigInt, v: B): Unit = {
    require(0 <= i && i < l1.size)
    decreases(i)
    if (i > 0) lemmaUpdatedConcatLeft(l1.tail, l2, i - 1, v)
  }.ensuring(_ => (l1 ++ l2).updated(i, v) == l1.updated(i, v) ++ l2)

  /** Updating an element of the right list of a concatenation. */
  @inlineOnce @opaque @ghost
  def lemmaUpdatedConcatRight[B](l1: List[B], l2: List[B], i: BigInt, v: B): Unit = {
    require(0 <= i && i < l2.size)
    decreases(l1)
    l1 match {
      case Cons(_, tl) => lemmaUpdatedConcatRight(tl, l2, i, v)
      case Nil() => ()
    }
  }.ensuring(_ => (l1 ++ l2).updated(l1.size + i, v) == l1 ++ l2.updated(i, v))
}
