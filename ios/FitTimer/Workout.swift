import Foundation

struct Intervals: Codable, Equatable {
    var work = 40
    var rest = 20
    var rounds = 8

    var total: Int { work * rounds + rest * (rounds - 1) }
}

enum Phase: String {
    case work = "Работа"
    case rest = "Отдых"
    case finished = "Готово"
}

struct IntervalFrame: Equatable {
    let phase: Phase
    let round: Int
    let remaining: Int
    let fraction: Double
}

struct Workout: Codable {
    let intervals: Intervals
    var started: Date
    var pausedAt: Date?

    func frame(at now: Date) -> IntervalFrame {
        let elapsed = max(0, (pausedAt ?? now).timeIntervalSince(started))
        let cycle = Double(intervals.work + intervals.rest)
        guard elapsed < Double(intervals.total) else {
            return IntervalFrame(phase: .finished, round: intervals.rounds, remaining: 0, fraction: 0)
        }

        let round = Int(elapsed / cycle) + 1
        let cycleElapsed = elapsed.truncatingRemainder(dividingBy: cycle)
        let isWork = cycleElapsed < Double(intervals.work)
        let duration = Double(isWork ? intervals.work : intervals.rest)
        let remaining = isWork ? duration - cycleElapsed : cycle - cycleElapsed
        return IntervalFrame(
            phase: isWork ? .work : .rest,
            round: round,
            remaining: Int(ceil(remaining)),
            fraction: remaining / duration
        )
    }

    mutating func togglePause(at now: Date) {
        if let pausedAt {
            started = started.addingTimeInterval(max(0, now.timeIntervalSince(pausedAt)))
            self.pausedAt = nil
        } else {
            pausedAt = now
        }
    }
}

func clock(_ seconds: Int) -> String {
    String(format: "%02d:%02d", seconds / 60, seconds % 60)
}
