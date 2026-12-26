import Foundation
import EventKit

enum CalendarReader {
    static func nextEvents(limit: Int) -> [DotformEvent] {
        let store = EKEventStore()
        guard EKEventStore.authorizationStatus(for: .event) == .fullAccess ||
              EKEventStore.authorizationStatus(for: .event) == .authorized
        else { return [] }
        let now = Date()
        let end = now.addingTimeInterval(7 * 24 * 60 * 60)
        let predicate = store.predicateForEvents(withStart: now, end: end, calendars: nil)
        let fmt = DateFormatter()
        fmt.dateFormat = "HH:mm"
        fmt.locale = Locale(identifier: "en_US_POSIX")
        return store.events(matching: predicate)
            .sorted { $0.startDate < $1.startDate }
            .prefix(limit)
            .map { DotformEvent(time: $0.isAllDay ? "ALL DAY" : fmt.string(from: $0.startDate), title: $0.title) }
    }

    static func requestAccess(completion: @escaping (Bool) -> Void) {
        let store = EKEventStore()
        if #available(iOS 17.0, *) {
            store.requestFullAccessToEvents { granted, _ in completion(granted) }
        } else {
            store.requestAccess(to: .event) { granted, _ in completion(granted) }
        }
    }
}
