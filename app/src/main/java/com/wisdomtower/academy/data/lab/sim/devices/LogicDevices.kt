package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice

/**
 * Digital logic engine devices following section 3 of docs/VIRTUAL_LAB_PLAN.md:
 *   - Logic LOW = 0 V, Logic HIGH = 5 V
 *   - Threshold = 2.5 V
 *   - One-step propagation delay
 *   - Output impedance = 50 ohm
 *   - Edge-triggered sequential devices act on rising edge.
 */

internal const val LOGIC_HIGH = 5.0
internal const val LOGIC_LOW = 0.0
internal const val LOGIC_THRESH = 2.5
internal const val LOGIC_ROUT = 50.0
private const val LOGIC_GOUT = 1.0 / LOGIC_ROUT

internal fun isHigh(sol: DoubleArray, node: Int): Boolean =
    node > 0 && node <= sol.size && sol[node - 1] >= LOGIC_THRESH

internal fun stampLogicOut(mna: MnaSystem, node: Int, high: Boolean) {
    if (node <= 0) return
    val targetV = if (high) LOGIC_HIGH else LOGIC_LOW
    mna.stampConductance(node, 0, LOGIC_GOUT)
    mna.stampCurrent(0, node, targetV * LOGIC_GOUT)
}

/** Toggleable 0/5 V logic input source. */
class LogicInputDevice(
    override val partId: String,
    private val nOut: Int,
    private val high: Boolean
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nOut, high)
    }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (high) "1" else "0"
}

/** Logic probe indicator output (reads 0 or 1). */
class LogicOutputDevice(
    override val partId: String,
    private val nIn: Int
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nIn, 0, 1e-7)
    }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (isHigh(sol, nIn)) "1" else "0"
}

/** Multi-input combinational logic gate with 1-step propagation delay. */
class LogicGateDevice(
    override val partId: String,
    private val inputs: IntArray,
    private val nOut: Int,
    private val fn: (BooleanArray) -> Boolean
) : SimDevice {
    private var outState = false
    private val buf = BooleanArray(inputs.size)

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nOut, outState)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        for (i in inputs.indices) buf[i] = isHigh(sol, inputs[i])
        outState = fn(buf)
    }

    override fun reset() { outState = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (outState) "1" else "0"
}

/** Schmitt trigger inverter / NAND with hysteresis (low <= 1.6 V, high >= 3.4 V). */
class SchmittDevice(
    override val partId: String,
    private val inputs: IntArray,
    private val nOut: Int,
    private val isNand: Boolean
) : SimDevice {
    private var outState = true

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nOut, outState)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (isNand) {
            var allHi = true
            var anyLo = false
            for (n in inputs) {
                val v = if (n > 0 && n <= sol.size) sol[n - 1] else 0.0
                if (v < 3.4) allHi = false
                if (v <= 1.6) anyLo = true
            }
            if (allHi) outState = false
            else if (anyLo) outState = true
        } else {
            val n = inputs[0]
            val v = if (n > 0 && n <= sol.size) sol[n - 1] else 0.0
            if (v >= 3.4) outState = false
            else if (v <= 1.6) outState = true
        }
    }

    override fun reset() { outState = true }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (outState) "1" else "0"
}

/** Rising-edge D Flip-Flop (pins: 0=D, 1=CLK, 2=Q, 3=Qbar). */
class DFlipFlopDevice(
    override val partId: String,
    private val nD: Int,
    private val nClk: Int,
    private val nQ: Int,
    private val nQb: Int
) : SimDevice {
    private var q = false
    private var prevClk = false

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nQ, q)
        stampLogicOut(mna, nQb, !q)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val clk = isHigh(sol, nClk)
        if (clk && !prevClk) q = isHigh(sol, nD)
        prevClk = clk
    }

    override fun reset() { q = false; prevClk = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (q) "Q=1" else "Q=0"
}

/** Rising-edge JK Flip-Flop (pins: 0=J, 1=K, 2=CLK, 3=Q, 4=Qbar). */
class JkFlipFlopDevice(
    override val partId: String,
    private val nJ: Int,
    private val nK: Int,
    private val nClk: Int,
    private val nQ: Int,
    private val nQb: Int
) : SimDevice {
    private var q = false
    private var prevClk = false

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nQ, q)
        stampLogicOut(mna, nQb, !q)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val clk = isHigh(sol, nClk)
        if (clk && !prevClk) {
            val j = isHigh(sol, nJ); val k = isHigh(sol, nK)
            q = when {
                j && k -> !q
                j -> true
                k -> false
                else -> q
            }
        }
        prevClk = clk
    }

    override fun reset() { q = false; prevClk = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = if (q) "Q=1" else "Q=0"
}

/** Rising-edge T Flip-Flop (pins: 0=T, 1=CLK, 2=Q, 3=Qbar). */
class TFlipFlopDevice(
    override val partId: String,
    private val nT: Int,
    private val nClk: Int,
    private val nQ: Int,
    private val nQb: Int
) : SimDevice {
    private var q = false
    private var prevClk = false

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nQ, q)
        stampLogicOut(mna, nQb, !q)
    }

    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val clk = isHigh(sol, nClk)
        if (clk && !prevClk && isHigh(sol, nT)) q = !q
        prevClk = clk
    }

    override fun reset() { q = false; prevClk = false }
}

/** SR Latch (pins: 0=S, 1=R, 2=Q, 3=Qbar). */
class SrLatchDevice(
    override val partId: String,
    private val nS: Int,
    private val nR: Int,
    private val nQ: Int,
    private val nQb: Int
) : SimDevice {
    private var q = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nQ, q)
        stampLogicOut(mna, nQb, !q)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val s = isHigh(sol, nS); val r = isHigh(sol, nR)
        if (s && !r) q = true
        else if (r && !s) q = false
    }
    override fun reset() { q = false }
}

/** 4-bit binary counter (pins: 0=CLK, 1=RST, 2=Q0, 3=Q1, 4=Q2, 5=Q3). */
class Counter4Device(
    override val partId: String,
    private val nClk: Int,
    private val nRst: Int,
    private val qPins: IntArray
) : SimDevice {
    private var count = 0
    private var prevClk = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (b in 0..3) stampLogicOut(mna, qPins[b], ((count shr b) and 1) == 1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (isHigh(sol, nRst)) {
            count = 0
        } else {
            val clk = isHigh(sol, nClk)
            if (clk && !prevClk) count = (count + 1) and 0xF
            prevClk = clk
        }
    }
    override fun reset() { count = 0; prevClk = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = count.toString()
}

/** 4-bit SIPO shift register (0=DATA, 1=CLK, 2..5=Q0..Q3). */
class SipoDevice(
    override val partId: String,
    private val nData: Int,
    private val nClk: Int,
    private val qPins: IntArray
) : SimDevice {
    private var bits = 0
    private var prevClk = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (b in 0..3) stampLogicOut(mna, qPins[b], ((bits shr b) and 1) == 1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val clk = isHigh(sol, nClk)
        if (clk && !prevClk) {
            bits = ((bits shl 1) or (if (isHigh(sol, nData)) 1 else 0)) and 0xF
        }
        prevClk = clk
    }
    override fun reset() { bits = 0; prevClk = false }
}

/** 4-bit PISO shift register (0..3=D0..D3, 4=LOAD, 5=CLK, 6=OUT). */
class PisoDevice(
    override val partId: String,
    private val dPins: IntArray,
    private val nLoad: Int,
    private val nClk: Int,
    private val nOut: Int
) : SimDevice {
    private var bits = 0
    private var prevClk = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nOut, (bits and 1) == 1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (isHigh(sol, nLoad)) {
            var v = 0
            for (b in 0..3) if (isHigh(sol, dPins[b])) v = v or (1 shl b)
            bits = v
        } else {
            val clk = isHigh(sol, nClk)
            if (clk && !prevClk) bits = bits ushr 1
            prevClk = clk
        }
    }
    override fun reset() { bits = 0; prevClk = false }
}

/** 2:1 Multiplexer (0=D0, 1=D1, 2=SEL, 3=Y). */
class Mux2Device(
    override val partId: String,
    private val nD0: Int, private val nD1: Int, private val nSel: Int, private val nY: Int
) : SimDevice {
    private var out = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nY, out)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        out = if (isHigh(sol, nSel)) isHigh(sol, nD1) else isHigh(sol, nD0)
    }
    override fun reset() { out = false }
}

/** 1:2 Demultiplexer (0=IN, 1=SEL, 2=Y0, 3=Y1). */
class Demux2Device(
    override val partId: String,
    private val nIn: Int, private val nSel: Int, private val nY0: Int, private val nY1: Int
) : SimDevice {
    private var y0 = false; private var y1 = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nY0, y0)
        stampLogicOut(mna, nY1, y1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val inp = isHigh(sol, nIn); val sel = isHigh(sol, nSel)
        y0 = inp && !sel; y1 = inp && sel
    }
    override fun reset() { y0 = false; y1 = false }
}

/** 1-bit Full Adder (0=A, 1=B, 2=Cin, 3=Sum, 4=Cout). */
class FullAdderDevice(
    override val partId: String,
    private val nA: Int, private val nB: Int, private val nCin: Int,
    private val nSum: Int, private val nCout: Int
) : SimDevice {
    private var sum = false; private var cout = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nSum, sum)
        stampLogicOut(mna, nCout, cout)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val a = if (isHigh(sol, nA)) 1 else 0
        val b = if (isHigh(sol, nB)) 1 else 0
        val c = if (isHigh(sol, nCin)) 1 else 0
        val total = a + b + c
        sum = (total and 1) == 1
        cout = total >= 2
    }
    override fun reset() { sum = false; cout = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "S=${if (sum) 1 else 0} C=${if (cout) 1 else 0}"
}

/** BCD to 7-segment decoder (0..3 = D0..D3, 4..10 = a..g). */
class BcdTo7SegDevice(
    override val partId: String,
    private val inPins: IntArray,
    private val segPins: IntArray
) : SimDevice {
    private val maskTable = intArrayOf(
        0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F,
        0x77, 0x7C, 0x39, 0x5E, 0x79, 0x71
    )
    private var mask = 0
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (i in 0..6) stampLogicOut(mna, segPins[i], ((mask shr i) and 1) == 1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        var v = 0
        for (i in 0..3) if (isHigh(sol, inPins[i])) v = v or (1 shl i)
        mask = maskTable[v and 0xF]
    }
    override fun reset() { mask = 0 }
}

/** 7-segment display readout (pins 0..6 = segments a..g). */
class SevenSegDisplayDevice(
    override val partId: String,
    private val segPins: IntArray
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (p in segPins) mna.stampConductance(p, 0, 1e-6)
    }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        var bits = 0
        for (i in segPins.indices) if (isHigh(sol, segPins[i])) bits = bits or (1 shl i)
        return when (bits) {
            0x3F -> "0"; 0x06 -> "1"; 0x5B -> "2"; 0x4F -> "3"; 0x66 -> "4"
            0x6D -> "5"; 0x7D -> "6"; 0x07 -> "7"; 0x7F -> "8"; 0x6F -> "9"
            0x77 -> "A"; 0x7C -> "b"; 0x39 -> "C"; 0x5E -> "d"; 0x79 -> "E"; 0x71 -> "F"
            else -> "-"
        }
    }
}

/** Fourteen independently driven alphanumeric display segments. */
class FourteenSegDisplayDevice(
    override val partId: String,
    private val segmentPins: IntArray
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        segmentPins.forEach { mna.stampConductance(it, 0, 1e-6) }
    }

    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val names = arrayOf("A", "B", "C", "D", "E", "F", "G1", "G2", "H", "I", "J", "K", "L", "M")
        return names.indices.filter { isHigh(sol, segmentPins[it]) }.joinToString("") { names[it] }.ifEmpty { "-" }
    }
}

/** 8-LED bar graph display (pins 0..7). */
class LedBarDevice(
    override val partId: String,
    private val pins: IntArray
) : SimDevice {
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (p in pins) mna.stampConductance(p, 0, 1e-5)
    }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String {
        val sb = StringBuilder(pins.size)
        for (p in pins) sb.append(if (isHigh(sol, p)) '\u25AE' else '\u25AF')
        return sb.toString()
    }
}

internal fun buildLogicDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n = { i: Int -> nodeOf(i) }
    return when (part.type) {
        "logic_in" -> LogicInputDevice(part.id, n(0), part.param("state", 0.0) >= 0.5)
        "logic_out" -> LogicOutputDevice(part.id, n(0))
        "gate_not" -> LogicGateDevice(part.id, intArrayOf(n(0)), n(1)) { !it[0] }
        "gate_buf" -> LogicGateDevice(part.id, intArrayOf(n(0)), n(1)) { it[0] }
        "schmitt_not" -> SchmittDevice(part.id, intArrayOf(n(0)), n(1), isNand = false)
        "schmitt_nand" -> SchmittDevice(part.id, intArrayOf(n(0), n(1)), n(2), isNand = true)
        "gate_and2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] && it[1] }
        "gate_or2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] || it[1] }
        "gate_nand2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { !(it[0] && it[1]) }
        "gate_nor2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { !(it[0] || it[1]) }
        "gate_xor2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] != it[1] }
        "gate_xnor2" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] == it[1] }
        "gate_and4" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { it[0] && it[1] && it[2] && it[3] }
        "gate_or4" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { it[0] || it[1] || it[2] || it[3] }
        "gate_nand4" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { !(it[0] && it[1] && it[2] && it[3]) }
        "gate_nor4" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { !(it[0] || it[1] || it[2] || it[3]) }
        "ff_d" -> DFlipFlopDevice(part.id, n(0), n(1), n(2), n(3))
        "ff_jk" -> JkFlipFlopDevice(part.id, n(0), n(1), n(2), n(3), n(4))
        "ff_t" -> TFlipFlopDevice(part.id, n(0), n(1), n(2), n(3))
        "latch_sr" -> SrLatchDevice(part.id, n(0), n(1), n(2), n(3))
        "counter_4" -> Counter4Device(part.id, n(0), n(1), intArrayOf(n(2), n(3), n(4), n(5)))
        "sipo_4" -> SipoDevice(part.id, n(0), n(1), intArrayOf(n(2), n(3), n(4), n(5)))
        "piso_4" -> PisoDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4), n(5), n(6))
        "mux_2" -> Mux2Device(part.id, n(0), n(1), n(2), n(3))
        "demux_2" -> Demux2Device(part.id, n(0), n(1), n(2), n(3))
        "full_adder" -> FullAdderDevice(part.id, n(0), n(1), n(2), n(3), n(4))
        "bcd_7seg" -> BcdTo7SegDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), intArrayOf(n(4), n(5), n(6), n(7), n(8), n(9), n(10)))
        "seven_seg" -> SevenSegDisplayDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3), n(4), n(5), n(6)))
        "fourteen_seg" -> FourteenSegDisplayDevice(part.id, IntArray(14) { n(it) })
        "led_bar" -> LedBarDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3), n(4), n(5), n(6), n(7)))
        else -> null
    }
}
