import Shared
import SwiftUI

struct SettingsScreen: View {
    @ObservedObject var model: IOSWaterAppModel
    let onLoadDemoData: () -> Void
    let onRequestReset: () -> Void

    @State private var goalInput = ""
    @State private var selectedUnit = MeasurementUnit.milliliters
    @State private var largerText = false

    var body: some View {
        Form {
            Section("Preferences") {
                TextField("Daily goal", text: $goalInput)
                    .keyboardType(.decimalPad)

                Picker("Unit", selection: $selectedUnit) {
                    Text(MeasurementUnit.milliliters.displayName).tag(MeasurementUnit.milliliters)
                    Text(MeasurementUnit.fluidounces.displayName).tag(MeasurementUnit.fluidounces)
                }

                Toggle("Larger text", isOn: $largerText)

                Button("Save settings") {
                    Task {
                        let message = await model.saveSettings(
                            goalInput: goalInput,
                            unit: selectedUnit,
                            largerText: largerText
                        )
                        model.bannerMessage = message
                    }
                }
            }

            Section("Data") {
                Button("Load demo week", action: onLoadDemoData)
                    .disabled(!model.entries.isEmpty)

                Button("Reset all data", role: .destructive, action: onRequestReset)
            }
        }
        .navigationTitle("Settings")
        .onAppear {
            syncWithSavedSettings()
        }
        .onChange(of: model.settings.dailyGoal) { _, _ in
            syncWithSavedSettings()
        }
        .onChange(of: model.settings.unit) { _, _ in
            syncWithSavedSettings()
        }
        .onChange(of: model.settings.largerText) { _, _ in
            syncWithSavedSettings()
        }
        .onChange(of: selectedUnit) { oldUnit, newUnit in
            if oldUnit != newUnit {
                convertGoalInput(from: oldUnit, to: newUnit)
            }
        }
    }

    private func syncWithSavedSettings() {
        goalInput = model.goalInput
        selectedUnit = model.settings.unit
        largerText = model.settings.largerText
    }

    private func convertGoalInput(from oldUnit: MeasurementUnit, to newUnit: MeasurementUnit) {
        guard let currentGoal = Double(goalInput) else {
            goalInput = formatVolumeValue(newUnit.suggestedGoal)
            return
        }

        goalInput = formatVolumeValue(oldUnit.convertVolume(value: currentGoal, to: newUnit))
    }
}
