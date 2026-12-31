package com.matrixova.customer.service;

import com.matrixova.shared.sequence.service.SequenceGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerNumberGeneratorService {

    private final SequenceGeneratorService sequenceGeneratorService;
    private static final String SEQUENCE_TYPE_CUSTOMER = "CUSTOMER";
    private static final String PREFIX = "MTR-";

    @Transactional(propagation = Propagation.MANDATORY)
    public String generateNextCustomerNumber(UUID organizationId) {
        return sequenceGeneratorService.generateNextNumber(organizationId, SEQUENCE_TYPE_CUSTOMER, PREFIX);
    }
}
