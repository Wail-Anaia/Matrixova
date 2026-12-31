package com.matrixova.subscription.repository;

import com.matrixova.subscription.domain.SubscriptionFreeze;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface SubscriptionFreezeRepository extends JpaRepository<SubscriptionFreeze, UUID> {

    List<SubscriptionFreeze> findBySubscriptionIdOrderByFreezeStartDateDesc(UUID subscriptionId);

    boolean existsBySubscriptionIdAndActualResumeDateIsNullAndFreezeStartDateLessThanEqualAndFreezeEndDateGreaterThanEqual(
        UUID subscriptionId,
        LocalDate endDate,
        LocalDate startDate
    );
}
