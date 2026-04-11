package com.idderatask.ui.components

import com.idderatask.domain.MeasurementUnit
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class VolumeFormattingTest {
    private val originalLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun formatVolumeValueUsesTwoDecimalPlaces() {
        Locale.setDefault(Locale.US)

        assertEquals("29.57", formatVolumeValue(29.5735))
    }

    @Test
    fun formatVolumeAmountAppendsUnitLabel() {
        Locale.setDefault(Locale.US)

        assertEquals(
            "64.00 fl oz",
            formatVolumeAmount(64.0, MeasurementUnit.FluidOunces),
        )
    }

    @Test
    fun formatVolumeValueRoundsHalfUpAtSecondDecimal() {
        Locale.setDefault(Locale.US)

        assertEquals("12.35", formatVolumeValue(12.345))
    }
}
