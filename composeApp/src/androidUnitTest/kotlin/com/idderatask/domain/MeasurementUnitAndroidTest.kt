package com.idderatask.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MeasurementUnitAndroidTest {

    @Test
    fun convertsSingleFluidOunceToExpectedMilliliters() {
        assertEquals(29.5735, MeasurementUnit.FluidOunces.convertVolumeTo(1.0, MeasurementUnit.Milliliters), 0.0001)
    }

    @Test
    fun convertsBackAndForthWithoutMeaningfulPrecisionLoss() {
        val ounces = MeasurementUnit.Milliliters.convertVolumeTo(750.0, MeasurementUnit.FluidOunces)
        val milliliters = MeasurementUnit.FluidOunces.convertVolumeTo(ounces, MeasurementUnit.Milliliters)

        assertEquals(750.0, milliliters, 0.0001)
    }
}
