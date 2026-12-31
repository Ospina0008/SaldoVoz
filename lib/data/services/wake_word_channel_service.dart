import 'dart:async';

import 'package:flutter/services.dart';

/// Puente PlatformChannel hacia el servicio nativo Android que ejecuta
/// OpenWakeWord (ONNX Runtime) 100% offline y el grabador AAC con VAD RMS.
class WakeWordChannelService {
  static const MethodChannel _methods =
      MethodChannel('com.voicefinance.app/wake_word_methods');
  static const EventChannel _events =
      EventChannel('com.voicefinance.app/wake_word_events');

  Stream<Map<String, dynamic>>? _eventStream;

  Stream<Map<String, dynamic>> get events {
    _eventStream ??= _events.receiveBroadcastStream().map((event) {
      if (event is Map) {
        return event.map((key, value) => MapEntry(key.toString(), value));
      }
      return <String, dynamic>{};
    });
    return _eventStream!;
  }

  Future<bool> startWakeWordService() async {
    final result = await _methods.invokeMethod<bool>('startWakeWordService');
    return result ?? false;
  }

  Future<void> stopWakeWordService() async {
    await _methods.invokeMethod<void>('stopWakeWordService');
  }

  Future<bool> recordCommandNow() async {
    final result = await _methods.invokeMethod<bool>('recordCommandNow');
    return result ?? false;
  }

  Future<void> showResultNotification({
    required String title,
    required String message,
  }) async {
    await _methods.invokeMethod<void>('showResultNotification', {
      'title': title,
      'message': message,
    });
  }

  Future<Map<String, dynamic>> getCurrentStatus() async {
    final result = await _methods.invokeMethod<Map<Object?, Object?>>(
      'getCurrentStatus',
    );
    if (result == null) return <String, dynamic>{};
    return result.map((k, v) => MapEntry(k.toString(), v));
  }
}
