import Foundation

func formatVolumeValue(_ value: Double) -> String {
    String(format: "%.2f", value)
}

func formatVolumeAmount(
    _ volume: Double,
    unitLabel: String,
) -> String {
    "\(formatVolumeValue(volume)) \(unitLabel)"
}
