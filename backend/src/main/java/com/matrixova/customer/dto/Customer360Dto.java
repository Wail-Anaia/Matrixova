package com.matrixova.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer360Dto {
    private CustomerDto profile;
    private CustomerQrDto qrCredential;

    // Extensible placeholders for subsequent phases
    @Builder.Default
    private List<Object> activeSubscriptions = new ArrayList<>();

    @Builder.Default
    private List<Object> recentPayments = new ArrayList<>();

    @Builder.Default
    private List<Object> recentAttendances = new ArrayList<>();

    @Builder.Default
    private List<TimelineEventDto> timeline = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimelineEventDto {
        private String eventType;
        private String title;
        private String description;
        private String timestamp;
        private String actorName;
    }
}
