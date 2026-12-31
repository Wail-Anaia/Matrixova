package com.matrixova.customer.dto;

import com.matrixova.customer.domain.CustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDto {
    private UUID id;
    private UUID organizationId;
    private UUID branchId;
    private String branchName;
    private String customerNumber;
    private String firstName;
    private String lastName;
    private String displayName;
    private String email;
    private String phone;
    private String gender;
    private LocalDate dateOfBirth;
    private String photoUrl;
    private CustomerStatus status;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;
    private List<CustomerAddressDto> addresses;
}
