package com.idderatask.data

import com.idderatask.domain.MeasurementUnit
import com.russhwolf.settings.Settings

class UserPreferenceStore(
    private val settings: Settings = Settings(),
) {
    fun readUnit(defaultValue: MeasurementUnit): MeasurementUnit {
        val storedValue = settings.getStringOrNull(UNIT_KEY) ?: return defaultValue
        return MeasurementUnit.entries.firstOrNull { it.name == storedValue } ?: defaultValue
    }

    fun writeUnit(unit: MeasurementUnit) {
        settings.putString(UNIT_KEY, unit.name)
    }

    fun readLargerText(defaultValue: Boolean): Boolean {
        return settings.getBoolean(LARGER_TEXT_KEY, defaultValue)
    }

    fun writeLargerText(enabled: Boolean) {
        settings.putBoolean(LARGER_TEXT_KEY, enabled)
    }

    fun clear() {
        settings.remove(UNIT_KEY)
        settings.remove(LARGER_TEXT_KEY)
    }

    private companion object {
        const val UNIT_KEY = "settings.unit"
        const val LARGER_TEXT_KEY = "settings.larger_text"
    }
}
