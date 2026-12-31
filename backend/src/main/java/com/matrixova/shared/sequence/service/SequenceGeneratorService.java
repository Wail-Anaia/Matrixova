package com.matrixova.shared.sequence.service;

import com.matrixova.shared.sequence.domain.OrganizationSequence;
import com.matrixova.shared.sequence.repository.OrganizationSequenceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

    private final OrganizationSequenceRepository sequenceRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public String generateNextNumber(UUID organizationId, String sequenceType, String prefix) {
        OrganizationSequence sequence = sequenceRepository
            .findByOrganizationIdAndSequenceTypeWithLock(organizationId, sequenceType)
            .orElseGet(() -> {
                OrganizationSequence newSeq = OrganizationSequence.builder()
                    .organizationId(organizationId)
                    .sequenceType(sequenceType)
                    .currentValue(0L)
                    .updatedAt(Instant.now())
                    .build();
                return sequenceRepository.saveAndFlush(newSeq);
            });

        long nextVal = sequence.getCurrentValue() + 1;
        sequence.setCurrentValue(nextVal);
        sequence.setUpdatedAt(Instant.now());
        sequenceRepository.save(sequence);

        return String.format("%s%06d", prefix, nextVal);
    }
}
