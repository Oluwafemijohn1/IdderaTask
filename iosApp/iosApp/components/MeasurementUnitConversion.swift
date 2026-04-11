import Shared

extension MeasurementUnit {
    func convertVolume(value: Double, to targetUnit: MeasurementUnit) -> Double {
        if self == targetUnit {
            return value
        }

        let millilitersPerFluidOunce = 29.5735
        let milliliters: Double
        switch self {
        case .milliliters:
            milliliters = Double(value)
        case .fluidounces:
            milliliters = Double(value) * millilitersPerFluidOunce
        default:
            milliliters = Double(value)
        }

        switch targetUnit {
        case .milliliters:
            return milliliters
        case .fluidounces:
            return milliliters / millilitersPerFluidOunce
        default:
            return value
        }
    }
}
