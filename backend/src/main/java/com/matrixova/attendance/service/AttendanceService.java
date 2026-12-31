package com.matrixova.attendance.service;

import com.matrixova.attendance.domain.Attendance;
import com.matrixova.attendance.domain.AttendanceMethod;
import com.matrixova.attendance.domain.AttendanceRejectionReason;
import com.matrixova.attendance.domain.AttendanceStatus;
import com.matrixova.attendance.dto.*;
import com.matrixova.attendance.event.AttendanceEvent;
import com.matrixova.attendance.event.AttendanceEventPublisher;
import com.matrixova.attendance.repository.AttendanceRepository;
import com.matrixova.attendance.repository.AttendanceSpecifications;
import com.matrixova.customer.domain.Customer;
import com.matrixova.customer.repository.CustomerRepository;
import com.matrixova.organization.domain.Branch;
import com.matrixova.organization.repository.BranchRepository;
import com.matrixova.plan.domain.Plan;
import com.matrixova.plan.repository.PlanRepository;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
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

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final CustomerRepository customerRepository;
    private final BranchRepository branchRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final AccessRuleEvaluator accessRuleEvaluator;
    private final AttendanceEventPublisher eventPublisher;

    private static final int COOLDOWN_SECONDS = 15;

    @Transactional
    public AttendanceResponseDto checkInWithQr(QrCheckInRequest request, UUID verifiedByUserId) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        // 1. Opaque QR token lookup
        Optional<Customer> customerOpt = customerRepository.findByQrToken(request.getQrToken());
        if (customerOpt.isEmpty() || !orgId.equals(customerOpt.get().getOrganizationId())) {
            log.warn("Invalid or cross-tenant QR scan attempt: {}", request.getQrToken());
            // Record rejection audit record if branch is valid
            Attendance rejected = Attendance.builder()
                .branchId(request.getBranchId())
                .customerId(customerOpt.map(Customer::getId).orElse(UUID.fromString("00000000-0000-0000-0000-000000000000")))
                .checkInTime(Instant.now())
                .method(AttendanceMethod.QR_CODE)
                .verifiedByUserId(verifiedByUserId)
                .status(AttendanceStatus.REJECTED)
                .rejectionReason(AttendanceRejectionReason.INVALID_QR_TOKEN.name())
                .build();
            rejected.setOrganizationId(orgId);
            rejected = attendanceRepository.save(rejected);

            eventPublisher.publish(AttendanceEvent.builder()
                .eventType(AttendanceEvent.AttendanceEventType.ACCESS_DENIED)
                .organizationId(orgId)
                .branchId(request.getBranchId())
                .attendanceId(rejected.getId())
                .status(AttendanceStatus.REJECTED)
                .rejectionReason(AttendanceRejectionReason.INVALID_QR_TOKEN.name())
                .timestamp(Instant.now())
                .build());

            return mapToDto(rejected, null, null, null);
        }

        Customer customer = customerOpt.get();
        return processCheckIn(orgId, customer, request.getBranchId(), AttendanceMethod.QR_CODE, verifiedByUserId);
    }

    @Transactional
    public AttendanceResponseDto checkInManual(ManualCheckInRequest request, UUID verifiedByUserId) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        Customer customer = customerRepository.findByOrganizationIdAndId(orgId, request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));

        return processCheckIn(orgId, customer, request.getBranchId(), AttendanceMethod.MANUAL_STAFF, verifiedByUserId);
    }

    private AttendanceResponseDto processCheckIn(
        UUID orgId, Customer customer, UUID branchId, AttendanceMethod method, UUID verifiedByUserId
    ) {
        Branch branch = branchRepository.findByOrganizationIdAndId(orgId, branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Branch", branchId));

        // 2. Rapid duplicate scan prevention (idempotency cooldown)
        long recentScans = attendanceRepository.countRecentApprovedScans(
            orgId, customer.getId(), Instant.now().minus(COOLDOWN_SECONDS, ChronoUnit.SECONDS));
        if (recentScans > 0) {
            Optional<Attendance> recent = attendanceRepository.findTopByOrganizationIdAndCustomerIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
                orgId, customer.getId(), AttendanceStatus.APPROVED);
            if (recent.isPresent()) {
                log.info("Idempotent rapid scan hit for customer {}", customer.getId());
                return mapToDto(recent.get(), customer, branch, null);
            }
        }

        // 3. Check for existing open check-in
        Optional<Attendance> openAttendanceOpt = attendanceRepository.findTopByOrganizationIdAndCustomerIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
            orgId, customer.getId(), AttendanceStatus.APPROVED);
        if (openAttendanceOpt.isPresent()) {
            Attendance openAttendance = openAttendanceOpt.get();
            log.info("Customer {} already has an open check-in session at branch {}", customer.getId(), openAttendance.getBranchId());
            return mapToDto(openAttendance, customer, branch, null);
        }

        // 4. Access rule evaluation
        AccessEvaluationResult evalResult = accessRuleEvaluator.evaluate(orgId, customer, branch, LocalDate.now());

        if (!evalResult.isGranted()) {
            AttendanceStatus finalStatus = evalResult.getRejectionReason() == AttendanceRejectionReason.CAPACITY_EXCEEDED
                ? AttendanceStatus.OVER_CAPACITY : AttendanceStatus.REJECTED;

            Attendance rejected = Attendance.builder()
                .branchId(branchId)
                .customerId(customer.getId())
                .subscriptionId(evalResult.getSubscription() != null ? evalResult.getSubscription().getId() : null)
                .checkInTime(Instant.now())
                .method(method)
                .verifiedByUserId(verifiedByUserId)
                .status(finalStatus)
                .rejectionReason(evalResult.getRejectionReason().name() + ": " + evalResult.getMessage())
                .build();
            rejected.setOrganizationId(orgId);
            rejected = attendanceRepository.save(rejected);

            eventPublisher.publish(AttendanceEvent.builder()
                .eventType(AttendanceEvent.AttendanceEventType.ACCESS_DENIED)
                .organizationId(orgId)
                .branchId(branchId)
                .attendanceId(rejected.getId())
                .customerId(customer.getId())
                .customerNumber(customer.getCustomerNumber())
                .customerName(customer.getFirstName() + " " + customer.getLastName())
                .status(finalStatus)
                .rejectionReason(rejected.getRejectionReason())
                .timestamp(Instant.now())
                .build());

            return mapToDto(rejected, customer, branch, evalResult.getSubscription());
        }

        // 5. Approved Check-in
        Attendance approved = Attendance.builder()
            .branchId(branchId)
            .customerId(customer.getId())
            .subscriptionId(evalResult.getSubscription().getId())
            .checkInTime(Instant.now())
            .method(method)
            .verifiedByUserId(verifiedByUserId)
            .status(AttendanceStatus.APPROVED)
            .build();
        approved.setOrganizationId(orgId);
        approved = attendanceRepository.save(approved);

        eventPublisher.publish(AttendanceEvent.builder()
            .eventType(AttendanceEvent.AttendanceEventType.CHECK_IN)
            .organizationId(orgId)
            .branchId(branchId)
            .attendanceId(approved.getId())
            .customerId(customer.getId())
            .customerNumber(customer.getCustomerNumber())
            .customerName(customer.getFirstName() + " " + customer.getLastName())
            .status(AttendanceStatus.APPROVED)
            .timestamp(approved.getCheckInTime())
            .build());

        return mapToDto(approved, customer, branch, evalResult.getSubscription());
    }

    @Transactional
    public AttendanceResponseDto checkOut(UUID attendanceId) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        Attendance attendance = attendanceRepository.findByOrganizationIdAndId(orgId, attendanceId)
            .orElseThrow(() -> new ResourceNotFoundException("Attendance", attendanceId));

        if (attendance.getCheckOutTime() != null) {
            log.info("Attendance {} already checked out at {}", attendanceId, attendance.getCheckOutTime());
            return mapToDto(attendance, null, null, null);
        }

        attendance.checkout(Instant.now());
        attendance = attendanceRepository.save(attendance);

        Customer customer = customerRepository.findByOrganizationIdAndId(orgId, attendance.getCustomerId()).orElse(null);
        Branch branch = branchRepository.findByOrganizationIdAndId(orgId, attendance.getBranchId()).orElse(null);

        eventPublisher.publish(AttendanceEvent.builder()
            .eventType(AttendanceEvent.AttendanceEventType.CHECK_OUT)
            .organizationId(orgId)
            .branchId(attendance.getBranchId())
            .attendanceId(attendance.getId())
            .customerId(attendance.getCustomerId())
            .customerNumber(customer != null ? customer.getCustomerNumber() : null)
            .customerName(customer != null ? customer.getFirstName() + " " + customer.getLastName() : null)
            .status(AttendanceStatus.APPROVED)
            .timestamp(attendance.getCheckOutTime())
            .build());

        return mapToDto(attendance, customer, branch, null);
    }

    @Transactional
    public AttendanceResponseDto checkOutByQr(String qrToken) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        Customer customer = customerRepository.findByQrToken(qrToken)
            .filter(c -> c.getOrganizationId().equals(orgId))
            .orElseThrow(() -> new BusinessException("Invalid customer QR token", "INVALID_QR_TOKEN", HttpStatus.NOT_FOUND));

        Attendance openAttendance = attendanceRepository.findTopByOrganizationIdAndCustomerIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
            orgId, customer.getId(), AttendanceStatus.APPROVED)
            .orElseThrow(() -> new BusinessException("No active check-in found for this member", "NO_OPEN_CHECKIN", HttpStatus.BAD_REQUEST));

        return checkOut(openAttendance.getId());
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponseDto> getLiveAttendees(UUID branchId) {
        UUID orgId = SecurityUtils.getRequiredTenantId();
        List<Attendance> attendances;

        if (branchId != null) {
            attendances = attendanceRepository.findByOrganizationIdAndBranchIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
                orgId, branchId, AttendanceStatus.APPROVED);
        } else {
            attendances = attendanceRepository.findByOrganizationIdAndStatusAndCheckOutTimeIsNullOrderByCheckInTimeDesc(
                orgId, AttendanceStatus.APPROVED);
        }

        return attendances.stream()
            .map(a -> mapToDto(a, null, null, null))
            .toList();
    }

    @Transactional(readOnly = true)
    public BranchOccupancyDto getBranchOccupancy(UUID branchId) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        Branch branch = branchRepository.findByOrganizationIdAndId(orgId, branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Branch", branchId));

        long currentOccupancy = attendanceRepository.countByOrganizationIdAndBranchIdAndStatusAndCheckOutTimeIsNull(
            orgId, branchId, AttendanceStatus.APPROVED);

        double rate = branch.getCapacity() > 0 
            ? Math.round(((double) currentOccupancy / branch.getCapacity() * 100.0) * 10.0) / 10.0 
            : 0.0;

        return BranchOccupancyDto.builder()
            .branchId(branch.getId())
            .branchName(branch.getName())
            .branchCode(branch.getCode())
            .capacity(branch.getCapacity())
            .currentOccupancy(currentOccupancy)
            .occupancyRatePercentage(rate)
            .isCapacityExceeded(branch.getCapacity() > 0 && currentOccupancy >= branch.getCapacity())
            .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponseDto> searchAttendance(
        UUID customerId, UUID branchId, AttendanceStatus status, AttendanceMethod method,
        Instant fromTime, Instant toTime, Pageable pageable
    ) {
        UUID orgId = SecurityUtils.getRequiredTenantId();

        Specification<Attendance> spec = Specification.where(AttendanceSpecifications.forOrganization(orgId))
            .and(AttendanceSpecifications.withCustomerId(customerId))
            .and(AttendanceSpecifications.withBranchId(branchId))
            .and(AttendanceSpecifications.withStatus(status))
            .and(AttendanceSpecifications.withMethod(method))
            .and(AttendanceSpecifications.checkInFrom(fromTime))
            .and(AttendanceSpecifications.checkInTo(toTime));

        Page<Attendance> page = attendanceRepository.findAll(spec, pageable);
        List<AttendanceResponseDto> items = page.getContent().stream()
            .map(a -> mapToDto(a, null, null, null))
            .toList();

        return PageResponse.<AttendanceResponseDto>builder()
            .items(items)
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .hasNext(page.hasNext())
            .hasPrevious(page.hasPrevious())
            .build();
    }

    private AttendanceResponseDto mapToDto(Attendance attendance, Customer customer, Branch branch, Subscription subscription) {
        UUID orgId = attendance.getOrganizationId();

        if (customer == null && attendance.getCustomerId() != null) {
            customer = customerRepository.findByOrganizationIdAndId(orgId, attendance.getCustomerId()).orElse(null);
        }
        if (branch == null && attendance.getBranchId() != null) {
            branch = branchRepository.findByOrganizationIdAndId(orgId, attendance.getBranchId()).orElse(null);
        }

        String planName = null;
        if (attendance.getSubscriptionId() != null) {
            if (subscription == null) {
                subscription = subscriptionRepository.findByOrganizationIdAndId(orgId, attendance.getSubscriptionId()).orElse(null);
            }
            if (subscription != null && subscription.getPlanId() != null) {
                planName = planRepository.findByOrganizationIdAndId(orgId, subscription.getPlanId())
                    .map(Plan::getName).orElse(null);
            }
        }

        return AttendanceResponseDto.builder()
            .id(attendance.getId())
            .organizationId(attendance.getOrganizationId())
            .branchId(attendance.getBranchId())
            .branchName(branch != null ? branch.getName() : null)
            .customerId(attendance.getCustomerId())
            .customerNumber(customer != null ? customer.getCustomerNumber() : null)
            .customerName(customer != null ? customer.getFirstName() + " " + customer.getLastName() : null)
            .customerPhotoUrl(customer != null ? customer.getPhotoUrl() : null)
            .subscriptionId(attendance.getSubscriptionId())
            .planName(planName)
            .checkInTime(attendance.getCheckInTime())
            .checkOutTime(attendance.getCheckOutTime())
            .method(attendance.getMethod())
            .status(attendance.getStatus())
            .rejectionReason(attendance.getRejectionReason())
            .isOpen(attendance.isOpen())
            .build();
    }
}
