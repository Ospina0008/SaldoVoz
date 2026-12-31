import 'dart:convert';
import 'dart:io';

import 'package:http/http.dart' as http;
import 'package:intl/intl.dart';

import '../../domain/models/transaction_item.dart';

/// Cliente remoto de Gemini (gemini-3.8-flash con fallback a gemini-flash-latest)
/// que recibe el clip AAC (.m4a a 32 kbps) grabado tras OpenWakeWord y extrae
/// un JSON estructurado listo para guardar en SQLite.
class GeminiExtractorService {
  GeminiExtractorService({http.Client? client})
      : _client = client ?? http.Client();

  static const String _compiledApiKey =
      String.fromEnvironment('GEMINI_API_KEY', defaultValue: '');

  static const List<String> _candidateModels = [
    'gemini-flash-lite-latest',
    'gemini-3.8-flash',
    'gemini-flash-latest',
  ];

  final http.Client _client;

  Future<TransactionItem> extractFromAudioFile(File audioFile) async {
    final apiKey = _compiledApiKey.trim();
    if (apiKey.isEmpty) {
      throw StateError(
        'Falta GEMINI_API_KEY en la compilación. Agrégala en GitHub Secrets.',
      );
    }

    if (!await audioFile.exists() || await audioFile.length() < 256) {
      throw ArgumentError('El clip de audio está vacío o es demasiado corto.');
    }

    final audioBytes = await audioFile.readAsBytes();
    final base64Audio = base64Encode(audioBytes);

    final now = DateTime.now();
    final isoFormatter = DateFormat('yyyy-MM-dd');
    final dayNameFormatter = DateFormat('EEEE', 'es_ES');
    final isoToday = isoFormatter.format(now);
    final todayDayName = dayNameFormatter.format(now);

    final recentDaysRef = List.generate(8, (daysAgo) {
      final d = now.subtract(Duration(days: daysAgo));
      final dayName = dayNameFormatter.format(d);
      final label = switch (daysAgo) {
        0 => 'hoy ($dayName)',
        1 => 'ayer ($dayName)',
        2 => 'anteayer ($dayName)',
        _ => '$dayName pasado',
      };
      return '$label = ${isoFormatter.format(d)}';
    }).join(', ');

    final systemPrompt = '''
Eres un asistente experto en finanzas personales.
Escucha el audio del usuario y extrae los datos de la transacción financiera en JSON estricto.

CONTEXTO TEMPORAL DEL DISPOSITIVO:
- Fecha actual del dispositivo: $isoToday ($todayDayName).
- Referencia de días recientes: $recentDaysRef.

REGLAS ESTRICTAS:
1. Si no menciona fecha, usa "$isoToday".
2. Resuelve fechas relativas ("hoy", "ayer", "el martes pasado", etc.) al formato YYYY-MM-DD.
3. Usa "GASTO" para compras o pagos ("gasté", "pagué", "compré").
4. Usa "INGRESO" para sueldos, cobros o ventas ("recibí", "me pagaron", "cobré").
5. Usa "AHORRO_DESDE_SALDO" si dice que apartó o pasó dinero de su sueldo al ahorro ("pasé al ahorro", "ahorré de mi sueldo", "metí al ahorro").
6. Usa "AHORRO" si dice que ya tenía ese ahorro previo aparte ("tenía ahorrado", "ahorro previo").
7. Asigna una categoría concisa en español (Alimentación, Transporte, Hogar, Servicios, Compras, Salud, Ocio, Salario, Negocios, Ahorro previo, Ahorro de sueldo, Otros).
8. Si es silencio, ruido o no contiene un monto válido, devuelve isValidTransaction = false y amount = 0.
''';

    final body = <String, Object?>{
      'system_instruction': {
        'parts': [
          {'text': systemPrompt},
        ],
      },
      'contents': [
        {
          'role': 'user',
          'parts': [
            {
              'inline_data': {
                'mime_type': 'audio/mp4',
                'data': base64Audio,
              },
            },
            {
              'text':
                  'Extrae la transacción financiera de este audio siguiendo el esquema JSON.',
            },
          ],
        },
      ],
      'generationConfig': {
        'temperature': 0.1,
        'responseMimeType': 'application/json',
        'responseSchema': {
          'type': 'OBJECT',
          'properties': {
            'isValidTransaction': {'type': 'BOOLEAN'},
            'type': {
              'type': 'STRING',
              'enum': [
                TransactionTypes.expense,
                TransactionTypes.income,
                TransactionTypes.priorSaving,
                TransactionTypes.savingFromBalance,
              ],
            },
            'amount': {'type': 'NUMBER'},
            'category': {'type': 'STRING'},
            'description': {'type': 'STRING'},
            'date': {'type': 'STRING'},
          },
          'required': [
            'isValidTransaction',
            'type',
            'amount',
            'category',
            'description',
            'date',
          ],
        },
      },
    };

    final encodedBody = jsonEncode(body);
    http.Response? response;

    for (final model in _candidateModels) {
      final uri = Uri.https(
        'generativelanguage.googleapis.com',
        '/v1beta/models/$model:generateContent',
        {'key': apiKey},
      );
      response = await _client
          .post(
            uri,
            headers: const {'Content-Type': 'application/json'},
            body: encodedBody,
          )
          .timeout(const Duration(seconds: 45));

      if (response.statusCode != 404) {
        break;
      }
    }

    if (response == null) {
      throw StateError('No se recibió respuesta de Gemini.');
    }

    if (response.statusCode < 200 || response.statusCode >= 300) {
      final snippet = response.body.length > 220
          ? response.body.substring(0, 220)
          : response.body;
      throw StateError('Error HTTP ${response.statusCode} de Gemini: $snippet');
    }

    final decoded = jsonDecode(response.body) as Map<String, dynamic>;
    final candidates = decoded['candidates'] as List<dynamic>?;
    final firstCandidate =
        (candidates != null && candidates.isNotEmpty) ? candidates.first : null;
    final parts = firstCandidate?['content']?['parts'] as List<dynamic>?;
    String? rawJson;
    if (parts != null) {
      for (final part in parts) {
        final text = part['text'] as String?;
        if (text != null && text.trim().isNotEmpty) {
          rawJson = text.trim();
          break;
        }
      }
    }

    if (rawJson == null) {
      throw StateError('Gemini devolvió una respuesta vacía.');
    }

    final parsed = jsonDecode(rawJson) as Map<String, dynamic>;
    final isValid = parsed['isValidTransaction'] as bool? ?? false;
    final amount = (parsed['amount'] as num?)?.toDouble() ?? 0.0;

    if (!isValid || amount <= 0.0) {
      throw ArgumentError(
        'No se detectó un movimiento financiero válido con monto en el audio.',
      );
    }

    final rawType = (parsed['type'] as String? ?? TransactionTypes.expense)
        .trim()
        .toUpperCase();
    final validType = const {
      TransactionTypes.expense,
      TransactionTypes.income,
      TransactionTypes.priorSaving,
      TransactionTypes.savingFromBalance,
    }.contains(rawType)
        ? rawType
        : TransactionTypes.expense;

    final rawDate = (parsed['date'] as String? ?? '').trim();
    final safeDate = RegExp(r'^\d{4}-\d{2}-\d{2}$').hasMatch(rawDate)
        ? rawDate
        : isoToday;

    final category = (parsed['category'] as String? ?? '').trim();
    final description = (parsed['description'] as String? ?? '').trim();

    return TransactionItem(
      type: validType,
      amount: amount,
      category: category.isEmpty ? 'General' : category,
      description: description.isEmpty ? 'Movimiento por voz' : description,
      date: safeDate,
    );
  }
}
