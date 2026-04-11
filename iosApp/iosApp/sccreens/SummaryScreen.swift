import Charts
import Shared
import SwiftUI

struct SummaryScreen: View {
    @ObservedObject var model: IOSWaterAppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                summaryCard

                if model.weeklySummary.isEmpty {
                    EmptyStateCard(
                        title: "Weekly summary is empty",
                        description: "Log entries through the week to see your totals, best day, and export options.",
                        primaryLabel: "Log water",
                        onPrimaryTap: { model.presentNewEntry() }
                    )
                } else {
                    chartCard
                    exportCard
                }
            }
            .padding(20)
        }
        .navigationTitle("Weekly Summary")
    }

    private var summaryCard: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("This week")
                .font(.headline.weight(.semibold))
                .foregroundStyle(.secondary)

            HStack(spacing: 12) {
                SummaryMetric(title: "Average", value: "\(formatVolumeValue(model.averageDailyIntake)) \(model.settings.unit.shortLabel)")
                SummaryMetric(title: "Best day", value: bestDayText)
            }
        }
        .padding(20)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
    }

    private var chartCard: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Seven-day trend")
                .font(.title3.weight(.semibold))

            Chart(model.weeklySummary, id: \.date.description) { day in
                BarMark(
                    x: .value("Day", shortWeekday(from: day.date.description)),
                    y: .value("Volume", day.totalVolume)
                )
                .foregroundStyle(
                    LinearGradient(
                        colors: [Color.blue, Color.cyan],
                        startPoint: .bottom,
                        endPoint: .top
                    )
                )
                .cornerRadius(8)
            }
            .frame(height: 220)
        }
        .padding(20)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
    }

    @ViewBuilder
    private var exportCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Export")
                .font(.title3.weight(.semibold))
            Text("Share a CSV of your local intake history.")
                .foregroundStyle(.secondary)

            if let url = model.exportFileURL() {
                ShareLink(item: url) {
                    Label("Share CSV", systemImage: "square.and.arrow.up")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
            } else {
                Label("Export unavailable", systemImage: "exclamationmark.triangle")
                    .foregroundStyle(.secondary)
            }
        }
        .padding(20)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
    }

    private var bestDayText: String {
        guard let bestDay = model.bestDay else {
            return "No data"
        }
        return "\(formatVolumeValue(bestDay.totalVolume)) \(model.settings.unit.shortLabel)"
    }

    private func shortWeekday(from localDateDescription: String) -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        guard let date = formatter.date(from: localDateDescription) else {
            return String(localDateDescription.prefix(3))
        }
        formatter.dateFormat = "EEE"
        return formatter.string(from: date)
    }
}
