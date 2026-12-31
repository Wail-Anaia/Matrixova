package com.matrixova.attendance.controller;

import com.matrixova.attendance.domain.AttendanceMethod;
import com.matrixova.attendance.domain.AttendanceStatus;
import com.matrixova.attendance.dto.AttendanceResponseDto;
import com.matrixova.attendance.dto.BranchOccupancyDto;
import com.matrixova.attendance.dto.ManualCheckInRequest;
import com.matrixova.attendance.dto.QrCheckInRequest;
import com.matrixova.attendance.service.AttendanceService;
import com.matrixova.shared.dto.ApiResponse;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in/qr")
    @PreAuthorize("hasAuthority('ATTENDANCE_CHECKIN') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<AttendanceResponseDto>> checkInWithQr(@Valid @RequestBody QrCheckInRequest request) {
        UUID userId = SecurityUtils.getRequiredUserId();
        AttendanceResponseDto response = attendanceService.checkInWithQr(request, userId);
        return ResponseEntity.status(response.getStatus() == AttendanceStatus.APPROVED ? HttpStatus.OK : HttpStatus.ACCEPTED)
            .body(ApiResponse.ok(response));
    }

    @PostMapping("/check-in/manual")
    @PreAuthorize("hasAuthority('ATTENDANCE_CHECKIN') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<AttendanceResponseDto>> checkInManual(@Valid @RequestBody ManualCheckInRequest request) {
        UUID userId = SecurityUtils.getRequiredUserId();
        AttendanceResponseDto response = attendanceService.checkInManual(request, userId);
        return ResponseEntity.status(response.getStatus() == AttendanceStatus.APPROVED ? HttpStatus.OK : HttpStatus.ACCEPTED)
            .body(ApiResponse.ok(response));
    }

    @PostMapping("/{id}/check-out")
    @PreAuthorize("hasAuthority('ATTENDANCE_CHECKIN') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<AttendanceResponseDto>> checkOut(@PathVariable("id") UUID id) {
        AttendanceResponseDto response = attendanceService.checkOut(id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/check-out/qr")
    @PreAuthorize("hasAuthority('ATTENDANCE_CHECKIN') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<AttendanceResponseDto>> checkOutByQr(@RequestParam("qrToken") String qrToken) {
        AttendanceResponseDto response = attendanceService.checkOutByQr(qrToken);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/live")
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<List<AttendanceResponseDto>>> getLiveAttendees(
        @RequestParam(name = "branchId", required = false) UUID branchId
    ) {
        List<AttendanceResponseDto> liveList = attendanceService.getLiveAttendees(branchId);
        return ResponseEntity.ok(ApiResponse.ok(liveList));
    }

    @GetMapping("/occupancy/{branchId}")
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<BranchOccupancyDto>> getBranchOccupancy(@PathVariable("branchId") UUID branchId) {
        BranchOccupancyDto occupancy = attendanceService.getBranchOccupancy(branchId);
        return ResponseEntity.ok(ApiResponse.ok(occupancy));
    }

    @GetMapping("/history")
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW') or hasRole('ORGANIZATION_OWNER')")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceResponseDto>>> searchAttendance(
        @RequestParam(name = "customerId", required = false) UUID customerId,
        @RequestParam(name = "branchId", required = false) UUID branchId,
        @RequestParam(name = "status", required = false) AttendanceStatus status,
        @RequestParam(name = "method", required = false) AttendanceMethod method,
        @RequestParam(name = "fromTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromTime,
        @RequestParam(name = "toTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toTime,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "sortBy", defaultValue = "checkInTime") String sortBy,
        @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PageResponse<AttendanceResponseDto> result = attendanceService.searchAttendance(
            customerId, branchId, status, method, fromTime, toTime, pageable
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
