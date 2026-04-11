import Shared
import SwiftUI

struct HistoryScreen: View {
    @ObservedObject var model: IOSWaterAppModel
    let onSelectEntry: (WaterEntry) -> Void
    let onLogNow: () -> Void

    var body: some View {
        List {
            if model.entries.isEmpty {
                Section {
                    EmptyStateCard(
                        title: "No entries yet",
                        description: "Saved intake will appear here with day grouping and edit actions.",
                        primaryLabel: "Log water",
                        onPrimaryTap: onLogNow
                    )
                    .listRowInsets(EdgeInsets(top: 16, leading: 0, bottom: 16, trailing: 0))
                    .listRowBackground(Color.clear)
                }
            } else {
                ForEach(model.groupedEntries(), id: \.0) { heading, entries in
                    Section(heading) {
                        ForEach(entries, id: \.id) { entry in
                            Button {
                                onSelectEntry(entry)
                            } label: {
                                EntryRow(entry: entry, unitLabel: model.settings.unit.shortLabel)
                            }
                            .buttonStyle(.plain)
                            .listRowInsets(EdgeInsets(top: 8, leading: 0, bottom: 8, trailing: 0))
                        }
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("History")
    }
}
