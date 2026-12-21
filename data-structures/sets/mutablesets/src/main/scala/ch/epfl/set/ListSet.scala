package ch.epfl.set

import stainless.annotation.*
import stainless.collection.*
import stainless.lang.*
import stainless.collection.ListOps.noDuplicate

import stainless.lang.StaticChecks.* // Comment out when using the OptimisedEnsuring object below
object ListSet {
  def empty[A]: ListSet[A] = ListSet(Nil[A]())

  case class ListSet[A](l: List[A]) {
    require(noDuplicate(l))

    @pure def size: BigInt = {
      l.size
    }

    @pure def isize: Int = {
      l.size.toInt
    }

    @pure def isEmpty: Boolean = {
      l.isEmpty
    }.ensuring(res => res == (l.size == 0))

    /** Extensional equality: both sets contain the same elements, regardless of the order of the underlying lists
      */
    @pure
    def eq(other: ListSet[A]): Boolean = l.content == other.l.content

    @pure
    def contains(a: A): Boolean = {
      l.contains(a)
    }.ensuring(res => res == l.content.contains(a))

    @pure
    def +(a: A): ListSet[A] = {
      if (contains(a)) this else ListSet(a :: l)
    }.ensuring(res => res.contains(a) && res.l.content == l.content ++ Set(a))

    @pure
    def -(a: A): ListSet[A] = {
      lemmaFilterNotPreservesNoDuplicate(l, a)
      lemmaFilterNotDoesNotContain(l, a)
      lemmaFilterNotContent(l, a)
      ListSet(l.filterNot(_ == a))
    }.ensuring(res => !res.contains(a) && res.l.content == l.content -- Set(a))
  }

  // ------------------------------------ LEMMAS ------------------------------------
  @opaque @ghost @inlineOnce
  def lemmaFilterNotPreservesNoDuplicate[A](l: List[A], a: A): Unit = {
    require(noDuplicate(l))
    l match {
      case Nil() => ()
      case Cons(h, t) =>
        if (h == a) {
          lemmaFilterNotPreservesNoDuplicate(t, a)
        } else {
          lemmaFilterNotPreservesNoDuplicate(t, a)
        }
    }
  }.ensuring(_ => noDuplicate(l.filterNot(_ == a)))

  @opaque @ghost @inlineOnce
  def lemmaFilterNotDoesNotContain[A](l: List[A], a: A): Unit = {
    l match {
      case Nil() => ()
      case Cons(h, t) =>
        if (h == a) {
          lemmaFilterNotDoesNotContain(t, a)
        } else {
          lemmaFilterNotDoesNotContain(t, a)
        }
    }
  }.ensuring(_ => !l.filterNot(_ == a).contains(a))

  @opaque @ghost @inlineOnce
  def lemmaFilterNotContent[A](l: List[A], a: A): Unit = {
    l match {
      case Nil() => ()
      case Cons(h, t) => lemmaFilterNotContent(t, a)
    }
  }.ensuring(_ => l.filterNot(_ == a).content == l.content -- Set(a))
}
