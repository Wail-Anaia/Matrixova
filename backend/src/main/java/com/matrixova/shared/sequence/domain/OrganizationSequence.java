package com.matrixova.shared.sequence.domain;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organization_sequences")
@IdClass(OrganizationSequence.SequenceId.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationSequence {

    @Id
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Id
    @Column(name = "sequence_type", nullable = false, length = 50)
    private String sequenceType;

    @Column(name = "current_value", nullable = false)
    private long currentValue;

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SequenceId implements Serializable {
        private UUID organizationId;
        private String sequenceType;
    }
}
