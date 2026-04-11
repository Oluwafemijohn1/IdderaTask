import XCTest
@testable import iosApp

final class FormatVolumeAmountTests: XCTestCase {

    func testFormatVolumeValueUsesTwoDecimalPlaces() {
        XCTAssertEqual(formatVolumeValue(29.5735), "29.57")
    }

    func testFormatVolumeAmountAppendsUnitLabel() {
        XCTAssertEqual(formatVolumeAmount(64.0, unitLabel: "fl oz"), "64.00 fl oz")
    }

    func testFormatVolumeValueRoundsAtSecondDecimal() {
        XCTAssertEqual(formatVolumeValue(12.345), "12.35")
    }
}
