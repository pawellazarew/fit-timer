import AVFoundation
import SwiftUI

@main
struct FitTimerApp: App {
    var body: some Scene {
        WindowGroup {
            TimerHome()
                .preferredColorScheme(.dark)
        }
    }
}

private enum Palette {
    static let background = Color(red: 17 / 255, green: 21 / 255, blue: 26 / 255)
    static let panel = Color(red: 29 / 255, green: 35 / 255, blue: 42 / 255)
    static let outline = Color(red: 61 / 255, green: 71 / 255, blue: 82 / 255)
    static let ink = Color(red: 241 / 255, green: 244 / 255, blue: 247 / 255)
    static let secondary = Color(red: 176 / 255, green: 186 / 255, blue: 197 / 255)
    static let lime = Color(red: 197 / 255, green: 240 / 255, blue: 100 / 255)
    static let blue = Color(red: 156 / 255, green: 223 / 255, blue: 255 / 255)
}

private struct TimerHome: View {
    @Environment(\.scenePhase) private var scenePhase
    @AppStorage("intervals") private var savedIntervals = Data()
    @AppStorage("workout") private var savedWorkout = Data()
    @AppStorage("soundEnabled") private var soundEnabled = true
    @State private var intervals = Intervals()
    @State private var workout: Workout?
    @State private var now = Date()
    @State private var player: AVAudioPlayer?
    @State private var showingEndDialog = false

    private var frame: IntervalFrame? { workout?.frame(at: now) }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                header
                if let frame, frame.phase == .finished {
                    completed
                } else if let frame {
                    training(frame)
                } else {
                    setup
                }
            }
            .padding(.horizontal, 22)
            .padding(.vertical, 16)
        }
        .background(Palette.background.ignoresSafeArea())
        .foregroundStyle(Palette.ink)
        .tint(Palette.lime)
        .onAppear {
            intervals = decode(Intervals.self, from: savedIntervals) ?? Intervals()
            workout = decode(Workout.self, from: savedWorkout)
        }
        .onChange(of: intervals) { _, value in
            savedIntervals = (try? JSONEncoder().encode(value)) ?? Data()
        }
        .onChange(of: scenePhase) { _, _ in now = .now }
        .task {
            while !Task.isCancelled {
                let current = Date()
                let nextFrame = workout?.frame(at: current)
                if scenePhase == .active, let previous = frame, let nextFrame,
                   previous.phase != nextFrame.phase || previous.round != nextFrame.round {
                    play(nextFrame.phase)
                }
                now = current
                try? await Task.sleep(for: .milliseconds(100))
            }
        }
    }

    private var header: some View {
        HStack {
            Label {
                Text("FitTimer")
                    .font(.title2.bold())
            } icon: {
                Image(systemName: "bolt.fill")
                    .foregroundStyle(Palette.lime)
            }
            .accessibilityAddTraits(.isHeader)
            Spacer()
            Button {
                soundEnabled.toggle()
            } label: {
                Image(systemName: soundEnabled ? "speaker.wave.2" : "speaker.slash")
                    .foregroundStyle(Palette.ink)
                    .frame(width: 44, height: 44)
                    .background(Palette.panel, in: .circle)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(soundEnabled ? "Выключить звук" : "Включить звук")
        }
    }

    private var setup: some View {
        VStack(alignment: .leading, spacing: 20) {
            VStack(alignment: .leading, spacing: 7) {
                Text("Интервалы")
                    .font(.largeTitle.bold())
                    .accessibilityAddTraits(.isHeader)
                Text("Тренировка займёт \(clock(intervals.total))")
                    .foregroundStyle(Palette.secondary)
                    .monospacedDigit()
            }

            HStack(spacing: 8) {
                preset("40 / 20", values: Intervals())
                preset("Табата", values: Intervals(work: 20, rest: 10, rounds: 8))
            }

            VStack(spacing: 0) {
                Stepper(value: $intervals.work, in: 5...180, step: 5) {
                    setting("Работа", value: "\(intervals.work) с", color: Palette.lime)
                }
                Divider().overlay(Palette.outline)
                Stepper(value: $intervals.rest, in: 5...120, step: 5) {
                    setting("Отдых", value: "\(intervals.rest) с", color: Palette.blue)
                }
                Divider().overlay(Palette.outline)
                Stepper(value: $intervals.rounds, in: 1...20) {
                    setting("Раунды", value: "\(intervals.rounds)", color: Palette.ink)
                }
            }
            .padding(.horizontal, 16)
            .background(Palette.panel, in: .rect(cornerRadius: 18))

            action("Начать тренировку", color: Palette.lime) {
                now = .now
                setWorkout(Workout(intervals: intervals, started: now))
                play(.work)
            }
        }
    }

    private func preset(_ title: String, values: Intervals) -> some View {
        let selected = intervals == values
        return Button {
            intervals = values
        } label: {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(selected ? Palette.background : Palette.ink)
                .padding(.horizontal, 17)
                .frame(minHeight: 44)
                .background(selected ? Palette.lime : Palette.panel, in: .capsule)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? [.isSelected] : [])
    }

    private func setting(_ title: String, value: String, color: Color) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(title).font(.subheadline).foregroundStyle(Palette.secondary)
            Text(value).font(.title2.weight(.semibold)).foregroundStyle(color).monospacedDigit()
        }
        .padding(.vertical, 12)
    }

    private func training(_ frame: IntervalFrame) -> some View {
        let color = frame.phase == .work ? Palette.lime : Palette.blue
        let paused = workout?.pausedAt != nil
        return VStack(spacing: 22) {
            ZStack {
                Circle().strokeBorder(Palette.outline, lineWidth: 13)
                Circle()
                    .trim(from: 0, to: frame.fraction)
                    .stroke(color, style: StrokeStyle(lineWidth: 13, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .padding(6.5)
                VStack(spacing: 7) {
                    Text(frame.phase.rawValue.uppercased())
                        .font(.headline.weight(.heavy))
                        .tracking(2)
                        .foregroundStyle(color)
                    Text(clock(frame.remaining))
                        .font(.system(size: 78, weight: .heavy, design: .monospaced))
                        .minimumScaleFactor(0.52)
                        .lineLimit(1)
                        .contentTransition(.identity)
                        .accessibilityLabel("Осталось \(frame.remaining) секунд")
                    Text("Раунд \(frame.round) из \(intervals.rounds)")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(Palette.secondary)
                }
                .padding(.horizontal, 30)
            }
            .aspectRatio(1, contentMode: .fit)
            .frame(maxWidth: 360)
            .padding(.vertical, 8)
            .accessibilityElement(children: .combine)

            VStack(spacing: 10) {
                action(paused ? "Продолжить" : "Пауза", color: color) {
                    guard var current = workout else { return }
                    now = .now
                    current.togglePause(at: now)
                    setWorkout(current)
                }
                Button("Завершить") { showingEndDialog = true }
                    .font(.headline)
                    .foregroundStyle(Palette.ink)
                    .frame(maxWidth: .infinity, minHeight: 52)
                    .background(.clear, in: .rect(cornerRadius: 14))
                    .overlay { RoundedRectangle(cornerRadius: 14).strokeBorder(Palette.outline) }
                    .buttonStyle(.plain)
                    .confirmationDialog("Завершить тренировку?", isPresented: $showingEndDialog, titleVisibility: .visible) {
                        Button("Завершить", role: .destructive) { setWorkout(nil) }
                        Button("Вернуться", role: .cancel) {}
                    }
            }
        }
        .frame(maxWidth: .infinity)
    }

    private var completed: some View {
        VStack(spacing: 22) {
            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 62))
                .foregroundStyle(Palette.lime)
                .accessibilityHidden(true)
            Text("Тренировка завершена")
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
            Text("\(intervals.rounds) раундов · \(clock(intervals.total))")
                .foregroundStyle(Palette.secondary)
            action("К интервалам", color: Palette.lime) { setWorkout(nil) }
        }
        .padding(.vertical, 36)
        .frame(maxWidth: .infinity)
    }

    private func action(_ title: String, color: Color, perform: @escaping () -> Void) -> some View {
        Button(action: perform) {
            Text(title)
                .font(.headline.weight(.bold))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .foregroundStyle(Palette.background)
                .frame(maxWidth: .infinity, minHeight: 54)
                .background(color, in: .rect(cornerRadius: 14))
        }
        .buttonStyle(.plain)
    }

    private func setWorkout(_ value: Workout?) {
        workout = value
        savedWorkout = (try? JSONEncoder().encode(value)) ?? Data()
    }

    private func decode<T: Decodable>(_ type: T.Type, from data: Data) -> T? {
        try? JSONDecoder().decode(type, from: data)
    }

    private func play(_ phase: Phase) {
        guard soundEnabled else { return }
        let name = switch phase {
        case .work: "work"
        case .rest: "rest"
        case .finished: "finish"
        }
        guard let url = Bundle.main.url(forResource: name, withExtension: "wav") else { return }
        player = try? AVAudioPlayer(contentsOf: url)
        player?.play()
    }
}
