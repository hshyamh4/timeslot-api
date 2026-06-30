package com.timeslot.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CreateTimeSlotRequest(
    @NotNull Instant startTime,
    @NotNull Instant endTime
) {
    public CreateTimeSlotRequest {
        if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }
    }
}
