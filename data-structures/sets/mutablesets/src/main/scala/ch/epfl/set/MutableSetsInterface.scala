/** Author: Samuel Chassot
  */
package ch.epfl.set

import stainless.annotation.*
import stainless.collection.*
import stainless.lang.*

import stainless.lang.StaticChecks.* // Comment out when using the OptimisedEnsuring object below

import ch.epfl.set.ListSet.ListSet

object MutableSetInterface{
  @mutable @noeq
  trait MutableSet[V] {
    /**
     * Invariant for the datastructure
     */
    @pure 
    @ghost
    def valid: Boolean

    /**
     * @return an instance of the executable specification of the Set
     * This is an instance of ListSet. As the order of the elements is not specified,
     * the postconditions below use ListSet.eq (same elements) rather than ==
     */
    @ghost
    @pure
    def abstractSet: ListSet[V] = {
      require(valid)
      AbstractMethodBody[ListSet[V]]()
    }

    @pure
    def size: Int

    @pure
    def isEmpty: Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }

    @pure
    def contains(v: V): Boolean = {
    require(valid)
    AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (res == abstractSet.contains(v)))

    def update(v: V): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractSet.contains(v) && abstractSet.eq(old(this).abstractSet + v) else abstractSet.eq(old(this).abstractSet)))
    
    def remove(v: V): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractSet.eq(old(this).abstractSet - v) else abstractSet.eq(old(this).abstractSet)))
  }
}
