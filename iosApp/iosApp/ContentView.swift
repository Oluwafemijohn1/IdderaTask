import Shared
import SwiftUI

struct ContentView: View {
    @StateObject private var model = IOSWaterAppModel()
    @State private var selectedTab: AppTab = .home
    @State private var selectedEntry: WaterEntry?
    @State private var isDetailPresented = false
    @State private var showResetConfirmation = false
    @State private var toastMessage: String?

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            TabView(selection: $selectedTab) {
                NavigationStack {
                    HomeScreen(
                        model: model,
                        onLogNow: { model.presentNewEntry() },
                        onSeeHistory: { selectedTab = .history },
                        onLoadDemoData: { Task { await handleMessage(model.loadDemoData()) } }
                    )
                }
                .tabItem {
                    Label("Home", systemImage: "drop.fill")
                }
                .tag(AppTab.home)

                NavigationStack {
                    HistoryScreen(
                        model: model,
                        onSelectEntry: {
                            selectedEntry = $0
                            isDetailPresented = true
                        },
                        onLogNow: { model.presentNewEntry() }
                    )
                }
                .tabItem {
                    Label("History", systemImage: "clock.arrow.circlepath")
                }
                .tag(AppTab.history)

                NavigationStack {
                    SummaryScreen(model: model)
                }
                .tabItem {
                    Label("Summary", systemImage: "chart.bar.fill")
                }
                .tag(AppTab.summary)

                NavigationStack {
                    SettingsScreen(
                        model: model,
                        onLoadDemoData: { Task { await handleMessage(model.loadDemoData()) } },
                        onRequestReset: { showResetConfirmation = true }
                    )
                }
                .tabItem {
                    Label("Settings", systemImage: "slider.horizontal.3")
                }
                .tag(AppTab.settings)
            }

            if !model.isEditorPresented {
                Button(action: model.presentNewEntry) {
                    Image(systemName: "plus")
                        .font(.system(size: 22, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(width: 58, height: 58)
                        .background(
                            LinearGradient(
                                colors: [Color.blue, Color.cyan],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .clipShape(Circle())
                        .shadow(color: .blue.opacity(0.28), radius: 16, y: 10)
                }
                .padding(.trailing, 20)
                .padding(.bottom, 88)
            }

            if let toastMessage {
                ToastView(message: toastMessage)
                    .padding(.bottom, 108)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .background(Color(.systemGroupedBackground))
        .dynamicTypeSize(model.settings.largerText ? .xLarge : .large)
        .sheet(isPresented: $model.isEditorPresented) {
            EntryEditorScreen(
                model: model,
                onSave: { entryId in
                    let message = await model.saveEntry(entryId: entryId)
                    await MainActor.run {
                        if message == "Intake saved." || message == "Entry updated." {
                            model.dismissEditor()
                        }
                    }
                    await handleMessage(message)
                },
                onCancel: { model.dismissEditor() }
            )
        }
        .sheet(isPresented: $isDetailPresented, onDismiss: {
            selectedEntry = nil
        }) {
            if let entry = selectedEntry {
                EntryDetailScreen(
                    entry: entry,
                    unitLabel: model.settings.unit.shortLabel,
                    onEdit: {
                        isDetailPresented = false
                        selectedEntry = nil
                        model.presentEditor(for: entry)
                    },
                    onDelete: {
                        isDetailPresented = false
                        selectedEntry = nil
                        Task { await handleMessage(model.deleteEntry(entryId: entry.id)) }
                    }
                )
                .presentationDetents([.medium, .large])
            }
        }
        .alert("Reset all data?", isPresented: $showResetConfirmation) {
            Button("Cancel", role: .cancel) {}
            Button("Reset", role: .destructive) {
                Task { await handleMessage(model.resetAllData()) }
            }
        } message: {
            Text("This clears all entries and restores default settings.")
        }
        .task {
            model.refresh()
        }
        .onReceive(model.$bannerMessage.compactMap { $0 }) { message in
            showToast(message)
            model.bannerMessage = nil
        }
    }

    @MainActor
    private func handleMessage(_ message: String) async {
        showToast(message)
    }

    @MainActor
    private func showToast(_ message: String) {
        withAnimation(.spring(response: 0.38, dampingFraction: 0.84)) {
            toastMessage = message
        }
        Task {
            try? await Task.sleep(for: .seconds(2))
            await MainActor.run {
                withAnimation(.easeOut(duration: 0.2)) {
                    if toastMessage == message {
                        toastMessage = nil
                    }
                }
            }
        }
    }
}

private enum AppTab: Hashable {
    case home
    case history
    case summary
    case settings
}

@MainActor
final class IOSWaterAppModel: ObservableObject {
    @Published private(set) var entries: [WaterEntry] = []
    @Published private(set) var settings = AppSettings(
        dailyGoal: 2_000.0,
        unit: .milliliters,
        largerText: false
    )
    @Published private(set) var homeSnapshot = HomeSnapshot(totalVolume: 0.0, remainingVolume: 0.0, progress: 0, goalReached: false)
    @Published private(set) var weeklySummary: [DailySummary] = []
    @Published private(set) var averageDailyIntake = 0.0
    @Published private(set) var bestDay: DailySummary?
    @Published var isEditorPresented = false
    @Published var bannerMessage: String?
    @Published var draft = EntryDraft.load() {
        didSet {
            draft.persist()
        }
    }

    private let store = WaterStore(databaseDriverFactory: DatabaseDriverFactory())

    func refresh() {
        let state = store.currentState()
        entries = Self.unwrapArray(state.entries)
        settings = state.settings
        let nowEpochMillis = Self.nowEpochMillis
        homeSnapshot = store.homeSnapshot(nowEpochMillis: nowEpochMillis)
        weeklySummary = Self.unwrapArray(store.weeklySummary(nowEpochMillis: nowEpochMillis))
        averageDailyIntake = store.averageDailyIntake(nowEpochMillis: nowEpochMillis)
        bestDay = store.bestDay(nowEpochMillis: nowEpochMillis)
    }

    func presentNewEntry() {
        if draft.entryId != nil {
            draft = EntryDraft()
        }
        if draft.selectedDate == nil {
            draft.selectedDate = Date()
        }
        isEditorPresented = true
    }

    func presentEditor(for entry: WaterEntry) {
        draft = EntryDraft(
            entryId: entry.id,
            volumeInput: formatVolumeValue(entry.volume),
            note: entry.note ?? "",
            selectedDate: Date(milliseconds: entry.occurredAt.toEpochMilliseconds())
        )
        isEditorPresented = true
    }

    func dismissEditor() {
        isEditorPresented = false
    }

    func clearDraft() {
        draft = EntryDraft()
    }

    func saveEntry(entryId: String?) async -> String {
        let trimmedVolume = draft.volumeInput.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let volume = Double(trimmedVolume) else {
            return "Enter an amount to log."
        }
        guard volume > 0 else {
            return "Amount must be greater than zero."
        }
        guard volume <= 10_000 else {
            return "Amount is unusually high. Use a realistic value."
        }

        let note = draft.note.trimmingCharacters(in: .whitespacesAndNewlines)
        let timestamp = Int64((draft.selectedDate ?? Date()).timeIntervalSince1970 * 1000)

        do {
            if let entryId {
                try await store.updateEntry(
                    entryId: entryId,
                    volume: volume,
                    occurredAtEpochMillis: timestamp,
                    note: note
                )
                refresh()
                clearDraft()
                return "Entry updated."
            } else {
                try await store.addEntry(
                    volume: volume,
                    occurredAtEpochMillis: timestamp,
                    note: note
                )
                refresh()
                clearDraft()
                return "Intake saved."
            }
        } catch {
            return "Unable to save right now."
        }
    }

    func deleteEntry(entryId: String) async -> String {
        do {
            try await store.deleteEntry(entryId: entryId)
            refresh()
            if draft.entryId == entryId {
                clearDraft()
            }
            return "Entry deleted."
        } catch {
            return "Unable to delete right now."
        }
    }

    func saveSettings(goalInput: String, unit: MeasurementUnit, largerText: Bool) async -> String {
        let trimmedGoal = goalInput.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let goal = Double(trimmedGoal) else {
            return "Set a daily goal to track progress."
        }
        guard goal > 0 else {
            return "Daily goal must be greater than zero."
        }
        guard goal <= 20_000 else {
            return "Daily goal is too high for this tracker."
        }

        do {
            try await store.saveSettings(
                dailyGoal: goal,
                unit: unit,
                largerText: largerText
            )
            refresh()
            return "Settings saved."
        } catch {
            return "Unable to save settings right now."
        }
    }

    func loadDemoData() async -> String {
        do {
            try await store.loadDemoData()
            refresh()
            return entries.isEmpty ? "Demo data is only available when the tracker is empty." : "Loaded a sample week of intake data."
        } catch {
            return "Unable to load demo data right now."
        }
    }

    func resetAllData() async -> String {
        do {
            try await store.resetAllData()
            refresh()
            clearDraft()
            return "Cleared entries and restored default settings."
        } catch {
            return "Unable to reset right now."
        }
    }

    func recentEntries(limit: Int) -> [WaterEntry] {
        Array(entries.prefix(limit))
    }

    func groupedEntries() -> [(String, [WaterEntry])] {
        let groups = Dictionary(grouping: entries) { entry in
            Self.dayHeading(for: Date(milliseconds: entry.occurredAt.toEpochMilliseconds()))
        }
        return groups
            .map {
                (
                    $0.key,
                    $0.value.sorted {
                        $0.occurredAt.toEpochMilliseconds() > $1.occurredAt.toEpochMilliseconds()
                    }
                )
            }
            .sorted { lhs, rhs in
                let lhsDate = lhs.1.first?.occurredAt.toEpochMilliseconds() ?? 0
                let rhsDate = rhs.1.first?.occurredAt.toEpochMilliseconds() ?? 0
                return lhsDate > rhsDate
            }
    }

    func exportFileURL() -> URL? {
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd HH:mm"

        let header = "id,volume,unit,occurred_at,note"
        let rows = entries.map { entry in
            let columns: [String] = [
                csvEscape(entry.id),
                csvEscape(formatVolumeValue(entry.volume)),
                csvEscape(settings.unit.shortLabel),
                csvEscape(formatter.string(from: Date(milliseconds: entry.occurredAt.toEpochMilliseconds()))),
                csvEscape(entry.note ?? "")
            ]
            return columns.joined(separator: ",")
        }

        let csv = ([header] + rows).joined(separator: "\n")
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("water-intake-export.csv")
        do {
            try csv.write(to: url, atomically: true, encoding: .utf8)
            return url
        } catch {
            bannerMessage = "Unable to create export file."
            return nil
        }
    }

    var goalInput: String {
        formatVolumeValue(settings.dailyGoal)
    }

    private static var nowEpochMillis: Int64 {
        Int64(Date().timeIntervalSince1970 * 1000)
    }

    private func csvEscape(_ value: String) -> String {
        let escaped = value.replacingOccurrences(of: "\"", with: "\"\"")
        return "\"\(escaped)\""
    }
}

struct EntryDraft: Codable {
    var entryId: String?
    var volumeInput = ""
    var note = ""
    var selectedDate: Date?

    static let storageKey = "water_entry_draft"

    static func load() -> EntryDraft {
        guard
            let data = UserDefaults.standard.data(forKey: storageKey),
            let draft = try? JSONDecoder().decode(EntryDraft.self, from: data)
        else {
            return EntryDraft()
        }
        return draft
    }

    func persist() {
        if volumeInput.isEmpty, note.isEmpty, entryId == nil, selectedDate == nil {
            UserDefaults.standard.removeObject(forKey: Self.storageKey)
            return
        }
        guard let data = try? JSONEncoder().encode(self) else { return }
        UserDefaults.standard.set(data, forKey: Self.storageKey)
    }
}

extension IOSWaterAppModel {
    static func unwrapArray<T>(_ value: Any?) -> [T] {
        if let typed = value as? [T] {
            return typed
        }
        if let array = value as? [Any] {
            return array.compactMap { $0 as? T }
        }
        return []
    }

    static func dayHeading(for date: Date) -> String {
        let calendar = Calendar.current
        if calendar.isDateInToday(date) {
            return "Today"
        }
        if calendar.isDateInYesterday(date) {
            return "Yesterday"
        }
        let formatter = DateFormatter()
        formatter.dateFormat = "EEEE, d MMM"
        return formatter.string(from: date)
    }
}

#Preview {
    ContentView()
}
