import SwiftUI
import WidgetKit
import PhotosUI

struct ConfigView: View {
    @State private var design = DotformStore.loadDesign()
    @State private var status = ""
    @State private var selectedPhoto: PhotosPickerItem?
    @State private var pixelColor = "#dfff4f"

    private let types: [(String, String)] = [
        ("clock", "◷ Clock"), ("notes", "≡ Notes"), ("calendar", "▦ Calendar"),
        ("timer", "◔ Timer"), ("pixel", "▚ Pixel")
    ]
    private let accents: [(String, String)] = [
        ("#dfff4f", "Lime"), ("#ff5a4f", "Red"), ("#5fd7c2", "Mint"), ("#f4f4f1", "White")
    ]
    private let palette = ["#dfff4f", "#f4f4f1", "#171a18", "#ff5a4f", "#5fd7c2", "#8e9bff", "#ffb347", "#ff77b7"]
    private let paper = Color(hex: "F4F4F1") ?? .white
    private let ink = Color(hex: "151614") ?? .black

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                VStack(alignment: .leading, spacing: 6) {
                    Text("YOUR HOME SCREEN, REFINED")
                        .font(.custom("DMMono-Regular", size: 10))
                        .foregroundStyle(.secondary)
                    Text("A little more room to breathe.")
                        .font(.system(size: 34, weight: .semibold))
                        .tracking(-2)
                    Text("Configure your Dotform widget, then long-press your Home Screen to add it.")
                        .font(.system(size: 13))
                        .foregroundStyle(.secondary)
                }

                group("Widget type") {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 92))], spacing: 8) {
                        ForEach(types, id: \.0) { key, label in
                            Button {
                                design.type = key
                                if key == "calendar" {
                                    CalendarReader.requestAccess { granted in
                                        DispatchQueue.main.async {
                                            status = granted ? "Calendar access enabled." : "Calendar access denied — using preview events."
                                        }
                                    }
                                }
                            } label: {
                                Text(label)
                                    .font(.system(size: 11, weight: .semibold))
                                    .frame(maxWidth: .infinity, minHeight: 40)
                                    .background(design.type == key ? ink : Color(hex: "EAEAE6")!)
                                    .foregroundStyle(design.type == key ? paper : ink)
                            }
                        }
                    }
                }

                group("Widget size") {
                    HStack(spacing: 8) {
                        ForEach(["small", "medium", "large"], id: \.self) { size in
                            Button {
                                design.size = size
                            } label: {
                                Text(size.capitalized)
                                    .font(.system(size: 12, weight: .semibold))
                                    .frame(maxWidth: .infinity, minHeight: 42)
                                    .background(design.size == size ? ink : Color(hex: "EAEAE6")!)
                                    .foregroundStyle(design.size == size ? paper : ink)
                            }
                        }
                    }
                }

                switch design.type {
                case "notes": notesControls
                case "calendar": calendarControls
                case "timer": timerControls
                case "pixel": pixelControls
                default: clockControls
                }

                group("Accent") {
                    HStack(spacing: 12) {
                        ForEach(accents, id: \.0) { hex, name in
                            Button {
                                design.accent = hex
                                pixelColor = hex
                            } label: {
                                Circle()
                                    .fill(Color(hex: hex) ?? .gray)
                                    .frame(width: 26, height: 26)
                                    .overlay(Circle().stroke(ink, lineWidth: design.accent == hex ? 2 : 0))
                                    .accessibilityLabel(name)
                            }
                        }
                    }
                }

                group("Weather location") {
                    TextField("City, e.g. London", text: $design.city)
                        .textInputAutocapitalization(.words)
                        .padding(10)
                        .background(Color(hex: "F7F7F4")!)
                        .border(Color(hex: "DCDDD7")!, width: 1)
                }

                Button {
                    DotformStore.saveDesign(design)
                    WidgetCenter.shared.reloadAllTimelines()
                    status = "Design saved to your Home Screen widget."
                } label: {
                    Text("+  Save widget design")
                        .font(.system(size: 12, weight: .semibold))
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .background(ink)
                        .foregroundStyle(paper)
                }
                if !status.isEmpty {
                    Text(status)
                        .font(.custom("DMMono-Regular", size: 10))
                        .foregroundStyle(.secondary)
                }
            }
            .padding(22)
        }
        .background(paper)
    }

    private var clockControls: some View {
        VStack(spacing: 22) {
            group("Show on widget") {
                Toggle("Clock", isOn: $design.clock)
                Toggle("Date", isOn: $design.date)
                Toggle("Weather", isOn: $design.weather)
            }
            group("Clock style") {
                segmented(["24 HOUR", "12 HOUR"], selection: Binding(
                    get: { design.clockFormat == "24" ? 0 : 1 },
                    set: { design.clockFormat = $0 == 0 ? "24" : "12" }
                ))
                segmented(["MONO", "SANS", "BOLD"], selection: Binding(
                    get: { ["mono", "sans", "bold"].firstIndex(of: design.clockFont) ?? 0 },
                    set: { design.clockFont = ["mono", "sans", "bold"][$0] }
                ))
                segmented(["LEFT", "CENTER"], selection: Binding(
                    get: { design.clockAlign == "left" ? 0 : 1 },
                    set: { design.clockAlign = $0 == 0 ? "left" : "center" }
                ))
                Toggle("Seconds", isOn: $design.clockSeconds)
                Toggle("Blink colon (web preview)", isOn: $design.clockBlink)
            }
        }
    }

    private var notesControls: some View {
        group("Your note") {
            TextField("Title", text: $design.noteTitle)
                .padding(10)
                .background(Color(hex: "F7F7F4")!)
                .border(Color(hex: "DCDDD7")!, width: 1)
            TextEditor(text: $design.noteBody)
                .frame(minHeight: 120)
                .padding(6)
                .background(Color(hex: "F7F7F4")!)
                .border(Color(hex: "DCDDD7")!, width: 1)
            Toggle("Show title", isOn: $design.noteShowTitle)
        }
    }

    private var calendarControls: some View {
        group("Up next") {
            Button("Allow calendar access") {
                CalendarReader.requestAccess { granted in
                    DispatchQueue.main.async {
                        status = granted ? "Calendar access enabled." : "Calendar access denied — using preview events."
                    }
                }
            }
            .font(.system(size: 11, weight: .semibold))
            ForEach($design.events) { $ev in
                HStack(spacing: 6) {
                    TextField("09:00", text: $ev.time)
                        .frame(width: 68)
                    TextField("Event title", text: $ev.title)
                }
                .font(.system(size: 12))
                .padding(8)
                .background(Color(hex: "F7F7F4")!)
                .border(Color(hex: "DCDDD7")!, width: 1)
            }
            Toggle("Show date header", isOn: $design.calHeader)
        }
    }

    private var timerControls: some View {
        group("Countdown") {
            HStack(spacing: 12) {
                TextField("Min", value: Binding(
                    get: { Int(design.timerDurationMs / 60000) },
                    set: { v in setDuration(min: v ?? 0, sec: Int(design.timerDurationMs % 60000 / 1000)) }
                ), formatter: NumberFormatter())
                .keyboardType(.numberPad)
                .frame(width: 70)
                .padding(9)
                .background(Color(hex: "F7F7F4")!)
                TextField("Sec", value: Binding(
                    get: { Int(design.timerDurationMs % 60000 / 1000) },
                    set: { v in setDuration(min: Int(design.timerDurationMs / 60000), sec: v ?? 0) }
                ), formatter: NumberFormatter())
                .keyboardType(.numberPad)
                .frame(width: 70)
                .padding(9)
                .background(Color(hex: "F7F7F4")!)
            }
            HStack(spacing: 8) {
                Button("START") { DotformStore.updateTimer("start") }
                Button("PAUSE") { DotformStore.updateTimer("pause") }
                Button("RESET") { DotformStore.updateTimer("reset") }
            }
            .font(.custom("DMMono-Regular", size: 10))
            Toggle("Show label", isOn: $design.timerLabel)
        }
    }

    private var pixelControls: some View {
        group("Pixel canvas · 16 × 16") {
            let cols = Array(repeating: GridItem(.fixed(10), spacing: 1), count: 16)
            LazyVGrid(columns: cols, spacing: 1) {
                ForEach(0..<256, id: \.self) { i in
                    Button {
                        design.pixelGrid[i] = design.pixelGrid[i] == pixelColor ? "" : pixelColor
                    } label: {
                        Rectangle()
                            .fill(Color(hex: design.pixelGrid[i]) ?? .clear)
                    }
                    .frame(width: 10, height: 10)
                }
            }
            .padding(5)
            .background(ink)

            HStack(spacing: 8) {
                ForEach(palette, id: \.self) { hex in
                    Button {
                        pixelColor = hex
                    } label: {
                        Circle().fill(Color(hex: hex) ?? .gray).frame(width: 20, height: 20)
                            .overlay(Circle().stroke(ink, lineWidth: pixelColor == hex ? 2 : 0))
                    }
                }
            }
            HStack(spacing: 8) {
                Button("CLEAR") {
                    design.pixelGrid = Array(repeating: "", count: 256)
                }
                PhotosPicker(selection: $selectedPhoto, matching: .images) {
                    Text("UPLOAD IMAGE")
                }
            }
            .font(.custom("DMMono-Regular", size: 10))
            .onChange(of: selectedPhoto) { _, item in
                Task {
                    guard let data = try? await item?.loadTransferable(type: Data.self),
                          let image = UIImage(data: data),
                          let grid = pixelate(image)
                    else { return }
                    design.pixelGrid = grid
                }
            }
        }
    }

    private func pixelate(_ image: UIImage) -> [String]? {
        let size = CGSize(width: 16, height: 16)
        let side = min(image.size.width, image.size.height)
        let crop = CGRect(x: (image.size.width - side) / 2, y: (image.size.height - side) / 2, width: side, height: side)
        guard let cg = image.cgImage?.cropping(to: crop) else { return nil }
        let cs = CGColorSpaceCreateDeviceRGB()
        guard let ctx = CGContext(data: nil, width: 16, height: 16, bitsPerComponent: 8, bytesPerRow: 64, space: cs, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)
        else { return nil }
        ctx.interpolationQuality = .none
        ctx.draw(cg, in: CGRect(origin: .zero, size: size))
        guard let data = ctx.data else { return nil }
        var out: [String] = []
        for i in 0..<256 {
            let o = i * 4
            let alpha = data[o + 3]
            out.append(alpha < 64 ? "" : String(format: "#%02x%02x%02x", data[o], data[o + 1], data[o + 2]))
        }
        return out
    }

    private func setDuration(min: Int, sec: Int) {
        design.timerDurationMs = Int64(max(0, min) * 60 + max(0, min(59, sec))) * 1000
        design.timerRemainingMs = design.timerDurationMs
        design.timerRunning = false
        design.timerEndsAt = 0
    }

    private func segmented(_ labels: [String], selection: Binding<Int>) -> some View {
        HStack(spacing: 6) {
            ForEach(labels.indices, id: \.self) { i in
                Button {
                    selection.wrappedValue = i
                } label: {
                    Text(labels[i])
                        .font(.custom("DMMono-Regular", size: 9))
                        .frame(maxWidth: .infinity, minHeight: 30)
                        .background(selection.wrappedValue == i ? ink : Color(hex: "F7F7F4")!)
                        .foregroundStyle(selection.wrappedValue == i ? (Color(hex: design.accent) ?? .white) : .secondary)
                }
            }
        }
    }

    private func group<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(title.uppercased())
                .font(.custom("DMMono-Regular", size: 10))
                .foregroundStyle(.secondary)
            content()
        }
        .padding(.bottom, 14)
        .overlay(alignment: .bottom) {
            Rectangle().frame(height: 1).foregroundStyle(Color(hex: "DCDDD7")!)
        }
    }
}
