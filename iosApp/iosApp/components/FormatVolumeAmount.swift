import Shared

func formatVolumeAmount(
    _ volume: Int32,
    unitLabel: String,
) -> String {
    "\(volume) \(unitLabel)"
}

func formatVolumeAmount(
    _ volume: Int,
    unitLabel: String,
) -> String {
    "\(volume) \(unitLabel)"
}
