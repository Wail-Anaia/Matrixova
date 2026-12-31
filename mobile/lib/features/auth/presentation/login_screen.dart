import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../../../l10n/app_localizations.dart';
import 'auth_controller.dart';

class LoginScreen extends StatefulWidget {
  final AuthController authController;
  final String initialApiBaseUrl;
  final Locale currentLocale;
  final ValueChanged<Locale> onLocaleChanged;

  const LoginScreen({
    super.key,
    required this.authController,
    required this.initialApiBaseUrl,
    required this.currentLocale,
    required this.onLocaleChanged,
  });

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _emailCtrl = TextEditingController();
  final _passwordCtrl = TextEditingController();
  late final TextEditingController _apiUrlCtrl;
  bool _obscurePassword = true;
  bool _showAdvanced = false;

  @override
  void initState() {
    super.initState();
    _apiUrlCtrl = TextEditingController(text: widget.initialApiBaseUrl);
  }

  @override
  void dispose() {
    _emailCtrl.dispose();
    _passwordCtrl.dispose();
    _apiUrlCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    await widget.authController.login(
      email: _emailCtrl.text,
      password: _passwordCtrl.text,
      apiBaseUrl: _apiUrlCtrl.text,
    );
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Scaffold(
      appBar: AppBar(
        title: Text(l10n.appTitle),
        actions: [
          PopupMenuButton<Locale>(
            icon: const Icon(Icons.language),
            onSelected: widget.onLocaleChanged,
            itemBuilder: (_) => [
              PopupMenuItem(
                value: const Locale('en'),
                child: Text(l10n.englishLtr),
              ),
              PopupMenuItem(
                value: const Locale('fr'),
                child: Text(l10n.frenchLtr),
              ),
              PopupMenuItem(
                value: const Locale('ar'),
                child: Text(l10n.arabicRtl),
              ),
            ],
          ),
        ],
      ),
      body: ListenableBuilder(
        listenable: widget.authController,
        builder: (context, _) {
          final auth = widget.authController;

          return Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 460),
                child: Card(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: auth.status == AuthStatus.lockedBiometric
                        ? _buildBiometricLock(context, l10n, auth)
                        : _buildLoginForm(context, l10n, auth),
                  ),
                ),
              ),
            ),
          );
        },
      ),
    );
  }

  Widget _buildBiometricLock(
    BuildContext context,
    AppLocalizations l10n,
    AuthController auth,
  ) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        const Icon(Icons.fingerprint, size: 64, color: AppColors.brandPrimary),
        const SizedBox(height: 16),
        Text(
          l10n.biometricUnlock,
          style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                fontWeight: FontWeight.bold,
              ),
          textAlign: TextAlign.center,
        ),
        const SizedBox(height: 8),
        Text(
          l10n.biometricLockSubtitle,
          style: const TextStyle(color: AppColors.textSecondary),
          textAlign: TextAlign.center,
        ),
        if (auth.errorMessage != null) ...[
          const SizedBox(height: 16),
          _ErrorBanner(message: auth.errorMessage!),
        ],
        const SizedBox(height: 24),
        SizedBox(
          width: double.infinity,
          child: FilledButton.icon(
            onPressed: auth.isLoading
                ? null
                : () => auth.unlockWithBiometrics(l10n.biometricReason),
            icon: const Icon(Icons.lock_open),
            label: Text(l10n.biometricUnlock),
          ),
        ),
        const SizedBox(height: 12),
        TextButton(
          onPressed: auth.isLoading ? null : auth.logout,
          child: Text(l10n.logoutButton),
        ),
      ],
    );
  }

  Widget _buildLoginForm(
    BuildContext context,
    AppLocalizations l10n,
    AuthController auth,
  ) {
    return Form(
      key: _formKey,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        mainAxisSize: MainAxisSize.min,
        children: [
          const Align(
            alignment: AlignmentDirectional.centerStart,
            child: CircleAvatar(
              radius: 26,
              backgroundColor: Color(0x226366F1),
              child: Icon(
                Icons.bolt,
                color: AppColors.brandPrimary,
                size: 28,
              ),
            ),
          ),
          const SizedBox(height: 16),
          Text(
            l10n.loginTitle,
            style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.bold,
                ),
          ),
          const SizedBox(height: 6),
          Text(
            l10n.loginSubtitle,
            style: const TextStyle(color: AppColors.textSecondary),
          ),
          if (auth.sessionExpiredNotice) ...[
            const SizedBox(height: 16),
            _ErrorBanner(message: l10n.sessionExpiredMessage),
          ] else if (auth.errorMessage != null) ...[
            const SizedBox(height: 16),
            _ErrorBanner(message: auth.errorMessage!),
          ],
          const SizedBox(height: 20),
          TextFormField(
            controller: _emailCtrl,
            keyboardType: TextInputType.emailAddress,
            autofillHints: const [AutofillHints.email],
            decoration: InputDecoration(
              labelText: l10n.emailLabel,
              prefixIcon: const Icon(Icons.email_outlined),
            ),
            validator: (value) {
              if (value == null || value.trim().isEmpty || !value.contains('@')) {
                return l10n.emailLabel;
              }
              return null;
            },
          ),
          const SizedBox(height: 14),
          TextFormField(
            controller: _passwordCtrl,
            obscureText: _obscurePassword,
            autofillHints: const [AutofillHints.password],
            decoration: InputDecoration(
              labelText: l10n.passwordLabel,
              prefixIcon: const Icon(Icons.lock_outline),
              suffixIcon: IconButton(
                onPressed: () {
                  setState(() {
                    _obscurePassword = !_obscurePassword;
                  });
                },
                icon: Icon(
                  _obscurePassword ? Icons.visibility_off : Icons.visibility,
                ),
              ),
            ),
            validator: (value) {
              if (value == null || value.isEmpty) {
                return l10n.passwordLabel;
              }
              return null;
            },
            onFieldSubmitted: (_) => _submit(),
          ),
          const SizedBox(height: 12),
          Align(
            alignment: AlignmentDirectional.centerStart,
            child: TextButton.icon(
              onPressed: () {
                setState(() {
                  _showAdvanced = !_showAdvanced;
                });
              },
              icon: Icon(
                _showAdvanced ? Icons.expand_less : Icons.tune,
                size: 18,
              ),
              label: Text(l10n.apiEndpointLabel),
            ),
          ),
          if (_showAdvanced) ...[
            const SizedBox(height: 8),
            TextFormField(
              controller: _apiUrlCtrl,
              keyboardType: TextInputType.url,
              decoration: InputDecoration(
                labelText: l10n.apiEndpointLabel,
                prefixIcon: const Icon(Icons.dns_outlined),
              ),
            ),
          ],
          const SizedBox(height: 18),
          FilledButton(
            onPressed: auth.isLoading ? null : _submit,
            style: FilledButton.styleFrom(
              padding: const EdgeInsets.symmetric(vertical: 14),
            ),
            child: auth.isLoading
                ? const SizedBox(
                    height: 20,
                    width: 20,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : Text(l10n.signInButton),
          ),
          const SizedBox(height: 16),
          Text(
            l10n.securityNotice,
            style: const TextStyle(
              color: AppColors.textMuted,
              fontSize: 12,
            ),
          ),
        ],
      ),
    );
  }
}

class _ErrorBanner extends StatelessWidget {
  final String message;

  const _ErrorBanner({required this.message});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: AppColors.statusDanger.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(10),
        border: Border.all(
          color: AppColors.statusDanger.withValues(alpha: 0.4),
        ),
      ),
      child: Row(
        children: [
          const Icon(Icons.error_outline, color: AppColors.statusDanger),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              message,
              style: const TextStyle(color: AppColors.textPrimary),
            ),
          ),
        ],
      ),
    );
  }
}
