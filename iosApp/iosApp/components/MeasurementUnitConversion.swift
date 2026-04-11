import Shared

private let millilitersPerFluidOunce = 29.5735

public func convertVolume(
    _ value: Double,
    from unit: MeasurementUnit,
    to targetUnit: MeasurementUnit,
) -> Double {
    if unit == targetUnit {
        return value
    }

    let milliliters: Double
    switch unit {
    case .milliliters:
        milliliters = value
    case .fluidounces:
        milliliters = value * millilitersPerFluidOunce
    default:
        milliliters = value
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

extension MeasurementUnit {
    public func convertVolume(value: Double, to targetUnit: MeasurementUnit) -> Double {
        iosApp.convertVolume(value, from: self, to: targetUnit)
    }
}
