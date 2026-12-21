/** Author: Samuel Chassot
  */
package com.mutablemaps.map

import scala.reflect.ClassTag
import stainless.annotation._
import stainless.collection._
import stainless.equations._
import stainless.lang.{ghost => ghostExpr, *}
import stainless.proof.check
import scala.annotation.tailrec
import stainless.lang.Cell

// BEGIN uncomment for verification ------------------------------------------
import stainless.lang.StaticChecks._
import stainless.lang.{ghost => ghostExpr, _}
import stainless.proof.check
// END uncomment for verification --------------------------------------------
// BEGIN imports for benchmarking -------------------------------------------
// import stainless.lang.{ghost => _, decreases => _, unfold => _, _}
// import com.stainless.OptimisedChecks.*
// import Predef.{assert => _, Ensuring => _, require => _, ???}

// @tailrec
// def dummyMMapInterface(x: BigInt): BigInt = {
//   if (x == BigInt(0)) then x
//   else dummyMMapInterface(x - BigInt(1))
// }.ensuring( res => res == BigInt(0))
// END imports for benchmarking ---------------------------------------------

object MutableMapInterface{
  @mutable
  @noeq
  trait MutLongMap[V: ClassTag] {
    /**
     * Invariant for the datastructure
     */
    @pure 
    @ghost
    def valid: Boolean
    
    @pure
    def defaultEntry: Long => V

    /**
     * @return an instance of the executable specification of the map
     */
    @ghost
    @pure
    def abstractMap: ListLongMap[V] = {
      require(valid)
      AbstractMethodBody[ListLongMap[V]]()
    }

    @pure
    def size: Int
    @pure
    def isEmpty: Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }

    @pure
    def contains(key: Long): Boolean = {
    require(valid)
    AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (res == abstractMap.contains(key)))

    @pure
    def apply(key: Long): V = {
      require(valid)
      AbstractMethodBody[V]()
    }.ensuring(res => valid && (if (contains(key)) then abstractMap.get(key).isDefined && res == abstractMap.get(key).get else res == defaultEntry(key)))

    def update(key: Long, v: V): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractMap.contains(key) && (abstractMap == old(this).abstractMap + (key, v)) else abstractMap == old(this).abstractMap))
    
    def remove(key: Long): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractMap == old(this).abstractMap - key else abstractMap == old(this).abstractMap))

    /**
     * @return the keys of the map, each exactly once, in no particular order
     */
    @pure
    def getKeys(): List[Long] = {
      require(valid)
      AbstractMethodBody[List[Long]]()
    }.ensuring(res => valid && ListSpecs.noDuplicate(res) && res.content == abstractMap.keys().content)
  }

  @mutable
  @noeq
  trait MutableMap[K, V] {
    import com.mutablemaps.map.ListMap
    /**
     * Invariant for the datastructure
     */
    @pure 
    @ghost
    def valid: Boolean
    
    @pure
    def defaultEntry: K => V

    /**
     * @return an instance of the executable specification of the map
     */
    @ghost
    @pure
    def abstractMap: ListMap[K, V] = {
      require(valid)
      AbstractMethodBody[ListMap[K, V]]()
    }

    @pure
    def size: Int

    @pure
    def isEmpty: Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }

    @pure
    def contains(key: K): Boolean = {
    require(valid)
    AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (res == abstractMap.contains(key)))

    @pure
    def apply(key: K): V = {
      require(valid)
      AbstractMethodBody[V]()
    }.ensuring(res => valid && (if (contains(key)) then abstractMap.get(key).isDefined && res == abstractMap.get(key).get else res == defaultEntry(key)))

    def update(key: K, v: V): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractMap.contains(key) && (abstractMap.eq(old(this).abstractMap + (key, v))) else abstractMap.eq(old(this).abstractMap)))
    
    def remove(key: K): Boolean = {
      require(valid)
      AbstractMethodBody[Boolean]()
    }.ensuring(res => valid && (if (res) then abstractMap.eq(old(this).abstractMap - key) else abstractMap.eq(old(this).abstractMap)))

    /**
     * @return the keys of the map, each exactly once, in no particular order
     */
    @pure
    def getKeys(): List[K] = {
      require(valid)
      AbstractMethodBody[List[K]]()
    }.ensuring(res => valid && ListSpecs.noDuplicate(res) && res.content == abstractMap.keys().content)
  }
}
