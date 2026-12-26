import WidgetKit
import SwiftUI

struct DotformEntry: TimelineEntry {
    let date: Date
    let design: DotformDesign
    let weather: WeatherInfo?
    let events: [DotformEvent]
}

struct DotformProvider: TimelineProvider {
    func placeholder(in context: Context) -> DotformEntry {
        DotformEntry(date: Date(), design: DotformStore.loadDesign(), weather: nil, events: [])
    }

    func getSnapshot(in context: Context, completion: @escaping (DotformEntry) -> Void) {
        let design = DotformStore.loadDesign()
        completion(DotformEntry(
            date: Date(),
            design: design,
            weather: DotformStore.loadWeather(),
            events: design.type == "calendar" ? CalendarReader.nextEvents(limit: 5) : []
        ))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<DotformEntry>) -> Void) {
        Task {
            let design = DotformStore.loadDesign()
            var weather = DotformStore.loadWeather()
            if design.type == "clock" && design.weather &&
                (weather == nil || Date().timeIntervalSince(weather!.fetchedAt) > 20 * 60) {
                if let coords = await DotformStore.geocode(design.city),
                   let fresh = await DotformStore.fetchWeather(lat: coords.0, lon: coords.1) {
                    DotformStore.saveWeather(fresh)
                    weather = fresh
                }
            }
            let events = design.type == "calendar" ? CalendarReader.nextEvents(limit: 5) : []
            let now = Date()

            if design.type == "timer" && design.timerRunning {
                let entries = (0..<60).map { i in
                    DotformEntry(date: now.addingTimeInterval(Double(i)), design: design, weather: weather, events: events)
                }
                completion(Timeline(entries: entries, policy: .after(now.addingTimeInterval(60))))
            } else {
                let entry = DotformEntry(date: now, design: design, weather: weather, events: events)
                let seconds = Calendar.current.component(.second, from: now)
                let next = now.addingTimeInterval(TimeInterval(60 - seconds) + 0.2)
                completion(Timeline(entries: [entry], policy: .after(next)))
            }
        }
    }
}

struct DotformEntryView: View {
    var entry: DotformProvider.Entry
    @Environment(\.widgetFamily) private var family

    private var design: DotformDesign { entry.design }
    private var paper: Color { Color(hex: "F4F4F1") ?? .white }
    private var muted: Color { Color(hex: "B8BBB4") ?? .gray }
    private var weatherTint: Color { Color(hex: "CACCC6") ?? .gray }
    private var ink: Color { Color(hex: "171A18") ?? .black }
    private var compact: Bool { family == .systemSmall || design.size == "small" }
    private var tall: Bool { family == .systemLarge || design.size == "large" }
    private var pad: CGFloat { compact ? 13 : 16 }

    private func font(_ size: CGFloat, regular: Bool = false, bold: Bool = false) -> Font {
        if design.clockFont == "sans" || design.clockFont == "bold" {
            return .system(size: size, weight: bold || design.clockFont == "bold" ? .bold : .regular, design: .default)
        }
        return .custom(regular ? "DMMono-Regular" : "DMMono-Medium", size: size)
    }

    private var timeSize: CGFloat {
        compact ? 34 : tall ? 60 : 46
    }

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            ink
            dotGrid
                .allowsHitTesting(false)

            VStack(alignment: design.clockAlign == "center" ? .center : .leading, spacing: 0) {
                switch design.type {
                case "notes": notesView
                case "calendar": calendarView
                case "timer": timerView
                case "pixel": pixelView
                default: clockView
                }
                Spacer(minLength: 0)
            }
            .padding(pad)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: design.clockAlign == "center" ? .top : .topLeading)
        }
        .widgetURL(URL(string: "dotform://settings"))
    }

    private var clockView: some View {
        VStack(alignment: design.clockAlign == "center" ? .center : .leading, spacing: 0) {
            if design.date {
                HStack {
                    Text(dateText)
                        .font(font(9, regular: true))
                        .foregroundStyle(muted)
                    Spacer(minLength: 0)
                    Circle().fill(design.accentColor).frame(width: 6, height: 6)
                }
            }
            if design.clock {
                HStack(spacing: 0) {
                    Text(hourText)
                        .font(font(timeSize))
                        .foregroundStyle(paper)
                    Text(":")
                        .font(font(timeSize))
                        .foregroundStyle(design.accentColor)
                    Text(minuteText)
                        .font(font(timeSize))
                        .foregroundStyle(paper)
                    if design.clockSeconds {
                        Text(" \(secondText)")
                            .font(font(timeSize * 0.45, regular: true))
                            .foregroundStyle(muted)
                    }
                    if design.clockFormat == "12" {
                        Text(ampmText)
                            .font(font(11, regular: true))
                            .foregroundStyle(muted)
                    }
                }
                .padding(.top, compact ? 14 : 18)
            }
            if design.weather && !compact {
                HStack {
                    Text(weatherText)
                        .font(font(8, regular: true))
                        .foregroundStyle(weatherTint)
                    Spacer(minLength: 0)
                    Text("☀").font(.system(size: 13)).foregroundStyle(design.accentColor)
                }
                .padding(.top, tall ? 20 : 12)
            }
        }
    }

    private var notesView: some View {
        VStack(alignment: .leading, spacing: 8) {
            if design.noteShowTitle {
                HStack {
                    Text((design.noteTitle.isEmpty ? "NOTES" : design.noteTitle).uppercased())
                        .font(font(9))
                        .foregroundStyle(design.accentColor)
                    Spacer(minLength: 0)
                    Circle().fill(design.accentColor).frame(width: 6, height: 6)
                }
            }
            Text(design.noteBody)
                .font(.system(size: tall ? 13 : 11))
                .foregroundStyle(paper)
                .lineLimit(compact ? 3 : tall ? 10 : 5)
        }
    }

    private var calendarView: some View {
        VStack(alignment: .leading, spacing: 0) {
            if design.calHeader {
                HStack {
                    Text(dateText).font(font(9, regular: true)).foregroundStyle(muted)
                    Spacer(minLength: 0)
                    Text(yearText).font(font(9)).foregroundStyle(design.accentColor)
                }
            }
            let list = (entry.events.isEmpty ? design.events : entry.events)
                .prefix(compact ? 2 : tall ? 5 : 3)
            VStack(alignment: .leading, spacing: 7) {
                ForEach(Array(list), id: \.id) { ev in
                    HStack(spacing: 8) {
                        Text(ev.time).font(font(9)).foregroundStyle(design.accentColor)
                        Text(ev.title).font(font(9, regular: true)).foregroundStyle(weatherTint).lineLimit(1)
                    }
                }
                if list.isEmpty {
                    Text("NO EVENTS").font(font(9, regular: true)).foregroundStyle(muted)
                }
            }
            .padding(.top, 8)
        }
    }

    private var timerView: some View {
        VStack(alignment: .leading, spacing: 0) {
            if design.timerLabel {
                Text("COUNTDOWN")
                    .font(font(9, regular: true))
                    .foregroundStyle(muted)
            }
            let nowMs = Int64(entry.date.timeIntervalSince1970 * 1000)
            let remaining = design.timerRunning
                ? max(0, design.timerEndsAt - nowMs)
                : design.timerRemainingMs
            let total = (remaining + 999) / 1000
            let mm = String(format: "%02d", total / 60)
            let ss = String(format: "%02d", total % 60)
            HStack(spacing: 0) {
                Text(mm).font(font(compact ? 32 : tall ? 56 : 44)).foregroundStyle(paper)
                Text(":").font(font(compact ? 32 : tall ? 56 : 44)).foregroundStyle(design.accentColor)
                Text(ss).font(font(compact ? 32 : tall ? 56 : 44)).foregroundStyle(paper)
            }
            .padding(.top, 14)
            HStack(spacing: 14) {
                Button(intent: design.timerRunning ? PauseTimerIntent() : StartTimerIntent()) {
                    Text(design.timerRunning ? "PAUSE" : "START")
                        .font(font(10))
                        .foregroundStyle(design.accentColor)
                }
                .buttonStyle(.plain)
                Button(intent: ResetTimerIntent()) {
                    Text("RESET")
                        .font(font(10))
                        .foregroundStyle(muted)
                }
                .buttonStyle(.plain)
            }
            .padding(.top, 14)
        }
    }

    private var pixelView: some View {
        Canvas { context, size in
            let cell = min(size.width, size.height) / 16
            let offsetX = (size.width - cell * 16) / 2
            let offsetY = (size.height - cell * 16) / 2
            for i in 0..<min(256, design.pixelGrid.count) {
                let hex = design.pixelGrid[i]
                guard !hex.isEmpty, let color = Color(hex: hex) else { continue }
                let x = offsetX + CGFloat(i % 16) * cell
                let y = offsetY + CGFloat(i / 16) * cell
                context.fill(
                    CGRect(x: x, y: y, width: cell + 0.5, height: cell + 0.5).path,
                    with: .color(color)
                )
            }
        }
    }

    private var dotGrid: some View {
        Canvas { context, size in
            let step: CGFloat = 11
            let cx = size.width * 0.85
            let cy = size.height * 0.85
            var y: CGFloat = 0
            while y < size.height {
                var x: CGFloat = 0
                while x < size.width {
                    let dist = hypot(x - cx, y - cy) / max(size.width, size.height)
                    let alpha = max(0.0, 1.0 - dist * 1.35) * 0.14
                    if alpha > 0.01 {
                        context.fill(
                            Circle().path(in: CGRect(x: x, y: y, width: 2, height: 2)),
                            with: .color(design.accentColor.opacity(alpha))
                        )
                    }
                    x += step
                }
                y += step
            }
        }
    }

    private var hourText: String {
        let f = DateFormatter(); f.dateFormat = design.clockFormat == "12" ? "h" : "HH"
        f.locale = Locale(identifier: "en_US_POSIX")
        return f.string(from: entry.date)
    }
    private var minuteText: String {
        let f = DateFormatter(); f.dateFormat = "mm"; f.locale = Locale(identifier: "en_US_POSIX")
        return f.string(from: entry.date)
    }
    private var secondText: String {
        let f = DateFormatter(); f.dateFormat = "ss"; f.locale = Locale(identifier: "en_US_POSIX")
        return f.string(from: entry.date)
    }
    private var ampmText: String {
        let f = DateFormatter(); f.dateFormat = "a"; f.locale = Locale(identifier: "en_US_POSIX")
        return " " + f.string(from: entry.date)
    }
    private var dateText: String {
        let f = DateFormatter(); f.dateFormat = "EEE, MMM d"; f.locale = Locale(identifier: "en_US_POSIX")
        return f.string(from: entry.date).uppercased()
    }
    private var yearText: String {
        let f = DateFormatter(); f.dateFormat = "yyyy"; f.locale = Locale(identifier: "en_US_POSIX")
        return f.string(from: entry.date)
    }
    private var weatherText: String {
        if let w = entry.weather { return "\(w.tempC)°   \(w.label)" }
        return "24°   PARTLY CLOUDY"
    }
}

struct DotformWidget: Widget {
    let kind = "DotformWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: DotformProvider()) { entry in
            DotformEntryView(entry: entry)
        }
        .configurationDisplayName("Dotform")
        .description("A quiet clock, notes, calendar, timer or pixel widget.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}

@main
struct DotformWidgetBundle: WidgetBundle {
    var body: some Widget {
        DotformWidget()
    }
}
