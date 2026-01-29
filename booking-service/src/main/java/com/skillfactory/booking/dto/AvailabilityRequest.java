package com.skillfactory.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO для проверки доступности номера (отправляется в Hotel Service)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityRequest {

    private LocalDate startDate;
    private LocalDate endDate;
    private Long bookingId;
    private String requestId;
}
