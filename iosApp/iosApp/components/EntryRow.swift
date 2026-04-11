import Shared
import SwiftUI

struct EntryRow: View {
    let entry: WaterEntry
    let unitLabel: String

    var body: some View {
        HStack(spacing: 14) {
            ZStack {
                Circle()
                    .fill(Color.blue.opacity(0.12))
                    .frame(width: 44, height: 44)
                Image(systemName: "drop.fill")
                    .foregroundStyle(.blue)
            }

            VStack(alignment: .leading, spacing: 4) {
                Text(formatVolumeAmount(entry.volume, unitLabel: unitLabel))
                    .font(.headline)
                    .foregroundStyle(.primary)
                Text(timestamp)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                if let note = entry.note, !note.isEmpty {
                    Text(note)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .lineLimit(2)
                }
            }

            Spacer()
        }
        .padding(16)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }

    private var timestamp: String {
        let formatter = DateFormatter()
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: Date(milliseconds: entry.occurredAt.toEpochMilliseconds()))
    }
}
