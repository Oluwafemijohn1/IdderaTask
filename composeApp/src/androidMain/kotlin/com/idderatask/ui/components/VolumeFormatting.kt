package com.idderatask.ui.components

import com.idderatask.domain.MeasurementUnit
import java.util.Locale

fun formatVolumeValue(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)

fun formatVolumeAmount(
    volume: Double,
    unit: MeasurementUnit,
): String = "${formatVolumeValue(volume)} ${unit.shortLabel}"
