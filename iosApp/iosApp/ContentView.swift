import Charts
import Shared
import SwiftUI
import UniformTypeIdentifiers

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
        dailyGoal: 2_000,
        unit: .milliliters,
        largerText: false
    )
    @Published private(set) var homeSnapshot = HomeSnapshot(totalVolume: 0, remainingVolume: 0, progress: 0, goalReached: false)
    @Published private(set) var weeklySummary: [DailySummary] = []
    @Published private(set) var averageDailyIntake = 0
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
        averageDailyIntake = Int(store.averageDailyIntake(nowEpochMillis: nowEpochMillis))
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
            volumeInput: "\(entry.volume)",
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
        guard let volume = Int(trimmedVolume) else {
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
                    volume: Int32(volume),
                    occurredAtEpochMillis: timestamp,
                    note: note
                )
                refresh()
                clearDraft()
                return "Entry updated."
            } else {
                try await store.addEntry(
                    volume: Int32(volume),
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
        guard let goal = Int(trimmedGoal) else {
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
                dailyGoal: Int32(goal),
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
                csvEscape("\(entry.volume)"),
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
        "\(settings.dailyGoal)"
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

private struct HomeScreen: View {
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
                    model.homeSnapshot.goalReached ? "Goal reached" : "\(model.homeSnapshot.remainingVolume) \(model.settings.unit.shortLabel) left",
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
            StatChip(title: "Daily goal", value: "\(model.settings.dailyGoal) \(model.settings.unit.shortLabel)")
            StatChip(title: "Weekly avg", value: "\(model.averageDailyIntake) \(model.settings.unit.shortLabel)")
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

private struct HistoryScreen: View {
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

private struct SummaryScreen: View {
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
                SummaryMetric(title: "Average", value: "\(model.averageDailyIntake) \(model.settings.unit.shortLabel)")
                SummaryMetric(
                    title: "Best day",
                    value: bestDayText
                )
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
                    y: .value("Volume", Int(day.totalVolume))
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
        return "\(bestDay.totalVolume) \(model.settings.unit.shortLabel)"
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

private struct SettingsScreen: View {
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
                    .keyboardType(.numberPad)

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
    }

    private func syncWithSavedSettings() {
        goalInput = model.goalInput
        selectedUnit = model.settings.unit
        largerText = model.settings.largerText
    }
}

private struct EntryEditorScreen: View {
    @ObservedObject var model: IOSWaterAppModel
    let onSave: (String?) async -> Void
    let onCancel: () -> Void

    var body: some View {
        NavigationStack {
            Form {
                Section("Intake") {
                    TextField("Amount", text: Binding(
                        get: { model.draft.volumeInput },
                        set: { model.draft.volumeInput = $0.filter(\.isNumber) }
                    ))
                    .keyboardType(.numberPad)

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

private struct EntryDetailScreen: View {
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

private struct EntryRow: View {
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

private struct EmptyStateCard: View {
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

private struct StatChip: View {
    let title: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(value)
                .font(.headline.weight(.semibold))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.background)
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

private struct SummaryMetric: View {
    let title: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(value)
                .font(.title3.weight(.bold))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.blue.opacity(0.08))
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

private struct ToastView: View {
    let message: String

    var body: some View {
        Text(message)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.white)
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(.black.opacity(0.8))
            .clipShape(Capsule())
            .shadow(radius: 10, y: 6)
    }
}

private extension IOSWaterAppModel {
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

private func formatVolumeAmount(
    _ volume: Int32,
    unitLabel: String,
) -> String {
    "\(volume) \(unitLabel)"
}

private func formatVolumeAmount(
    _ volume: Int,
    unitLabel: String,
) -> String {
    "\(volume) \(unitLabel)"
}

private extension Date {
    init(milliseconds: Int64) {
        self.init(timeIntervalSince1970: TimeInterval(milliseconds) / 1000)
    }
}

#Preview {
    ContentView()
}
