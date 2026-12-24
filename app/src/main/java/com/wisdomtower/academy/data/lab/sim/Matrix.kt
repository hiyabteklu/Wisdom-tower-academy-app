package com.wisdomtower.academy.data.lab.sim

import kotlin.math.abs

/**
 * Dense LU solver with partial pivoting and reusable buffers.
 * Designed for zero heap allocations inside the per-step simulation loop once sized.
 */
class LinearSolver(initialSize: Int = 16) {
    private var cap = initialSize.coerceAtLeast(1)
    private var lu = DoubleArray(cap * cap)
    private var pivot = IntArray(cap)
    private var work = DoubleArray(cap)

    fun ensureSize(n: Int) {
        if (n <= cap) return
        var newCap = cap
        while (newCap < n) newCap *= 2
        cap = newCap
        lu = DoubleArray(cap * cap)
        pivot = IntArray(cap)
        work = DoubleArray(cap)
    }

    /**
     * Solves A * x = b for dimension [n].
     * [a] is row-major of stride [n] (length >= n * n). [b] has length >= n. [x] receives solution.
     * Returns true on success, false if matrix is singular or produces non-finite values.
     */
    fun solve(n: Int, a: DoubleArray, b: DoubleArray, x: DoubleArray): Boolean {
        if (n == 0) return true
        ensureSize(n)
        for (i in 0 until n) {
            pivot[i] = i
            val srcOff = i * n
            val dstOff = i * n
            System.arraycopy(a, srcOff, lu, dstOff, n)
        }

        val eps = 1e-18
        for (k in 0 until n) {
            // Find pivot row in column k
            var maxRow = k
            var maxVal = abs(lu[k * n + k])
            for (i in k + 1 until n) {
                val v = abs(lu[i * n + k])
                if (v > maxVal) {
                    maxVal = v
                    maxRow = i
                }
            }
            if (!maxVal.isFinite() || maxVal < eps) {
                return false
            }
            if (maxRow != k) {
                val tmpP = pivot[k]
                pivot[k] = pivot[maxRow]
                pivot[maxRow] = tmpP
                val rowK = k * n
                val rowM = maxRow * n
                for (j in 0 until n) {
                    val tmp = lu[rowK + j]
                    lu[rowK + j] = lu[rowM + j]
                    lu[rowM + j] = tmp
                }
            }

            val diag = lu[k * n + k]
            val invDiag = 1.0 / diag
            for (i in k + 1 until n) {
                val factor = lu[i * n + k] * invDiag
                lu[i * n + k] = factor
                val rowI = i * n
                val rowK = k * n
                for (j in k + 1 until n) {
                    lu[rowI + j] -= factor * lu[rowK + j]
                }
            }
        }

        // Forward substitution (L * y = P * b)
        for (i in 0 until n) {
            var sum = b[pivot[i]]
            val rowI = i * n
            for (j in 0 until i) {
                sum -= lu[rowI + j] * work[j]
            }
            work[i] = sum
        }

        // Back substitution (U * x = y)
        for (i in n - 1 downTo 0) {
            var sum = work[i]
            val rowI = i * n
            for (j in i + 1 until n) {
                sum -= lu[rowI + j] * x[j]
            }
            val diag = lu[rowI + i]
            if (abs(diag) < eps) return false
            val valOut = sum / diag
            if (!valOut.isFinite()) return false
            x[i] = valOut
        }
        return true
    }
}
