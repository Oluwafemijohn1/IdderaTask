import Foundation

public func formatVolumeValue(_ value: Double) -> String {
    String(format: "%.2f", value)
}

public func formatVolumeAmount(
    _ volume: Double,
    unitLabel: String,
) -> String {
    "\(formatVolumeValue(volume)) \(unitLabel)"
}
