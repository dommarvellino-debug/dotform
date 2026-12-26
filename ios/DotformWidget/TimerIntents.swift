import AppIntents
import WidgetKit

struct StartTimerIntent: AppIntent {
    static var title: LocalizedStringResource = "Start Dotform timer"
    func perform() async throws -> some IntentResult {
        DotformStore.updateTimer("start")
        return .result()
    }
}

struct PauseTimerIntent: AppIntent {
    static var title: LocalizedStringResource = "Pause Dotform timer"
    func perform() async throws -> some IntentResult {
        DotformStore.updateTimer("pause")
        return .result()
    }
}

struct ResetTimerIntent: AppIntent {
    static var title: LocalizedStringResource = "Reset Dotform timer"
    func perform() async throws -> some IntentResult {
        DotformStore.updateTimer("reset")
        return .result()
    }
}
