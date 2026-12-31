package com.matrixova.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchDto {
    private UUID id;
    private UUID organizationId;
    private String name;
    private String code;
    private String addressLine1;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String phone;
    private String email;
    private int capacity;
    private boolean isActive;
}
