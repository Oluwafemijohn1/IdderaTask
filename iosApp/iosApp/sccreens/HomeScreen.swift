import Shared
import SwiftUI

struct HomeScreen: View {
    @ObservedObject var model: IOSWaterAppModel
    let onLogNow: () -> Void
    let onSeeHistory: () -> Void
    let onLoadDemoData: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                heroCard
                if model.entries.isEmpty {
                    EmptyStateCard(
                        title: "No intake logged yet",
                        description: "Start with your first glass or load a sample week to preview the tracker.",
                        primaryLabel: "Log water",
                        onPrimaryTap: onLogNow,
                        secondaryLabel: "Use sample data",
                        onSecondaryTap: onLoadDemoData
                    )
                } else {
                    quickActions
                    recentEntries
                }
            }
            .padding(20)
        }
        .navigationTitle("Hydrate")
    }

    private var heroCard: some View {
        VStack(alignment: .leading, spacing: 18) {
            Text(greetingText)
                .font(.headline.weight(.semibold))
                .foregroundStyle(.secondary)

            Text(formatVolumeAmount(model.homeSnapshot.totalVolume, unitLabel: model.settings.unit.shortLabel))
                .font(.system(size: 44, weight: .bold, design: .rounded))

            ProgressView(value: Double(model.homeSnapshot.progress))
                .progressViewStyle(.linear)
                .tint(model.homeSnapshot.goalReached ? .green : .blue)

            HStack {
                Label(
                    model.homeSnapshot.goalReached ? "Goal reached" : "\(formatVolumeValue(model.homeSnapshot.remainingVolume)) \(model.settings.unit.shortLabel) left",
                    systemImage: model.homeSnapshot.goalReached ? "checkmark.seal.fill" : "drop"
                )
                .font(.subheadline.weight(.medium))

                Spacer()

                Button("Log intake", action: onLogNow)
                    .buttonStyle(.borderedProminent)
            }
        }
        .padding(24)
        .background(
            LinearGradient(
                colors: [Color(red: 0.08, green: 0.29, blue: 0.59), Color(red: 0.11, green: 0.59, blue: 0.82)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
        )
        .foregroundStyle(.white)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private var quickActions: some View {
        HStack(spacing: 12) {
            StatChip(title: "Daily goal", value: "\(formatVolumeValue(model.settings.dailyGoal)) \(model.settings.unit.shortLabel)")
            StatChip(title: "Weekly avg", value: "\(formatVolumeValue(model.averageDailyIntake)) \(model.settings.unit.shortLabel)")
        }
    }

    private var recentEntries: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text("Recent")
                    .font(.title3.weight(.semibold))
                Spacer()
                Button("History", action: onSeeHistory)
                    .font(.subheadline.weight(.semibold))
            }

            ForEach(model.recentEntries(limit: 3), id: \.id) { entry in
                EntryRow(entry: entry, unitLabel: model.settings.unit.shortLabel)
            }
        }
        .padding(20)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
    }

    private var greetingText: String {
        let hour = Calendar.current.component(.hour, from: Date())
        switch hour {
        case 0..<12: return "Good morning"
        case 12..<18: return "Good afternoon"
        default: return "Good evening"
        }
    }
}
