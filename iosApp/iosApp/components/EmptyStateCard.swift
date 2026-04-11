import SwiftUI

struct EmptyStateCard: View {
    let title: String
    let description: String
    let primaryLabel: String
    let onPrimaryTap: () -> Void
    var secondaryLabel: String?
    var onSecondaryTap: (() -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Image(systemName: "water.waves")
                .font(.system(size: 32))
                .foregroundStyle(.blue)

            Text(title)
                .font(.title3.weight(.semibold))

            Text(description)
                .foregroundStyle(.secondary)

            HStack(spacing: 12) {
                Button(primaryLabel, action: onPrimaryTap)
                    .buttonStyle(.borderedProminent)

                if let secondaryLabel, let onSecondaryTap {
                    Button(secondaryLabel, action: onSecondaryTap)
                        .buttonStyle(.bordered)
                }
            }
        }
        .padding(22)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
    }
}
