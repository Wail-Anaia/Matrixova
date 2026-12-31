import 'package:flutter/foundation.dart';
import '../../../core/errors/api_exception.dart';
import '../data/billing_repository.dart';
import '../domain/billing_models.dart';

class BillingController extends ChangeNotifier {
  final BillingRepository _repository;

  List<InvoiceModel> _invoices = const [];
  List<PaymentModel> _payments = const [];
  InvoiceModel? _selectedInvoice;
  List<PaymentModel> _selectedInvoicePayments = const [];
  String _statusFilter = '';
  bool _isLoading = false;
  String? _errorMessage;

  BillingController({required BillingRepository repository})
      : _repository = repository;

  List<InvoiceModel> get invoices => _invoices;
  List<PaymentModel> get payments => _payments;
  InvoiceModel? get selectedInvoice => _selectedInvoice;
  List<PaymentModel> get selectedInvoicePayments => _selectedInvoicePayments;
  String get statusFilter => _statusFilter;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;

  Future<void> loadBillingData({String? customerId, String? statusFilter}) async {
    if (statusFilter != null) {
      _statusFilter = statusFilter;
    }
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final invFuture = _repository.searchInvoices(
        customerId: customerId,
        status: _statusFilter.isNotEmpty ? _statusFilter : null,
      );
      final payFuture = _repository.searchPayments(customerId: customerId);
      final results = await Future.wait([invFuture, payFuture]);
      _invoices = (results[0] as dynamic).items as List<InvoiceModel>;
      _payments = (results[1] as dynamic).items as List<PaymentModel>;
    } on ApiException catch (e) {
      _errorMessage = e.message;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> selectInvoice(String invoiceId) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final detail = await _repository.getInvoiceById(invoiceId);
      final invoicePayments = await _repository.getPaymentsByInvoice(invoiceId);
      _selectedInvoice = detail;
      _selectedInvoicePayments = invoicePayments;
    } on ApiException catch (e) {
      _errorMessage = e.message;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  void reset() {
    _invoices = const [];
    _payments = const [];
    _selectedInvoice = null;
    _selectedInvoicePayments = const [];
    _statusFilter = '';
    _errorMessage = null;
    notifyListeners();
  }
}
