package com.idderatask.ui.components

import com.idderatask.domain.MeasurementUnit

fun formatVolumeAmount(
    volume: Int,
    unit: MeasurementUnit,
): String = "$volume ${unit.shortLabel}"
