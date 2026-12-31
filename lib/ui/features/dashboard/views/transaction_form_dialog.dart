import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../../../domain/models/transaction_item.dart';
import '../../../core/app_theme.dart';

class TransactionFormResult {
  const TransactionFormResult({
    required this.type,
    required this.amount,
    required this.category,
    required this.description,
    required this.date,
  });

  final String type;
  final double amount;
  final String category;
  final String description;
  final DateTime date;
}

class TransactionFormDialog extends StatefulWidget {
  const TransactionFormDialog({
    super.key,
    required this.initialDate,
    required this.initialType,
    this.editingTransaction,
  });

  final DateTime initialDate;
  final String initialType;
  final TransactionItem? editingTransaction;

  @override
  State<TransactionFormDialog> createState() => _TransactionFormDialogState();
}

class _TransactionFormDialogState extends State<TransactionFormDialog> {
  late String _selectedType;
  late DateTime _selectedDate;
  late final TextEditingController _amountController;
  late final TextEditingController _categoryController;
  late final TextEditingController _descriptionController;

  bool get _isEditMode => widget.editingTransaction != null;
  bool get _isAnySaving =>
      _selectedType == TransactionTypes.priorSaving ||
      _selectedType == TransactionTypes.savingFromBalance;

  List<String> _categoriesFor(String type) {
    switch (type) {
      case TransactionTypes.income:
        return const [
          'Salario',
          'Freelance',
          'Ventas',
          'Negocio',
          'Regalo',
          'Otros',
        ];
      case TransactionTypes.priorSaving:
        return const [
          'Ahorro previo',
          'Alcancía',
          'Fondo emergencia',
          'Cuenta ahorros',
          'Inversión',
        ];
      case TransactionTypes.savingFromBalance:
        return const [
          'Ahorro de sueldo',
          'Meta',
          'Fondo emergencia',
          'Inversión',
          'Alcancía',
        ];
      default:
        return const [
          'Alimentación',
          'Transporte',
          'Hogar',
          'Servicios',
          'Compras',
          'Salud',
          'Ocio',
          'Educación',
          'Otros',
        ];
    }
  }

  @override
  void initState() {
    super.initState();
    final existing = widget.editingTransaction;
    _selectedType = existing?.type ?? widget.initialType;
    _selectedDate = widget.initialDate;

    final initialAmount = existing == null
        ? ''
        : (existing.amount % 1 == 0
            ? existing.amount.toInt().toString()
            : existing.amount.toString());

    _amountController = TextEditingController(text: initialAmount);
    _categoryController = TextEditingController(
      text: existing?.category ?? _categoriesFor(_selectedType).first,
    );
    _descriptionController = TextEditingController(
      text: existing?.description ?? '',
    );
  }

  @override
  void dispose() {
    _amountController.dispose();
    _categoryController.dispose();
    _descriptionController.dispose();
    super.dispose();
  }

  void _switchType(String newType) {
    final oldDefaults = _categoriesFor(_selectedType);
    final currentCat = _categoryController.text.trim();
    setState(() {
      _selectedType = newType;
      if (!_isEditMode ||
          oldDefaults.any(
            (c) => c.toLowerCase() == currentCat.toLowerCase(),
          )) {
        _categoryController.text = _categoriesFor(newType).first;
      }
    });
  }

  Color get _accentColor {
    switch (_selectedType) {
      case TransactionTypes.income:
        return AppColors.emeraldIncome;
      case TransactionTypes.savingFromBalance:
        return AppColors.tealSaving;
      case TransactionTypes.priorSaving:
        return AppColors.goldSaving;
      default:
        return AppColors.coralExpense;
    }
  }

  String get _dialogTitle {
    if (_isEditMode) {
      switch (_selectedType) {
        case TransactionTypes.savingFromBalance:
          return 'Editar Ahorro de Saldo';
        case TransactionTypes.priorSaving:
          return 'Editar Ahorro Previo';
        case TransactionTypes.income:
          return 'Editar Ingreso';
        default:
          return 'Editar Gasto';
      }
    }
    switch (_selectedType) {
      case TransactionTypes.savingFromBalance:
        return 'Pasar Saldo al Ahorro';
      case TransactionTypes.priorSaving:
        return 'Agregar Ahorro Previo';
      case TransactionTypes.income:
        return 'Registrar Ingreso';
      default:
        return 'Registrar Gasto';
    }
  }

  @override
  Widget build(BuildContext context) {
    final isoDate = DateFormat('yyyy-MM-dd').format(_selectedDate);
    final now = DateTime.now();
    final isToday = _selectedDate.year == now.year &&
        _selectedDate.month == now.month &&
        _selectedDate.day == now.day;
    final quickCategories = _categoriesFor(_selectedType);

    return AlertDialog(
      backgroundColor: AppColors.cardSurface,
      surfaceTintColor: Colors.transparent,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      title: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            _dialogTitle,
            style: const TextStyle(
              fontWeight: FontWeight.w800,
              fontSize: 18,
              color: AppColors.textPrimary,
            ),
          ),
          const SizedBox(height: 6),
          Row(
            children: [
              IconButton(
                onPressed: () => setState(() {
                  _selectedDate =
                      _selectedDate.subtract(const Duration(days: 1));
                }),
                visualDensity: VisualDensity.compact,
                constraints: const BoxConstraints(minWidth: 28, minHeight: 28),
                padding: EdgeInsets.zero,
                icon: const Icon(Icons.chevron_left_rounded, size: 20),
              ),
              Text(
                isoDate,
                style: const TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                  color: AppColors.textPrimary,
                ),
              ),
              IconButton(
                onPressed: () => setState(() {
                  _selectedDate = _selectedDate.add(const Duration(days: 1));
                }),
                visualDensity: VisualDensity.compact,
                constraints: const BoxConstraints(minWidth: 28, minHeight: 28),
                padding: EdgeInsets.zero,
                icon: const Icon(Icons.chevron_right_rounded, size: 20),
              ),
              if (!isToday) ...[
                const SizedBox(width: 6),
                InkWell(
                  borderRadius: BorderRadius.circular(8),
                  onTap: () => setState(() {
                    _selectedDate = DateTime(now.year, now.month, now.day);
                  }),
                  child: Container(
                    padding:
                        const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                    decoration: BoxDecoration(
                      color: AppColors.emeraldSoft,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: const Text(
                      'Hoy',
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        color: AppColors.emeraldIncome,
                      ),
                    ),
                  ),
                ),
              ],
            ],
          ),
        ],
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            // Selector de tipo principal: Gasto | Ingreso | Ahorro
            Row(
              children: [
                Expanded(
                  child: _TypePill(
                    label: 'Gasto',
                    selected: _selectedType == TransactionTypes.expense,
                    color: AppColors.coralExpense,
                    onTap: () => _switchType(TransactionTypes.expense),
                  ),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: _TypePill(
                    label: 'Ingreso',
                    selected: _selectedType == TransactionTypes.income,
                    color: AppColors.emeraldIncome,
                    onTap: () => _switchType(TransactionTypes.income),
                  ),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: _TypePill(
                    label: 'Ahorro',
                    selected: _isAnySaving,
                    color: _selectedType == TransactionTypes.savingFromBalance
                        ? AppColors.tealSaving
                        : AppColors.goldSaving,
                    onTap: () {
                      if (!_isAnySaving) {
                        _switchType(TransactionTypes.savingFromBalance);
                      }
                    },
                  ),
                ),
              ],
            ),
            if (_isAnySaving) ...[
              const SizedBox(height: 8),
              Row(
                children: [
                  Expanded(
                    child: _TypePill(
                      label: 'Desde mi saldo',
                      selected:
                          _selectedType == TransactionTypes.savingFromBalance,
                      color: AppColors.tealSaving,
                      onTap: () =>
                          _switchType(TransactionTypes.savingFromBalance),
                    ),
                  ),
                  const SizedBox(width: 6),
                  Expanded(
                    child: _TypePill(
                      label: 'Ahorro previo',
                      selected: _selectedType == TransactionTypes.priorSaving,
                      color: AppColors.goldSaving,
                      onTap: () => _switchType(TransactionTypes.priorSaving),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Container(
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: _selectedType == TransactionTypes.savingFromBalance
                      ? AppColors.tealSoft
                      : AppColors.goldSoft,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: _selectedType == TransactionTypes.savingFromBalance
                        ? AppColors.tealBorder
                        : AppColors.goldBorder,
                  ),
                ),
                child: Row(
                  children: [
                    Icon(
                      Icons.info_outline_rounded,
                      size: 16,
                      color: _selectedType == TransactionTypes.savingFromBalance
                          ? AppColors.tealSaving
                          : AppColors.goldSaving,
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        _selectedType == TransactionTypes.savingFromBalance
                            ? 'Descuenta de tu Saldo para usar y suma a Mi Ahorro Guardado (sin contarlo como gasto).'
                            : 'Suma a Mi Ahorro Guardado sin descontar ni tocar tu Saldo para usar.',
                        style: TextStyle(
                          fontSize: 11,
                          color: _selectedType ==
                                  TransactionTypes.savingFromBalance
                              ? const Color(0xFF115E59)
                              : AppColors.goldDark,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ],
            const SizedBox(height: 12),
            TextField(
              controller: _amountController,
              keyboardType:
                  const TextInputType.numberWithOptions(decimal: true),
              decoration: InputDecoration(
                labelText: 'Monto (\$)',
                hintText: '0.00',
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(12),
                ),
              ),
            ),
            const SizedBox(height: 10),
            SizedBox(
              height: 38,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: quickCategories.length,
                separatorBuilder: (_, __) => const SizedBox(width: 6),
                itemBuilder: (context, index) {
                  final cat = quickCategories[index];
                  final selected = _categoryController.text
                          .trim()
                          .toLowerCase() ==
                      cat.toLowerCase();
                  return ChoiceChip(
                    label: Text(cat, style: const TextStyle(fontSize: 12)),
                    selected: selected,
                    selectedColor: _accentColor.withValues(alpha: 0.16),
                    labelStyle: TextStyle(
                      color: selected ? _accentColor : AppColors.textPrimary,
                      fontWeight:
                          selected ? FontWeight.w700 : FontWeight.w500,
                    ),
                    onSelected: (_) {
                      setState(() {
                        _categoryController.text = cat;
                      });
                    },
                  );
                },
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _categoryController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: 'Categoría',
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(12),
                ),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _descriptionController,
              decoration: InputDecoration(
                labelText: 'Descripción (opcional)',
                hintText: switch (_selectedType) {
                  TransactionTypes.savingFromBalance =>
                    'Ej. Apartado de mi sueldo',
                  TransactionTypes.priorSaving =>
                    'Ej. Dinero ahorrado en efectivo',
                  TransactionTypes.income => 'Ej. Pago de quincena',
                  _ => 'Ej. Almuerzo o transporte',
                },
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(12),
                ),
              ),
            ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text(
            'Cancelar',
            style: TextStyle(color: AppColors.textSecondary),
          ),
        ),
        FilledButton(
          style: FilledButton.styleFrom(
            backgroundColor: _accentColor,
            foregroundColor: Colors.white,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(10),
            ),
          ),
          onPressed: () {
            final parsed = double.tryParse(
                  _amountController.text.trim().replaceAll(',', '.'),
                ) ??
                0.0;
            if (parsed <= 0) return;
            Navigator.of(context).pop(
              TransactionFormResult(
                type: _selectedType,
                amount: parsed,
                category: _categoryController.text,
                description: _descriptionController.text,
                date: _selectedDate,
              ),
            );
          },
          child: Text(
            _isEditMode ? 'Guardar cambios' : 'Guardar',
            style: const TextStyle(fontWeight: FontWeight.w700),
          ),
        ),
      ],
    );
  }
}

class _TypePill extends StatelessWidget {
  const _TypePill({
    required this.label,
    required this.selected,
    required this.color,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final Color color;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: selected ? color : AppColors.surfaceCanvas,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(10),
        side: selected
            ? BorderSide.none
            : const BorderSide(color: AppColors.cardOutline),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 9, horizontal: 4),
          child: Text(
            label,
            textAlign: TextAlign.center,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w700,
              color: selected ? Colors.white : AppColors.textSecondary,
            ),
          ),
        ),
      ),
    );
  }
}
