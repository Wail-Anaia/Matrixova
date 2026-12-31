package com.matrixova.attendance.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AttendanceEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(AttendanceEvent event) {
        log.info("Publishing Attendance Event: {} for customer {} at branch {}", 
            event.eventType(), event.customerId(), event.branchId());
        applicationEventPublisher.publishEvent(event);
    }
}
