package com.wisdomtower.academy.data.lab.manual

/**
 * Pure Kotlin offline manual models for the Virtual Lab.
 * No `android.*` imports so coverage and numbers are testable directly on JVM.
 */
data class ManualGraphPoint(val x: Float, val y: Float)

data class ManualCurve(
    val xLabel: String,
    val yLabel: String,
    val points: List<ManualGraphPoint>
)

data class ManualEntry(
    val partType: String,
    val title: String,
    val family: String,
    val definition: String,
    val pinsSummary: String,
    val principle: String,
    val behavior: String,
    val formulas: List<String>,
    val workedExample: String,
    val mistakes: List<String>,
    val tryExampleId: String? = null,
    val curve: ManualCurve? = null
)

data class ManualCallout(
    val number: Int,
    val xFrac: Float,
    val yFrac: Float,
    val title: String,
    val detail: String
)

enum class InstrumentKind {
    OSCILLOSCOPE,
    FUNCTION_GENERATOR,
    MULTIMETER,
    VOLTMETER,
    AMMETER,
    OHMMETER,
    FREQUENCY_METER,
    WIRING_GROUND,
    SINE_READING
}

data class InstrumentManual(
    val id: String,
    val kind: InstrumentKind,
    val title: String,
    val summary: String,
    val setup: String,
    val steps: List<String>,
    val callouts: List<ManualCallout>,
    val formulas: List<String>,
    val workedExample: String,
    val mistakes: List<String>,
    val tryExampleId: String? = null
)
