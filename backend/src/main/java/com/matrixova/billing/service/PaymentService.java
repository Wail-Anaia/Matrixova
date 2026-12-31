package com.matrixova.billing.service;

import com.matrixova.billing.domain.*;
import com.matrixova.billing.dto.*;
import com.matrixova.billing.provider.PaymentProvider;
import com.matrixova.billing.provider.PaymentProviderRegistry;
import com.matrixova.billing.provider.dto.PaymentExecutionRequest;
import com.matrixova.billing.provider.dto.PaymentExecutionResult;
import com.matrixova.billing.repository.InvoiceRepository;
import com.matrixova.billing.repository.PaymentAttemptRepository;
import com.matrixova.billing.repository.PaymentRepository;
import com.matrixova.billing.repository.PaymentSpecifications;
import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
import com.matrixova.shared.sequence.service.SequenceGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Transactional
    public PaymentDto processPayment(ProcessPaymentRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();

        // 1. Idempotency Check
        Optional<PaymentAttempt> existingAttemptOpt = paymentAttemptRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingAttemptOpt.isPresent()) {
            PaymentAttempt existingAttempt = existingAttemptOpt.get();
            if (existingAttempt.getPayment() != null) {
                log.info("Idempotent hit: returning existing payment {} for idempotency key {}",
                    existingAttempt.getPayment().getId(), request.getIdempotencyKey());
                return mapToDto(existingAttempt.getPayment());
            } else {
                throw new BusinessException(
                    "A payment attempt with this idempotency key already failed or is pending: " + existingAttempt.getErrorMessage(),
                    "IDEMPOTENCY_KEY_REUSED",
                    HttpStatus.CONFLICT
                );
            }
        }

        // 2. Validate Invoice
        Invoice invoice = invoiceRepository.findByOrganizationIdAndId(organizationId, request.getInvoiceId())
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", request.getInvoiceId()));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessException("Invoice is already fully paid", "INVOICE_ALREADY_PAID", HttpStatus.BAD_REQUEST);
        }
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw new BusinessException("Cannot process payment for a voided invoice", "INVOICE_VOID", HttpStatus.BAD_REQUEST);
        }

        BigDecimal paymentAmount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal remainingBalance = invoice.getRemainingBalance();

        if (paymentAmount.compareTo(remainingBalance) > 0) {
            throw new BusinessException(
                String.format("Payment amount (%s) exceeds invoice remaining balance (%s)", paymentAmount, remainingBalance),
                "PAYMENT_AMOUNT_EXCEEDS_BALANCE",
                HttpStatus.BAD_REQUEST
            );
        }

        // 3. Customer Info
        Customer customer = customerRepository.findByOrganizationIdAndId(organizationId, invoice.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer", invoice.getCustomerId()));

        // 4. Resolve Provider and Execute
        PaymentProvider provider = providerRegistry.getProvider(request.getPaymentMethod());

        PaymentExecutionRequest execRequest = PaymentExecutionRequest.builder()
            .organizationId(organizationId)
            .invoiceId(invoice.getId())
            .customerId(customer.getId())
            .amount(paymentAmount)
            .currency(invoice.getCurrency())
            .paymentMethod(request.getPaymentMethod())
            .idempotencyKey(request.getIdempotencyKey())
            .customerEmail(customer.getEmail())
            .description("Payment for Invoice " + invoice.getInvoiceNumber())
            .build();

        PaymentExecutionResult result;
        try {
            result = provider.processPayment(execRequest);
        } catch (Exception e) {
            log.error("Payment provider error executing payment for invoice {}", invoice.getId(), e);
            result = PaymentExecutionResult.failed(provider.getProviderName(), "PROVIDER_ERROR", e.getMessage(), null);
        }

        // 5. Record Attempt
        PaymentAttempt attempt = PaymentAttempt.builder()
            .invoiceId(invoice.getId())
            .idempotencyKey(request.getIdempotencyKey())
            .gatewayName(provider.getProviderName())
            .gatewayTransactionId(result.getTransactionId())
            .amount(paymentAmount)
            .currency(invoice.getCurrency())
            .status(result.getStatus())
            .errorCode(result.getErrorCode())
            .errorMessage(result.getErrorMessage())
            .rawGatewayResponse(result.getRawResponse())
            .build();

        if (!result.isSuccessful()) {
            paymentAttemptRepository.save(attempt);
            throw new BusinessException(
                "Payment execution failed: " + result.getErrorMessage(),
                result.getErrorCode() != null ? result.getErrorCode() : "PAYMENT_FAILED",
                HttpStatus.BAD_REQUEST
            );
        }

        // 6. Record Completed Payment
        String paymentNumber = sequenceGeneratorService.generateNextNumber(organizationId, "PAYMENT", "PAY-");
        Instant now = result.getExecutedAt() != null ? result.getExecutedAt() : Instant.now();

        Payment payment = Payment.builder()
            .invoice(invoice)
            .customerId(customer.getId())
            .paymentNumber(paymentNumber)
            .amount(paymentAmount)
            .currency(invoice.getCurrency())
            .paymentMethod(request.getPaymentMethod())
            .status(PaymentStatus.SUCCEEDED)
            .paidAt(now)
            .receiptUrl(result.getReceiptUrl())
            .notes(request.getNotes())
            .build();
        payment.setOrganizationId(organizationId);

        payment.addAttempt(attempt);
        Payment savedPayment = paymentRepository.save(payment);

        // 7. Update Invoice State
        invoice.setPaidAmount(invoice.getPaidAmount().add(paymentAmount).setScale(2, RoundingMode.HALF_UP));
        if (invoice.isFullyPaid()) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
        invoiceRepository.save(invoice);

        log.info("Successfully processed payment {} ({}) of {} {} for invoice {} (new status: {})",
            savedPayment.getPaymentNumber(), savedPayment.getId(), paymentAmount, invoice.getCurrency(),
            invoice.getInvoiceNumber(), invoice.getStatus());

        return mapToDto(savedPayment);
    }

    @Transactional(readOnly = true)
    public PaymentDto getPaymentById(UUID id) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Payment payment = paymentRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Payment", id));
        return mapToDto(payment);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentDto> searchPayments(PaymentSearchCriteria criteria, Pageable pageable) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Specification<Payment> spec = PaymentSpecifications.withSearchCriteria(organizationId, criteria);
        Page<Payment> page = paymentRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(this::mapToDto));
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> getPaymentsByInvoiceId(UUID invoiceId) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        // Verify invoice belongs to tenant
        invoiceRepository.findByOrganizationIdAndId(organizationId, invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        List<Payment> payments = paymentRepository.findByOrganizationIdAndInvoiceId(organizationId, invoiceId);
        return payments.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public PaymentDto mapToDto(Payment payment) {
        List<PaymentAttemptDto> attemptDtos = payment.getAttempts() != null
            ? payment.getAttempts().stream()
                .map(a -> PaymentAttemptDto.builder()
                    .id(a.getId())
                    .paymentId(payment.getId())
                    .invoiceId(a.getInvoiceId())
                    .idempotencyKey(a.getIdempotencyKey())
                    .gatewayName(a.getGatewayName())
                    .gatewayTransactionId(a.getGatewayTransactionId())
                    .amount(a.getAmount())
                    .currency(a.getCurrency())
                    .status(a.getStatus())
                    .errorCode(a.getErrorCode())
                    .errorMessage(a.getErrorMessage())
                    .rawGatewayResponse(a.getRawGatewayResponse())
                    .attemptedAt(a.getAttemptedAt())
                    .build())
                .collect(Collectors.toList())
            : List.of();

        return PaymentDto.builder()
            .id(payment.getId())
            .organizationId(payment.getOrganizationId())
            .invoiceId(payment.getInvoice().getId())
            .customerId(payment.getCustomerId())
            .paymentNumber(payment.getPaymentNumber())
            .amount(payment.getAmount())
            .currency(payment.getCurrency())
            .paymentMethod(payment.getPaymentMethod())
            .status(payment.getStatus())
            .paidAt(payment.getPaidAt())
            .receiptUrl(payment.getReceiptUrl())
            .notes(payment.getNotes())
            .attempts(attemptDtos)
            .createdAt(payment.getCreatedAt())
            .updatedAt(payment.getUpdatedAt())
            .build();
    }
}
