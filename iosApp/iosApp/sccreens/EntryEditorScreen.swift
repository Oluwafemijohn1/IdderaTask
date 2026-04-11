import Shared
import SwiftUI

struct EntryEditorScreen: View {
    @ObservedObject var model: IOSWaterAppModel
    let onSave: (String?) async -> Void
    let onCancel: () -> Void

    var body: some View {
        NavigationStack {
            Form {
                Section("Intake") {
                    TextField("Amount", text: Binding(
                        get: { model.draft.volumeInput },
                        set: { model.draft.volumeInput = sanitizeDecimalInput($0) }
                    ))
                    .keyboardType(.decimalPad)

                    Text(model.settings.unit.shortLabel)
                        .foregroundStyle(.secondary)
                }

                Section("When") {
                    DatePicker(
                        "Date and time",
                        selection: Binding(
                            get: { model.draft.selectedDate ?? Date() },
                            set: { model.draft.selectedDate = $0 }
                        ),
                        displayedComponents: [.date, .hourAndMinute]
                    )
                }

                Section("Note") {
                    TextField("Optional note", text: Binding(
                        get: { model.draft.note },
                        set: { model.draft.note = $0 }
                    ), axis: .vertical)
                    .lineLimit(3...5)
                }
            }
            .navigationTitle(model.draft.entryId == nil ? "Log Intake" : "Edit Entry")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Cancel") {
                        onCancel()
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Save") {
                        Task {
                            await onSave(model.draft.entryId)
                        }
                    }
                    .fontWeight(.semibold)
                }
            }
        }
    }
}

private func sanitizeDecimalInput(_ value: String) -> String {
    var decimalSeen = false
    return String(value.compactMap { char in
        if char.isNumber {
            return char
        }
        if char == ".", !decimalSeen {
            decimalSeen = true
            return char
        }
        return nil
    })
}
