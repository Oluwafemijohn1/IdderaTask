import XCTest
import Shared
@testable import iosApp

final class MeasurementUnitConversionTests: XCTestCase {
    func testSingleFluidOunceConvertsToMilliliters() {
        let milliliters = convertVolume(1.0, from: MeasurementUnit.fluidounces, to: MeasurementUnit.milliliters)

        XCTAssertEqual(milliliters, 29.5735, accuracy: 0.0001)
    }

    func testSingleFluidOunceFormatsAsTwentyNinePointFiftySevenMilliliters() {
        let milliliters = convertVolume(1.0, from: MeasurementUnit.fluidounces, to: MeasurementUnit.milliliters)

        XCTAssertEqual(formatVolumeValue(milliliters), "29.57")
    }

    func testMillilitersConvertToFluidOunces() {
        let ounces = convertVolume(500.0, from: MeasurementUnit.milliliters, to: MeasurementUnit.fluidounces)

        XCTAssertEqual(ounces, 16.907, accuracy: 0.001)
    }

    func testRoundTripConversionPreservesPrecision() {
        let ounces = convertVolume(750.0, from: MeasurementUnit.milliliters, to: MeasurementUnit.fluidounces)
        let milliliters = convertVolume(ounces, from: MeasurementUnit.fluidounces, to: MeasurementUnit.milliliters)

        XCTAssertEqual(milliliters, 750.0, accuracy: 0.0001)
    }
}
