// SpeechBridge — "Say it" on the shopping list: Apple's speech recognition, live words back to Kotlin. Audio is never saved.
// Egyptian Arabic when this iPhone has it, otherwise the nearest Arabic.
// Created by Andrew Abo Alhana — AA
import AVFoundation
import Foundation
import Speech
import Shared

final class SpeechBridge: NSObject, IosSpeechHandler {
    private let engine = AVAudioEngine()
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private var callback: IosSpeechCallback?
    private var text = ""
    private var silence: Timer?

    private func recognizer(_ arabic: Bool) -> SFSpeechRecognizer? {
        let all = SFSpeechRecognizer.supportedLocales()
        for id in arabic ? ["ar-EG", "ar-SA"] : ["en-US"] {
            if let l = all.first(where: { $0.identifier.replacingOccurrences(of: "_", with: "-") == id }) { return SFSpeechRecognizer(locale: l) }
        }
        return all.first { $0.identifier.hasPrefix(arabic ? "ar" : "en") }.flatMap { SFSpeechRecognizer(locale: $0) }
    }

    func isAvailable(arabic: Bool) -> Bool { recognizer(arabic) != nil }

    func start(arabic: Bool, callback: IosSpeechCallback) {
        cancel()
        self.callback = callback; text = ""
        SFSpeechRecognizer.requestAuthorization { status in
            guard status == .authorized else { DispatchQueue.main.async { self.end("denied") }; return }
            AVAudioSession.sharedInstance().requestRecordPermission { ok in
                DispatchQueue.main.async { if ok { self.listen(arabic) } else { self.end("denied") } }
            }
        }
    }

    /// "Done": keep what was heard.
    func stop() { if callback != nil { end(nil) } }

    func cancel() { callback = nil; tearDown() }

    private func listen(_ arabic: Bool) {
        guard callback != nil else { return } // closed while the permission question was open
        guard let r = recognizer(arabic), r.isAvailable else { end("unavailable"); return }
        do {
            let s = AVAudioSession.sharedInstance()
            try s.setCategory(.record, mode: .measurement, options: .duckOthers); try s.setActive(true, options: .notifyOthersOnDeactivation)
            let req = SFSpeechAudioBufferRecognitionRequest(); req.shouldReportPartialResults = true; request = req
            let input = engine.inputNode, format = input.outputFormat(forBus: 0)
            guard format.sampleRate > 0 else { end("unavailable"); return }
            input.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak req] buffer, _ in req?.append(buffer) }
            engine.prepare(); try engine.start()
            task = r.recognitionTask(with: req) { [weak self] result, error in
                DispatchQueue.main.async {
                    guard let self, self.callback != nil, self.request === req else { return }
                    if let result { self.text = result.bestTranscription.formattedString; self.callback?.onPartial(text: self.text); self.restartSilence() }
                    if result?.isFinal == true || error != nil { self.end(self.text.isEmpty ? "nothing" : nil) }
                }
            }
            restartSilence(8)
        } catch { end("unavailable") }
    }

    /// Two quiet seconds after the last word end it.
    private func restartSilence(_ seconds: Double = 2) {
        silence?.invalidate()
        silence = Timer.scheduledTimer(withTimeInterval: seconds, repeats: false) { [weak self] _ in guard let self else { return }; self.end(self.text.isEmpty ? "nothing" : nil) }
    }

    private func end(_ error: String?) {
        let cb = callback, heard = text
        callback = nil; tearDown(); cb?.onEnd(text: heard, error: error)
    }

    private func tearDown() {
        silence?.invalidate(); silence = nil
        if engine.isRunning { engine.stop() }
        if request != nil { engine.inputNode.removeTap(onBus: 0) }
        request?.endAudio(); request = nil; task?.cancel(); task = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }
}
