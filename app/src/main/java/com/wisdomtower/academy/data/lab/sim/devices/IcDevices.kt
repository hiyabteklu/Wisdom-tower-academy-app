package com.wisdomtower.academy.data.lab.sim.devices

import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.sim.MnaSystem
import com.wisdomtower.academy.data.lab.sim.SimDevice
import kotlin.math.roundToInt

/**
 * Mixed-signal ICs, linear voltage regulators, precision reference, analog multiplier,
 * monostable multivibrator, and behavioral blocks for core 7400/4000 ICs.
 */

/** 4-bit ADC (0=VIN, 1=VREF, 2..5 = D0..D3). */
class Adc4Device(
    override val partId: String,
    private val nVin: Int,
    private val nVref: Int,
    private val outPins: IntArray
) : SimDevice {
    private var code = 0
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        mna.stampConductance(nVin, 0, 1e-7)
        for (i in 0..3) stampLogicOut(mna, outPins[i], ((code shr i) and 1) == 1)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val vin = if (nVin > 0 && nVin <= sol.size) sol[nVin - 1] else 0.0
        val vref = (if (nVref > 0 && nVref <= sol.size) sol[nVref - 1] else 5.0).coerceAtLeast(0.5)
        code = ((vin / vref) * 15.0).roundToInt().coerceIn(0, 15)
    }
    override fun reset() { code = 0 }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "$code"
}

/** 4-bit DAC (0..3 = D0..D3, 4=VREF, 5=VOUT). */
class Dac4Device(
    override val partId: String,
    private val inPins: IntArray,
    private val nVref: Int,
    private val nOut: Int
) : SimDevice {
    private var outV = 0.0
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val rOut = 50.0
        mna.stampConductance(nOut, 0, 1.0 / rOut)
        mna.stampCurrent(0, nOut, outV / rOut)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        var code = 0
        for (i in 0..3) if (isHigh(sol, inPins[i])) code = code or (1 shl i)
        val vref = (if (nVref > 0 && nVref <= sol.size) sol[nVref - 1] else 5.0).coerceAtLeast(0.5)
        outV = (code / 15.0) * vref
    }
    override fun reset() { outV = 0.0 }
}

/** Linear voltage regulator (78xx, AMS1117): pins 0=IN, 1=GND, 2=OUT. */
class LinearRegulatorDevice(
    override val partId: String,
    private val nIn: Int,
    private val nGnd: Int,
    private val nOut: Int,
    private val vTarget: Double,
    private val dropout: Double
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vIn = mna.nodeV(guess, nIn)
        val vG = mna.nodeV(guess, nGnd)
        val vOut = if (vIn - vG > vTarget + dropout) vG + vTarget else (vIn - dropout).coerceAtLeast(vG)
        val rOut = 0.2
        mna.stampConductance(nOut, nGnd, 1.0 / rOut)
        mna.stampCurrent(nGnd, nOut, (vOut - vG) / rOut)
        mna.stampConductance(nIn, nGnd, 1e-4)
    }
}

/** TL431 shunt voltage reference (pins 0=K, 1=A, 2=REF). Clamps V(K-A) when Vref >= 2.5 V. */
class Tl431Device(
    override val partId: String,
    private val nK: Int,
    private val nA: Int,
    private val nRef: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val vRef = mna.nodeV(guess, nRef) - mna.nodeV(guess, nA)
        val g = if (vRef >= 2.495) 2.0 else 1e-6
        mna.stampConductance(nK, nA, g)
    }
}

/** AD633 analog multiplier: W = ((X1 - X2) * (Y1 - Y2)) / 10 + Z. Pins: 0=X1, 1=X2, 2=Y1, 3=Y2, 4=Z, 5=W. */
class Ad633Device(
    override val partId: String,
    private val nX1: Int, private val nX2: Int,
    private val nY1: Int, private val nY2: Int,
    private val nZ: Int, private val nW: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val x = mna.nodeV(guess, nX1) - mna.nodeV(guess, nX2)
        val y = mna.nodeV(guess, nY1) - mna.nodeV(guess, nY2)
        val z = mna.nodeV(guess, nZ)
        val wOut = (x * y) / 10.0 + z
        val rOut = 10.0
        mna.stampConductance(nW, 0, 1.0 / rOut)
        mna.stampCurrent(0, nW, wOut / rOut)
    }
}

/** Monostable multivibrator one-shot (0=TRIG, 1=Q, 2=Qbar). */
class MonostableDevice(
    override val partId: String,
    private val nTrig: Int,
    private val nQ: Int,
    private val nQb: Int,
    private val pulseSec: Double
) : SimDevice {
    private var remaining = 0.0
    private var prevTrig = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val active = remaining > 0.0
        stampLogicOut(mna, nQ, active)
        stampLogicOut(mna, nQb, !active)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        val trig = isHigh(sol, nTrig)
        if (trig && !prevTrig && remaining <= 0.0) remaining = pulseSec
        if (remaining > 0.0) remaining = (remaining - dt).coerceAtLeast(0.0)
        prevTrig = trig
    }
    override fun reset() { remaining = 0.0; prevTrig = false }
}

/** 4017 Decade Counter (0=CLK, 1=RST, 2..11 = Q0..Q9). */
class DecadeCounter4017Device(
    override val partId: String,
    private val nClk: Int,
    private val nRst: Int,
    private val qPins: IntArray
) : SimDevice {
    private var idx = 0
    private var prevClk = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        for (i in qPins.indices) stampLogicOut(mna, qPins[i], i == idx)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        if (isHigh(sol, nRst)) idx = 0
        else {
            val clk = isHigh(sol, nClk)
            if (clk && !prevClk) idx = (idx + 1) % 10
            prevClk = clk
        }
    }
    override fun reset() { idx = 0; prevClk = false }
    override fun readout(sol: DoubleArray, time: Double, dt: Double): String = "Q$idx"
}

/** 7485 4-bit Magnitude Comparator (0..3=A0..A3, 4..7=B0..B3, 8=GT, 9=EQ, 10=LT). */
class Comparator7485Device(
    override val partId: String,
    private val aPins: IntArray,
    private val bPins: IntArray,
    private val nGt: Int,
    private val nEq: Int,
    private val nLt: Int
) : SimDevice {
    private var gt = false; private var eq = true; private var lt = false
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        stampLogicOut(mna, nGt, gt)
        stampLogicOut(mna, nEq, eq)
        stampLogicOut(mna, nLt, lt)
    }
    override fun commit(sol: DoubleArray, time: Double, dt: Double) {
        var a = 0; var b = 0
        for (i in 0..3) {
            if (isHigh(sol, aPins[i])) a = a or (1 shl i)
            if (isHigh(sol, bPins[i])) b = b or (1 shl i)
        }
        gt = a > b; eq = a == b; lt = a < b
    }
    override fun reset() { gt = false; eq = true; lt = false }
}

/** 4016 Quad Bilateral Analog Switch unit (single switch: 0=A, 1=B, 2=CTRL). */
class AnalogSwitch4016Device(
    override val partId: String,
    private val nA: Int,
    private val nB: Int,
    private val nCtrl: Int
) : SimDevice {
    override val isNonlinear: Boolean get() = true
    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        val on = mna.nodeV(guess, nCtrl) >= LOGIC_THRESH
        mna.stampConductance(nA, nB, 1.0 / (if (on) 150.0 else 1e9))
    }
}

/** CMOS analog multiplexer family: 4051 (8:1), 4052 (dual 4:1), 4053 (triple SPDT). */
class AnalogMuxDevice(
    override val partId: String,
    private val groups: List<Pair<Int, IntArray>>,
    private val selectPins: IntArray,
    private val enablePin: Int,
    private val selectPerGroup: Boolean = false
) : SimDevice {
    override val isNonlinear: Boolean get() = true

    override fun stamp(mna: MnaSystem, time: Double, dt: Double, guess: DoubleArray) {
        if (mna.nodeV(guess, enablePin) >= LOGIC_THRESH) return // active-high inhibit
        var selected = 0
        selectPins.forEachIndexed { bit, node ->
            if (mna.nodeV(guess, node) >= LOGIC_THRESH) selected = selected or (1 shl bit)
        }
        groups.forEachIndexed { g, (common, channels) ->
            val index = if (selectPerGroup) (selected shr g) and 1 else selected
            val channel = channels.getOrNull(index) ?: return@forEachIndexed
            mna.stampConductance(common, channel, 1.0 / 150.0)
        }
    }
}

internal fun buildIcDevice(part: LabPart, nodeOf: (Int) -> Int): SimDevice? {
    val n = { i: Int -> nodeOf(i) }
    return when (part.type) {
        "adc_4" -> Adc4Device(part.id, n(0), n(1), intArrayOf(n(2), n(3), n(4), n(5)))
        "dac_4" -> Dac4Device(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4), n(5))
        "reg_7805" -> LinearRegulatorDevice(part.id, n(0), n(1), n(2), 5.0, 2.0)
        "reg_7812" -> LinearRegulatorDevice(part.id, n(0), n(1), n(2), 12.0, 2.0)
        "reg_78xx" -> LinearRegulatorDevice(part.id, n(0), n(1), n(2), part.param("v", 5.0), 2.0)
        "reg_ams1117" -> LinearRegulatorDevice(part.id, n(0), n(1), n(2), part.param("v", 3.3), 1.1)
        "tl431" -> Tl431Device(part.id, n(0), n(1), n(2))
        "ad633" -> Ad633Device(part.id, n(0), n(1), n(2), n(3), n(4), n(5))
        "monostable" -> MonostableDevice(part.id, n(0), n(1), n(2), part.param("pw", 0.001))
        "ic_4017" -> DecadeCounter4017Device(part.id, n(0), n(1), IntArray(10) { n(2 + it) })
        "ic_7485" -> Comparator7485Device(part.id, IntArray(4) { n(it) }, IntArray(4) { n(4 + it) }, n(8), n(9), n(10))
        "ic_4016" -> AnalogSwitch4016Device(part.id, n(0), n(1), n(2))
        "ic_4051" -> AnalogMuxDevice(part.id, listOf(n(8) to IntArray(8) { n(it) }), intArrayOf(n(9), n(10), n(11)), n(12))
        "ic_4052" -> AnalogMuxDevice(
            part.id,
            listOf(n(0) to IntArray(4) { n(1 + it) }, n(5) to IntArray(4) { n(6 + it) }),
            intArrayOf(n(10), n(11)), n(12)
        )
        "ic_4053" -> AnalogMuxDevice(
            part.id,
            listOf(n(0) to intArrayOf(n(1), n(2)), n(3) to intArrayOf(n(4), n(5)), n(6) to intArrayOf(n(7), n(8))),
            intArrayOf(n(9), n(10), n(11)), n(12), selectPerGroup = true
        )
        "ic_7493" -> Counter4Device(part.id, n(0), n(1), intArrayOf(n(2), n(3), n(4), n(5)))
        "ic_4511" -> BcdTo7SegDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), IntArray(7) { n(4 + it) })
        // Core 7400 / 4000 logic family shorthand gates (behavioral single-unit building blocks)
        "ic_7402", "ic_4001" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { !(it[0] || it[1]) }
        "ic_7404" -> LogicGateDevice(part.id, intArrayOf(n(0)), n(1)) { !it[0] }
        "ic_7408", "ic_4081" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] && it[1] }
        "ic_7410" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2)), n(3)) { !(it[0] && it[1] && it[2]) }
        "ic_7411" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2)), n(3)) { it[0] && it[1] && it[2] }
        "ic_7414" -> SchmittDevice(part.id, intArrayOf(n(0)), n(1), isNand = false)
        "ic_7420", "ic_4012" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { !(it[0] && it[1] && it[2] && it[3]) }
        "ic_7421" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { it[0] && it[1] && it[2] && it[3] }
        "ic_7424", "ic_4093" -> SchmittDevice(part.id, intArrayOf(n(0), n(1)), n(2), isNand = true)
        "ic_7427", "ic_4025" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2)), n(3)) { !(it[0] || it[1] || it[2]) }
        "ic_7432", "ic_4071" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] || it[1] }
        "ic_7486", "ic_4030" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] != it[1] }
        "ic_4002" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { !(it[0] || it[1] || it[2] || it[3]) }
        "ic_4011", "ic_7401", "ic_7440" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { !(it[0] && it[1]) }
        "ic_4013" -> DFlipFlopDevice(part.id, n(0), n(1), n(2), n(3))
        "ic_4043" -> SrLatchDevice(part.id, n(0), n(1), n(2), n(3))
        "ic_4072" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1), n(2), n(3)), n(4)) { it[0] || it[1] || it[2] || it[3] }
        "ic_7409" -> LogicGateDevice(part.id, intArrayOf(n(0), n(1)), n(2)) { it[0] && it[1] }
        else -> null
    }
}
