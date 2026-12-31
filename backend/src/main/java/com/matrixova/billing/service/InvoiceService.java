package com.matrixova.billing.service;

import com.matrixova.billing.domain.Invoice;
import com.matrixova.billing.domain.InvoiceItem;
import com.matrixova.billing.domain.InvoiceStatus;
import com.matrixova.billing.dto.*;
import com.matrixova.billing.repository.InvoiceItemRepository;
import com.matrixova.billing.repository.InvoiceRepository;
import com.matrixova.billing.repository.InvoiceSpecifications;
import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.plan.domain.Plan;
import com.matrixova.plan.repository.PlanRepository;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
import com.matrixova.shared.sequence.service.SequenceGeneratorService;
import com.matrixova.subscription.domain.Subscription;
import com.matrixova.subscription.repository.SubscriptionRepository;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final CustomerRepository customerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Transactional
    public InvoiceDto createInvoice(CreateInvoiceRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();

        Customer customer = customerRepository.findByOrganizationIdAndId(organizationId, request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));

        if (request.getSubscriptionId() != null) {
            subscriptionRepository.findByOrganizationIdAndId(organizationId, request.getSubscriptionId())
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", request.getSubscriptionId()));
        }

        String invoiceNumber = sequenceGeneratorService.generateNextNumber(organizationId, "INVOICE", "INV-");

        BigDecimal subtotal = BigDecimal.ZERO;
        List<InvoiceItem> items = new ArrayList<>();

        for (CreateInvoiceItemRequest itemReq : request.getItems()) {
            BigDecimal unitPrice = itemReq.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            int qty = itemReq.getQuantity() != null && itemReq.getQuantity() > 0 ? itemReq.getQuantity() : 1;
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(totalPrice);

            InvoiceItem item = InvoiceItem.builder()
                .description(itemReq.getDescription())
                .quantity(qty)
                .unitPrice(unitPrice)
                .totalPrice(totalPrice)
                .build();
            items.add(item);
        }

        BigDecimal taxAmount = request.getTaxAmount() != null
            ? request.getTaxAmount().setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal discountAmount = request.getDiscountAmount() != null
            ? request.getDiscountAmount().setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = subtotal.add(taxAmount).subtract(discountAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = Invoice.builder()
            .customerId(customer.getId())
            .subscriptionId(request.getSubscriptionId())
            .invoiceNumber(invoiceNumber)
            .status(InvoiceStatus.ISSUED)
            .subtotal(subtotal)
            .taxAmount(taxAmount)
            .discountAmount(discountAmount)
            .totalAmount(totalAmount)
            .paidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
            .currency(request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD")
            .issueDate(request.getIssueDate() != null ? request.getIssueDate() : LocalDate.now())
            .dueDate(request.getDueDate() != null ? request.getDueDate() : LocalDate.now())
            .billingPeriodStart(request.getBillingPeriodStart())
            .billingPeriodEnd(request.getBillingPeriodEnd())
            .notes(request.getNotes())
            .version(0L)
            .build();
        invoice.setOrganizationId(organizationId);

        for (InvoiceItem item : items) {
            invoice.addItem(item);
        }

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Created invoice {} ({}) for tenant {}", saved.getInvoiceNumber(), saved.getId(), organizationId);
        return mapToDto(saved);
    }

    @Transactional
    public InvoiceDto createInvoiceForSubscription(UUID subscriptionId) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();

        Subscription subscription = subscriptionRepository.findByOrganizationIdAndId(organizationId, subscriptionId)
            .orElseThrow(() -> new ResourceNotFoundException("Subscription", subscriptionId));

        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, subscription.getPlanId())
            .orElseThrow(() -> new ResourceNotFoundException("Plan", subscription.getPlanId()));

        CreateInvoiceItemRequest item = CreateInvoiceItemRequest.builder()
            .description("Subscription: " + plan.getName() + " (" + subscription.getStartDate() + " - " + subscription.getEndDate() + ")")
            .quantity(1)
            .unitPrice(plan.getPrice())
            .build();

        CreateInvoiceRequest request = CreateInvoiceRequest.builder()
            .customerId(subscription.getCustomerId())
            .subscriptionId(subscription.getId())
            .items(List.of(item))
            .currency(plan.getCurrency())
            .issueDate(LocalDate.now())
            .dueDate(subscription.getStartDate())
            .notes("Auto-generated invoice for subscription " + subscription.getId())
            .build();

        return createInvoice(request);
    }

    @Transactional(readOnly = true)
    public InvoiceDto getInvoiceById(UUID id) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Invoice invoice = invoiceRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
        return mapToDto(invoice);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDto> searchInvoices(InvoiceSearchCriteria criteria, Pageable pageable) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Specification<Invoice> spec = InvoiceSpecifications.withSearchCriteria(organizationId, criteria);
        Page<Invoice> page = invoiceRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(this::mapToDto));
    }

    @Transactional
    public InvoiceDto voidInvoice(UUID id) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Invoice invoice = invoiceRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessException("Cannot void an already paid invoice", "INVOICE_ALREADY_PAID", HttpStatus.BAD_REQUEST);
        }
        if (invoice.getStatus() == InvoiceStatus.VOID) {
            throw new BusinessException("Invoice is already voided", "INVOICE_ALREADY_VOID", HttpStatus.BAD_REQUEST);
        }
        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("Cannot void a partially paid invoice directly", "INVOICE_PARTIALLY_PAID", HttpStatus.BAD_REQUEST);
        }

        invoice.setStatus(InvoiceStatus.VOID);
        Invoice saved = invoiceRepository.save(invoice);
        log.info("Voided invoice {} for tenant {}", saved.getInvoiceNumber(), organizationId);
        return mapToDto(saved);
    }

    @Transactional
    public int markOverdueInvoices(LocalDate asOfDate) {
        List<Invoice> overdueInvoices = invoiceRepository.findOverdueInvoices(
            List.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID),
            asOfDate
        );

        for (Invoice inv : overdueInvoices) {
            inv.setStatus(InvoiceStatus.OVERDUE);
        }

        invoiceRepository.saveAll(overdueInvoices);
        log.info("Marked {} invoices as OVERDUE as of {}", overdueInvoices.size(), asOfDate);
        return overdueInvoices.size();
    }

    public InvoiceDto mapToDto(Invoice invoice) {
        List<InvoiceItemDto> itemDtos = invoice.getItems() != null
            ? invoice.getItems().stream()
                .map(item -> InvoiceItemDto.builder()
                    .id(item.getId())
                    .description(item.getDescription())
                    .quantity(item.getQuantity())
                    .unitPrice(item.getUnitPrice())
                    .totalPrice(item.getTotalPrice())
                    .build())
                .collect(Collectors.toList())
            : List.of();

        return InvoiceDto.builder()
            .id(invoice.getId())
            .organizationId(invoice.getOrganizationId())
            .customerId(invoice.getCustomerId())
            .subscriptionId(invoice.getSubscriptionId())
            .invoiceNumber(invoice.getInvoiceNumber())
            .status(invoice.getStatus())
            .subtotal(invoice.getSubtotal())
            .taxAmount(invoice.getTaxAmount())
            .discountAmount(invoice.getDiscountAmount())
            .totalAmount(invoice.getTotalAmount())
            .paidAmount(invoice.getPaidAmount())
            .remainingBalance(invoice.getRemainingBalance())
            .currency(invoice.getCurrency())
            .issueDate(invoice.getIssueDate())
            .dueDate(invoice.getDueDate())
            .billingPeriodStart(invoice.getBillingPeriodStart())
            .billingPeriodEnd(invoice.getBillingPeriodEnd())
            .paidAt(invoice.getPaidAt())
            .pdfStorageKey(invoice.getPdfStorageKey())
            .notes(invoice.getNotes())
            .version(invoice.getVersion())
            .items(itemDtos)
            .createdAt(invoice.getCreatedAt())
            .updatedAt(invoice.getUpdatedAt())
            .build();
    }
}
