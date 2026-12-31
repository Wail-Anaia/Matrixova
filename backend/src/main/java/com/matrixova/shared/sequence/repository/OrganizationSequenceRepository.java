package com.matrixova.shared.sequence.repository;

import com.matrixova.shared.sequence.domain.OrganizationSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationSequenceRepository extends JpaRepository<OrganizationSequence, OrganizationSequence.SequenceId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM OrganizationSequence s WHERE s.organizationId = :orgId AND s.sequenceType = :seqType")
    Optional<OrganizationSequence> findByOrganizationIdAndSequenceTypeWithLock(
        @Param("orgId") UUID orgId,
        @Param("seqType") String seqType
    );
}
