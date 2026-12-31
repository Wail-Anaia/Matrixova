package com.matrixova.customer.dto;

import com.matrixova.customer.domain.CustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerSearchCriteria {
    private String query;
    private CustomerStatus status;
    private UUID branchId;
    private Boolean includeArchived;
}
