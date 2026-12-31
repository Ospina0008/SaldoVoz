enum VoiceServiceState {
  stopped,
  listeningWakeWord,
  recordingCommand,
  processingGemini,
  error,
}

class VoiceServiceStatus {
  const VoiceServiceStatus({
    this.state = VoiceServiceState.stopped,
    this.message = 'OpenWakeWord apagado',
    this.wakeWordLabel = 'Hey Jarvis',
  });

  final VoiceServiceState state;
  final String message;
  final String wakeWordLabel;

  bool get isActive => state != VoiceServiceState.stopped;
  bool get isBusy =>
      state == VoiceServiceState.recordingCommand ||
      state == VoiceServiceState.processingGemini;

  VoiceServiceStatus copyWith({
    VoiceServiceState? state,
    String? message,
    String? wakeWordLabel,
  }) {
    return VoiceServiceStatus(
      state: state ?? this.state,
      message: message ?? this.message,
      wakeWordLabel: wakeWordLabel ?? this.wakeWordLabel,
    );
  }

  static VoiceServiceState parseState(String? raw) {
    switch (raw) {
      case 'LISTENING_WAKE_WORD':
        return VoiceServiceState.listeningWakeWord;
      case 'RECORDING_COMMAND':
        return VoiceServiceState.recordingCommand;
      case 'PROCESSING_GEMINI':
        return VoiceServiceState.processingGemini;
      case 'ERROR':
        return VoiceServiceState.error;
      default:
        return VoiceServiceState.stopped;
    }
  }
}
