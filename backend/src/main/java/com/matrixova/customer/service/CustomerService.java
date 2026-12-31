package com.matrixova.customer.service;

import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.domain.CustomerAddress;
import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.customer.dto.*;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.customer.repository.CustomerSpecifications;
import com.matrixova.organization.domain.Branch;
import com.matrixova.organization.repository.BranchRepository;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.JwtService;
import com.matrixova.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BranchRepository branchRepository;
    private final CustomerNumberGeneratorService numberGeneratorService;

    @Transactional
    public CustomerDto createCustomer(CreateCustomerRequest request) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        UUID userId = SecurityUtils.getRequiredUserId();

        String normalizedEmail = normalizeEmail(request.getEmail());
        String normalizedPhone = normalizePhone(request.getPhone());

        if (normalizedEmail != null && customerRepository.existsByOrganizationIdAndEmailIgnoreCase(tenantId, normalizedEmail)) {
            throw new BusinessException(
                "A customer with this email already exists in your organization",
                "CUSTOMER_EMAIL_EXISTS",
                HttpStatus.CONFLICT
            );
        }

        if (request.getBranchId() != null) {
            validateBranchTenantOwnership(tenantId, request.getBranchId());
        }

        String customerNumber = numberGeneratorService.generateNextCustomerNumber(tenantId);
        String qrToken = generateSecureQrToken();

        Customer customer = Customer.builder()
            .branchId(request.getBranchId())
            .customerNumber(customerNumber)
            .firstName(request.getFirstName().trim())
            .lastName(request.getLastName().trim())
            .email(normalizedEmail)
            .phone(normalizedPhone)
            .gender(request.getGender())
            .dateOfBirth(request.getDateOfBirth())
            .photoUrl(request.getPhotoUrl())
            .qrToken(qrToken)
            .status(CustomerStatus.ACTIVE)
            .emergencyContactName(request.getEmergencyContactName())
            .emergencyContactPhone(request.getEmergencyContactPhone())
            .notes(request.getNotes())
            .createdBy(userId)
            .updatedBy(userId)
            .build();
        customer.setOrganizationId(tenantId);

        if (request.getAddressLine1() != null && !request.getAddressLine1().isBlank()) {
            CustomerAddress address = CustomerAddress.builder()
                .addressLine1(request.getAddressLine1().trim())
                .addressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null)
                .city(request.getCity() != null ? request.getCity().trim() : "")
                .state(request.getState())
                .postalCode(request.getPostalCode())
                .country(request.getCountry() != null ? request.getCountry().trim() : "USA")
                .isPrimary(true)
                .build();
            customer.addAddress(address);
        }

        customer = customerRepository.save(customer);
        log.info("Customer created: ID={}, Number={}, OrganizationId={}", customer.getId(), customer.getCustomerNumber(), tenantId);

        return mapToDto(customer);
    }

    @Transactional(readOnly = true)
    public CustomerDto getCustomerById(UUID id) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        Customer customer = findCustomerOrThrow(tenantId, id);
        return mapToDto(customer);
    }

    @Transactional(readOnly = true)
    public Customer360Dto getCustomer360(UUID id) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        Customer customer = findCustomerOrThrow(tenantId, id);

        CustomerDto profile = mapToDto(customer);
        CustomerQrDto qr = mapToQrDto(customer);

        List<Customer360Dto.TimelineEventDto> timeline = new ArrayList<>();
        timeline.add(Customer360Dto.TimelineEventDto.builder()
            .eventType("CUSTOMER_CREATED")
            .title("Customer Registered")
            .description(String.format("Customer record %s created", customer.getCustomerNumber()))
            .timestamp(customer.getCreatedAt().toString())
            .actorName("System User")
            .build());

        return Customer360Dto.builder()
            .profile(profile)
            .qrCredential(qr)
            .timeline(timeline)
            .build();
    }

    @Transactional(readOnly = true)
    public Page<CustomerSummaryDto> searchCustomers(CustomerSearchCriteria criteria, Pageable pageable) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        Specification<Customer> spec = CustomerSpecifications.withSearchCriteria(tenantId, criteria);

        return customerRepository.findAll(spec, pageable)
            .map(this::mapToSummaryDto);
    }

    @Transactional
    public CustomerDto updateCustomer(UUID id, UpdateCustomerRequest request) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        UUID userId = SecurityUtils.getRequiredUserId();

        Customer customer = findCustomerOrThrow(tenantId, id);

        String normalizedEmail = normalizeEmail(request.getEmail());
        String normalizedPhone = normalizePhone(request.getPhone());

        if (normalizedEmail != null && !normalizedEmail.equalsIgnoreCase(customer.getEmail())) {
            if (customerRepository.existsByOrganizationIdAndEmailIgnoreCase(tenantId, normalizedEmail)) {
                throw new BusinessException(
                    "A customer with this email already exists in your organization",
                    "CUSTOMER_EMAIL_EXISTS",
                    HttpStatus.CONFLICT
                );
            }
        }

        if (request.getBranchId() != null && !request.getBranchId().equals(customer.getBranchId())) {
            validateBranchTenantOwnership(tenantId, request.getBranchId());
        }

        customer.setBranchId(request.getBranchId());
        customer.setFirstName(request.getFirstName().trim());
        customer.setLastName(request.getLastName().trim());
        customer.setEmail(normalizedEmail);
        customer.setPhone(normalizedPhone);
        customer.setGender(request.getGender());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setPhotoUrl(request.getPhotoUrl());
        customer.setEmergencyContactName(request.getEmergencyContactName());
        customer.setEmergencyContactPhone(request.getEmergencyContactPhone());
        customer.setNotes(request.getNotes());
        customer.setUpdatedBy(userId);

        customer = customerRepository.save(customer);
        log.info("Customer updated: ID={}, OrganizationId={}", customer.getId(), tenantId);

        return mapToDto(customer);
    }

    @Transactional
    public CustomerDto updateCustomerStatus(UUID id, CustomerStatus newStatus, String reason) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        UUID userId = SecurityUtils.getRequiredUserId();

        Customer customer = findCustomerOrThrow(tenantId, id);

        if (!customer.getStatus().canTransitionTo(newStatus)) {
            throw new BusinessException(
                String.format("Invalid status transition from %s to %s", customer.getStatus(), newStatus),
                "INVALID_STATUS_TRANSITION",
                HttpStatus.BAD_REQUEST
            );
        }

        CustomerStatus oldStatus = customer.getStatus();
        customer.setStatus(newStatus);
        customer.setUpdatedBy(userId);

        if (reason != null && !reason.isBlank()) {
            String noteEntry = String.format("\n[%s] Status changed from %s to %s. Reason: %s", Instant.now(), oldStatus, newStatus, reason.trim());
            customer.setNotes((customer.getNotes() != null ? customer.getNotes() : "") + noteEntry);
        }

        customer = customerRepository.save(customer);
        log.info("Customer status updated: ID={}, Status={}->{}, OrganizationId={}", customer.getId(), oldStatus, newStatus, tenantId);

        return mapToDto(customer);
    }

    @Transactional
    public CustomerQrDto rotateQrToken(UUID id) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        UUID userId = SecurityUtils.getRequiredUserId();

        Customer customer = findCustomerOrThrow(tenantId, id);

        String newQrToken = generateSecureQrToken();
        customer.setQrToken(newQrToken);
        customer.setUpdatedBy(userId);
        customer = customerRepository.save(customer);

        log.info("Customer QR rotated: ID={}, OrganizationId={}", customer.getId(), tenantId);
        return mapToQrDto(customer);
    }

    @Transactional(readOnly = true)
    public CustomerQrDto getQrStatus(UUID id) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        Customer customer = findCustomerOrThrow(tenantId, id);
        return mapToQrDto(customer);
    }

    private Customer findCustomerOrThrow(UUID organizationId, UUID id) {
        return customerRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private void validateBranchTenantOwnership(UUID organizationId, UUID branchId) {
        Branch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Branch", branchId));

        if (!branch.getOrganizationId().equals(organizationId)) {
            throw new BusinessException("Branch does not belong to your organization", "INVALID_BRANCH", HttpStatus.FORBIDDEN);
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return email.trim().toLowerCase();
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        return phone.trim().replaceAll("[^0-9+]", "");
    }

    private String generateSecureQrToken() {
        return "QR_" + UUID.randomUUID().toString().replace("-", "") + JwtService.generateSecureRandomToken().substring(0, 16);
    }

    private CustomerDto mapToDto(Customer customer) {
        String branchName = null;
        if (customer.getBranchId() != null) {
            branchName = branchRepository.findById(customer.getBranchId()).map(Branch::getName).orElse(null);
        }

        List<CustomerAddressDto> addressDtos = customer.getAddresses().stream()
            .map(a -> CustomerAddressDto.builder()
                .id(a.getId())
                .addressLine1(a.getAddressLine1())
                .addressLine2(a.getAddressLine2())
                .city(a.getCity())
                .state(a.getState())
                .postalCode(a.getPostalCode())
                .country(a.getCountry())
                .isPrimary(a.isPrimary())
                .build())
            .collect(Collectors.toList());

        return CustomerDto.builder()
            .id(customer.getId())
            .organizationId(customer.getOrganizationId())
            .branchId(customer.getBranchId())
            .branchName(branchName)
            .customerNumber(customer.getCustomerNumber())
            .firstName(customer.getFirstName())
            .lastName(customer.getLastName())
            .displayName(customer.getDisplayName())
            .email(customer.getEmail())
            .phone(customer.getPhone())
            .gender(customer.getGender())
            .dateOfBirth(customer.getDateOfBirth())
            .photoUrl(customer.getPhotoUrl())
            .status(customer.getStatus())
            .emergencyContactName(customer.getEmergencyContactName())
            .emergencyContactPhone(customer.getEmergencyContactPhone())
            .notes(customer.getNotes())
            .createdAt(customer.getCreatedAt())
            .updatedAt(customer.getUpdatedAt())
            .addresses(addressDtos)
            .build();
    }

    private CustomerSummaryDto mapToSummaryDto(Customer customer) {
        String branchName = null;
        if (customer.getBranchId() != null) {
            branchName = branchRepository.findById(customer.getBranchId()).map(Branch::getName).orElse(null);
        }

        return CustomerSummaryDto.builder()
            .id(customer.getId())
            .organizationId(customer.getOrganizationId())
            .branchId(customer.getBranchId())
            .branchName(branchName)
            .customerNumber(customer.getCustomerNumber())
            .firstName(customer.getFirstName())
            .lastName(customer.getLastName())
            .displayName(customer.getDisplayName())
            .email(customer.getEmail())
            .phone(customer.getPhone())
            .photoUrl(customer.getPhotoUrl())
            .status(customer.getStatus())
            .createdAt(customer.getCreatedAt())
            .build();
    }

    private CustomerQrDto mapToQrDto(Customer customer) {
        return CustomerQrDto.builder()
            .customerId(customer.getId())
            .customerNumber(customer.getCustomerNumber())
            .customerName(customer.getDisplayName())
            .qrToken(customer.getQrToken())
            .customerStatus(customer.getStatus())
            .generatedAt(customer.getUpdatedAt())
            .isValid(customer.getStatus() == CustomerStatus.ACTIVE)
            .build();
    }
}
