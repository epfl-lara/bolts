package ch.epfl.set

import stainless.annotation.*
import stainless.collection.*
import stainless.lang.*
import stainless.collection.ListOps.noDuplicate

import stainless.lang.StaticChecks.* // Comment out when using the OptimisedEnsuring object below
object ListSet {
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

    @pure
    def contains(a: A): Boolean = {
      l.contains(a)
    }

    @pure
    def +(a: A): ListSet[A] = {
      if (contains(a)) this else ListSet(a :: l)
    }.ensuring(res => res.contains(a))

    @pure
    def -(a: A): ListSet[A] = {
      lemmaFilterNotPreservesNoDuplicate(l, a)
      lemmaFilterNotDoesNotContain(l, a)
      ListSet(l.filterNot(_ == a))
    }.ensuring(res => !res.contains(a))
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
}