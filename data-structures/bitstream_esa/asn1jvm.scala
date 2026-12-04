package asn1scala

import stainless.lang.{None => None, Option => Option, ghost => ghostExpr, _}
import stainless.annotation._
import stainless.collection.LArray
import stainless.math.{wrapping => wrappingExpr, *}
import StaticChecks.*
import scala.annotation.targetName
import scala.language.implicitConversions

// type used in ErrorCases
type ErrorCode = Int

// all bits of the integer
val MASK_BYTE       = 0xFF
val MASK_BYTE_L     = 0xFFL
val MASK_SHORT_L    = 0xFF_FFL
val MASK_INT_L      = 0xFF_FF_FF_FFL

// MSBs (neg bits of the integer)
val MASK_MSB_BYTE   = 0x80L
val MASK_MSB_SHORT  = 0x80_00L
val MASK_MSB_INT    = 0x80_00_00_00L

// pos bits of the integer
val MASK_POS_BYTE   = 0x7FL
val MASK_POS_SHORT  = 0x7F_FFL
val MASK_POS_INT    = 0x7F_FF_FF_FFL

// Unsigned datatypes that have no native JVM support
opaque type UByte = Byte
object UByte {
    @inline def fromRaw(u: Byte): UByte = u
    @inline @pure def fromArrayRaws(arr: LArray[Byte]): LArray[UByte] = arr
}
extension (l: UByte) {
    @inline def toRaw: Byte = l
    @inline def toULong: ULong = l
    @inline def <=(r: UByte): Boolean = wrappingExpr { l + Byte.MinValue <= r + Byte.MinValue }

    def unsignedToLong: Long = l.toLong & MASK_BYTE_L
    def unsignedToInt: Int = l.toInt & MASK_BYTE

    @targetName("unsigned right shift on Bytes")
    def >>>>(i: Int): UByte = {
        require(i >= 0 && i <= NO_OF_BITS_IN_BYTE)
        ((l.toInt & MASK_BYTE) >>> i).cutToByte
    }

    @targetName("left shift on Bytes")
    def <<<<(i: Int): UByte = {
        require(i >= 0 && i <= NO_OF_BITS_IN_BYTE)
        ((l.toInt << i) & MASK_BYTE).cutToByte
    }

    @targetName("binary OR on Bytes")
    def |||(ubR: Byte): UByte = {
        (l.toInt | ubR.toInt).cutToByte
    }
}
extension (arr: LArray[UByte]) {
    @inline def toArrayRaws: LArray[Byte] = arr
}

opaque type UShort = Short

object UShort {
    @inline def fromRaw(u: Short): UShort = u
}
extension (l: UShort) {
    @inline def toRaw: Short = l
    @inline def <=(r: UShort): Boolean = wrappingExpr { l + Short.MinValue <= r + Short.MinValue }
    @inline def unsignedToLong: Long = l & MASK_SHORT_L
}

opaque type UInt = Int
object UInt {
    @inline def fromRaw(u: Int): UInt = u
}
extension (l: UInt) {
    @inline def toRaw: Int = l
    @inline def <=(r: UInt): Boolean = wrappingExpr { l + Int.MinValue <= r + Int.MinValue }
    @inline def <(r: UInt): Boolean = wrappingExpr { l + Int.MinValue < r + Int.MinValue }
    @inline def >(r: UInt): Boolean = wrappingExpr { l + Int.MinValue > r + Int.MinValue }
    @inline def >=(r: UInt): Boolean = wrappingExpr { l + Int.MinValue >= r + Int.MinValue }
    @inline def unsignedToLong: Long = l & MASK_INT_L
    @inline def toULong: ULong = l
}

opaque type ULong = Long
object ULong {
    @inline def fromRaw(u: Long): ULong = u
}
extension (l: ULong) {
    @inline def toRaw: Long = l
    @inline def toUByte: UByte = wrappingExpr { l.toByte }
    @inline def toUShort: UShort = wrappingExpr { l.toShort }
    @inline def toUInt: UInt = wrappingExpr { l.toInt }
    @inline def <=(r: ULong): Boolean = wrappingExpr { l + Long.MinValue <= r + Long.MinValue }
    @inline def <(r: ULong): Boolean = wrappingExpr { l + Long.MinValue < r + Long.MinValue }
    @inline def >(r: ULong): Boolean = wrappingExpr { l + Long.MinValue > r + Long.MinValue }
    @inline def >=(r: ULong): Boolean = wrappingExpr { l + Long.MinValue >= r + Long.MinValue }
    @inline def +(r: ULong): ULong = wrappingExpr { l + r }
    @inline def -(r: ULong): ULong = wrappingExpr { l - r }
}

extension (b: Byte) {
    @inline def toRawUByte: UByte = UByte.fromRaw(b)
}
extension (i: Int) {
    @inline def toRawUInt: UInt = i

    @inline def toRawUByte: UByte = wrappingExpr { i.toByte.toRawUByte }

    def toUnsignedByte: UByte = {
        if((i & MASK_BYTE) == MASK_MSB_BYTE)
            (-MASK_MSB_BYTE).toByte
        else if ((i & MASK_MSB_BYTE) == MASK_MSB_BYTE)
            ((i & MASK_POS_BYTE) - MASK_MSB_BYTE).toByte
        else
            (i & MASK_BYTE).toByte
    }
}

extension (l: Long) {
    @inline def toRawULong: ULong = l

    def cutToInt: UInt = {
        if(l == MASK_MSB_INT)
            (-MASK_MSB_INT).toInt
        else if ((l & MASK_MSB_INT) == MASK_MSB_INT)
            ((l & MASK_POS_INT) - MASK_MSB_INT).toInt
        else
            (l & MASK_INT_L).toInt
    }

    def cutToShort: UShort = {
        if (l == MASK_MSB_SHORT)
            (-MASK_MSB_SHORT).toShort
        else if ((l & MASK_MSB_SHORT) == MASK_MSB_SHORT)
            ((l & MASK_POS_SHORT) - MASK_MSB_SHORT).toShort
        else
            (l & MASK_SHORT_L).toShort
    }

    def cutToByte: UByte = {
        if ((l & MASK_BYTE) == MASK_MSB_BYTE)
            (-MASK_MSB_BYTE).toByte
        else if ((l & MASK_MSB_BYTE) == MASK_MSB_BYTE)
            ((l & MASK_POS_BYTE) - MASK_MSB_BYTE).toByte
        else
            (l & MASK_BYTE_L).toByte
    }

    @extern
    def toByteArray: Array[Byte] = {
        scala.math.BigInt(l).toByteArray
    }
}

@extern
type RealNoRTL = Float
type BooleanNoRTL = Boolean
type ASCIIChar = UByte
type NullType = Byte

// TODO
type LongNoRTL = Long
type ULongNoRTL = ULong

// Floating Point Types
@extern
type asn1Real = Double

val NO_OF_BITS_IN_BYTE = 8
val NO_OF_BITS_IN_SHORT = 16
val NO_OF_BITS_IN_INT = 32
val NO_OF_BITS_IN_LONG = 64
val NO_OF_BYTES_IN_JVM_SHORT = 2
val NO_OF_BYTES_IN_JVM_INT = 4
val NO_OF_BYTES_IN_JVM_LONG = 8
val NO_OF_BYTES_IN_JVM_FLOAT = 4
val NO_OF_BYTES_IN_JVM_DOUBLE = 8
val OBJECT_IDENTIFIER_MAX_LENGTH = 20

val NOT_INITIALIZED_ERR_CODE = 1337
val ERR_INVALID_ENUM_VALUE = 2805

// Floating Point Mask & Variables
val ExpoBitMask = 0x7FF0_0000_0000_0000L
val MantissaBitMask = 0x000F_FFFF_FFFF_FFFFL
val MantissaExtraBit = 0x0010_0000_0000_0000L // hidden bit
val SignBitMask = 0x8000_0000_0000_0000L
val InverseSignBitMask = 0x7FFF_FFFF_FFFF_FFFFL

val DoublePosInfBitString = ExpoBitMask
val DoubleNegInfBitString = 0xFFF0_0000_0000_0000L
val DoublePosZeroBitString = 0x0000_0000_0000_0000L
val DoubleNegZeroBitString = SignBitMask
val DoubleNotANumber = 0x7FF8_0000_0000_0000L // definied in java.lang.Double.NaN
val DoubleMaxLengthOfSentBytes = 10 // mantissa max 7, exp max 2, header 1

val NoOfSignBit = 1 // double & float
val DoubleNoOfExponentBits = 11L
val DoubleNoOfMantissaBits = 52L
val DoubleBias = (1L << 10) - 1 // 1023


@inline def ber_aux: Array[Long] = Array(
    0xFFL,
    0xFF00L,
    0xFF0000L,
    0xFF000000L,
    0xFF00000000L,
    0xFF0000000000L,
    0xFF000000000000L,
    0xFF00000000000000L
)

// TODO: check types and if neccesary as we don't have unsigned types
def int2uint(v: Long): ULong = {
    var ret: Long = 0L
    if v < 0 then
        ret = wrappingExpr(-v - 1)
        ret = wrappingExpr(~ret)
    else
        ret = v

    ULong.fromRaw(ret)
}

@inline
def onesLSBLong(nBits: Int): Long = {
    require(0 <= nBits && nBits <= 64)
    if nBits == 0 then 0L else if nBits == 64 then -1L else -1L >>> (64 - nBits)
}

def bitLSBLong(bit: Boolean, nBits: Int): Long = {
    require(0 <= nBits && nBits <= 64)
    if bit then onesLSBLong(nBits) else 0L
}

def onesMSBLong(nBits: Int): Long = {
    require(0 <= nBits && nBits <= 64)
    // Note: on the JVM, -1L << 64 == -1L, not 0L as sane persons would expect
    if (nBits == 0) 0L else -1L << (64 - nBits)
}

