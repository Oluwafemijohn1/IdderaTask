package com.idderatask.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MeasurementUnitTest {

    @Test
    fun convertsMillilitersToFluidOunces() {
        assertEquals(67.628, MeasurementUnit.Milliliters.convertVolumeTo(2_000.0, MeasurementUnit.FluidOunces), 0.001)
    }

    @Test
    fun convertsFluidOuncesToMilliliters() {
        assertEquals(1892.704, MeasurementUnit.FluidOunces.convertVolumeTo(64.0, MeasurementUnit.Milliliters), 0.001)
    }

    @Test
    fun keepsValueWhenUnitsMatch() {
        assertEquals(500.0, MeasurementUnit.Milliliters.convertVolumeTo(500.0, MeasurementUnit.Milliliters), 0.0)
    }
}
