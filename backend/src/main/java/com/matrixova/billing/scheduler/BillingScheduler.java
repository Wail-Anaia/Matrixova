package com.matrixova.billing.scheduler;

import com.matrixova.billing.domain.BillingRunType;
import com.matrixova.billing.service.DunningEngineService;
import com.matrixova.billing.service.RecurringBillingService;
import com.matrixova.organization.domain.Organization;
import com.matrixova.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillingScheduler {

    private final RecurringBillingService recurringBillingService;
    private final DunningEngineService dunningEngineService;
    private final OrganizationRepository organizationRepository;

    /**
     * Daily automated billing & dunning execution run.
     * Default: Runs daily at 01:00 UTC.
     */
    @Scheduled(cron = "${matrixova.billing.scheduler.cron:0 0 1 * * ?}")
    public void runDailyBillingCycle() {
        LocalDate today = LocalDate.now();
        Instant now = Instant.now();
        log.info("Starting Daily Automated Billing and Dunning cycle for date: {}", today);

        List<Organization> organizations = organizationRepository.findAll();
        for (Organization org : organizations) {
            try {
                log.info("Processing daily recurring billing for org: {} ({})", org.getName(), org.getId());
                recurringBillingService.executeRecurringBilling(org.getId(), today, BillingRunType.AUTOMATED_RECURRING);
            } catch (Exception ex) {
                log.error("Error executing recurring billing for org {}: {}", org.getId(), ex.getMessage(), ex);
            }

            try {
                log.info("Processing dunning retries for org: {} ({})", org.getName(), org.getId());
                dunningEngineService.processDunningRetries(org.getId(), now);
            } catch (Exception ex) {
                log.error("Error processing dunning retries for org {}: {}", org.getId(), ex.getMessage(), ex);
            }
        }

        log.info("Finished Daily Automated Billing and Dunning cycle for date: {}", today);
    }
}

