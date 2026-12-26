import Foundation
import SwiftUI

struct DotformEvent: Codable, Identifiable {
    var id: String { time + title }
    var time: String
    var title: String
}

struct DotformDesign: Codable {
    var type: String = "clock"
    var size: String = "medium"
    var accent: String = "#dfff4f"
    var clock: Bool = true
    var date: Bool = true
    var weather: Bool = true
    var clockFormat: String = "24"
    var clockFont: String = "mono"
    var clockAlign: String = "left"
    var clockSeconds: Bool = false
    var clockBlink: Bool = true
    var noteTitle: String = "Today"
    var noteBody: String = "Pick up oat milk\nCall Sam at 4\nWater the plants"
    var noteShowTitle: Bool = true
    var calHeader: Bool = true
    var events: [DotformEvent] = [
        DotformEvent(time: "10:00", title: "Design review"),
        DotformEvent(time: "14:30", title: "Call Sam"),
        DotformEvent(time: "18:00", title: "Gym")
    ]
    var timerDurationMs: Int64 = 300_000
    var timerEndsAt: Int64 = 0
    var timerRemainingMs: Int64 = 300_000
    var timerRunning: Bool = false
    var timerLabel: Bool = true
    var pixelGrid: [String] = Array(repeating: "", count: 256)
    var city: String = "London"

    var accentColor: Color {
        Color(hex: accent) ?? Color(red: 0.875, green: 1.0, blue: 0.31)
    }
}

struct WeatherInfo: Codable {
    var tempC: Int
    var label: String
    var latitude: Double
    var longitude: Double
    var fetchedAt: Date
}

enum DotformStore {
    static let group = "group.com.dotform.widget"
    private static let defaults = UserDefaults(suiteName: group)

    static func loadDesign() -> DotformDesign {
        guard let data = defaults?.data(forKey: "design"),
              let design = try? JSONDecoder().decode(DotformDesign.self, from: data)
        else { return DotformDesign() }
        return design
    }

    static func saveDesign(_ design: DotformDesign) {
        guard let data = try? JSONEncoder().encode(design) else { return }
        defaults?.set(data, forKey: "design")
    }

    static func loadWeather() -> WeatherInfo? {
        guard let data = defaults?.data(forKey: "weather") else { return nil }
        return try? JSONDecoder().decode(WeatherInfo.self, from: data)
    }

    static func saveWeather(_ info: WeatherInfo) {
        guard let data = try? JSONEncoder().encode(info) else { return }
        defaults?.set(data, forKey: "weather")
    }

    static func geocode(_ city: String) async -> (Double, Double)? {
        let trimmed = city.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty,
              let q = trimmed.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://geocoding-api.open-meteo.com/v1/search?name=\(q)&count=1&language=en&format=json")
        else { return nil }
        guard let (data, _) = try? await URLSession.shared.data(from: url),
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let first = (obj["results"] as? [[String: Any]])?.first,
              let lat = first["latitude"] as? Double,
              let lon = first["longitude"] as? Double
        else { return nil }
        return (lat, lon)
    }

    static func fetchWeather(lat: Double, lon: Double) async -> WeatherInfo? {
        let urlString = "https://api.open-meteo.com/v1/forecast?latitude=\(lat)&longitude=\(lon)&current=temperature_2m,weather_code&timezone=auto"
        guard let url = URL(string: urlString),
              let (data, _) = try? await URLSession.shared.data(from: url),
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let current = obj["current"] as? [String: Any],
              let temp = current["temperature_2m"] as? Double,
              let code = current["weather_code"] as? Int
        else { return nil }
        return WeatherInfo(
            tempC: Int(temp.rounded()),
            label: label(for: code),
            latitude: lat,
            longitude: lon,
            fetchedAt: Date()
        )
    }

    static func updateTimer(_ action: String) {
        var design = loadDesign()
        let now = Int64(Date().timeIntervalSince1970 * 1000)
        switch action {
        case "start":
            let base = design.timerRemainingMs > 0 ? design.timerRemainingMs : design.timerDurationMs
            design.timerEndsAt = now + base
            design.timerRunning = true
        case "pause":
            design.timerRemainingMs = max(0, design.timerEndsAt - now)
            design.timerRunning = false
        default:
            design.timerRemainingMs = design.timerDurationMs
            design.timerRunning = false
            design.timerEndsAt = 0
        }
        saveDesign(design)
        WidgetCenter.shared.reloadAllTimelines()
    }

    private static func label(for code: Int) -> String {
        switch code {
        case 0: return "CLEAR SKY"
        case 1: return "MAINLY CLEAR"
        case 2: return "PARTLY CLOUDY"
        case 3: return "OVERCAST"
        case 45, 48: return "FOG"
        case 51, 53, 55, 56, 57: return "DRIZZLE"
        case 61, 63, 65, 66, 67: return "RAIN"
        case 71, 73, 75, 77: return "SNOW"
        case 80, 81, 82: return "SHOWERS"
        case 85, 86: return "SNOW SHOWERS"
        case 95: return "THUNDERSTORM"
        case 96, 99: return "HAILSTORM"
        default: return "PARTLY CLOUDY"
        }
    }
}

extension Color {
    init?(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        guard cleaned.count == 6, let value = Int(cleaned, radix: 16) else { return nil }
        self.init(
            red: Double((value >> 16) & 0xFF) / 255,
            green: Double((value >> 8) & 0xFF) / 255,
            blue: Double(value & 0xFF) / 255
        )
    }
}
