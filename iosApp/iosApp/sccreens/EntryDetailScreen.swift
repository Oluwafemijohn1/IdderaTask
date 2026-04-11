import Shared
import SwiftUI

struct EntryDetailScreen: View {
    let entry: WaterEntry
    let unitLabel: String
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 18) {
                VStack(alignment: .leading, spacing: 10) {
                    Text(formatVolumeAmount(entry.volume, unitLabel: unitLabel))
                        .font(.system(size: 38, weight: .bold, design: .rounded))
                    Text(detailTimestamp)
                        .foregroundStyle(.secondary)
                }

                if let note = entry.note, !note.isEmpty {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Note")
                            .font(.headline)
                        Text(note)
                            .foregroundStyle(.secondary)
                    }
                }

                Spacer()

                HStack(spacing: 12) {
                    Button("Edit", action: onEdit)
                        .buttonStyle(.borderedProminent)
                    Button("Delete", role: .destructive, action: onDelete)
                        .buttonStyle(.bordered)
                }
            }
            .padding(24)
            .navigationTitle("Entry Detail")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var detailTimestamp: String {
        let formatter = DateFormatter()
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: Date(milliseconds: entry.occurredAt.toEpochMilliseconds()))
    }
}
