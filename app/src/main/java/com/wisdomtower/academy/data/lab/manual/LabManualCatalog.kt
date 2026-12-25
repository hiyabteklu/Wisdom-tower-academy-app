package com.wisdomtower.academy.data.lab.manual

/**
 * Aggregated pure-Kotlin catalog of all offline component & instrument manuals.
 * Covers every single part type in `PartCatalog` plus all instruments.
 */
object LabManualCatalog {
    val allComponents: List<ManualEntry> =
        ManualBasicAndSources.entries +
            ManualPassivesAndSwitches.entries +
            ManualActiveAndAnalog.entries +
            ManualDigitalAndIcs.entries

    private val componentByType: Map<String, ManualEntry> =
        allComponents.associateBy { it.partType }

    val allInstruments: List<InstrumentManual> = ManualInstruments.all

    private val instrumentById: Map<String, InstrumentManual> =
        allInstruments.associateBy { it.id }

    fun component(type: String): ManualEntry? = componentByType[type]

    fun instrument(id: String): InstrumentManual? = instrumentById[id]

    fun searchComponents(query: String): List<ManualEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allComponents
        return allComponents.filter {
            it.title.lowercase().contains(q) ||
                it.family.lowercase().contains(q) ||
                it.partType.lowercase().contains(q) ||
                it.definition.lowercase().contains(q)
        }
    }
}
