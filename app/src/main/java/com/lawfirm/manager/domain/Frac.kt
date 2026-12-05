package com.lawfirm.manager.domain

import kotlin.math.abs

/** Exact fraction arithmetic (needed for inheritance shares). */
class Frac private constructor(val n: Long, val d: Long) : Comparable<Frac> {
    companion object {
        val ZERO = Frac(0, 1)
        val ONE = Frac(1, 1)
        private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
        fun of(n: Long, d: Long = 1): Frac {
            require(d != 0L)
            var g = gcd(abs(n), abs(d))
            if (g == 0L) g = 1
            val s = if (d < 0) -1 else 1
            return Frac(s * n / g, s * d / g)
        }
    }

    val isZero get() = n == 0L
    operator fun plus(o: Frac) = of(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Frac) = of(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Frac) = of(n * o.n, d * o.d)
    operator fun div(o: Frac) = of(n * o.d, d * o.n)
    operator fun times(k: Int) = of(n * k, d)
    operator fun div(k: Int) = of(n, d * k)
    override fun compareTo(other: Frac) = (n * other.d).compareTo(other.n * d)
    override fun equals(other: Any?) = other is Frac && n == other.n && d == other.d
    override fun hashCode() = 31 * n.hashCode() + d.hashCode()
    fun toDouble() = n.toDouble() / d
    override fun toString() = if (d == 1L) "$n" else "$n/$d"
}
