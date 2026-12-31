package com.matrixova.customer.dto;

import com.matrixova.customer.domain.CustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerQrDto {
    private UUID customerId;
    private String customerNumber;
    private String customerName;
    private String qrToken;
    private CustomerStatus customerStatus;
    private Instant generatedAt;
    private boolean isValid;
}
